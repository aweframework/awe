import {
  extractCellLabels,
  extractCellValues,
  filterRow,
  getCell,
  getCellAttribute,
  getCellModel,
  getDirection,
  getGridData,
  getGridPrintData,
  getMoveRowKeyPosition,
  getFrozenOffsets,
  getPaginatorSettings,
  getRelativeCellValue,
  getWidthStyle,
  moveRowInValues,
  moveRowNextToRow,
  RowPositionType,
  sortRow
} from '../../../src/utilities/grid';

describe('awe-react-client/test/js/utilities/gridTest.jsx', () => {
  it('should filter a row with includes as true', () => {
    expect(filterRow({"col1": "aaaasada", "col2": 3}, {col1: {matchMode: "includes", value: "as"}})).toBe(true);
  });

  it('should filter a row with includes as false', () => {
    expect(filterRow({"col1": "aaaasada", "col2": 3}, {col1: {matchMode: "includes", value: "bbb"}})).toBe(false);
  });

  it('should filter a row with startsWith as true', () => {
    expect(filterRow({"col1": "aaaasada", "col2": 3}, {col1: {matchMode: "startsWith", value: "aa"}})).toBe(true);
  });

  it('should filter a row with startsWith as false', () => {
    expect(filterRow({"col1": "aaaasada", "col2": 3}, {col1: {matchMode: "startsWith", value: "bbb"}})).toBe(false);
  });

  it('should filter a row with endsWith as true', () => {
    expect(filterRow({"col1": "aaaasada", "col2": 3}, {col1: {matchMode: "endsWith", value: "da"}})).toBe(true);

  });

  it('should filter a row with endsWith as false', () => {
    expect(filterRow({"col1": "aaaasada", "col2": 3}, {col1: {matchMode: "endsWith", value: "bbb"}})).toBe(false);
  });

  it('should filter a row with some columns as true', () => {
    expect(filterRow({"col1": "aaaasada", "col2": "aadasfe"},
      {
        col1: {matchMode: "endsWith", value: "da"},
        col2: {matchMode: "includes", value: "dasfe"}
      })).toBe(true);

  });

  it('should filter a row with some columns as false', () => {
    expect(filterRow({"col1": "aaaasada", "col2": "vsacfvs"}, {
      col1: {matchMode: "endsWith", value: "das"},
      col2: {matchMode: "includes", value: "dasfe"}
    })).toBe(false);
  });

  it('should sort a row asc', () => {
    expect(sortRow({"col1": "aaa", "col2": 3}, {"col1": "bbb", "col2": 1},
      [{id: "col1", direction: "asc", order: 1}])).toBe(-1);
  });

  it('should sort a row desc', () => {
    expect(sortRow({"col1": "aaa", "col2": 3}, {"col1": "bbb", "col2": 1},
      [{id: "col1", direction: "desc", order: -1}])).toBe(1);
  });

  it('should sort a row equals', () => {
    expect(sortRow({"col1": "aaa", "col2": 5}, {"col1": "aaa", "col2": 5},
      [{id: "col1", direction: "asc", order: 1}])).toBe(0);
  });

  it('should sort a row asc with two sorters', () => {
    expect(sortRow({"col1": "aaa", "col2": 3}, {"col1": "bbb", "col2": 1},
      [{id: "col1", direction: "asc", order: 1}, {id: "col2", direction: "asc", order: 1}])).toBe(-1);
  });

  it('should sort a row desc with two sorters', () => {
    expect(sortRow({"col1": "aaa", "col2": 3}, {"col1": "aaa", "col2": 1},
      [{id: "col1", direction: "desc", order: -1}, {id: "col2", direction: "desc", order: -1}])).toBe(-1);
  });

  it('should sort a row equals with two sorters', () => {
    expect(sortRow({"col1": "aaa", "col2": 5}, {"col1": "aaa", "col2": 5},
      [{id: "col1", direction: "asc", order: 1}, {id: "col2", direction: "desc", order: -1}])).toBe(0);
  });

  it('should get width style in px', () => {
    expect(getWidthStyle(undefined, 200)).toEqual({flex: '0 0 230px', width: "230px", minWidth: "230px"});
  });

  it('should get width style in ch', () => {
    expect(getWidthStyle(3)).toEqual({flex: '0 0 56px', width: "56px", minWidth: "56px"});
  });

  it('keeps a column at least as wide as its width, so a grid scrolls instead of squeezing its columns', () => {
    expect(getWidthStyle(null, null, "32px")).toEqual({flex: '0 0 32px', width: "32px", minWidth: "32px"});
  });

  it('lets a column with width "*" take the rest of the width of the grid, even with a charlength (#793)', () => {
    // The table of the grid gives it the free width and lets it shrink below its content, so the other columns (the
    // row actions at the end) stay in view and the grid does not scroll
    const fill = {width: "100%", maxWidth: "0", overflow: "hidden"};
    expect(getWidthStyle(30, "*")).toEqual(fill);
    expect(getWidthStyle(null, "*")).toEqual(fill);
  });

  it('keeps a column with width "*" at least as wide as its min-width, so the grid scrolls instead of squeezing it (#993)', () => {
    expect(getWidthStyle(22, "*", null, 200)).toEqual({width: "100%", maxWidth: "0", overflow: "hidden", minWidth: "200px"});
    expect(getWidthStyle(22, 120, null, 200)).toEqual({flex: '0 0 208px', width: "208px", minWidth: "208px"});
  });

  it('keeps the width of a column with charlength and no width', () => {
    expect(getWidthStyle(26, null)).toEqual({flex: '0 0 240px', width: "240px", minWidth: "240px"});
  });

  it('should get width style empty', () => {
    expect(getWidthStyle()).toEqual({});
  });

  it('should get sort direction', () => {
    expect(getDirection("asc")).toBe(1);
    expect(getDirection("desc")).toBe(-1);
  });

  it('should get cell attribute', () => {
    expect(getCellAttribute({value: "value"}, "value")).toBe("value");
    expect(getCellAttribute({icon: "value"}, "icon")).toBe("value");
    expect(getCellAttribute("value", "value")).toBe("value");
    expect(getCellAttribute(null, "value")).toBe(null);
  });

  it('should get cell', () => {
    const values = [
      {id: "row1", value: "value1"},
      {id: "row2", value: "value2"},
      {id: "row3", value: "value3"}
    ];
    expect(getCell(values, 1, "value")).toBe("value2");
    expect(getCell(values, 0, "id")).toBe("row1");
    expect(getCell(values, 2, "id")).toBe("row3");
    expect(getCell(values, -1, "value")).toBe(null);
  });

  it('should keep the falsy values of a cell, as AngularJS does (#1009)', () => {
    const values = [{id: "row1", state: 0, flag: false, text: ""}];
    expect(getCell(values, 0, "state")).toBe(0);
    expect(getCell(values, 0, "flag")).toBe(false);
    expect(getCell(values, 0, "text")).toBe("");
    expect(getCell(values, 0, "missing")).toBe(null);
  });

  it('should get cell model', () => {
    const colModel = {
      model: {
        values: [
          {id: "row1", value: "value1", label: "label1"},
          {id: "row2", value: "value2", label: "label2"},
          {id: "row3", value: "value3", label: "label3"}
        ]
      }
    };
    expect(getCellModel("test", null)).toEqual({value: "test", label: "test"});
    expect(getCellModel([{value:"1"}, {value: "2", selected: true}, {value: "3"}], colModel)).toEqual({value: "2", selected: true});
    expect(getCellModel([{value:"1"}, {value: "2"}, {value: "3"}], null)).toEqual({value: null});
    expect(getCellModel({value:"1", label: "test"}, null)).toEqual({value: "1", label: "test"});
    expect(getCellModel("value1", colModel)).toEqual( {id: "row1", value: "value1", label: "label1"});
  });

  it('should extract cell values for multiple cells', () => {
    expect(extractCellValues([
      {value: "1", selected: true},
      {value: "2", selected: true}
    ])).toEqual(["1", "2"]);
    expect(extractCellValues({value: "x"})).toBe("x");
  });

  it('should extract cell labels for multiple cells', () => {
    expect(extractCellLabels([
      {value: "1", label: "One", selected: true},
      {value: "2", label: "Two", selected: true}
    ])).toBe("One, Two");
    expect(extractCellLabels({value: "x", label: "Ex"})).toBe("Ex");
  });

  it('should return list values in getGridData for multiple columns', () => {
    const grid = {
      address: {component: "grid", view: "base"},
      attributes: {
        id: "id",
        sendAll: true,
        columnModel: [
          {name: "tags", sendable: true, component: "select-multiple"}
        ]
      }
    };
    const model = {
      values: [
        {id: 1, tags: [{value: "a", selected: true}, {value: "b", selected: true}]}
      ]
    };
    const data = getGridData(grid, model, {}, false);
    expect(data.tags).toEqual([["a", "b"]]);
  });

  it('should send the row identifiers as <grid> and as the <grid>-id of AngularJS (#1005)', () => {
    const grid = {address: {component: "GrdAcc", view: "base"}, attributes: {id: "GrdAcc", columnModel: []}};
    const model = {values: [{id: 7, selected: true}, {id: 8}]};

    const data = getGridData(grid, model, {}, false);

    expect(data.GrdAcc).toEqual([7]);
    expect(data["GrdAcc-id"]).toEqual([7]);
  });

  describe('send-when-hidden', () => {
    const hiddenGrid = (sendWhenHidden) => ({
      address: {component: "GrdRun", view: "base"},
      attributes: {id: "GrdRun", visible: false, sendWhenHidden, columnModel: [{name: "IdeTsk", sendable: true}]}
    });
    const model = {values: [{id: "1-2", IdeTsk: 1, selected: true}]};

    it('a hidden grid with sendWhenHidden false sends none of its values', () => {
      expect(getGridData(hiddenGrid(false), model, {}, false)).toEqual({});
    });

    it('a hidden grid sends its values by default', () => {
      const data = getGridData(hiddenGrid(undefined), model, {}, false);
      expect(data["IdeTsk.selected"]).toBe(1);
      expect(data["GrdRun.selected"]).toBe("1-2");
    });
  });

  describe('moveRowInValues', () => {
    const rows = () => [{id: 1}, {id: 2}, {id: 3}, {id: 4}];
    const ids = (values) => values.map(row => row.id);

    it('moves a row to the top', () => {
      expect(ids(moveRowInValues(rows(), "id", 3, RowPositionType.FIRST))).toEqual([3, 1, 2, 4]);
    });

    it('moves a row one position up', () => {
      expect(ids(moveRowInValues(rows(), "id", 3, RowPositionType.BEFORE))).toEqual([1, 3, 2, 4]);
    });

    it('moves a row one position down', () => {
      expect(ids(moveRowInValues(rows(), "id", 2, RowPositionType.AFTER))).toEqual([1, 3, 2, 4]);
    });

    it('moves a row to the bottom', () => {
      expect(ids(moveRowInValues(rows(), "id", 2, RowPositionType.LAST))).toEqual([1, 3, 4, 2]);
    });

    it('compares the identifiers as text', () => {
      expect(ids(moveRowInValues(rows(), "id", "4", RowPositionType.FIRST))).toEqual([4, 1, 2, 3]);
    });

    it.each([
      [1, RowPositionType.FIRST],
      [1, RowPositionType.BEFORE],
      [4, RowPositionType.AFTER],
      [4, RowPositionType.LAST],
      [99, RowPositionType.FIRST],
      [null, RowPositionType.FIRST]
    ])('keeps the same list when the row %s cannot move %s', (rowId, position) => {
      const values = rows();
      expect(moveRowInValues(values, "id", rowId, position)).toBe(values);
    });

    it('does not modify the original list', () => {
      const values = rows();
      moveRowInValues(values, "id", 3, RowPositionType.FIRST);
      expect(ids(values)).toEqual([1, 2, 3, 4]);
    });
  });

  describe('moveRowNextToRow', () => {
    const rows = () => [{id: 1}, {id: 2}, {id: 3}, {id: 4}];
    const ids = (values) => values.map(row => row.id);

    it.each([
      [1, 3, RowPositionType.BEFORE, [2, 1, 3, 4]],
      [1, 3, RowPositionType.AFTER, [2, 3, 1, 4]],
      [4, 2, RowPositionType.BEFORE, [1, 4, 2, 3]],
      [4, 1, RowPositionType.BEFORE, [4, 1, 2, 3]],
      [2, 4, RowPositionType.AFTER, [1, 3, 4, 2]]
    ])('moves row %s next to row %s (%s)', (rowId, targetRowId, position, expected) => {
      expect(ids(moveRowNextToRow(rows(), "id", rowId, targetRowId, position))).toEqual(expected);
    });

    it('compares the identifiers as text', () => {
      expect(ids(moveRowNextToRow(rows(), "id", "4", "1", RowPositionType.BEFORE))).toEqual([4, 1, 2, 3]);
    });

    it.each([
      [2, 2, RowPositionType.BEFORE],
      [2, 3, RowPositionType.BEFORE],
      [3, 2, RowPositionType.AFTER],
      [99, 2, RowPositionType.BEFORE],
      [2, 99, RowPositionType.BEFORE],
      [null, 2, RowPositionType.BEFORE],
      [2, null, RowPositionType.AFTER],
      [2, 3, RowPositionType.FIRST]
    ])('keeps the same list when moving row %s next to row %s (%s) changes nothing', (rowId, targetRowId, position) => {
      const values = rows();
      expect(moveRowNextToRow(values, "id", rowId, targetRowId, position)).toBe(values);
    });

    it('does not modify the original list', () => {
      const values = rows();
      moveRowNextToRow(values, "id", 4, 1, RowPositionType.BEFORE);
      expect(ids(values)).toEqual([1, 2, 3, 4]);
    });
  });

  describe('getMoveRowKeyPosition', () => {
    it.each([
      [{key: "ArrowUp", altKey: true}, RowPositionType.BEFORE],
      [{key: "ArrowDown", altKey: true}, RowPositionType.AFTER],
      [{key: "Home", altKey: true}, RowPositionType.FIRST],
      [{key: "End", altKey: true}, RowPositionType.LAST]
    ])('maps %j to %s', (event, position) => {
      expect(getMoveRowKeyPosition(event)).toBe(position);
    });

    it.each([
      [{key: "ArrowUp"}],
      [{key: "ArrowUp", altKey: true, ctrlKey: true}],
      [{key: "ArrowUp", altKey: true, shiftKey: true}],
      [{key: "ArrowUp", altKey: true, metaKey: true}],
      [{key: "Enter", altKey: true}]
    ])('ignores %j', (event) => {
      expect(getMoveRowKeyPosition(event)).toBeNull();
    });
  });

  describe('radio and button-radio columns', () => {
    const values = [{value: 'A', label: 'Option A'}, {value: 'B', label: 'Option B'}, {value: 'C', label: 'Option C'}];
    const columnModel = [
      {name: 'name', sendable: true},
      {name: 'choice', component: 'radio', sendable: true, model: {values}},
      {name: 'mode', component: 'button-radio', sendable: true, model: {values}}
    ];
    const grid = {address: {component: 'grid', view: 'base'}, attributes: {id: 'id', sendAll: true, columnModel}};
    const model = {
      values: [
        {id: 1, name: 'one', choice: {value: 'B', label: 'Option B'}, mode: {value: 'A'}},
        {id: 2, name: 'two', choice: {value: null}},
        {id: 3, name: 'three', choice: 'C', mode: {value: 'C'}}
      ]
    };

    it('should send the value of every row like a select column does', () => {
      const data = getGridData(grid, model, {}, false);

      expect(data.choice).toEqual(['B', null, 'C']);
      expect(data.mode).toEqual(['A', undefined, 'C']);
      expect(data.name).toEqual(['one', 'two', 'three']);
    });

    it('should send the choice of the selected rows as the selected value of the column', () => {
      const selectedModel = {values: model.values.map(row => ({...row, selected: row.id === 3}))};

      const data = getGridData(grid, selectedModel, {}, false);

      expect(data['choice.selected']).toBe('C');
    });

    it('should send the choice of the editing rows of an editable grid as the editing value of the column', () => {
      const editable = {...grid, attributes: {...grid.attributes, editable: true}};
      const editingModel = {values: model.values.map(row => ({...row, $row: {editing: row.id === 3}}))};

      const data = getGridData(editable, editingModel, {}, false);

      expect(data['choice.editing']).toBe('C');
      expect(data['mode.editing']).toBe('C');
    });

    it('should not send the editing value when the grid is not editable', () => {
      expect(getGridData(grid, model, {}, false)).not.toHaveProperty('choice.editing');
    });

    it('should send only the sendable columns', () => {
      const notSendable = {...grid, attributes: {...grid.attributes, columnModel: columnModel.map(column => ({...column, sendable: false}))}};

      expect(getGridData(notSendable, model, {}, false)).not.toHaveProperty('choice');
    });
  });
  describe('getGridPrintData search (#994)', () => {
    const printData = (specificAttributes) =>
      getGridPrintData({attributes: {id: 'Grd', columnModel: []}, specificAttributes}, {values: []}, {})['Grd.data'];

    it('should send the page size, the current page, the sort and the column filters of the grid', () => {
      const sort = [{id: 'name', direction: 'desc'}];
      const columnFilters = [{id: 'name', type: 'values', values: ['Ann']}];

      const data = printData({max: 100, page: 3, sort, columnFilters, rows: 100, first: 200});

      expect(data).toMatchObject({max: 100, page: 3, sort, columnFilters});
      expect(data).not.toHaveProperty('rows');
      expect(data).not.toHaveProperty('first');
    });

    it('should send no column filters when the grid has none', () => {
      const data = printData({max: 0, page: 1, sort: [], columnFilters: []});

      expect(data).toMatchObject({max: 0, page: 1, sort: []});
      expect(data).not.toHaveProperty('columnFilters');
    });

    it('should send no search when the grid has no specific attributes', () => {
      const data = printData(undefined);

      expect(Object.keys(data)).toEqual(['visibleColumns']);
    });
  });

  describe('getGridPrintData visible columns', () => {
    const printColumns = (columns) => {
      const grid = {attributes: {id: 'Grd', columnModel: columns}};
      const t = (key) => `t(${key})`;
      return getGridPrintData(grid, {values: []}, {t})['Grd.data'].visibleColumns;
    };

    it('should send the secondary field, its export flag and its translated label when the column has them', () => {
      const [column] = printColumns([{name: 'name', label: 'NAME', secondaryField: 'email', exportSecondary: true, secondaryLabel: 'EMAIL'}]);

      expect(column).toMatchObject({name: 'name', label: 't(NAME)', secondaryField: 'email', exportSecondary: true, secondaryLabel: 't(EMAIL)'});
    });

    it('should send a null secondary label when the column has no label for it', () => {
      const [column] = printColumns([{name: 'name', label: 'NAME', secondaryField: 'email', exportSecondary: true}]);

      expect(column.secondaryLabel).toBeNull();
    });

    it('should never send the button columns: they are actions, not data (#793)', () => {
      const columns = printColumns([
        {name: 'name', label: 'NAME'},
        {name: 'edit', component: 'button', printable: true},
        {name: 'key', hidden: true},
        {name: 'more', component: 'button'},
        {name: 'city', label: 'CITY'}
      ]);

      expect(columns.map(column => column.name)).toEqual(['name', 'city']);
    });

    it('should follow the printable attribute of the columns, as the AngularJS engine (#793)', () => {
      const columns = printColumns([
        {name: 'shown', label: 'SHOWN'},
        {name: 'never', label: 'NEVER', printable: false, printMode: 'false'},
        {name: 'always', label: 'ALWAYS', hidden: true, printMode: 'true'},
        {name: 'excel', label: 'EXCEL', printMode: 'excel'},
        {name: 'hiddenKey', hidden: true}
      ]);

      expect(columns.map(column => column.name)).toEqual(['shown', 'always', 'excel']);
    });

    it('should send the printable value of a column so the server keeps the spreadsheet only columns out of documents (#793)', () => {
      const [shown, excel] = printColumns([{name: 'shown', label: 'SHOWN'}, {name: 'excel', label: 'EXCEL', printMode: 'excel'}]);

      expect(shown).not.toHaveProperty('printable');
      expect(excel.printable).toBe('excel');
    });

    it('should leave the button columns out of the footer of the totals (#793)', () => {
      const grid = {attributes: {id: 'Grd', showTotals: true, columnModel: [{name: 'amount'}, {name: 'edit', component: 'button'}]}};
      const {footer} = getGridPrintData(grid, {values: []}, {t: (key) => key})['Grd.data'];

      expect(Object.keys(footer)).toEqual(['amount']);
    });

    it('should not send the secondary attributes of a column without them', () => {
      const [column] = printColumns([{name: 'name', label: 'NAME', align: 'left'}]);

      expect(column).not.toHaveProperty('secondaryField');
      expect(column).not.toHaveProperty('exportSecondary');
      expect(column).not.toHaveProperty('secondaryLabel');
      expect(Object.keys(column).sort()).toEqual(['align', 'charlength', 'component', 'label', 'name', 'type', 'width']);
    });
  });

  describe('getGridPrintData group levels (#929)', () => {
    const columnModel = [{name: 'region'}, {name: 'city'}];
    const printData = (attributes) => getGridPrintData({attributes: {id: 'Grd', columnModel, ...attributes}}, {values: []}, {t: (key) => key})['Grd.data'];

    it('should send the columns that group the rows now: the ones the user chose, the ones of the grid or none', () => {
      expect(printData({groupBy: 'region', groupLevels: ['city', 'region']}).groupBy).toEqual(['city', 'region']);
      expect(printData({groupBy: 'region, unknown'}).groupBy).toEqual(['region']);
      // The user ungrouped the grid: an empty list, not the group-by of its definition
      expect(printData({groupBy: 'region', groupLevels: []}).groupBy).toEqual([]);
      expect(printData({groupSelector: true, groupLevels: ['city']}).groupBy).toEqual(['city']);
      // A grid that cannot group keeps its print data as it was
      expect(printData({}).groupBy).toBeUndefined();
      expect(printData({treegrid: true, groupBy: 'region'}).groupBy).toBeUndefined();
    });
  });

  describe('getGridPrintData referenced fields (#929)', () => {
    const grid = {attributes: {id: 'Grd', columnModel: [
      {name: 'name', label: 'NAME', sendable: true, secondaryField: 'email', statusField: 'tone'},
      {name: 'tone', sendable: false, printMode: 'false'}
    ]}};
    const values = [{name: 'Ann', email: 'ann@x.com', tone: 'success'}, {name: 'Bob', tone: {value: 'danger', label: 'Danger'}}];

    it('should send the data of the secondary and the status fields of the printed columns when they are not sent as columns', () => {
      const data = getGridPrintData(grid, {values}, {t: (key) => key});

      expect(data.email).toEqual(['ann@x.com', null]);
      expect(data['email.data'].map(cell => [cell.value, cell.label])).toEqual([['ann@x.com', 'ann@x.com'], [null, null]]);
      expect(data.tone).toEqual(['success', 'danger']);
      expect(data['tone.data'].map(cell => cell.label)).toEqual(['success', 'danger']);
    });

    it('should not send again a field that is already sent as a column', () => {
      const sent = {attributes: {...grid.attributes, columnModel: [...grid.attributes.columnModel.slice(0, 1), {name: 'email', sendable: true, printMode: 'false'}]}};

      const data = getGridPrintData(sent, {values}, {t: (key) => key});

      expect(data['email.data'].map(cell => cell.value)).toEqual(['ann@x.com', null]);
      expect(Object.keys(data).filter(key => key === 'email.data')).toHaveLength(1);
    });
  });

  describe('getFrozenOffsets', () => {
    it('starts each frozen column where the previous ones end', () => {
      expect(getFrozenOffsets([40, 32.5, 120])).toEqual([0, 40, 72.5]);
    });
  });

  describe('getPaginatorSettings', () => {
    it('paginates with the rows per page when the pagination is enabled', () => {
      expect(getPaginatorSettings({buttonModel: []}, 10, 25)).toEqual({paginator: true, pageRows: 10});
    });

    it('renders no paginator and every row when the pagination is disabled and there are no buttons', () => {
      expect(getPaginatorSettings({disablePagination: true}, 10, 25)).toEqual({paginator: false, pageRows: 25});
    });

    it('keeps the paginator bar for the buttons and shows every row when the pagination is disabled', () => {
      expect(getPaginatorSettings({disablePagination: true, buttonModel: [{id: "ButAdd"}]}, 10, 25))
        .toEqual({paginator: true, pageRows: 25});
    });

    it('shows every row without pages when the grid has no row limit (max="0", #944)', () => {
      expect(getPaginatorSettings({buttonModel: []}, 0, 53)).toEqual({paginator: false, pageRows: 53});
    });
  });
  describe('getRelativeCellValue (#946)', () => {
    const values = [{id: 1, Run: 5}, {id: 2, Run: 8}, {id: 3, Run: 13}];

    it('returns the cell of the row at the offset of the base row', () => {
      expect(getRelativeCellValue(values, 1, -1, 'Run')).toBe(5);
      expect(getRelativeCellValue(values, 1, 0, 'Run')).toBe(8);
      expect(getRelativeCellValue(values, 1, 1, 'Run')).toBe(13);
    });

    it('returns null for the previous row of the first row and the next row of the last row', () => {
      expect(getRelativeCellValue(values, 0, -1, 'Run')).toBeNull();
      expect(getRelativeCellValue(values, 2, 1, 'Run')).toBeNull();
    });

    it('returns null when there is no base row, even on an empty grid', () => {
      expect(getRelativeCellValue(values, -1, -1, 'Run')).toBeNull();
      expect(getRelativeCellValue(values, -1, 1, 'Run')).toBeNull();
      expect(getRelativeCellValue([], -1, -1, 'Run')).toBeNull();
      expect(getRelativeCellValue([], -1, 0, 'Run')).toBeNull();
    });
  });
});
