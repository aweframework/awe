package com.almis.awe.service.screen;

import com.almis.awe.config.BaseConfigProperties;
import com.almis.awe.config.ServiceConfig;
import com.almis.awe.dao.InitialLoadDao;
import com.almis.awe.exception.AWEUnauthorizedException;
import com.almis.awe.exception.AWException;
import com.almis.awe.model.component.AweRequest;
import com.almis.awe.model.component.AweSession;
import com.almis.awe.model.constant.AweConstants;
import com.almis.awe.model.dto.CellData;
import com.almis.awe.model.dto.DataList;
import com.almis.awe.model.dto.ScreenRestriction;
import com.almis.awe.model.dto.ServiceData;
import com.almis.awe.model.entities.screen.component.Component;
import com.almis.awe.model.entities.screen.component.MenuContainer;
import com.almis.awe.model.entities.screen.component.criteria.AbstractCriteria;
import com.almis.awe.model.entities.screen.component.criteria.Criteria;
import com.almis.awe.model.entities.screen.component.grid.Column;
import com.almis.awe.model.entities.screen.component.grid.Grid;
import com.almis.awe.model.entities.screen.data.AweThreadInitialization;
import com.almis.awe.model.entities.screen.data.ComponentModel;
import com.almis.awe.model.entities.screen.data.ScreenComponent;
import com.almis.awe.model.entities.screen.data.ScreenData;
import com.almis.awe.model.type.AnswerType;
import com.almis.awe.model.type.InputType;
import com.almis.awe.model.type.LoadType;
import com.almis.awe.model.util.data.DataListUtil;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.time.LocalDate;
import java.util.*;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

import static com.almis.awe.model.type.InputType.*;

/**
 * Generate the component model of the screen
 */
@Slf4j
public class ScreenModelGenerator extends ServiceConfig {

  private static final String WARNING_TITLE_UNAUTHORIZED_SCREEN_DATA = "WARNING_TITLE_UNAUTHORIZED_SCREEN_DATA";
  private static final String WARNING_MESSAGE_UNAUTHORIZED_SCREEN_DATA = "WARNING_MESSAGE_UNAUTHORIZED_SCREEN_DATA";
  private static final String DATE_RANGE_FROM_SUFFIX = ".from";
  private static final String DATE_RANGE_TO_SUFFIX = ".to";

  // Autowired services
  private final InitialLoadDao initialLoadDao;
  private final BaseConfigProperties baseConfigProperties;

  /**
   * Autowired constructor
   *
   * @param initialLoadDao             Initial load service
   * @param baseConfigProperties       Base config properties
   */
  public ScreenModelGenerator(InitialLoadDao initialLoadDao, BaseConfigProperties baseConfigProperties) {
    this.initialLoadDao = initialLoadDao;
    this.baseConfigProperties = baseConfigProperties;
  }

  /**
   * Add screen target to initialization list
   *
   * @param initializationList Initialization list
   * @param screenTarget       Screen target
   */
  void addScreenTarget(List<AweThreadInitialization> initializationList, String screenTarget) {
    initializationList.add(new AweThreadInitialization().setParameters(getRequest().getParametersSafe()).setTarget(screenTarget.trim()).setInitialLoadType(LoadType.SCREEN));
  }

  /**
   * Add screen configuration to initialization list
   *
   * @return Screen configuration thread
   */
  AweThreadInitialization getScreenConfigurationThread() {
    return new AweThreadInitialization().setParameters(getRequest().getParametersSafe().put(AweConstants.COMPONENT_MAX, "0")).setTarget(AweConstants.SCREEN_CONFIGURATION_QUERY);
  }

  /**
   * Screen configuration thread of the rules of every subject (filtered afterwards for the chosen subject)
   *
   * @return Screen configuration thread
   */
  AweThreadInitialization getScreenSubjectConfigurationThread() {
    return new AweThreadInitialization().setParameters(getRequest().getParametersSafe().put(AweConstants.COMPONENT_MAX, "0")).setTarget(AweConstants.SCREEN_SUBJECT_CONFIGURATION_QUERY);
  }

  /**
   * Add component target to initialization list
   *
   * @param initializationList Initialization list
   * @param component          Component
   */
  void addMenuTarget(List<AweThreadInitialization> initializationList, Component component) {
    // Set initialization list
    initializationList.add(new AweThreadInitialization()
      .setTarget(AweConstants.SCREEN_RESTRICTION_QUERY)
      .setParameters(getRequest().getParametersSafe().put(AweConstants.COMPONENT_MAX, "0"))
      .setComponentId(component.getElementKey())
      .setInitialLoadType(LoadType.MENU));
  }

  /**
   * Add component target to initialization list
   *
   * @param initializationList Initialization list
   * @param component          Component
   */
  void addComponentTarget(List<AweThreadInitialization> initializationList, Component component) {
    // Calculate elements per page
    ObjectNode parameters = getRequest().getParametersSafe();

    // Elements per page
    parameters.put(AweConstants.COMPONENT_MAX, Optional.ofNullable(component.getMax()).orElse(component instanceof Criteria ? baseConfigProperties.getComponent().getCriteriaRowsPerPage() : baseConfigProperties.getComponent().getGridRowsPerPage()));

    // Get sort if stored
    String specialAttributesKey = component.getElementKey() + baseConfigProperties.getComponent().getDataSuffix();
    if (parameters.has(specialAttributesKey)) {
      ObjectNode specialAttributesNode = (ObjectNode) parameters.get(specialAttributesKey);

      // Specific max
      if (specialAttributesNode.has(AweConstants.COMPONENT_MAX)) {
        parameters.set(AweConstants.COMPONENT_MAX, specialAttributesNode.get(AweConstants.COMPONENT_MAX));
      }

      // Specific page
      if (specialAttributesNode.has(AweConstants.COMPONENT_PAGE)) {
        parameters.set(AweConstants.COMPONENT_PAGE, specialAttributesNode.get(AweConstants.COMPONENT_PAGE));
      }

      // Specific sort
      if (specialAttributesNode.has(AweConstants.COMPONENT_SORT)) {
        parameters.set(AweConstants.COMPONENT_SORT, specialAttributesNode.get(AweConstants.COMPONENT_SORT));
      }

      // Column filters of the default search of a grid (#945): only for the initial load of that grid
      if (specialAttributesNode.has(AweConstants.COMPONENT_COLUMN_FILTERS)) {
        parameters.set(AweConstants.COMPONENT_COLUMN_FILTERS, specialAttributesNode.get(AweConstants.COMPONENT_COLUMN_FILTERS));
      }
    }

    // Load all
    if (component.isLoadAll()) {
      parameters.put(AweConstants.COMPONENT_MAX, 0);
    }

    // Set initialization list
    initializationList.add(new AweThreadInitialization()
      .setParameters(parameters)
      .setComponentId(component.getElementKey())
      .setTarget(component.getTargetAction())
      .setInitialLoadType(LoadType.valueOf(component.getInitialLoad().toUpperCase())));
  }

  /**
   * Add column target to initialization list
   *
   * @param initializationList Initialization list
   * @param gridId             Grid identifier
   * @param column             Column
   */
  void addColumnTarget(List<AweThreadInitialization> initializationList, String gridId, Column column) {
    ObjectNode parameters = getRequest().getParametersSafe();
    parameters.put(AweConstants.COMPONENT_MAX, Optional.ofNullable(column.getMax()).orElse(baseConfigProperties.getComponent().getCriteriaRowsPerPage()));

    initializationList.add(new AweThreadInitialization()
      .setParameters(parameters)
      .setComponentId(gridId)
      .setColumnId(column.getName())
      .setTarget(column.getTargetAction())
      .setInitialLoadType(LoadType.valueOf(column.getInitialLoad().toUpperCase())));
  }

  /**
   * Launch initial load list in threads and update screen component values
   *
   * @param initializationList Initialization thread list
   * @param componentMap       Component map
   * @param data               Screen data
   * @throws AWException Error launching initial load list
   */
  public void launchInitialLoadList(List<AweThreadInitialization> initializationList, Map<String, ScreenComponent> componentMap, ScreenData data) throws AWException {
    Map<String, Future<ServiceData>> taskScreenMap = new HashMap<>();
    Map<String, Future<ServiceData>> taskComponentMap = new HashMap<>();
    Map<String, Map<String, Future<ServiceData>>> taskColumnMap = new HashMap<>();

    // Generate a thread for each initialization
    for (AweThreadInitialization initializationData : initializationList) {
      addCriteriaDefaults(initializationData, componentMap);

      // Launch
      Future<ServiceData> taskResult = launchInitialLoad(initializationData);

      // If load type is screen, store screen results in list, otherwise store in a component map
      if (LoadType.MENU.equals(initializationData.getInitialLoadType())) {
        MenuContainer menuContainer = (MenuContainer) componentMap.get(initializationData.getComponentId()).getController();
        storeMenuRestrictions(taskResult, menuContainer, data);
      } else if (LoadType.SCREEN.equals(initializationData.getInitialLoadType())) {
        taskScreenMap.put(initializationData.getTarget(), taskResult);
      } else if (initializationData.getColumnId() != null) {
        if (!taskColumnMap.containsKey(initializationData.getComponentId())) {
          taskColumnMap.put(initializationData.getComponentId(), new HashMap<>());
        }
        taskColumnMap.get(initializationData.getComponentId()).put(initializationData.getColumnId(), taskResult);
      } else {
        taskComponentMap.put(initializationData.getComponentId(), taskResult);
      }
    }

    // Store screen target data
    storeScreenTargetData(taskScreenMap, componentMap, data);

    // Store component data
    storeComponentTargetData(taskComponentMap, componentMap, data);

    // Store component data
    storeColumnTargetData(taskColumnMap, componentMap, data);

    // Hydrate pending suggest labels once selected/default values are known
    hydratePendingSuggestLabels(componentMap, data);
  }

  /**
   * Add the values of the screen criteria to the parameters of a component or column initial load, as the client sends
   * them on a reload (keyed by the criterion id), so the initial load gets the criteria defaults (XML value, session,
   * property) too (#947). A value already in the parameters (request, keep-criteria, default search) is kept.
   *
   * @param initializationData Initialization data
   * @param componentMap       Component map
   */
  private void addCriteriaDefaults(AweThreadInitialization initializationData, Map<String, ScreenComponent> componentMap) {
    if (initializationData.getComponentId() == null || initializationData.getParameters() == null
      || LoadType.MENU.equals(initializationData.getInitialLoadType())
      || LoadType.SCREEN.equals(initializationData.getInitialLoadType())) {
      return;
    }

    ObjectNode parameters = initializationData.getParameters();
    for (ScreenComponent screenComponent : componentMap.values()) {
      List<CellData> selectedValues = screenComponent.getModel().getSelected();
      if (screenComponent.getController() instanceof AbstractCriteria criteria && !selectedValues.isEmpty()) {
        addCriterionValue(parameters, criteria, selectedValues);
      }
    }
  }

  /**
   * Add the selected values of a criterion to the parameters when they do not have them
   *
   * @param parameters     Parameters
   * @param criteria       Criterion
   * @param selectedValues Selected values
   */
  private static void addCriterionValue(ObjectNode parameters, AbstractCriteria criteria, List<CellData> selectedValues) {
    String key = criteria.getElementKey();
    if (isSpecificComponent(List.of(DATE_RANGE), criteria.getComponentType())) {
      // The start and the end of the range go as two parameters, as the clients send them
      String fromKey = key + DATE_RANGE_FROM_SUFFIX;
      String toKey = key + DATE_RANGE_TO_SUFFIX;
      if (!parameters.has(fromKey) && !parameters.has(toKey)) {
        parameters.put(fromKey, selectedValues.get(0).getStringValue());
        if (selectedValues.size() > 1) {
          parameters.put(toKey, selectedValues.get(1).getStringValue());
        } else {
          parameters.putNull(toKey);
        }
      }
    } else if (!parameters.has(key)) {
      if (selectedValues.size() == 1 && !isSpecificComponent(List.of(SELECT_MULTIPLE, SUGGEST_MULTIPLE, PICKLIST), criteria.getComponentType())) {
        parameters.put(key, selectedValues.get(0).getStringValue());
      } else {
        ArrayNode selectedArray = parameters.putArray(key);
        selectedValues.forEach(selectedValue -> selectedArray.add(selectedValue.getStringValue()));
      }
    }
  }

  /**
   * Hydrate unresolved suggest labels after initial selected/default data is available.
   *
   * @param componentMap Component map
   * @param data         Screen data
   * @throws AWException Error launching hydration lookups
   */
  private void hydratePendingSuggestLabels(Map<String, ScreenComponent> componentMap, ScreenData data) throws AWException {
    Map<ScreenComponent, Map<String, Future<ServiceData>>> hydrationTaskMap = new LinkedHashMap<>();

    for (ScreenComponent component : componentMap.values()) {
      List<String> missingSelectedValues = getMissingSuggestSelectedValues(component);
      String hydrationTarget = getSuggestHydrationTarget(component.getController());
      if (missingSelectedValues.isEmpty() || hydrationTarget == null) {
        continue;
      }

      Map<String, Future<ServiceData>> componentTasks = new LinkedHashMap<>();
      for (String selectedValue : missingSelectedValues) {
        componentTasks.put(selectedValue, launchInitialLoad(
          buildSuggestHydrationInitialization(componentMap, component, hydrationTarget, selectedValue)));
      }
      hydrationTaskMap.put(component, componentTasks);
    }

    for (Entry<ScreenComponent, Map<String, Future<ServiceData>>> hydrationEntry : hydrationTaskMap.entrySet()) {
      for (Entry<String, Future<ServiceData>> taskEntry : hydrationEntry.getValue().entrySet()) {
        mergeHydratedSuggestValues(hydrationEntry.getKey(), taskEntry.getKey(), taskEntry.getValue(), data);
      }
    }
  }

  /**
   * Store screen target data in components
   *
   * @param taskScreenMap Screen task map
   * @param componentMap  Component map
   * @param data          Screen data
   */
  private void storeScreenTargetData(Map<String, Future<ServiceData>> taskScreenMap, Map<String, ScreenComponent> componentMap, ScreenData data) {
    // Retrieve screen data if defined
    for (Entry<String, Future<ServiceData>> entry : taskScreenMap.entrySet()) {
      try {
        ServiceData screenTargetOutput = entry.getValue().get();
        DataList screenTargetData = (DataList) screenTargetOutput.getVariableMap().get(AweConstants.ACTION_DATA).getObjectValue();

        // Add all client actions generated
        data.getActions().addAll(screenTargetOutput.getClientActionList());

        // For each column, store value in components
        addScreenTargetDataToComponent(screenTargetData, componentMap);
      } catch (Exception exc) {
        if (isRefused(exc)) {
          addRefusalWarning(data);
          continue;
        }
        String errorMessage = getLocale("ERROR_MESSAGE_RETRIEVING_INITIAL_DATA", entry.getKey());
        data.addError(new AWException(getLocale("ERROR_TITLE_SCREEN_GENERATION_ERROR"), errorMessage, exc));
        log.error(errorMessage, exc);
        restoreInterruptFlag(exc);
      }
    }
  }

  /**
   * Store menu restrictions
   *
   * @param taskResult    Task result
   * @param menuContainer Menu container
   * @param data          Screen data
   */
  private void storeMenuRestrictions(Future<ServiceData> taskResult, MenuContainer menuContainer, ScreenData data) {
    try {
      ServiceData screenConfigurationOutput = taskResult.get();
      DataList screenRestrictionData = (DataList) screenConfigurationOutput.getVariableMap().get(AweConstants.ACTION_DATA).getObjectValue();
      List<ScreenRestriction> screenRestrictions = DataListUtil.asBeanList(screenRestrictionData, ScreenRestriction.class);
      new ScreenRestrictionGenerator().applyScreenRestriction(screenRestrictions, menuContainer.getMenu());
    } catch (Exception exc) {
      String screen = data.getScreenProperties().get(AweConstants.JSON_OPTION);
      String errorMessage = getLocale("ERROR_MESSAGE_SCREEN_RESTRICTIONS", screen);
      data.addError(new AWException(getLocale("ERROR_TITLE_SCREEN_GENERATION_ERROR"), errorMessage, exc));
      log.error("{}{}", errorMessage, screen, exc);
      restoreInterruptFlag(exc);
    }
  }

  /**
   * Launch an initial load. A refusal raised by a synchronous launch is kept in the result, as the asynchronous launch
   * does, so the refused component stays empty instead of failing the whole screen
   *
   * @param initializationData Initialization data
   * @return Initial load result
   * @throws AWException Error launching the initial load
   */
  private Future<ServiceData> launchInitialLoad(AweThreadInitialization initializationData) throws AWException {
    try {
      return initialLoadDao.launchInitialLoad(initializationData);
    } catch (AWEUnauthorizedException exc) {
      return CompletableFuture.failedFuture(exc);
    }
  }

  /**
   * Check if an initial load failed because the authorization refused its query, either inside the asynchronous
   * launch or directly
   *
   * @param exc Caught exception
   * @return The initial load was refused
   */
  private boolean isRefused(Exception exc) {
    return exc instanceof AWEUnauthorizedException
      || exc instanceof ExecutionException && exc.getCause() instanceof AWEUnauthorizedException;
  }

  /**
   * Warn once per screen that some of its data is not shown: the components refused keep no data, and the queries
   * refused are not given away
   *
   * @param data Screen data
   */
  private void addRefusalWarning(ScreenData data) {
    String message = getLocale(WARNING_MESSAGE_UNAUTHORIZED_SCREEN_DATA);
    boolean warned = data.getActions().stream()
      .filter(action -> "message".equals(action.getType()))
      .map(action -> action.getParameters().get(AweConstants.ACTION_MESSAGE_DESCRIPTION_ATTRIBUTE))
      .anyMatch(description -> description instanceof CellData cell && message.equals(cell.getStringValue()));
    if (!warned) {
      data.addError(new AWException(getLocale(WARNING_TITLE_UNAUTHORIZED_SCREEN_DATA), message, AnswerType.WARNING));
    }
  }

  /**
   * Restore the interrupt flag of the request thread only when it was really interrupted. Re-interrupting after an
   * ordinary failure leaves the flag set and the servlet container cannot write the response (#894).
   *
   * @param exc Caught exception
   */
  private void restoreInterruptFlag(Exception exc) {
    if (exc instanceof InterruptedException) {
      Thread.currentThread().interrupt();
    }
  }

  /**
   * Store component target data
   *
   * @param taskComponentMap Component task map
   * @param componentMap     Component map
   * @param data             Screen data
   */
  private void storeComponentTargetData(Map<String, Future<ServiceData>> taskComponentMap, Map<String, ScreenComponent> componentMap, ScreenData data) {
    // Retrieve component initial data
    for (Entry<String, Future<ServiceData>> entry : taskComponentMap.entrySet()) {
      Future<ServiceData> serviceDataFuture = entry.getValue();
      ScreenComponent component = componentMap.get(entry.getKey());

      // Retrieve future data
      storeDataInComponent(serviceDataFuture, component, data);
    }
  }

  /**
   * Store column target data
   *
   * @param taskColumnMap Component task map
   * @param componentMap  Component map
   * @param data          Screen data
   */
  private void storeColumnTargetData(Map<String, Map<String, Future<ServiceData>>> taskColumnMap, Map<String, ScreenComponent> componentMap, ScreenData data) {
    // Retrieve component initial data
    for (Entry<String, Map<String, Future<ServiceData>>> entryMap : taskColumnMap.entrySet()) {
      Map<String, Future<ServiceData>> columnServiceDataMap = entryMap.getValue();
      Grid grid = (Grid) componentMap.get(entryMap.getKey()).getController();
      for (Entry<String, Future<ServiceData>> entry : columnServiceDataMap.entrySet()) {
        // Retrieve future data
        storeDataInComponent(entry.getValue(), grid.getColumnById(entry.getKey()), data);
      }
    }
  }

  /**
   * Store data in component
   *
   * @param futureData Future
   * @param component  Screen component
   * @param data       Screen data
   */
  private void storeDataInComponent(Future<ServiceData> futureData, ScreenComponent component, ScreenData data) {
    // Retrieve future data
    String target = component.getController().getTargetAction();
    try {
      ServiceData componentTargetOutput = futureData.get();
      DataList componentData = ((DataList) componentTargetOutput.getVariableMap().get(AweConstants.ACTION_DATA).getObjectValue()).copy();

      // Apply restricted value list
      applyRestrictedValueList(component, componentData);

      // Add all client actions generated
      data.getActions().addAll(componentTargetOutput.getClientActionList());

      // Store values in component
      ComponentModel model = component.getModel();
      if (LoadType.VALUE.toString().equalsIgnoreCase(component.getController().getInitialLoad())) {
        List<CellData> selectedData = getSelectedData(componentData, "value");
        List<CellData> initialSelectedData = selectedData.stream().limit(initialValueCount(component.getController())).collect(Collectors.toList());
        model.setDefaultValues(initialSelectedData);
        model.setSelected(initialSelectedData);
      }

      // Set values (the available days of a date range, which keeps its dates in the values), page, total and records
      if (isQueryDateRange(component.getController())) {
        model.setAvailableDates(componentData.getRows());
      } else {
        model.setValues(componentData.getRows());
        model.setGeneratedIds(componentData.isGeneratedIds());
      }
      model.setPage(componentData.getPage());
      model.setTotal(componentData.getTotal());
      model.setRecords(componentData.getRecords());

    } catch (InterruptedException | ExecutionException exc) {
      if (isRefused(exc)) {
        addRefusalWarning(data);
        return;
      }
      String errorMessage = getLocale("ERROR_MESSAGE_RETRIEVING_INITIAL_DATA_COMPONENT", target);
      data.addError(new AWException(getLocale("ERROR_MESSAGE_RETRIEVING_DATA"), errorMessage, exc));
      log.error(errorMessage, exc);
      restoreInterruptFlag(exc);
    }
  }

  /**
   * Build a hydration initialization request for a selected suggest value.
   *
   * @param componentMap  Component map
   * @param component     Screen component
   * @param target        Hydration query target
   * @param selectedValue Selected value to resolve
   * @return Thread initialization
   */
  private AweThreadInitialization buildSuggestHydrationInitialization(Map<String, ScreenComponent> componentMap, ScreenComponent component, String target, String selectedValue) {
    ObjectNode parameters = getRequest().getParametersSafe();
    overrideParametersWithCriteriaModels(parameters, componentMap);
    parameters.put("suggest", selectedValue);

    return new AweThreadInitialization()
      .setComponentId(component.getId())
      .setTarget(target)
      .setParameters(parameters)
      .setInitialLoadType(LoadType.QUERY);
  }

  /**
   * Override raw request parameters with the post-initial-load model values of the screen criteria.
   * Raw request parameters may carry colliding values (i.e. grid column arrays) and miss values
   * resolved by initial loads, so on-screen criteria are the authoritative source for the hydration lookup.
   *
   * @param parameters   Hydration parameters
   * @param componentMap Component map
   */
  private void overrideParametersWithCriteriaModels(ObjectNode parameters, Map<String, ScreenComponent> componentMap) {
    Set<String> originalKeys = new HashSet<>();
    parameters.propertyNames().iterator().forEachRemaining(originalKeys::add);
    Set<String> writtenKeys = new HashSet<>();
    for (ScreenComponent screenComponent : componentMap.values()) {
      if (!(screenComponent.getController() instanceof AbstractCriteria criteria)) {
        continue;
      }

      // Criteria bind to request parameters by their variable attribute when set (see getDefaultValues)
      String parameterKey = criteria.getVariable() == null || criteria.getVariable().isBlank() ? criteria.getElementKey() : criteria.getVariable();
      List<CellData> selectedValues = screenComponent.getModel().getSelected();
      if (selectedValues.isEmpty()) {
        // Only shadow a colliding request value; keep absent optional variables absent
        // and never wipe a value already written by a sibling criterion sharing the variable
        if (originalKeys.contains(parameterKey) && !writtenKeys.contains(parameterKey)) {
          parameters.put(parameterKey, "");
        }
      } else if (selectedValues.size() == 1 && !isMultipleValueCriteria(criteria)) {
        parameters.put(parameterKey, selectedValues.get(0).getStringValue());
        writtenKeys.add(parameterKey);
      } else {
        ArrayNode selectedArray = parameters.putArray(parameterKey);
        selectedValues.forEach(selectedValue -> selectedArray.add(selectedValue.getStringValue()));
        writtenKeys.add(parameterKey);
      }
    }
  }

  /**
   * Check if a criteria component holds multiple values.
   *
   * @param criteria Criteria controller
   * @return True when the criteria accepts multiple values
   */
  static boolean isMultipleValueCriteria(AbstractCriteria criteria) {
    return isSpecificComponent(Arrays.asList(SELECT_MULTIPLE, SUGGEST_MULTIPLE, CHECKBOX, BUTTON_CHECKBOX, DATE_RANGE), criteria.getComponentType());
  }

  /**
   * Merge hydrated suggest values into the component model without overwriting existing rows.
   *
   * @param component     Screen component
   * @param selectedValue Selected value being resolved
   * @param futureData    Future hydrated data
   * @param data          Screen data
   */
  private void mergeHydratedSuggestValues(ScreenComponent component, String selectedValue,
                                          Future<ServiceData> futureData, ScreenData data) {
    String target = getSuggestHydrationTarget(component.getController());
    try {
      ServiceData componentTargetOutput = futureData.get();
      DataList componentData = (DataList) componentTargetOutput.getVariableMap().get(AweConstants.ACTION_DATA).getObjectValue();

      if (componentData != null) {
        componentData.getRows().stream()
          .filter(this::hasSuggestValue)
          .filter(row -> selectedValue.equals(row.get(AweConstants.JSON_VALUE_PARAMETER).getStringValue()))
          .filter(row -> !containsModelValue(component.getModel(), selectedValue))
          .findFirst()
          .ifPresent(row -> component.getModel().getValues().add(new LinkedHashMap<>(row)));
      }
    } catch (InterruptedException | ExecutionException exc) {
      if (isRefused(exc)) {
        addRefusalWarning(data);
        return;
      }
      String errorMessage = getLocale("ERROR_MESSAGE_RETRIEVING_INITIAL_DATA_COMPONENT", target);
      data.addError(new AWException(getLocale("ERROR_MESSAGE_RETRIEVING_DATA"), errorMessage, exc));
      log.error(errorMessage, exc);
      restoreInterruptFlag(exc);
    }
  }

  /**
   * Apply restricted value list from screen configuration
   *
   * @param component     Component
   * @param componentData Component data
   */
  private void applyRestrictedValueList(ScreenComponent component, DataList componentData) {
    // Retrieve restricted values from configuration
    if (component.getController() instanceof AbstractCriteria abstractCriteria && abstractCriteria.getRestrictedValueList() != null) {
      String[] restrictedValueList = abstractCriteria.getRestrictedValueList().trim().split(AweConstants.COMMA_SEPARATOR);
      for (String restrictedValue : restrictedValueList) {
        // Update componentData
        componentData.setRows(componentData.getRows().stream()
          .filter(n -> (!n.get(AweConstants.JSON_VALUE_PARAMETER).getStringValue().equalsIgnoreCase(restrictedValue)))
          .toList());
        componentData.setRecords(componentData.getRows().size());
      }
    }
  }

  /**
   * Add components to Screen Data
   *
   * @param data         Screen initial data
   * @param componentMap Component map
   */
  private void addScreenTargetDataToComponent(DataList data, Map<String, ScreenComponent> componentMap) {
    // For each column, store value in components
    Map<String, CellData> firstRow = data.getRows().stream().findFirst().orElse(Collections.emptyMap());
    firstRow.keySet().forEach(componentId -> {
      // Get value
      List<CellData> values = getSelectedData(data, componentId);

      // For component individuals
      if (componentMap.containsKey(componentId)) {
        ScreenComponent component = componentMap.get(componentId);
        component.getModel().setSelected(values);
      }

      // For component groups (radio and radio buttons)
      componentMap
        .values()
        .stream()
        .filter(screenComponent -> isRadioButton(screenComponent.getController().getComponentType()))
        .filter(screenComponent -> Optional.ofNullable(((Criteria) screenComponent.getController()).getGroup()).orElse(screenComponent.getId()).equalsIgnoreCase(componentId))
        .forEach(screenComponent -> {
          // Set checked
          ((Criteria) screenComponent.getController()).setChecked(Optional.ofNullable(((Criteria) screenComponent.getController()).getValue()).orElse("").equalsIgnoreCase(values.get(0).getStringValue()));
          // Set selected
          screenComponent.getModel().setSelected(values);
        });
    });
  }

  /**
   * Get a list of selected data
   *
   * @param data        Target action data
   * @param componentId Component identifier
   */
  private List<CellData> getSelectedData(DataList data, String componentId) {
    // For each column, store value in components
    List<CellData> selectedData = new ArrayList<>();
    for (Map<String, CellData> row : data.getRows()) {
      if (row.containsKey(componentId)) {
        selectedData.add(row.get(componentId));
      }
    }
    return selectedData;
  }

  /**
   * Resolve missing selected suggest values that still need label hydration.
   *
   * @param component Screen component
   * @return Missing selected values
   */
  private List<String> getMissingSuggestSelectedValues(ScreenComponent component) {
    if (!(component.getController() instanceof AbstractCriteria criteria)
      || !isSpecificComponent(Arrays.asList(SUGGEST, SUGGEST_MULTIPLE), criteria.getComponentType())) {
      return Collections.emptyList();
    }

    return component.getModel().getSelected().stream()
      .map(CellData::getStringValue)
      .filter(value -> !value.isBlank())
      .filter(value -> !containsModelValue(component.getModel(), value))
      .distinct()
      .toList();
  }

  /**
   * Resolve the backend target used for suggest hydration.
   *
   * @param component Component controller
   * @return Target query or null when none is available
   */
  private String getSuggestHydrationTarget(Component component) {
    if (component instanceof AbstractCriteria criteria && criteria.getCheckTarget() != null && !criteria.getCheckTarget().isBlank()) {
      return criteria.getCheckTarget();
    }

    return component != null && component.getTargetAction() != null && !component.getTargetAction().isBlank()
      ? component.getTargetAction()
      : null;
  }

  /**
   * Check whether a component model already contains a resolved value row.
   *
   * @param model Component model
   * @param value Value to search
   * @return True when the value is already present in the model
   */
  private boolean containsModelValue(ComponentModel model, String value) {
    return model.getValues().stream()
      .filter(this::hasSuggestValue)
      .anyMatch(row -> value.equals(row.get(AweConstants.JSON_VALUE_PARAMETER).getStringValue()));
  }

  /**
   * Check if a suggest row contains a value cell.
   *
   * @param row Suggest row
   * @return True when the row contains a value cell
   */
  private boolean hasSuggestValue(Map<String, CellData> row) {
    return row.containsKey(AweConstants.JSON_VALUE_PARAMETER)
      && row.get(AweConstants.JSON_VALUE_PARAMETER) != null
      && !row.get(AweConstants.JSON_VALUE_PARAMETER).getStringValue().isBlank();
  }

  /**
   * Number of rows a value initial load keeps: all of them for a multiple selector, the start and the end for a date
   * range, the first one otherwise.
   *
   * @param component Component controller
   * @return Maximum number of selected values
   */
  private long initialValueCount(Component component) {
    if (!(component instanceof AbstractCriteria criteria)) {
      return 1;
    } else if (isSpecificComponent(Arrays.asList(SELECT_MULTIPLE, SUGGEST_MULTIPLE), criteria.getComponentType())) {
      return Long.MAX_VALUE;
    }
    return isSpecificComponent(List.of(DATE_RANGE), criteria.getComponentType()) ? 2 : 1;
  }

  /**
   * Check whether a component is a date range whose query initial load gives the days it can select
   *
   * @param component Component controller
   * @return The component is a date range with a query initial load
   */
  private boolean isQueryDateRange(Component component) {
    return component instanceof AbstractCriteria criteria
      && LoadType.QUERY.toString().equalsIgnoreCase(criteria.getInitialLoad())
      && isSpecificComponent(List.of(DATE_RANGE), criteria.getComponentType());
  }

  /**
   * Generate component model from datalist
   *
   * @param data            Data
   * @param screenComponent Screen component
   */
  public void generateComponentModelFromDataList(DataList data, ScreenComponent screenComponent) {
    if (data != null) {
      screenComponent.getModel()
        .setPage(data.getPage())
        .setRecords(data.getRecords())
        .setTotal(data.getTotal())
        .setValues(data.getRows())
        .setGeneratedIds(data.isGeneratedIds());
    }
  }

  /**
   * Generate static values from component and add them to screen component model
   *
   * @param criterion        Criterion object
   * @param screenComponent  Screen component
   * @param screenParameters Screen parameters (stored from keep-criteria)
   */
  void generateScreenCriterionModel(AbstractCriteria criterion, ScreenComponent screenComponent, ObjectNode screenParameters) {
    ComponentModel model = screenComponent.getModel();
    List<CellData> defaultValues = getDefaultValues(criterion, screenParameters);
    if (defaultValues != null) {
      model.setSelected(new ArrayList<>(defaultValues));
      model.setDefaultValues(defaultValues);
    }

    // Store data if defined
    generateComponentModelFromDataList(criterion.getDataList(), screenComponent);

    // Initialize Checkbox and Radio models
    initializeCheckboxRadioModel(criterion, screenComponent);
  }

  /**
   * Default values of a criterion as its definition sets them, without the stored criteria: the values Clear all goes
   * back to (#915)
   *
   * @param criterion Criterion object
   * @return Default values
   */
  List<CellData> getDefinitionDefaultValues(AbstractCriteria criterion) {
    ScreenComponent definition = new ScreenComponent().setModel(new ComponentModel());
    generateScreenCriterionModel(criterion, definition, JsonNodeFactory.instance.objectNode());
    return definition.getModel().getDefaultValues();
  }

  /**
   * Generate static values from component and add them to screen component model
   *
   * @param criterion       Criterion object
   * @param screenComponent Screen component
   */
  private void initializeCheckboxRadioModel(AbstractCriteria criterion, ScreenComponent screenComponent) {
    ComponentModel model = screenComponent.getModel();

    if (isCheckbox(criterion.getComponentType())) {
      Map<String, CellData> checkboxValues = new HashMap<>();
      CellData checkboxValue = criterion.getValue() != null ? new CellData(criterion.getValue()) : new CellData(AweConstants.CHECKBOX_DEFAULT_VALUE);
      checkboxValues.put(AweConstants.JSON_VALUE_PARAMETER, checkboxValue);
      checkboxValues.put(AweConstants.JSON_LABEL_PARAMETER, checkboxValue);
      model.getValues().add(checkboxValues);

      // Check VARIABLE VALUE
      if (model.getSelected().isEmpty() && criterion.isChecked()) {
        // Check attribute CHECKED to add selected VALUE
        model.getSelected().add(checkboxValue);
        model.getDefaultValues().add(checkboxValue);
      }
    } else if (isRadioButton(criterion.getComponentType())) {
      Map<String, CellData> radioValues = new HashMap<>();
      CellData radioValue = new CellData(criterion.getValue());
      radioValues.put(AweConstants.JSON_LABEL_PARAMETER, new CellData(criterion.getId()));
      radioValues.put(AweConstants.JSON_VALUE_PARAMETER, radioValue);
      model.getValues().add(radioValues);
      // Radio VARIABLE VALUE
      if (criterion.isChecked()) {
        // Check attribute CHECKED to add selected VALUE
        model.getSelected().clear();
        model.getSelected().add(radioValue);
      }
    }
  }

  /**
   * Check screen parameters
   *
   * @param parameterId Parameter identifier
   * @return Check if VALUE is
   */
  static boolean checkParameter(String parameterId, ObjectNode parameterList) {
    boolean valueIsGood = false;
    if (parameterId != null && parameterList.has(parameterId)) {
      valueIsGood = checkParameterValue(parameterList.get(parameterId));
    }
    return valueIsGood;
  }

  /**
   * Check screen parameters
   *
   * @param parameter Parameter
   * @return Check if VALUE is
   */
  private static boolean checkParameterValue(JsonNode parameter) {
    boolean valueIsGood = false;
    if (parameter != null) {
      String variableAsText = parameter.toString();
      valueIsGood = !variableAsText.isEmpty() && !"[]".equalsIgnoreCase(variableAsText);
    }
    return valueIsGood;
  }

  /**
   * Get a list of default values
   *
   * @param criterion Criterion object
   * @return List of criterion values
   */
  private List<CellData> getDefaultValues(AbstractCriteria criterion, ObjectNode storedParameters) {
    List<CellData> defaultValues = null;
    AweRequest request = getRequest();
    AweSession session = getSession();

    // ----------------------------------------------------------------------
    // 1º) Check VARIABLES from context
    // ----------------------------------------------------------------------
    if (checkParameter(criterion.getVariable(), request.getParameterList())) {
      defaultValues = request.getParameterAsCellDataList(criterion.getVariable());
      // ----------------------------------------------------------------------
      // 2º) Check VARIABLES from stored criteria (keep-criteria)
      // ----------------------------------------------------------------------
    } else if (checkParameter(criterion.getElementKey(), storedParameters)) {
      defaultValues = request.getParameterAsCellDataList(storedParameters.get(criterion.getElementKey()));
      // ----------------------------------------------------------------------
      // 3º) Check attribute SESSION
      // ----------------------------------------------------------------------
    } else if (criterion.getSession() != null && session.getParameter(criterion.getSession()) != null) {
      String sessionValue = session.getParameter(String.class, criterion.getSession());
      defaultValues = getDefaultValuesAsString(sessionValue);
      // ----------------------------------------------------------------------
      // 4º) Check attribute PROPERTY
      // ----------------------------------------------------------------------
    } else if (criterion.getProperty() != null && getElements().getProperty(criterion.getProperty()) != null) {
      defaultValues = getDefaultValuesAsString(getElements().getProperty(criterion.getProperty()));
      // ----------------------------------------------------------------------
      // 5º) Check attribute VALUE or VALUE list
      // ----------------------------------------------------------------------
      // Generic criteria (not RADIO BUTTON!)
    } else if (criterion.getValue() != null && !isRadioButton(criterion.getComponentType())) {
      defaultValues = getDefaultValuesAsString(criterion.getValue());
      // A date range can default to one of its presets (value="YTD")
      if (isSpecificComponent(List.of(DATE_RANGE), criterion.getComponentType())) {
        defaultValues = DateRangePreset.resolve(criterion.getValue(), LocalDate.now())
          .map(range -> range.stream().map(CellData::new).collect(Collectors.toList()))
          .orElse(defaultValues);
      }
    }
    return defaultValues;
  }

  /**
   * Get default values as a list of cellData string values
   *
   * @param initialValue Default initial value
   * @return Default value list
   */
  private List<CellData> getDefaultValuesAsString(String initialValue) {
    // Initialize list
    List<CellData> defaultValues = new ArrayList<>();
    if (initialValue != null) {
      String[] valueList = initialValue.trim().split(AweConstants.COMMA_SEPARATOR);
      // Trim values and add them
      for (String value : valueList) {
        defaultValues.add(new CellData(value.trim()));
      }
    }

    // Retrieve default values
    return defaultValues;
  }

  /**
   * Check if a criterion belongs to a specific component
   *
   * @param typeList      Component type list
   * @param componentType Component type to check
   * @return Component type belongs to type list
   */
  private static boolean isSpecificComponent(List<InputType> typeList, String componentType) {
    return typeList.contains(Optional.ofNullable(componentType)
      .map(c -> c.replace('-', '_').toUpperCase())
      .map(InputType::valueOf).orElse(InputType.OTHER));
  }

  /**
   * Check if component type is RADIO BUTTON
   *
   * @param componentType Component type to check
   * @return Component type is radio button
   */
  private boolean isRadioButton(String componentType) {
    return isSpecificComponent(Arrays.asList(RADIO, BUTTON_RADIO), componentType);
  }

  /**
   * Check if component type is CHECKBOX
   *
   * @param componentType Component type to check
   * @return Component type is checkbox
   */
  private boolean isCheckbox(String componentType) {
    return isSpecificComponent(Arrays.asList(CHECKBOX, BUTTON_CHECKBOX), componentType);
  }
}
