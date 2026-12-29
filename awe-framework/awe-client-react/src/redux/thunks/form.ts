import type { ComponentAddress } from "../../contract";
import {
  asArray,
  generateServerAction,
  getActionAddress,
  getActionSource,
  getComponent,
  isInsideContext
} from "../../utilities";
import type { Address } from "../../utilities";
import type { ComponentState } from "../../utilities/mergeUtils";
import { acceptAction, addActionsTop } from "../actions/actions";
import { forgetRowDependencies } from "../actions/dependencies";
import { ButtonTypes, keepModel, updateAttributes } from "../actions/components";
import type { ComponentUpdate } from "../actions/components";
import { getFormValues } from "../selectors/form";
import { getAllComponents } from "../selectors/componentSelectors";
import {
  raiseEventOnDependencies,
  resetMultipleModelWithDependencies,
  restoreMultipleModelWithDependencies,
  updateModelWithDependencies
} from "./components";
import { getComponentIdentifierKey, hasPositionalIds, isGridComponent } from "../../utilities/components";
import type { AppThunk } from "../types";
import type { ClientAction, ContextComponents } from "./types";
import { restoreWindowDefaultSearches } from "./windowDefaultSearch";
const { BUTTON_SUBMIT } = ButtonTypes;

/** A row of a model, or an option of it */
type ModelRow = Record<string, unknown>;

/** A cell that was pushed while the rows of its grid were loading */
interface PendingCellUpdate {
  row: string;
  column: string;
  data: unknown;
}

/** Parameters of a fill action: the datalist has the rows and the paging data */
interface FillParameters {
  datalist?: { rows?: ModelRow[]; generatedIds?: boolean; [key: string]: unknown };
}

/** Parameters of an action that changes an attribute of the controller of a component */
interface UpdateControllerParameters {
  datalist?: { rows?: Array<{ value?: unknown }> };
  attribute?: string;
  value?: unknown;
}

/**
 * The options or rows of the model of a component
 * @param {object} component Component
 * @returns {object[]} Its values
 */
const getModelValues = (component: ComponentState | undefined): ModelRow[] =>
  (component?.model?.values as ModelRow[] | undefined) || [];

/**
 * Submit button that Enter on a criterion clicks, as the AngularJS engine finds it: the visible submit button of the
 * container of the criterion, and else the first visible submit button of its view (the buttons bar of a screen is
 * usually outside of the window of its criteria).
 * @param {object} action Submit action
 * @param {object} components Components of the screen
 * @returns {object|undefined} Submit button
 */
const findSubmitButton = (action: ClientAction, components: ContextComponents) => {
  const { view } = getActionAddress(action);
  const source = getActionSource(action, components);
  const submitButtons = Object.values(components).filter((component) => {
    const attributes = component.attributes as Record<string, unknown>;
    return attributes.buttonType === BUTTON_SUBMIT && attributes.visible !== false && component.context.view === view;
  });
  return submitButtons.find((component) => isInsideContext(component.context, view, source)) ?? submitButtons[0];
};

export function submitAction(action: ClientAction): AppThunk {
  return (dispatch, getState) => {
    const submitButton = findSubmitButton(action, getAllComponents(getState()) as ContextComponents);
    if (submitButton) {
      // Every component has its address
      const buttonAddress = submitButton.address as ComponentAddress;
      dispatch(addActionsTop([
        {
          type: "click",
          address: buttonAddress,
          target: buttonAddress.component,
        },
      ]));
    }
    dispatch(acceptAction(action));
  };
}

export function resetAction(action: ClientAction): AppThunk {
  return (dispatch, getState) => {
    const components = getAllComponents(getState()) as ContextComponents;
    // Check reset target
    const address = getActionAddress(action);
    const inContext = Object.values(components)
      .filter(component => isInsideContext(component.context, address.view, getActionSource(action, components)));
    // Every component has its address
    dispatch(resetMultipleModelWithDependencies(inContext as ComponentUpdate[]));

    // Finish action
    dispatch(acceptAction(action));
  };
}

/**
 * Restore the models of the components in the action context.
 * @param {object} action Action received
 * @param {boolean} initial True to restore the first loaded values, false to restore the default ones
 * @return {function} Thunk
 */
function restoreModels(action: ClientAction, initial: boolean): AppThunk {
  return (dispatch, getState, extra) => {
    const components = getAllComponents(getState()) as ContextComponents;
    // Check restore target
    const address = getActionAddress(action);
    const inContext = Object.values(components)
      .filter(component => isInsideContext(component.context, address.view, getActionSource(action, components)));
    // Every component has its address
    dispatch(restoreMultipleModelWithDependencies(inContext as ComponentUpdate[], initial));
    // The criteria of a window with a default search go back to it (#915): run in place, it only dispatches when the
    // restore reached one
    restoreWindowDefaultSearches(address.view, inContext.map(component => component.address?.component as string),
      initial)(dispatch, getState, extra);

    // Finish action
    dispatch(acceptAction(action));
  };
}

/**
 * Restore the default values (the ones defined in the screen) like the AngularJS client "restore" action
 * @param {object} action Action received
 */
export function restoreAction(action: ClientAction): AppThunk {
  return restoreModels(action, false);
}

/**
 * Restore the first loaded values like the AngularJS client "restore-target" action
 * @param {object} action Action received
 */
export function restoreTargetAction(action: ClientAction): AppThunk {
  return restoreModels(action, true);
}

export function filterAction(action: ClientAction): AppThunk {
  return (dispatch, getState) => {
    const components = getAllComponents(getState());
    const { settings } = getState();
    // Define server and target action
    const address = getActionAddress(action);

    // Get component
    const component = getComponent(components, address);

    // If the component is not found (i.e. a broadcast filter of a dialog which is not open), the action is ignored
    // like the AngularJS garbage action collector does
    if (component) {
      // Start loading component: a grid stays filtering until its fill arrives
      dispatch(updateAttributes(address, { loading: true, ...(isGridComponent(component) && { filtering: true }) }));

      // Add action to actions stack
      const attributes = component.attributes as Record<string, unknown>;
      const serverAction = (attributes[settings.serverActionKey] || "data") as string;
      const targetAction = attributes[settings.targetActionKey] as string;
      const formValues = getFormValues(getState(), false, undefined, address);
      const values = {
        ...formValues,
        ...(component.specificAttributes || {})
      };

      // Generate server action
      // The component that is filtered has its view and its name
      const filterAction = generateServerAction(values, serverAction, targetAction, address as Address, action.async, action.silent, settings);

      // Send action list (with the reload of the quick filters of a grid)
      dispatch(addActionsTop([filterAction, ...getQuickFilterReload(components, address, attributes, formValues, settings)]));
    }

    // Accept action
    dispatch(acceptAction(action));
  };
}

/**
 * The reload of the quick filters of a grid that is filtered: a silent async server action for each one, so their
 * options and counts follow the data (after a maintain, a search or another option chosen)
 * @param {object} components Components of the screen
 * @param {object} address Address of the filtered component
 * @param {object} attributes Attributes of the filtered component
 * @param {object} values Values of the screen sent with the filter
 * @param {object} settings Settings
 * @returns {object[]} The reloads of the quick filters, none when the component has no quick filter
 */
function getQuickFilterReload(
  components: Record<string, ComponentState>,
  address: ComponentAddress,
  attributes: Record<string, unknown>,
  values: Record<string, unknown>,
  settings: { serverActionKey: string; targetActionKey: string }
): ReturnType<typeof generateServerAction>[] {
  // Every quick-filter of the grid (quickFilters), or its only one (quickFilter)
  const ids = Array.isArray(attributes.quickFilters) ? attributes.quickFilters as string[]
    : [attributes.quickFilter as string].filter(Boolean);
  return ids.flatMap(id => {
    const quickFilterAddress = { view: address.view, component: id };
    const quickFilter = getComponent(components, quickFilterAddress);
    if (!quickFilter) {
      return [];
    }
    const quickFilterAttributes = quickFilter.attributes as Record<string, unknown>;
    const serverAction = (quickFilterAttributes[settings.serverActionKey] || "data") as string;
    const targetAction = quickFilterAttributes[settings.targetActionKey] as string;
    return [generateServerAction(values, serverAction, targetAction, quickFilterAddress as Address, true, true, settings)];
  });
}

/** Criteria that keep their value in their model values, with no list of options a fill could replace */
const VALUE_CRITERIA = new Set(["text", "textarea", "numeric", "date", "time", "password", "hidden", "color",
  "markdown-editor", "text-view"]);

/**
 * Whether a fill with no rows keeps the value of a component: a criterion without options keeps what the user typed,
 * as AngularJS kept its selected value (#1010)
 * @param component Component
 * @param rows Rows of the fill
 */
const keepsValueOnEmptyFill = (component: unknown, rows: unknown[]): boolean =>
  rows.length === 0 && VALUE_CRITERIA.has(String((component as ComponentState)?.attributes?.component || ""));

export function fillAction(action: ClientAction): AppThunk {
  return (dispatch, getState) => {
    // Retrieve parameters
    const { parameters } = action;
    const address = getActionAddress(action);
    const { generatedIds, ...datalist } = (parameters as FillParameters).datalist || {};
    const components = getAllComponents(getState());
    const component = getComponent(components, address);
    // A component that is not there is not a grid, so its key is the default one
    const identifierKey = getComponentIdentifierKey(component as ComponentState);
    const previousSelected = new Set(
      (hasPositionalIds(identifierKey, generatedIds) ? [] : getModelValues(component))
        .filter((item) => item?.selected)
        .map((item) => item?.[identifierKey])
        .filter((value) => value !== null && value !== undefined)
        .map((value) => String(value))
    );
    const rows = datalist.rows || [];
    const values = keepsValueOnEmptyFill(component, rows) ? getModelValues(component).filter(item => item?.selected) : rows.map((row) => {
      if (!previousSelected.size) {
        return row;
      }
      const rowId = row?.[identifierKey];
      const isPreviouslySelected = rowId !== null && rowId !== undefined && previousSelected.has(String(rowId));
      return { ...row, selected: row?.selected || isPreviouslySelected };
    });

    // Generate model
    const model = { ...datalist, values };
    delete model.rows;

    // The loaded rows have none of the cell attributes the dependencies of each row wrote: launch them again
    if (isGridComponent(component)) {
      forgetRowDependencies(component as Parameters<typeof forgetRowDependencies>[0]);
    }

    // Publish model change
    dispatch(updateModelWithDependencies(address, model));

    // Publish end loading
    dispatch(updateAttributes(address, { loading: false, filtering: false }));

    // The loaded rows may predate cells pushed (update-cell) while the load was pending: apply them again
    const pendingCellUpdates = (getComponent(getAllComponents(getState()), address)?.attributes?.pendingCellUpdates as PendingCellUpdate[] | undefined) || [];
    if (pendingCellUpdates.length > 0) {
      dispatch(updateAttributes(address, { pendingCellUpdates: [] }));
      pendingCellUpdates.forEach(({ row, column, data }) => dispatch(updateModelWithDependencies({ ...address, row, column }, { values: data })));
    }

    // A grid raises change once its rows are loaded, like AngularJS: only the dependencies listening to it are checked
    if (isGridComponent(component)) {
      dispatch(raiseEventOnDependencies(address, "change"));
    }

    // Finish action
    dispatch(acceptAction(action));
  };
}

/**
 * Fill a suggest with the values of a fill-suggest action (FillSuggestActionBuilder) and select all of them.
 * It runs as a fill with every value marked as selected, so the labels are kept and no request is sent.
 * The builder that sends it (FillSuggestActionBuilder) is deprecated: new code sends a fill and a select instead.
 * @param {object} action Action received, with the suggest values (value and label) in parameters.values
 */
export function fillSuggestAction(action: ClientAction): AppThunk {
  const rows = asArray<ModelRow>(action.parameters?.values as ModelRow | ModelRow[] | undefined).map((value) => ({ ...value, selected: true }));
  return fillAction({ ...action, parameters: { ...action.parameters, datalist: { rows } } });
}

export function updateControllerAction(action: ClientAction): AppThunk {
  return (dispatch) => {
    // Get values
    const address = getActionAddress(action);
    const parameters = action.parameters as UpdateControllerParameters;
    const values = [...((parameters.datalist || {}).rows || [{}])];

    // Change controller: an explicit value is kept even when it is falsy (an autorefresh of 0 stops it), as AngularJS does
    const hasValue = Object.prototype.hasOwnProperty.call(parameters, "value");
    dispatch(updateAttributes(address, { [parameters.attribute as string]: hasValue ? parameters.value : values[0].value }));

    // Finish action
    dispatch(acceptAction(action));
  };
}

export function selectAction(action: ClientAction): AppThunk {
  return (dispatch) => {
    // Retrieve parameters
    const address = getActionAddress(action);
    const selected = asArray((action.parameters as { values?: unknown }).values)
      .map((item) => {
        if (item && typeof item === "object") {
          return (item as { value?: unknown }).value;
        }
        return item;
      })
      .filter((item) => item !== undefined && item !== null);

    // Call the method update selected value from API
    dispatch(updateModelWithDependencies(address, { selected }));

    // Publish end loading (no load is pending any more, so no pushed cell is waiting for it)
    dispatch(updateAttributes(address, { loading: false, pendingCellUpdates: [] }));

    // Finish action
    dispatch(acceptAction(action));
  };
}

/**
 * Start loading
 * @param {object} action Action received
 */
export function startLoadAction(action: ClientAction): AppThunk {
  return (dispatch) => {
    // Start loading
    const address = getActionAddress(action);
    dispatch(updateAttributes(address, { loading: true }));

    // Accept action
    dispatch(acceptAction(action));
  };
}

/**
 * Finish loading
 * @param {object} action Action received
 */
export function endLoadAction(action: ClientAction): AppThunk {
  return (dispatch, getState) => {
    // Finish loading: a load which ends without rows (error, abort) leaves no pushed cell waiting for them
    const address = getActionAddress(action);

    // A filter of a grid which ends with no fill failed: its previous rows are not the result of the new filter
    if (getComponent(getAllComponents(getState()), address)?.attributes?.filtering) {
      dispatch(updateModelWithDependencies(address, { values: [], records: 0, total: 0, page: 1 }));
      dispatch(updateAttributes(address, { filtering: false }));
    }
    dispatch(updateAttributes(address, { loading: false, pendingCellUpdates: [] }));

    // Close action
    dispatch(acceptAction(action));
  };
}

/**
 * Keep criteria values after initial initialization
 * @param {object} action Action received
 */
export function keepAction(action: ClientAction): AppThunk {
  return (dispatch) => {
    // Start loading
    const address = getActionAddress(action);

    // Keep model
    dispatch(keepModel(address));

    // Close action
    dispatch(acceptAction(action));
  };
}
