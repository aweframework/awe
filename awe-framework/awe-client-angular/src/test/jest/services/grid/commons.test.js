import "./gridTestUtils";

describe('awe-framework/awe-client-angular/src/test/jest/services/grid/commons.js', function () {
  let $injector, GridCommons;
  const getDefaultComponent = () => ({
    constants: {
      ROW_IDENTIFIER: "id",
      CELL_VALUE: "value",
      CELL_LABEL: "label",
      CELL_TITLE: "title",
      CELL_STYLE: "style",
      CELL_ICON: "icon",
      CELL_IMAGE: "image"
    },
    controller: {columnModel: [], headerModel: [{startColumnName: "other", numberOfColumns: 2, titleText: "Header text"}]},
    enableSorting: true,
    scope: {$on: () => null, $emit: () => null, charSize: 7, gridOptions: {}},
    listeners: {},
    api: {},
    model: {
      records: 6,
      total: 1,
      page: 1,
      values: [{id: 1, value: "tutu", RowTyp: "INSERT"}, {id: 2, value: "lala"}, {
        id: 4,
        value: "lele",
        other: "asda",
        RowTyp: "UPDATE"
      }, {id: 5, value: "lili"}, {id: 6, value: "lolo", RowTyp: "DELETE"}, {id: 7, value: "lulu"}],
      selected: [4]
    },
    address: {view: "viewId", component: "componentId"},
    resetSelection: () => null,
    selectRow: () => null,
    storeEvent: () => null,
    attributeMethods: {}
  });

  const getDefaultColumnModel = () => ([{
    id: "id",
    hidden: true,
    component: "text",
    enableFiltering: true,
    charlength: "0",
    sendable: true,
    printable: true
  }, {
    id: "value",
    label: "Value",
    hidden: false,
    component: "text",
    summaryType: "SUM",
    enableFiltering: true,
    sortField: "lala",
    charlength: 20,
    sortable: true,
    sendable: true,
    printable: true
  }, {
    id: "other",
    label: "Other thing",
    hidden: false,
    summaryType: "SUM",
    sortable: false,
    sortField: "lala",
    charlength: 20,
    sendable: true,
    printable: true
  },{
    id: "other2",
    hidden: false,
    summaryType: "SUM",
    sortable: false,
    sortField: "lala",
    charlength: 20,
    printable: true
  },{
    id: "other3",
    label: "OTHER_THING",
    hidden: false,
    summaryType: "SUM",
    sortable: false,
    sortField: "lala",
    charlength: 20,
    printable: true
  },{
    id: "other other",
    hidden: true,
    summaryType: "SUM",
    sortable: false,
    sortField: "lala",
    charlength: 20,
    printable: false
  }]);

  /**
   * Test visible value method
   * @param component
   * @param row
   * @param column
   * @param type
   * @param componentType
   * @param cell
   * @param expected
   */
  const testVisibleValue = function(component, row, column, type, componentType, cell, expected) {
    column.type = type;
    column.component = componentType;
    component.getApi = () => ({getVisibleValue: () => cell.label});
    row["value"] = cell;
    let visibleData = component.getVisibleData({component: "componentId", row: 4, column: "value"}, row, column);
    expect(visibleData).toEqual(expected);
  };

  // Mock module
  beforeEach(function () {
    angular.mock.module('aweApplication');

    inject(["$injector", function (__$injector__) {
      $injector = __$injector__;
      GridCommons = $injector.get('GridCommons');
    }]);

    jest.setTimeout(10000);
  });

  afterEach(function () {
  });

  // Fix column
  it('should fix a column', function () {
    // Mock
    let component = getDefaultComponent();
    let column = {id: "tutu", component: "text", enableFiltering: true, charlength: "0"};
    let column2 = {
      id: "tutu",
      hidden: true,
      component: "text",
      summaryType: "SUM",
      enableFiltering: true,
      sortField: "lala",
      charlength: 20,
      sortable: true
    };
    let column3 = {id: "tutu", hidden: true, summaryType: "SUM", sortable: false, sortField: "lala", charlength: 20};
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    component.fixColumn(column);
    component.fixColumn(column2);
    component.fixColumn(column3);

    // Assert
    expect(column.sortField).toBe("tutu");
    expect(column.enableFiltering).toBe(false);
    expect(column.footerCellTemplate).toBe("grid/footer");
    expect(column.cellTemplate).toBe("<div class=\"ui-grid-cell-contents component\" title=\"TOOLTIP\" column-id=\"{{col.name}}\" data-testid=\"grid-cell\"><awe-column-text " +
      "cell-address='{\"hash\":\"{{row.uid}}\", \"view\":\"viewId\", \"component\":\"componentId\", \"row\":\"{{row.entity.id}}\", \"column\":\"{{col.name}}\"}'/></div>");

    expect(column2.enableSorting).toBe(true);
    expect(column2.sortField).toBe("lala");
    expect(column2.footerCellTemplate).toBe("<div class=\"ui-grid-cell-contents ui-grid-cell-footer\" title=\"TOOLTIP\" column-id=\"{{col.name}}\"><awe-column-text " +
      "cell-address='{\"hash\":\"footer-{{grid.appScope.model.page}}\", \"view\":\"viewId\", \"component\":\"componentId\", \"row\":\"footer\", \"column\":\"{{col.name}}\"}'/></div>");

    expect(column3.enableSorting).toBe(false);

  });

  // A column takes 4 more characters than its charlength for the cell padding, as in the React engine
  it('should give a column 4 more characters of width than its charlength', function () {
    let component = getDefaultComponent();
    new GridCommons(component).init();
    let plain = {id: "lan", charlength: 8};
    let status = {id: "sta", charlength: "9", statusField: "StaTon"};
    let fixed = {id: "fix", charlength: 9, width: 50};

    [plain, status, fixed].forEach(component.fixColumn);

    expect(plain.width).toBe((8 + 4) * 7);
    expect(status.width).toBe((9 + 4) * 7);
    expect(fixed.width).toBe(50);
  });

  // The header label fits: a column whose label is longer than its charlength takes the length of the label
  it('should widen a column to fit its header label', function () {
    let component = getDefaultComponent();
    new GridCommons(component).init();
    let longLabel = {id: "addPro", charlength: 13, label: "Additional profiles"};
    let shortLabel = {id: "sta", charlength: 9, label: "Status"};
    let fixed = {id: "fix", charlength: 9, label: "Additional profiles", width: 50};

    [longLabel, shortLabel, fixed].forEach(component.fixColumn);

    expect(longLabel.width).toBe((19 + 4) * 7);
    expect(shortLabel.width).toBe((9 + 4) * 7);
    expect(fixed.width).toBe(50);
  });

  // The width follows the translated label, not its key
  it('should measure the translated header label', function () {
    let component = getDefaultComponent();
    new GridCommons(component).init();
    const $translate = $injector.get("$translate");
    jest.spyOn($translate, "instant").mockImplementation(key => key === "PARAMETER_LONG" ? "Additional profiles" : key);
    let column = {id: "addPro", charlength: 5, label: "PARAMETER_LONG"};

    component.fixColumn(column);

    expect(column.width).toBe((19 + 4) * 7);
    $translate.instant.mockRestore();
  });

  // A column without a charlength (missing, empty or zero) takes the default width of 20 characters
  it('should use the default width for a column without charlength', function () {
    let component = getDefaultComponent();
    new GridCommons(component).init();
    let columns = [{id: "missing"}, {id: "empty", charlength: ""}, {id: "zero", charlength: 0}, {id: "zeroText", charlength: "0"},
      {id: "negative", charlength: -5}, {id: "notANumber", charlength: "abc"}];

    columns.forEach(component.fixColumn);

    columns.forEach(column => expect(column.width).toBe(20 * 7));
  });

  // The tag that the grid emits for a sparkline column is the one of the directive
  it('should emit the tag of the sparkline directive for a sparkline column', function () {
    let component = getDefaultComponent();
    let column = {id: "trend", component: "sparkline", charlength: 14};
    new GridCommons(component).init();

    component.fixColumn(column);

    expect(column.cellTemplate).toContain("<awe-column-sparkline cell-address=");
    inject(["$injector", function ($injector) {
      expect($injector.has("aweColumnSparklineDirective")).toBe(true);
      expect($injector.has("aweColumnSparkLineDirective")).toBe(false);
    }]);
  });

  // Set selection
  it('should select a list of rows in a grid', function () {
    // Mock
    let  spy = jest.fn().mockName('spy');
    let component = {
      constants: {ROW_IDENTIFIER: "id"},
      controller: {columnModel: []},
      scope: {$on: () => null, charSize: 7},
      enableSorting: true,
      listeners: {},
      api: {},
      model: {
        values: [{id: 1}, {id: 2}, {id: 4}, {id: 5}, {id: 6}, {id: 7}]
      },
      address: {view: "viewId", component: "componentId"},
      resetSelection: () => null,
      selectRow: () => null,
      storeEvent: () => null
    };
    let commons = new GridCommons(component);
    let selection = ["1", "2", "3", "4"];
    commons.init();
    component.onSelectRows = spy;

    // Launch
    component.setSelection(selection);

    // Assert
    expect(spy).toHaveBeenCalledWith([1, 2, 4]);
  });

  // Current row value
  it('should retrieve current row value', function () {
    // Mock
    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let value1 = component.attributeMethods.currentRowValue(component, "value", "2");
    let value2 = component.attributeMethods.currentRowValue(component, "value", "5");
    let value3 = component.attributeMethods.currentRowValue(component, "value", "1");
    let value4 = component.attributeMethods.currentRowValue(component, "value", "7");

    // Assert
    expect(value1).toBe("lala");
    expect(value2).toBe("lili");
    expect(value3).toBe("tutu");
    expect(value4).toBe("lulu");
  });

  // Previous to current row value
  it('should retrieve previous to current row value', function () {
    // Mock
    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let value1 = component.attributeMethods.prevCurrentRowValue(component, "value", "2");
    let value2 = component.attributeMethods.prevCurrentRowValue(component, "value", "5");
    let value3 = component.attributeMethods.prevCurrentRowValue(component, "value", "1");
    let value4 = component.attributeMethods.prevCurrentRowValue(component, "value", "7");

    // Assert
    expect(value1).toBe("tutu");
    expect(value2).toBe("lele");
    expect(value3).toBe(null);
    expect(value4).toBe("lolo");
  });

  // Previous to next row value
  it('should retrieve next to current row value', function () {
    // Mock
    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let value1 = component.attributeMethods.nextCurrentRowValue(component, "value", "2");
    let value2 = component.attributeMethods.nextCurrentRowValue(component, "value", "5");
    let value3 = component.attributeMethods.nextCurrentRowValue(component, "value", "1");
    let value4 = component.attributeMethods.nextCurrentRowValue(component, "value", "7");

    // Assert
    expect(value1).toBe("lele");
    expect(value2).toBe("lolo");
    expect(value3).toBe("lala");
    expect(value4).toBe(null);
  });

  // Selected row value
  it('should retrieve selected row value', function () {
    // Mock
    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let value1 = component.attributeMethods.selectedRowValue(component, "value");

    // Assert
    expect(value1).toBe("lele");
  });

  // Previous to selected row value
  it('should retrieve previous to selected row value', function () {
    // Mock
    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let value1 = component.attributeMethods.prevRowValue(component, "value");

    // Launch
    component.model.selected = [1];
    let value2 = component.attributeMethods.prevRowValue(component, "value");

    // Assert
    expect(value1).toBe("lala");
    expect(value2).toBe(null);
  });

  // Next to selected row value
  it('should retrieve next to selected row value', function () {
    // Mock
    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let value1 = component.attributeMethods.nextRowValue(component, "value");
    component.model.selected = [7];
    let value2 = component.attributeMethods.nextRowValue(component, "value");

    // Assert
    expect(value1).toBe("lili");
    expect(value2).toBe(null);
  });

  // Footer row value
  it('should retrieve footer row value', function () {
    // Mock
    let component = getDefaultComponent();
    component.model.footer = {value: "footerValue"};
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let value1 = component.attributeMethods.footerValue(component, "value");

    // Assert
    expect(value1).toBe("footerValue");
  });

  // Totals
  it('summarizes each column of the footer as its summary type, leaving out the cells which are not numbers', function () {
    // Mock
    let component = getDefaultComponent();
    component.controller.showTotals = true;
    component.scope.$broadcast = () => null;
    component.controller.columnModel = ["sum", "avg", "max", "min"].map(type => ({name: type, summaryType: type, component: "numeric"}));
    component.model.values = [{id: 1, sum: "10", avg: "10", max: -5, min: -5}, {id: 2, sum: "", avg: "", max: "", min: ""},
      {id: 3, sum: {value: 4}, avg: {value: 4}, max: {value: -2}, min: {value: -2}}];
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    component.calculateTotals();

    // Assert
    expect(component.model.footer).toEqual({sum: 14, avg: 7, max: -2, min: -5});
  });

  // Current row
  it('should retrieve current row', function () {
    // Mock
    let component = getDefaultComponent();
    component.model.footer = {value: "footerValue"};
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let value1 = component.attributeMethods.currentRow(component, "", "2");
    let value2 = component.attributeMethods.currentRow(component, "", null);
    let value3 = component.attributeMethods.currentRow(component, "", 2);

    // Assert
    expect(value1).toBe(2);
    expect(value2).toBe(null);
    expect(value3).toBe(2);
  });

  // Previous row
  it('should retrieve previous row', function () {
    // Mock
    let component = getDefaultComponent();
    component.model.footer = {value: "footerValue"};
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let value1 = component.attributeMethods.prevCurrentRow(component, "", "2");
    let value2 = component.attributeMethods.prevCurrentRow(component, "", "1");
    let value3 = component.attributeMethods.prevCurrentRow(component, "", null);

    // Assert
    expect(value1).toBe(1);
    expect(value2).toBe(null);
    expect(value3).toBe(null);
  });

  // Next row
  it('should retrieve next row', function () {
    // Mock
    let component = getDefaultComponent();
    component.model.footer = {value: "footerValue"};
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let value1 = component.attributeMethods.nextCurrentRow(component, "", "2");
    let value2 = component.attributeMethods.nextCurrentRow(component, "", "7");
    let value3 = component.attributeMethods.nextCurrentRow(component, "", null);

    // Assert
    expect(value1).toBe(4);
    expect(value2).toBe(null);
    expect(value3).toBe(null);
  });

  // Selected row
  it('should retrieve selected row', function () {
    // Mock
    let component = getDefaultComponent();
    component.model.footer = {value: "footerValue"};
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let value1 = component.attributeMethods.selectedRow(component);
    component.model.selected = [];
    let value2 = component.attributeMethods.selectedRow(component);

    // Assert
    expect(value1).toBe(4);
    expect(value2).toBe(null);
  });

  // Previous row to selected one
  it('should retrieve previous row to selected one', function () {
    // Mock
    let component = getDefaultComponent();
    component.model.footer = {value: "footerValue"};
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let value1 = component.attributeMethods.prevRow(component);
    component.model.selected = [];
    let value2 = component.attributeMethods.prevRow(component);

    // Assert
    expect(value1).toBe(2);
    expect(value2).toBe(null);
  });

  // Next row
  it('should retrieve next row to selected one', function () {
    // Mock
    let component = getDefaultComponent();
    component.model.footer = {value: "footerValue"};
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let value1 = component.attributeMethods.nextRow(component);
    component.model.selected = [];
    let value2 = component.attributeMethods.nextRow(component);

    // Assert
    expect(value1).toBe(5);
    expect(value2).toBe(null);
  });

  // Total rows
  it('should retrieve total rows', function () {
    // Mock
    let component = getDefaultComponent();
    component.model.footer = {value: "footerValue"};
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let value1 = component.attributeMethods.totalRows(component);
    component.model.records = 55;
    let value2 = component.attributeMethods.totalRows(component);

    // Assert
    expect(value1).toBe(6);
    expect(value2).toBe(55);
  });

  // Check empty column
  it('should check if a column is empty or not', function () {
    // Mock
    let component = getDefaultComponent();
    component.model.footer = {value: "footerValue"};
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let value1 = component.attributeMethods.emptyDataColumn(component, "value");
    let value2 = component.attributeMethods.emptyDataColumn(component, "other other");
    let value3 = component.attributeMethods.emptyDataColumn(component, "other");

    // Assert
    expect(value1).toBe(false);
    expect(value2).toBe(true);
    expect(value3).toBe(false);
  });

  // Check if column has data
  it('should check if column has data or not', function () {
    // Mock
    let component = getDefaultComponent();
    component.model.footer = {value: "footerValue"};
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let value1 = component.attributeMethods.hasDataColumn(component, "value");
    let value2 = component.attributeMethods.hasDataColumn(component, "other other");
    let value3 = component.attributeMethods.hasDataColumn(component, "other");

    // Assert
    expect(value1).toBe(true);
    expect(value2).toBe(false);
    expect(value3).toBe(true);
  });

  // Check if column has all rows filled with data
  it('should check if column has data in all rows or not', function () {
    // Mock
    let component = getDefaultComponent();
    component.model.footer = {value: "footerValue"};
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let value1 = component.attributeMethods.fullDataColumn(component, "value");
    let value2 = component.attributeMethods.fullDataColumn(component, "other");
    let value3 = component.attributeMethods.fullDataColumn(component, "other other");

    // Assert
    expect(value1).toBe(true);
    expect(value2).toBe(false);
    expect(value3).toBe(false);
  });

  // Modified rows
  it('should retrieve modified rows', function () {
    // Mock
    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let value1 = component.attributeMethods.modifiedRows(component);
    component.model.selected = [4, 5, 7];
    let value2 = component.attributeMethods.modifiedRows(component);

    component = getDefaultComponent();
    component.controller.multioperation = true;
    commons = new GridCommons(component);
    commons.init();
    let value3 = component.attributeMethods.modifiedRows(component);

    // Assert
    expect(value1).toBe(1);
    expect(value2).toBe(3);
    expect(value3).toBe(3);
  });

  // Selected rows
  it('should retrieve selected row number', function () {
    // Mock
    let component = getDefaultComponent();
    component.model.footer = {value: "footerValue"};
    component.model.selected = [4, 6, 7];
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let value1 = component.attributeMethods.selectedRows(component);
    let value2 = component.attributeMethods.value(component);
    component.model.selected = [];
    let value3 = component.attributeMethods.selectedRows(component);
    let value4 = component.attributeMethods.value(component);

    // Assert
    expect(value1).toBe(3);
    expect(value2).toBe(3);
    expect(value3).toBe(0);
    expect(value4).toBe(0);
  });

  // Custom scroller
  it('should initialize custom scroller', function (done) {
    // Mock
    let spy = jest.fn().mockName('spy');
    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    commons.init();
    component.repositionSaveButton = spy;

    // Launch
    component.customScroller({on: (event, fn) => fn()}, () => done());

    // Assert
    expect(spy).toHaveBeenCalled();
  });

  // Layers
  it('should initialize layers', function () {
    // Mock
    let spy = jest.fn().mockName('spy');
    let component = getDefaultComponent();
    component.element = {find: spy};
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    component.initLayers();

    // Assert
    expect(spy.mock.calls.length).toEqual(7);
    expect(component.layers).toBe(component.scope.gridOptions.layers);
  });

  // Reposition save button
  it('should reposition save button', function () {
    // Mock
    let css = jest.fn().mockName('spy');
    let buttonPosition = jest.fn().mockName('buttonPosition');
    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    commons.init();
    component.layers = {save: {css: css}};
    component.editable = true;
    component.getButtonPosition = buttonPosition;

    // Launch
    component.repositionSaveButton();
    component.currentSelection = [2];
    component.repositionSaveButton();

    // Assert
    expect(css.mock.calls.length).toEqual(2);
    expect(buttonPosition.mock.calls.length).toEqual(1);
  });

  // Get button position
  it('should retrieve button position', function () {
    // Mock
    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    commons.init();
    component.layers = {
      save: {outerWidth: () => 120},
      clickout: {
        height: () => 300,
        first: () => ({offset: () => ({top: 0, left: 0, width: 1000, height: 420, scrollLeft: 10})}),
        last: () => ({width: () => 1000, height: () => 1000, scrollLeft: () => 10})
      },
      header: {outerHeight: () => 20},
      content: {
        find: () => ({
          last: () => ({
            length: 1,
            offset: () => ({top: 50, left: 0, width: 1000, height: 480, scrollLeft: 10}),
            outerHeight: () => 20,
            outerWidth: () => 800
          })
        })
      }
    };
    component.editable = true;
    component.getSelection = () => [2];

    // Launch
    let buttonPosition = component.getButtonPosition();

    // Assert
    expect(buttonPosition.top).toEqual(90);
    expect(buttonPosition.left).toEqual(690);
  });

  // Get cell object
  it('should retrieve cell object', function () {
    // Mock
    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let cellObject1 = component.getCellObject(null);
    let cellObject2 = component.getCellObject("tutu");
    let cellObject3 = component.getCellObject(["tutu", "lala"]);
    let cellObject4 = component.getCellObject({value: "tutu"});
    let cellObject5 = component.getCellObject({value: "tutu", label: "lala"});
    let cellObject6 = component.getCellObject(undefined);
    let cellObject7 = component.getCellObject("");

    // Assert
    expect(cellObject1).toEqual({value: null, label: ""});
    expect(cellObject2).toEqual({value: "tutu", label: "tutu"});
    expect(cellObject3).toEqual({value: ["tutu", "lala"], label: "tutu, lala"});
    expect(cellObject4).toEqual({value: "tutu", label: "tutu"});
    expect(cellObject5).toEqual({value: "tutu", label: "lala"});
    expect(cellObject6).toEqual({value: null, label: ""});
    expect(cellObject7).toEqual({value: "", label: ""});
  });

  // Get cell
  it('should retrieve cell', function () {
    // Mock
    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let cellObject1 = component.getCell(null);
    let cellObject2 = component.getCell("tutu");
    let cellObject3 = component.getCell(["tutu", "lala"]);
    let cellObject4 = component.getCell({value: "tutu"});
    let cellObject5 = component.getCell({value: "tutu", label: "lala"});
    let cellObject6 = component.getCell(undefined);
    let cellObject7 = component.getCell("");

    // Assert
    expect(cellObject1).toEqual({value: null, label: "", title: "", "style": "", icon: ""});
    expect(cellObject2).toEqual({value: "tutu", label: "tutu", title: "", "style": "", icon: ""});
    expect(cellObject3).toEqual({value: ["tutu", "lala"], label: "tutu, lala", title: "", "style": "", icon: ""});
    expect(cellObject4).toEqual({value: "tutu", label: "tutu", title: "", "style": "", icon: ""});
    expect(cellObject5).toEqual({value: "tutu", label: "lala", title: "", "style": "", icon: ""});
    expect(cellObject6).toEqual({value: null, label: "", title: "", "style": "", icon: ""});
    expect(cellObject7).toEqual({value: "", label: "", title: "", "style": "", icon: ""});
  });

  // Get column data
  it('should retrieve column data', function () {
    // Mock
    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let columnDataValue = component.getColumnData("value");
    let columnDataOther = component.getColumnData("other");
    let columnDataId = component.getColumnData("id");
    component.controller.sendAll = true;
    let columnDataValueAll = component.getColumnData("value");
    let columnDataOtherAll = component.getColumnData("other");
    let columnDataIdAll = component.getColumnData("id");

    // Assert
    expect(columnDataValue).toEqual({value: ["lele"], "value.selected": "lele"});
    expect(columnDataOther).toEqual({other: ["asda"], "other.selected": "asda"});
    expect(columnDataId).toEqual({id: [4], "id.selected": 4});
    expect(columnDataValueAll).toEqual({
      value: ["tutu", "lala", "lele", "lili", "lolo", "lulu"],
      "value.selected": "lele"
    });
    expect(columnDataOtherAll).toEqual({other: [null, null, "asda", null, null, null], "other.selected": "asda"});
    expect(columnDataIdAll).toEqual({id: [1, 2, 4, 5, 6, 7], "id.selected": 4});
  });

  // Get column identifier data
  it('should retrieve identifier column data', function () {
    // Mock
    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let identifierColumnData = component.getIdentifierColumnData();
    component.controller.sendAll = true;
    let identifierColumnDataAll = component.getIdentifierColumnData();
    component.model.selected = [];
    let identifierColumnDataNoSelection = component.getIdentifierColumnData();

    // Launch
    component.controller.sendAll = false;
    component.model.selected = [4];
    let identifierColumnDataMO = component.getIdentifierColumnData();
    component.model.selected = [];
    let identifierColumnDataNoSelectionMO = component.getIdentifierColumnData();

    // Assert
    expect(identifierColumnData).toEqual({"componentId-id": [4],
        "componentId.selectedRowAddress": { view: 'viewId', component: 'componentId', row: 4 }});
    expect(identifierColumnDataAll).toEqual({"componentId-id": [1, 2, 4, 5, 6, 7],
      "componentId.selectedRowAddress": { view: 'viewId', component: 'componentId', row: 4 }});
    expect(identifierColumnDataNoSelection).toEqual({"componentId-id": [1, 2, 4, 5, 6, 7]});

    expect(identifierColumnDataMO).toEqual({"componentId-id": [4],
      "componentId.selectedRowAddress": { view: 'viewId', component: 'componentId', row: 4 }});
    expect(identifierColumnDataNoSelectionMO).toEqual({"componentId-id": []});
  });

  // Get data
  it('should retrieve grid data', function () {
    // Mock
    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    commons.init();
    component.addColumns(getDefaultColumnModel());
    component.getSpecificFields = () => ({});

    // Launch
    let data = component.getData();
    component.controller.sendAll = true;
    component.getExtraData = () => ({});
    let allData = component.getData();

    // Assert
    expect(data).toEqual({
      id: [4],
      "id.selected": 4,
      value: ["lele"],
      "value.selected": "lele",
      other: ["asda"],
      "other.selected": "asda",
      "componentId-id": [4],
      "componentId": [4],
      "componentId.data": {},
      "componentId.selectedRowAddress": { view: 'viewId', component: 'componentId', row: 4 }
    });
    expect(allData).toEqual({
      id: [1, 2, 4, 5, 6, 7],
      "id.selected": 4,
      value: ["tutu", "lala", "lele", "lili", "lolo", "lulu"],
      "value.selected": "lele",
      other: [null, null, "asda", null, null, null],
      "other.selected": "asda",
      "componentId-id": [1, 2, 4, 5, 6, 7],
      "componentId": [4],
      "componentId.data": {},
      "componentId.selectedRowAddress": { view: 'viewId', component: 'componentId', row: 4 }
    });
  });

  // Get print data
  it('should retrieve print data', function () {
    // Mock
    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    let extraData = {max: 30, page: 1};
    commons.init();
    component.addColumns(getDefaultColumnModel());
    component.getSpecificFields = () => ({});

    // Launch
    let data = component.getPrintData();
    component.getExtraData = () => extraData;
    let data2 = component.getPrintData();

    // Assert
    expect(data).toEqual({
      "id": [1, 2, 4, 5, 6, 7],
      "value": ["tutu", "lala", "lele", "lili", "lolo", "lulu"],
      "other": [null, null, "asda", null, null, null],
      "id.data": [
        {"value": 1, "label": 1, "title": "", "style": "", "icon": ""},
        {"value": 2, "label": 2, "title": "", "style": "", "icon": ""},
        {"value": 4, "label": 4, "title": "", "style": "", "icon": ""},
        {"value": 5, "label": 5, "title": "", "style": "", "icon": ""},
        {"value": 6, "label": 6, "title": "", "style": "", "icon": ""},
        {"value": 7, "label": 7, "title": "", "style": "", "icon": ""}],
      "value.data": [
        {"value": "tutu", "label": "tutu", "title": "", "style": "", "icon": ""},
        {"value": "lala", "label": "lala", "title": "", "style": "", "icon": ""},
        {"value": "lele", "label": "lele", "title": "", "style": "", "icon": ""},
        {"value": "lili", "label": "lili", "title": "", "style": "", "icon": ""},
        {"value": "lolo", "label": "lolo", "title": "", "style": "", "icon": ""},
        {"value": "lulu", "label": "lulu", "title": "", "style": "", "icon": ""}],
      "other.data": [
        {"value": null, "label": "", "title": "", "style": "", "icon": ""},
        {"value": null, "label": "", "title": "", "style": "", "icon": ""},
        {"value": "asda", "label": "asda", "title": "", "style": "", "icon": ""},
        {"value": null, "label": "", "title": "", "style": "", "icon": ""},
        {"value": null, "label": "", "title": "", "style": "", "icon": ""},
        {"value": null, "label": "", "title": "", "style": "", "icon": ""}],
      "id.selected": 4,
      "value.selected": "lele",
      "other.selected": "asda",
      "componentId-id": [4],
      "componentId.data": {
        visibleColumns: [{
          name: "value",
          label: "Value",
          component: "text",
          type: undefined,
          charlength: 20,
          width: 168,
          align: undefined
        }, {
          name: "Header text",
          label: "Header text",
          columnList: [
            { name: 'other', type: undefined, component: undefined, width: 168, charlength: 20, align: undefined, label: 'Other thing' },
            { name: 'other2', type: undefined, component: undefined, width: 168, charlength: 20, align: undefined, label: '' }],
          columnCounter: 0,
          header: true
        }, {
            name: "other3",
            label: "OTHER_THING",
            component: undefined,
            type: undefined,
            charlength: 20,
            width: 168,
            align: undefined
        }],
        footer: {
          "id": {"value": null, "label": ""},
          "value": {"value": null, "label": ""},
          "other": {"value": null, "label": ""}
        }
      },
      "componentId.selectedRowAddress": {view: 'viewId', component: 'componentId', row: 4}
    });

    expect(data2).toEqual({
      "id": [1, 2, 4, 5, 6, 7],
      "value": ["tutu", "lala", "lele", "lili", "lolo", "lulu"],
      "other": [null, null, "asda", null, null, null],
      "id.data": [
        {"value": 1, "label": 1, "title": "", "style": "", "icon": ""},
        {"value": 2, "label": 2, "title": "", "style": "", "icon": ""},
        {"value": 4, "label": 4, "title": "", "style": "", "icon": ""},
        {"value": 5, "label": 5, "title": "", "style": "", "icon": ""},
        {"value": 6, "label": 6, "title": "", "style": "", "icon": ""},
        {"value": 7, "label": 7, "title": "", "style": "", "icon": ""}],
      "value.data": [
        {"value": "tutu", "label": "tutu", "title": "", "style": "", "icon": ""},
        {"value": "lala", "label": "lala", "title": "", "style": "", "icon": ""},
        {"value": "lele", "label": "lele", "title": "", "style": "", "icon": ""},
        {"value": "lili", "label": "lili", "title": "", "style": "", "icon": ""},
        {"value": "lolo", "label": "lolo", "title": "", "style": "", "icon": ""},
        {"value": "lulu", "label": "lulu", "title": "", "style": "", "icon": ""}],
      "other.data": [
        {"value": null, "label": "", "title": "", "style": "", "icon": ""},
        {"value": null, "label": "", "title": "", "style": "", "icon": ""},
        {"value": "asda", "label": "asda", "title": "", "style": "", "icon": ""},
        {"value": null, "label": "", "title": "", "style": "", "icon": ""},
        {"value": null, "label": "", "title": "", "style": "", "icon": ""},
        {"value": null, "label": "", "title": "", "style": "", "icon": ""}],
      "id.selected": 4,
      "value.selected": "lele",
      "other.selected": "asda",
      "componentId-id": [4],
      "componentId.data": {
        visibleColumns: [{
          name: "value",
          label: "Value",
          type: undefined,
          component: "text",
          charlength: 20,
          width: 168,
          align: undefined
        }, {
          name: "Header text",
          label: "Header text",
          columnList: [
            { name: 'other', type: undefined, component: undefined, width: 168, charlength: 20, align: undefined, label: 'Other thing' },
            { name: 'other2', type: undefined, component: undefined, width: 168, charlength: 20, align: undefined, label: '' }],
          columnCounter: 0,
          header: true
        }, {
          name: "other3",
          label: "OTHER_THING",
          component: undefined,
          type: undefined,
          charlength: 20,
          width: 168,
          align: undefined
        }],
        footer: {
          "id": {"value": null, "label": ""},
          "value": {"value": null, "label": ""},
          "other": {"value": null, "label": ""}
        }
      },
      "componentId.selectedRowAddress": {view: 'viewId', component: 'componentId', row: 4},
      ...extraData
    });
  });

  // Get printable columns (issue #753)
  it('should send the group levels the user has chosen with the print data, even when there are none (#929)', function () {
    // Mock
    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    commons.init();
    component.getSpecificFields = () => ({});
    component.addColumns(getDefaultColumnModel());
    let levels = ["value", "other"];
    component.getGroupLevels = () => levels;

    // Launch
    let notConfigured = component.getPrintData()["componentId.data"].groupBy;
    component.groupingConfigured = true;
    let grouped = component.getPrintData()["componentId.data"].groupBy;
    levels = [];
    let ungrouped = component.getPrintData()["componentId.data"].groupBy;

    // Assert: a grid that cannot group keeps its print data as it was
    expect(notConfigured).toBeUndefined();
    expect(grouped).toEqual(["value", "other"]);
    expect(ungrouped).toEqual([]);
  });

  it('should send the data of the secondary and the status fields of the printed columns (#929)', function () {
    // Mock
    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    commons.init();
    component.getSpecificFields = () => ({});
    component.addColumns([
      {id: "id", hidden: true, sendable: true, printable: true},
      {id: "name", label: "Name", hidden: false, sendable: true, printable: true, secondaryField: "email", statusField: "tone"},
      {id: "tone", hidden: true, sendable: false, printable: false, printMode: "false"}
    ]);
    component.model.values = [{id: 1, name: "Ann", email: "ann@x.com", tone: "success"}, {id: 2, name: "Bob", tone: "danger"}];

    // Launch
    let data = component.getPrintData();

    // Assert
    expect(data["email"]).toEqual(["ann@x.com", null]);
    expect(data["email.data"].map(cell => [cell.value, cell.label])).toEqual([["ann@x.com", "ann@x.com"], [null, ""]]);
    expect(data["tone"]).toEqual(["success", "danger"]);
    expect(data["tone.data"].map(cell => cell.label)).toEqual(["success", "danger"]);
    // A column already sent as data is not sent twice
    expect(Object.keys(data).filter(key => key === "name.data").length).toBe(1);
  });

  it('should decide print columns from the declared printable value, not from screen visibility', function () {
    // Mock
    let component = getDefaultComponent();
    component.controller.headerModel = [];
    let commons = new GridCommons(component);
    commons.init();
    component.addColumns([{
      // Internal ui-grid column (row numbers): visible, without printable flag
      id: "rowNum",
      name: "rowNum",
      hidden: false,
      charlength: 3
    }, {
      id: "Amount",
      label: "AMOUNT",
      hidden: false,
      charlength: 20,
      printable: false,
      printMode: "false"
    }, {
      id: "AmountRaw",
      label: "AMOUNT",
      hidden: true,
      type: "float",
      charlength: 20,
      printable: true,
      printMode: "true"
    }, {
      id: "AmountExcel",
      label: "AMOUNT",
      hidden: true,
      charlength: 20,
      printable: true,
      printMode: "excel"
    }, {
      id: "VisibleDefault",
      label: "VISIBLE",
      hidden: false,
      charlength: 20,
      printable: true
    }, {
      id: "HiddenDefault",
      label: "HIDDEN",
      hidden: true,
      charlength: 20,
      printable: true
    }, {
      id: "Internal",
      hidden: true,
      charlength: 20,
      printable: false,
      printMode: "false"
    }]);

    // Launch
    let visibleColumns = component.getVisibleColumns();

    // Assert
    expect(visibleColumns.map(column => column.name)).toEqual(["AmountRaw", "AmountExcel", "VisibleDefault"]);
    expect(visibleColumns.map(column => column.printable)).toEqual(["true", "excel", undefined]);
    // Hidden columns are sent with their initial width instead of the collapsed one
    expect(visibleColumns[0].width).toBe(168);
  });

  // Get printable columns inside a group header (issue #753)
  it('should keep group headers when they contain hidden or non printable columns', function () {
    // Mock
    let component = getDefaultComponent();
    component.controller.headerModel = [{startColumnName: "Amount", numberOfColumns: 3, titleText: "Group"}];
    let commons = new GridCommons(component);
    commons.init();
    component.addColumns([{
      id: "Amount",
      label: "AMOUNT",
      hidden: false,
      charlength: 20,
      printable: false,
      printMode: "false"
    }, {
      id: "AmountRaw",
      label: "AMOUNT",
      hidden: true,
      charlength: 20,
      printable: true,
      printMode: "true"
    }, {
      id: "Currency",
      label: "CURRENCY",
      hidden: false,
      charlength: 5,
      printable: true
    }, {
      id: "Notes",
      label: "NOTES",
      hidden: false,
      charlength: 20,
      printable: true
    }]);

    // Launch
    let visibleColumns = component.getVisibleColumns();

    // Assert
    expect(visibleColumns.length).toBe(2);
    expect(visibleColumns[0].header).toBe(true);
    expect(visibleColumns[0].name).toBe("Group");
    expect(visibleColumns[0].columnList.map(column => column.name)).toEqual(["AmountRaw", "Currency"]);
    expect(visibleColumns[0].columnList[0].width).toBe(168);
    expect(visibleColumns[1].name).toBe("Notes");
  });

  // Group header fully excluded from print (issue #753)
  it('should drop a group header when none of its columns is printable', function () {
    // Mock
    let component = getDefaultComponent();
    component.controller.headerModel = [{startColumnName: "First", numberOfColumns: 2, titleText: "Group"}];
    let commons = new GridCommons(component);
    commons.init();
    component.addColumns([{
      id: "First",
      hidden: true,
      charlength: 20,
      printable: true
    }, {
      id: "Second",
      hidden: false,
      charlength: 20,
      printable: false,
      printMode: "false"
    }, {
      id: "Third",
      hidden: false,
      charlength: 20,
      printable: true
    }]);

    // Launch
    let visibleColumns = component.getVisibleColumns();

    // Assert
    expect(visibleColumns.map(column => column.name)).toEqual(["Third"]);
  });

  // Button columns are actions: never printed, whatever their printable value (#793)
  it('should never print a button column, even when it is declared printable', function () {
    // Mock
    let component = getDefaultComponent();
    component.controller.headerModel = [{startColumnName: "Grouped", numberOfColumns: 2, titleText: "Group"}];
    let commons = new GridCommons(component);
    commons.init();
    component.addColumns([{
      id: "Name",
      hidden: false,
      charlength: 20,
      printable: true
    }, {
      id: "Edit",
      component: "button",
      hidden: false,
      charlength: 4,
      printable: true
    }, {
      id: "More",
      component: "button",
      hidden: false,
      charlength: 4,
      printable: true,
      printMode: "true"
    }, {
      id: "Grouped",
      hidden: false,
      charlength: 20,
      printable: true
    }, {
      id: "GroupedButton",
      component: "button",
      hidden: false,
      charlength: 4,
      printable: true,
      printMode: "excel"
    }, {
      id: "NotPrinted",
      hidden: false,
      charlength: 20,
      printable: true,
      printMode: "false"
    }]);

    // Launch
    let visibleColumns = component.getVisibleColumns();

    // Assert
    expect(visibleColumns.map(column => column.name)).toEqual(["Name", "Group"]);
    expect(visibleColumns[1].columnList.map(column => column.name)).toEqual(["Grouped"]);
  });

  // Get column visible data
  it('should retrieve column visible data', function () {
    // Mock
    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    commons.init();
    component.addColumns(getDefaultColumnModel());
    let column = getDefaultColumnModel()[1];
    let row = component.model.values[2];

    // Simple column
    let visibleData = component.getVisibleData({component: "componentId", row: 4, column: "value"}, row, column);
    expect(visibleData).toEqual("lele");

    // Float column
    testVisibleValue(component, row, column, "float", undefined, {value: 123114.123, label: ""}, 123114.123);

    // Integer column
    testVisibleValue(component, row, column, "integer", undefined, {value: 123114, label: ""}, 123114);

    // Component numeric column without api
    component.getApi = undefined;
    column.type = "component";
    column.component = "numeric";
    row["value"] = 123114.31;
    visibleData = component.getVisibleData({component: "componentId", row: 4, column: "value"}, row, column);
    expect(visibleData).toEqual(123114.31);

    // Component numeric column without visible value function
    column.type = "component";
    column.component = "numeric";
    component.getApi = () => ({});
    row["value"] = 123114.31;
    visibleData = component.getVisibleData({component: "componentId", row: 4, column: "value"}, row, column);
    expect(visibleData).toEqual(123114.31);

    // Component numeric column
    testVisibleValue(component, row, column, undefined, "numeric", {value: 123114.31, label: "123.114,31"}, "123.114,31");

    // Component select column
    testVisibleValue(component, row, column, undefined, "select", {value: 21, label: "tutu"}, "tutu");

    // Component radio and button-radio columns: the label of the chosen option comes from the cell component, as
    // in a select column, because the cell only stores the chosen value
    ["radio", "button-radio"].forEach(function (radioComponent) {
      column.type = undefined;
      column.component = radioComponent;
      row["value"] = "B";
      component.getApi = () => ({getVisibleValue: () => "Option B"});
      expect(component.getVisibleData({component: "componentId", row: 4, column: "value"}, row, column)).toEqual("Option B");
    });

    // Component suggest column
    testVisibleValue(component, row, column, undefined, "suggest", {value: 21, label: "tutu"}, "tutu");

    // Component select-multiple column
    testVisibleValue(component, row, column, undefined, "select-multiple", {value: [21, 22], label: "tutu, lala"}, "tutu, lala");

    // Component suggest-multiple column
    testVisibleValue(component, row, column, undefined, "suggest-multiple", {value: [21, 22], label: "tutu, lala"}, "tutu, lala");

    // Component progress column
    testVisibleValue(component, row, column, undefined, "progress", {value: 21, label: "21%"}, "21%");

    // Component checkbox column
    testVisibleValue(component, row, column, undefined, "checkbox", {value: 1, label: true}, true);
    testVisibleValue(component, row, column, undefined, "checkbox", {value: 0, label: false}, false);

    // Component image column
    testVisibleValue(component, row, column, undefined, "image", {image: "file://tutu/lala.png"}, "file://tutu/lala.png");

    // Component icon column
    testVisibleValue(component, row, column, undefined, "icon", {icon: "check"},  "check");

    // Component password column
    testVisibleValue(component, row, column, undefined, "password", {value: "check", label: "alalal"},  "****");
  });

  // Get row values
  it('should retrieve row values from a rowId', function () {
    // Mock
    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let rowValues = component.getRowValues("4");

    // Assert
    expect(rowValues).toEqual({"id": 4, "value": "lele", "other": "asda", "RowTyp": "UPDATE"});
  });

  // Get selected rows
  it('should retrieve selected rows', function () {
    // Mock
    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let selectedRows = component.getSelectedRows();
    component.model.selected = null;
    let noSelectedRows = component.getSelectedRows();
    component.model.selected = [];
    let emptySelectedRows = component.getSelectedRows();

    // Assert
    expect(selectedRows).toEqual([4]);
    expect(noSelectedRows).toEqual(null);
    expect(emptySelectedRows).toEqual(null);
  });

  // Get selected row data
  it('should retrieve selected row data', function () {
    // Mock
    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    commons.init();

    // Launch
    let selectedRowData = component.getSelectedRowData();
    component.model.selected = null;
    let noSelectedRowData = component.getSelectedRowData();

    // Assert
    expect(selectedRowData).toEqual({"id": 4, "value": "lele", "other": "asda", "RowTyp": "UPDATE"});
    expect(noSelectedRowData).toEqual({});
  });

  // Update model
  it('should update the model', function () {
    // Mock
    let spy = jest.fn().mockName('spy');
    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    commons.init();
    component.currentSelection = [4];
    component.updateModelSpecific = () => ({then: (fn) => fn()});
    component.setSelection = spy;

    // Launch
    component.updateModel();
    component.initialized = true;
    component.updateModel();

    // Assert
    expect(spy).toHaveBeenCalled();
  });

  // Update a cell
  it('should update a cell', function () {
    // Mock
    let spy = jest.fn().mockName('spy');
    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    commons.init();
    component.updateCellSpecific = spy;


    // Launch
    component.updateCell("3", "value", "lele");
    expect(spy).not.toHaveBeenCalled();

    component.updateCell("4", "value", {value: "alla", label: "lala"});
    expect(component.model.values[2]["value"]).toEqual({value: "alla", label: "lala"});
    component.updateCell("4", "value", {"style": "alla", label: "lala"});
    expect(component.model.values[2]["value"]).toEqual({"style": "alla", label: "lala"});
    component.updateCell("4", "value", "tutu");
    expect(component.model.values[2]["value"]).toEqual("tutu");
    component.updateCell("4", "value", null);
    expect(component.model.values[2]["value"]).toEqual(null);

    // Assert
    expect(spy).toHaveBeenCalled();
  });

  // Retrieve column index
  it('should retrieve column index', function () {
    // Mock

    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    commons.init();
    component.addColumns(getDefaultColumnModel());

    // Launch
    let columnIndex1 = component.getColumnIndex("value");
    let columnIndex2 = component.getColumnIndex("other");
    let columnIndex3 = component.getColumnIndex("lala");

    // Assert
    expect(columnIndex1).toEqual(1);
    expect(columnIndex2).toEqual(2);
    expect(columnIndex3).toEqual(-1);
  });

  // Retrieve column value list
  it('should retrieve column value list', function () {
    // Mock

    let component = getDefaultComponent();
    let commons = new GridCommons(component);
    commons.init();
    component.addColumns(getDefaultColumnModel());

    // Launch
    let columnValues1 = component.getColumnValueList({view: "viewId", component: "componentId", row: 4, column:"value"});

    // Assert
    expect(columnValues1).toEqual(null);
  });

  it('should delete the selected row (on GridComponents)', function () {
    // Mock
    let  spy = jest.fn().mockName('spy');
    let component = {
      constants: {ROW_IDENTIFIER: "id"},
      controller: {columnModel: []},
      scope: {$on: () => null, charSize: 7},
      enableSorting: true,
      listeners: {},
      api: {},
      model: {
        selected: ["1"],
        values: [{id: 1}, {id: 2}, {id: 4}, {id: 5}, {id: 6}, {id: 7}]
      },
      address: {view: "viewId", component: "componentId"},
      resetSelection: () => null,
      selectRow: () => null,
      storeEvent: () => null,
      getColumns: () => null
    };
    let commons = new GridCommons(component);
    commons.init();
    jest.spyOn(component, "getColumns").mockReturnValue(["tutu", "lala"]);
    component.deleteRowSpecific = spy;

    // Launch
    component.deleteRow();

    // Assert
    expect(spy).toHaveBeenCalledWith('1');
  });

  it('should delete a row (on GridComponents)', function () {
    // Mock
    let  spy = jest.fn().mockName('spy');
    let component = {
      constants: {ROW_IDENTIFIER: "id"},
      controller: {columnModel: []},
      scope: {$on: () => null, charSize: 7},
      enableSorting: true,
      listeners: {},
      api: {},
      model: {
        selected: ["1"],
        values: [{id: 1}, {id: 2}, {id: 4}, {id: 5}, {id: 6}, {id: 7}]
      },
      address: {view: "viewId", component: "componentId"},
      resetSelection: () => null,
      selectRow: () => null,
      storeEvent: () => null,
      getColumns: () => null
    };
    let commons = new GridCommons(component);
    commons.init();
    jest.spyOn(component, "getColumns").mockReturnValue(["tutu", "lala"]);
    component.deleteRowSpecific = spy;

    // Launch
    component.deleteRow("5");

    // Assert
    expect(spy).toHaveBeenCalledWith('5');
  });

  describe('moving rows', () => {
    const getMovableComponent = (selected = [3]) => {
      const component = {
        ...getDefaultComponent(),
        model: {values: [{id: 1}, {id: 2}, {id: 3}, {id: 4}], selected},
        editable: true,
        hideContextMenu: jest.fn(),
        updateModelSpecific: jest.fn().mockResolvedValue()
      };
      new GridCommons(component).init();
      component.setSelection = jest.fn();
      return component;
    };
    const ids = (component) => component.model.values.map(row => row.id);

    it.each([
      ["first", [3, 1, 2, 4]],
      ["before", [1, 3, 2, 4]],
      ["after", [1, 2, 4, 3]],
      ["last", [1, 2, 4, 3]]
    ])('moves the selected row to the %s position', (position, expected) => {
      const component = getMovableComponent();

      expect(component.moveRow(position)).toBe(true);

      expect(ids(component)).toEqual(expected);
      expect(component.updateModelSpecific).toHaveBeenCalledTimes(1);
    });

    it('moves the row given as parameter instead of the selected one', () => {
      const component = getMovableComponent();

      expect(component.moveRow("last", "1")).toBe(true);

      expect(ids(component)).toEqual([2, 3, 4, 1]);
    });

    it('gives the model a new array, as the grid watches the reference of its data (fastWatch)', () => {
      const component = getMovableComponent();
      const previousValues = component.model.values;

      component.moveRow("first");

      expect(component.model.values).not.toBe(previousValues);
      expect(ids(component)).toEqual([3, 1, 2, 4]);
    });

    it('keeps the moved row selected after the model is updated', async () => {
      const component = getMovableComponent();

      component.moveRow("first");
      await Promise.resolve();

      expect(component.setSelection).toHaveBeenCalledWith([3]);
    });

    it.each([
      ["first", [1]],
      ["before", [1]],
      ["after", [4]],
      ["last", [4]],
      ["first", []],
      ["first", [99]]
    ])('does nothing when the row cannot move %s (selected %j)', (position, selected) => {
      const component = getMovableComponent(selected);

      expect(component.moveRow(position)).toBe(false);

      expect(ids(component)).toEqual([1, 2, 3, 4]);
      expect(component.updateModelSpecific).not.toHaveBeenCalled();
    });

    it.each([
      [{key: "ArrowUp", altKey: true}, "before"],
      [{key: "ArrowDown", altKey: true}, "after"],
      [{key: "Home", altKey: true}, "first"],
      [{key: "End", altKey: true}, "last"]
    ])('moves the selected row with the %j key combination', (eventInit, position) => {
      const component = getMovableComponent();
      const event = {...eventInit, preventDefault: jest.fn(), stopPropagation: jest.fn()};
      jest.spyOn(component, "moveRow");

      expect(component.onMoveRowKeyDown(event)).toBe(true);

      expect(component.moveRow).toHaveBeenCalledWith(position);
      expect(event.preventDefault).toHaveBeenCalled();
    });

    it.each([
      [{key: "ArrowUp"}],
      [{key: "ArrowUp", altKey: true, ctrlKey: true}],
      [{key: "ArrowUp", altKey: true, shiftKey: true}],
      [{key: "ArrowUp", altKey: true, metaKey: true}],
      [{key: "Enter", altKey: true}]
    ])('ignores the %j key combination', (eventInit) => {
      const component = getMovableComponent();
      const event = {...eventInit, preventDefault: jest.fn()};

      expect(component.onMoveRowKeyDown(event)).toBe(false);

      expect(ids(component)).toEqual([1, 2, 3, 4]);
      expect(event.preventDefault).not.toHaveBeenCalled();
    });

    it.each([
      ["before", "1", "4", [2, 3, 1, 4]],
      ["after", "1", "3", [2, 3, 1, 4]],
      ["after", "1", "4", [2, 3, 4, 1]],
      ["before", "4", "1", [4, 1, 2, 3]],
      ["after", "4", "1", [1, 4, 2, 3]],
      ["before", "3", "1", [3, 1, 2, 4]]
    ])('moves the row to the %s of the target row (row %s, target %s)', (position, rowId, targetRowId, expected) => {
      const component = getMovableComponent();

      expect(component.moveRow(position, rowId, targetRowId)).toBe(true);

      expect(ids(component)).toEqual(expected);
      expect(component.updateModelSpecific).toHaveBeenCalledTimes(1);
    });

    it('selects the row moved next to a target once the model is updated', async () => {
      const component = getMovableComponent([2]);

      component.moveRow("after", "1", "4");
      await Promise.resolve();

      expect(component.setSelection).toHaveBeenCalledWith([1]);
    });

    it.each([
      ["before", "3", "4"],
      ["after", "3", "2"],
      ["before", "3", "3"],
      ["after", "3", "3"],
      ["before", "3", "99"],
      ["before", "99", "1"],
      ["middle", "3", "1"]
    ])('does nothing when moving the row to the %s of the target row does not change the order (row %s, target %s)', (position, rowId, targetRowId) => {
      const component = getMovableComponent();

      expect(component.moveRow(position, rowId, targetRowId)).toBe(false);

      expect(ids(component)).toEqual([1, 2, 3, 4]);
      expect(component.updateModelSpecific).not.toHaveBeenCalled();
    });

    it('never moves the rows of a tree grid next to a target row', () => {
      const component = getMovableComponent();
      component.isTree = true;

      expect(component.moveRow("before", "3", "1")).toBe(false);

      expect(ids(component)).toEqual([1, 2, 3, 4]);
    });

    it('moves the selected row with the keys on a grid with move-rows that is not editable', () => {
      const component = getMovableComponent();
      component.editable = false;
      component.controller.moveRows = true;
      const event = {key: "ArrowUp", altKey: true, preventDefault: jest.fn()};

      expect(component.onMoveRowKeyDown(event)).toBe(true);

      expect(ids(component)).toEqual([1, 3, 2, 4]);
      expect(event.preventDefault).toHaveBeenCalled();
    });

    it('ignores the keys on a grid that is not editable', () => {
      const component = getMovableComponent();
      component.editable = false;
      const event = {key: "ArrowUp", altKey: true, preventDefault: jest.fn()};

      expect(component.onMoveRowKeyDown(event)).toBe(false);

      expect(ids(component)).toEqual([1, 2, 3, 4]);
      expect(event.preventDefault).not.toHaveBeenCalled();
    });
  });
});
