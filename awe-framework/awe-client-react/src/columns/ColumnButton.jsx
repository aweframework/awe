import React, {useCallback} from "react";
import {useTranslation} from "react-i18next";
import {Button} from "primereact/button";
import {ButtonTypes} from "../redux/actions/components";
import {getIconCode, translateLabel} from "../utilities";
import {classNames} from "../utilities/components";
import {useDispatch} from "react-redux";
import {updateModelWithDependencies} from "../redux/thunks/components";
import {addActionsTop} from "../redux/actions/actions";
import {getFirstDefinedValue} from "../utilities/general";
import PropTypes from "prop-types";
import {useContextMenuAnchor} from "../hooks/useContextMenu";
import {TestIds, testHook} from "../utilities/testIds";
import {getButtonVariant} from "../utilities/buttons";
import {selectButtonRow} from "../redux/thunks/grid";
import "../components/AweButton.less";

const {BUTTON_RESET, BUTTON_NORMAL} = ButtonTypes;

/**
 * Launcher of the actions of a column cell (button and link columns): the cell acts on its row, so the row is selected
 * (only it) before the actions run, as their dependencies and the parameters they send read the selected row
 * @param {object} address Cell address
 * @param {Array} actions Actions of the column
 * @param {string} buttonType Button type (a reset button without actions restores)
 * @returns {function} Launcher of the actions
 */
export function useColumnActions(address, actions = [], buttonType = BUTTON_NORMAL) {
  const dispatch = useDispatch();
  return useCallback(() => {
    dispatch(selectButtonRow(address));

    // Change click event
    dispatch(updateModelWithDependencies(address, {event: "click"}));

    // Send actions to action container
    if (actions.length > 0) {
      dispatch(addActionsTop(actions.map(action => ({...action, address: {...address}}))));
    } else if (BUTTON_RESET === buttonType) {
      dispatch(addActionsTop([{type: "restore", address: {...address}}]));
    }
  }, [dispatch, address, actions, buttonType]);
}

function ColumnButton(props) {
  const {data, attrs, address, style, disabled, icon, actions, buttonType = BUTTON_NORMAL, title: columnTitle} = props;
  const {style: cellStyle, label, icon: cellIcon, title: cellTitle} = data;
  const {visible = true, readonly: cellReadonly, disabled: cellDisabled} = attrs;
  // A btn-* style of the column gives the look of its buttons (btn-ghost for the row actions)
  const classes = classNames('p-button-sm', 'p-1', getButtonVariant(classNames(style, cellStyle), ""), style, cellStyle, {"hidden": !visible});
  const { t} = useTranslation();
  const buttonRef = useContextMenuAnchor(address);
  // The title of the cell, else the one of the column, is the tooltip; a cell without label shows only its icon and the
  // tooltip is its accessible name too
  const tooltip = translateLabel(getFirstDefinedValue(cellTitle, columnTitle), t) || undefined;

  const onClick = useColumnActions(address, actions, buttonType);

  return <Button
    ref={buttonRef}
    id={address.component}
    type="button"
    className={classes}
    icon={getIconCode(getFirstDefinedValue(cellIcon, icon), "p-button-icon p-c")}
    disabled={getFirstDefinedValue(cellReadonly, cellDisabled, disabled, false)}
    label={label ? translateLabel(label, t) : null}
    {...(tooltip ? {title: tooltip} : {})}
    {...(!label && tooltip ? {"aria-label": tooltip} : {})}
    iconPos={"left"}
    onClick={onClick}
    {...testHook(TestIds.button)}
  />;
}

ColumnButton.propTypes = {
  actions: PropTypes.array,
  address: PropTypes.object,
  attrs: PropTypes.object,
  buttonType: PropTypes.any,
  data: PropTypes.oneOfType([PropTypes.object, PropTypes.array]),
  disabled: PropTypes.bool,
  icon: PropTypes.any,
  style: PropTypes.oneOfType([PropTypes.string, PropTypes.object]),
  title: PropTypes.string,
};

export default ColumnButton;