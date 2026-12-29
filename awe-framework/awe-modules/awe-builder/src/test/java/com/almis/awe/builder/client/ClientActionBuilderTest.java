package com.almis.awe.builder.client;

import com.almis.awe.builder.client.chart.AddChartSeriesActionBuilder;
import com.almis.awe.builder.client.chart.AddPointsActionBuilder;
import com.almis.awe.builder.client.chart.RemoveChartSeriesActionBuilder;
import com.almis.awe.builder.client.chart.ReplaceChartSeriesActionBuilder;
import com.almis.awe.builder.client.css.AddCssClassActionBuilder;
import com.almis.awe.builder.client.css.RemoveCssClassActionBuilder;
import com.almis.awe.builder.client.css.ToggleCssClassActionBuilder;
import com.almis.awe.builder.client.grid.*;
import com.almis.awe.builder.enumerates.RowPosition;
import com.almis.awe.builder.model.SuggestValue;
import com.almis.awe.model.dto.CellData;
import com.almis.awe.model.dto.DataList;
import com.almis.awe.model.dto.FileData;
import com.almis.awe.model.entities.actions.ClientAction;
import com.almis.awe.model.entities.actions.ComponentAddress;
import com.almis.awe.model.entities.screen.component.chart.ChartSerie;
import com.almis.awe.model.entities.screen.component.grid.Column;
import com.almis.awe.model.type.AnswerType;
import com.almis.awe.model.util.data.DataListUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class ClientActionBuilderTest {

  // Column list
  private final List<Column> columnList = Arrays.asList(
          Column.builder().name("column1").build(),
          Column.builder().name("column2").build(),
          Column.builder().name("column3").build(),
          Column.builder().name("column4").build(),
          Column.builder().name("column5").build());

  // Column array
  private final Column[] columnArray = new Column[]{
    Column.builder().name("column1").build(),
    Column.builder().name("column2").build(),
    Column.builder().name("column3").build(),
    Column.builder().name("column4").build(),
    Column.builder().name("column5").build()};

  // Chart serie list
  private final List<ChartSerie> chartSeries = Arrays.asList(
    ChartSerie.builder().id("serie1").build(),
    ChartSerie.builder().id("serie2").build(),
    ChartSerie.builder().id("serie3").build(),
    ChartSerie.builder().id("serie4").build(),
    ChartSerie.builder().id("serie5").build());

  // Chart serie array
  private final ChartSerie[] chartSeriesArray = new ChartSerie[]{
    ChartSerie.builder().id("serie1").build(),
    ChartSerie.builder().id("serie2").build(),
    ChartSerie.builder().id("serie3").build(),
    ChartSerie.builder().id("serie4").build(),
    ChartSerie.builder().id("serie5").build()};

  private final Map<String, Object> rowMap = new HashMap<>();
  private final ObjectNode rowNode = JsonNodeFactory.instance.objectNode();

  // Component address
  ComponentAddress address = new ComponentAddress("view", "component", "row", "column");

  /**
   * Build a screen action with ClientActionBuilder
   */
  @Test
  void testScreenClientAction() {
    ClientAction action = new ScreenActionBuilder("testScreen").build();

    // Assertions
    assertEquals("screen", action.getType());
    assertEquals("testScreen", action.getTarget());

    action = new ScreenActionBuilder("testScreen", Boolean.TRUE).build();

    // Assertions
    assertEquals("screen", action.getType());
    assertEquals("testScreen", action.getTarget());
    assertTrue((Boolean) action.getParameters().get("reload"));

    checkSimpleClientActionBuilder("screen", new ScreenActionBuilder());
  }

  /**
   * Build a redirect action with ClientActionBuilder
   */
  @Test
  void testRedirectClientAction() {
    ClientAction action = new RedirectActionBuilder("https://alla.que.voy").build();

    // Assertions
    assertEquals("redirect", action.getType());
    assertEquals("https://alla.que.voy", action.getTarget());
    checkSimpleClientActionBuilder("redirect", new RedirectActionBuilder());
  }

  /**
   * Build a redirect action in a new window with ClientActionBuilder
   */
  @Test
  void testRedirectClientActionNewWindow() {
    ClientAction action = new RedirectActionBuilder("https://alla.que.voy", true).build();

    // Assertions
    assertEquals("redirect", action.getType());
    assertEquals("https://alla.que.voy", action.getTarget());
    assertEquals(true, action.getParameters().get("newWindow"));
    checkSimpleClientActionBuilder("redirect", new RedirectActionBuilder());
  }


  /**
   * Build a redirect screen action with ClientActionBuilder
   */
  @Test
  void testRedirectScreenClientAction() {
    ClientAction action = new RedirectScreenActionBuilder("currentScreen", "https://alla.que.voy").build();

    // Assertions
    assertEquals("redirect-screen", action.getType());
    assertEquals("https://alla.que.voy", action.getTarget());
    assertEquals("currentScreen", action.getParameters().get("screen"));
    checkSimpleClientActionBuilder("redirect-screen", new RedirectScreenActionBuilder());
  }

  /**
   * Build a download action with ClientActionBuilder
   */
  @Test
  void testDownloadAction() {
    FileData fileData = new FileData();
    ClientAction action = new DownloadActionBuilder(fileData).build();

    // Assertions
    assertEquals("get-file", action.getType());
    checkSimpleClientActionBuilder("get-file", new DownloadActionBuilder());
  }

  /**
   * Build a fill action with ClientActionBuilder
   */
  @Test
  void testFillAction() {
    DataList dataList = new DataList();
    DataListUtil.addColumn(dataList, "test", Arrays.asList("test", "test", "test", "test", "test"));
    ClientAction action = new FillActionBuilder("targetComponent", dataList).build();
    ClientAction addressedAction = new FillActionBuilder(address, dataList).build();

    // Assertions
    assertEquals("fill", action.getType());
    assertEquals("targetComponent", action.getTarget());
    assertEquals(dataList, action.getParameters().get("datalist"));

    assertEquals("fill", addressedAction.getType());
    assertNull(addressedAction.getTarget());
    assertEquals(address, addressedAction.getAddress());
    assertEquals(dataList, addressedAction.getParameters().get("datalist"));
    assertEquals(1, dataList.getRows().get(0).get("id").getIntegerValue());
    assertEquals(3, dataList.getRows().get(2).get("id").getIntegerValue());
    assertTrue(dataList.isGeneratedIds());

    DataList withId = new DataList();
    DataListUtil.addColumn(withId, "id", Arrays.asList("a", "b"));
    new FillActionBuilder("targetComponent", withId);
    assertFalse(withId.isGeneratedIds());

    checkSimpleClientActionBuilder("fill", new FillActionBuilder());
  }

  /**
   * Build a filter action with ClientActionBuilder
   */
  @Test
  void testFilterAction() {
    ClientAction action = new FilterActionBuilder("targetComponent").build();
    ClientAction addressedAction = new FilterActionBuilder(address).build();

    // Assertions
    assertEquals("filter", action.getType());
    assertEquals("targetComponent", action.getTarget());

    assertEquals("filter", addressedAction.getType());
    assertNull(addressedAction.getTarget());
    assertEquals(address, addressedAction.getAddress());

    checkSimpleClientActionBuilder("filter", new FilterActionBuilder());
  }

  /**
   * Build an update-controller action with ClientActionBuilder
   */
  @Test
  void testUpdateControllerAction() {
    DataList dataList = new DataList();
    ClientAction action = new UpdateControllerActionBuilder("targetComponent", "attribute", dataList).build();
    ClientAction addressedAction = new UpdateControllerActionBuilder(address, "attribute", dataList).build();
    ClientAction actionValue = new UpdateControllerActionBuilder("targetComponent", "attribute", "value").build();
    ClientAction addressedActionValue = new UpdateControllerActionBuilder(address, "attribute", "value").build();

    // Assertions
    assertEquals("update-controller", action.getType());
    assertEquals("targetComponent", action.getTarget());
    assertEquals("attribute", action.getParameters().get("attribute"));
    assertEquals(dataList, action.getParameters().get("datalist"));

    assertEquals("update-controller", addressedAction.getType());
    assertNull(addressedAction.getTarget());
    assertEquals(address, addressedAction.getAddress());
    assertEquals("attribute", addressedAction.getParameters().get("attribute"));
    assertEquals(dataList, addressedAction.getParameters().get("datalist"));

    assertEquals("update-controller", actionValue.getType());
    assertEquals("targetComponent", actionValue.getTarget());
    assertEquals("attribute", actionValue.getParameters().get("attribute"));
    assertEquals("value", actionValue.getParameters().get("value"));

    assertEquals("update-controller", addressedActionValue.getType());
    assertNull(addressedActionValue.getTarget());
    assertEquals(address, addressedActionValue.getAddress());
    assertEquals("attribute", addressedActionValue.getParameters().get("attribute"));
    assertEquals("value", addressedActionValue.getParameters().get("value"));

    checkSimpleClientActionBuilder("update-controller", new UpdateControllerActionBuilder());
  }

  /**
   * Build a select action with ClientActionBuilder
   */
  @Test
  void testSelectAction() {
    List<String> values = Arrays.asList("aasd", "asxaf", "ggfd", "srgtf");
    Object[] valueList = new Object[]{"aasd", "asxaf", "ggfd", "srgtf"};
    ClientAction action = new SelectActionBuilder("targetComponent", values).build();
    ClientAction addressedAction = new SelectActionBuilder(address, values).build();
    ClientAction actionWithList = new SelectActionBuilder("targetComponent", valueList).build();
    ClientAction addressedActionWithList = new SelectActionBuilder(address, valueList).build();

    // Assertions
    assertEquals("select", action.getType());
    assertEquals("targetComponent", action.getTarget());
    assertEquals(values, action.getParameters().get("values"));

    assertEquals("select", addressedAction.getType());
    assertNull(addressedAction.getTarget());
    assertEquals(address, addressedAction.getAddress());
    assertEquals(values, addressedAction.getParameters().get("values"));

    // Assertions
    assertEquals("select", actionWithList.getType());
    assertEquals("targetComponent", actionWithList.getTarget());
    assertEquals(valueList, actionWithList.getParameters().get("values"));

    assertEquals("select", addressedActionWithList.getType());
    assertNull(addressedActionWithList.getTarget());
    assertEquals(address, addressedActionWithList.getAddress());
    assertEquals(valueList, addressedActionWithList.getParameters().get("values"));

    checkSimpleClientActionBuilder("select", new SelectActionBuilder());
  }

  /**
   * Build a fill-suggest action with ClientActionBuilder
   */
  @Test
  @SuppressWarnings("deprecation")
  void testFillSuggestAction() throws Exception {
    ObjectMapper mapper = DataListUtil.getMapper();
    List<SuggestValue> values = Arrays.asList(
      new SuggestValue("aaa", "aaa"),
      new SuggestValue("bbb", "bbb"),
      new SuggestValue("ccc", "ccc"),
      new SuggestValue("ddd", "ddd"));
    List<SuggestValue> expectedValues = Arrays.asList(
      new SuggestValue("aaa", "aaa"),
      new SuggestValue("bbb", "bbb"));
    ClientAction action = new FillSuggestActionBuilder("targetComponent", new SuggestValue("aaa", "aaa"), new SuggestValue("bbb", "bbb")).build();
    ClientAction addressedAction = new FillSuggestActionBuilder(address, new SuggestValue("aaa", "aaa"), new SuggestValue("bbb", "bbb")).build();
    ClientAction actionWithList = new FillSuggestActionBuilder("targetComponent", values).build();
    ClientAction addressedActionWithList = new FillSuggestActionBuilder(address, values).build();

    // Assertions
    assertEquals("fill-suggest", action.getType());
    assertEquals("targetComponent", action.getTarget());
    assertEquals(mapper.valueToTree(expectedValues), mapper.valueToTree(action.getParameters().get("values")));

    assertEquals("fill-suggest", addressedAction.getType());
    assertNull(addressedAction.getTarget());
    assertEquals(address, addressedAction.getAddress());
    assertEquals(mapper.valueToTree(expectedValues), mapper.valueToTree(addressedAction.getParameters().get("values")));

    // Assertions
    assertEquals("fill-suggest", actionWithList.getType());
    assertEquals("targetComponent", actionWithList.getTarget());
    assertEquals(mapper.valueToTree(values), mapper.valueToTree(actionWithList.getParameters().get("values")));

    assertEquals("fill-suggest", addressedActionWithList.getType());
    assertNull(addressedActionWithList.getTarget());
    assertEquals(address, addressedActionWithList.getAddress());
    assertEquals(mapper.valueToTree(values), mapper.valueToTree(addressedActionWithList.getParameters().get("values")));

    checkSimpleClientActionBuilder("fill-suggest", new FillSuggestActionBuilder());
  }

  /**
   * The replacement of the deprecated fill-suggest action: a fill with the values and a select of them
   */
  @Test
  void testFillSuggestReplacement() {
    DataList dataList = new DataList();
    DataListUtil.addColumn(dataList, "value", List.of("aaa", "bbb"));
    DataListUtil.addColumn(dataList, "label", List.of("Label aaa", "Label bbb"));
    ClientAction fill = new FillActionBuilder("my-suggest", dataList).build();
    ClientAction select = new SelectActionBuilder("my-suggest", "aaa", "bbb").build();

    // Assertions
    assertTrue(FillSuggestActionBuilder.class.isAnnotationPresent(Deprecated.class));
    assertEquals("fill", fill.getType());
    assertEquals("my-suggest", fill.getTarget());
    assertEquals("Label bbb", dataList.getRows().get(1).get("label").getStringValue());
    assertEquals("select", select.getType());
    assertEquals("my-suggest", select.getTarget());
    assertArrayEquals(new Object[]{"aaa", "bbb"}, (Object[]) select.getParameters().get("values"));
  }

  /**
   * Build a message action with ClientActionBuilder
   */
  @Test
  void testMessageAction() {
    ClientAction action = new MessageActionBuilder(AnswerType.WARNING, "Message title", "Message description").build();

    // Assertions
    assertEquals("message", action.getType());
    assertEquals("warning", action.getParameters().get("type"));
    assertEquals("Message title", action.getParameters().get("title"));
    assertEquals("Message description", action.getParameters().get("message"));
    checkSimpleClientActionBuilder("message", new MessageActionBuilder());
  }

  /**
   * Build an add-columns action with ClientActionBuilder
   */
  @Test
  void testAddColumnsAction() {
    ClientAction action = new AddColumnsActionBuilder("testGrid", columnList).build();
    ClientAction addressedAction = new AddColumnsActionBuilder(address, columnList).build();
    ClientAction actionArray = new AddColumnsActionBuilder("testGrid", columnArray).build();
    ClientAction addressedActionArray = new AddColumnsActionBuilder(address, columnArray).build();

    // Assertions
    assertEquals("add-columns", action.getType());
    assertEquals("testGrid", action.getTarget());
    assertEquals(columnList, action.getParameters().get("columns"));

    assertEquals("add-columns", actionArray.getType());
    assertEquals("testGrid", actionArray.getTarget());
    assertEquals(columnArray, actionArray.getParameters().get("columns"));

    assertEquals("add-columns", addressedAction.getType());
    assertNull(addressedAction.getTarget());
    assertEquals(address, addressedAction.getAddress());
    assertEquals(columnList, addressedAction.getParameters().get("columns"));

    assertEquals("add-columns", addressedActionArray.getType());
    assertEquals(address, addressedActionArray.getAddress());
    assertEquals(columnArray, addressedActionArray.getParameters().get("columns"));

    checkSimpleClientActionBuilder("add-columns", new AddColumnsActionBuilder());
  }

  /**
   * Build a replace-columns action with ClientActionBuilder
   */
  @Test
  void testReplaceColumnsAction() {
    ClientAction action = new ReplaceColumnsActionBuilder("testGrid", columnList).build();
    ClientAction addressedAction = new ReplaceColumnsActionBuilder(address, columnList).build();
    ClientAction actionArray = new ReplaceColumnsActionBuilder("testGrid", columnArray).build();
    ClientAction addressedActionArray = new ReplaceColumnsActionBuilder(address, columnArray).build();

    // Assertions
    assertEquals("replace-columns", action.getType());
    assertEquals("testGrid", action.getTarget());
    assertEquals(columnList, action.getParameters().get("columns"));

    assertEquals("replace-columns", addressedAction.getType());
    assertNull(addressedAction.getTarget());
    assertEquals(address, addressedAction.getAddress());
    assertEquals(columnList, addressedAction.getParameters().get("columns"));

    assertEquals("replace-columns", actionArray.getType());
    assertEquals("testGrid", actionArray.getTarget());
    assertEquals(columnArray, actionArray.getParameters().get("columns"));

    assertEquals("replace-columns", addressedActionArray.getType());
    assertNull(addressedActionArray.getTarget());
    assertEquals(address, addressedActionArray.getAddress());
    assertEquals(columnArray, addressedActionArray.getParameters().get("columns"));

    checkSimpleClientActionBuilder("replace-columns", new ReplaceColumnsActionBuilder());
  }

  /**
   * Build a show-columns action with ClientActionBuilder
   */
  @Test
  void testShowColumnsAction() {
    List<String> columnNameList = Arrays.asList("column1", "column2");
    ClientAction action = new ShowColumnsActionBuilder("testGrid", columnNameList).build();
    ClientAction addressedAction = new ShowColumnsActionBuilder(address, columnNameList).build();
    ClientAction actionArray = new ShowColumnsActionBuilder("testGrid", "column1", "column2").build();
    ClientAction addressedActionArray = new ShowColumnsActionBuilder(address, "column1", "column2").build();

    // Assertions
    assertEquals("show-columns", action.getType());
    assertEquals("testGrid", action.getTarget());
    assertEquals(columnNameList, action.getParameters().get("columns"));

    assertEquals("show-columns", actionArray.getType());
    assertEquals("testGrid", actionArray.getTarget());
    assertArrayEquals(new String[]{"column1", "column2"}, (String[]) actionArray.getParameters().get("columns"));

    assertEquals("show-columns", addressedAction.getType());
    assertNull(addressedAction.getTarget());
    assertEquals(address, addressedAction.getAddress());
    assertEquals(columnNameList, addressedAction.getParameters().get("columns"));

    assertEquals("show-columns", addressedActionArray.getType());
    assertEquals(address, addressedActionArray.getAddress());
    assertArrayEquals(new String[]{"column1", "column2"}, (String[]) addressedActionArray.getParameters().get("columns"));

    checkSimpleClientActionBuilder("show-columns", new ShowColumnsActionBuilder());
  }

  /**
   * Build a hide-columns action with ClientActionBuilder
   */
  @Test
  void testHideColumnsAction() {
    List<String> columnNameList = Arrays.asList("column1", "column2");
    ClientAction action = new HideColumnsActionBuilder("testGrid", columnNameList).build();
    ClientAction addressedAction = new HideColumnsActionBuilder(address, columnNameList).build();
    ClientAction actionArray = new HideColumnsActionBuilder("testGrid", "column1", "column2").build();
    ClientAction addressedActionArray = new HideColumnsActionBuilder(address, "column1", "column2").build();

    // Assertions
    assertEquals("hide-columns", action.getType());
    assertEquals("testGrid", action.getTarget());
    assertEquals(columnNameList, action.getParameters().get("columns"));

    assertEquals("hide-columns", actionArray.getType());
    assertEquals("testGrid", actionArray.getTarget());
    assertArrayEquals(new String[]{"column1", "column2"}, (String[]) actionArray.getParameters().get("columns"));

    assertEquals("hide-columns", addressedAction.getType());
    assertNull(addressedAction.getTarget());
    assertEquals(address, addressedAction.getAddress());
    assertEquals(columnNameList, addressedAction.getParameters().get("columns"));

    assertEquals("hide-columns", addressedActionArray.getType());
    assertEquals(address, addressedActionArray.getAddress());
    assertArrayEquals(new String[]{"column1", "column2"}, (String[]) addressedActionArray.getParameters().get("columns"));

    checkSimpleClientActionBuilder("hide-columns", new HideColumnsActionBuilder());
  }

  /**
   * Build an add-row action with ClientActionBuilder
   */
  @Test
  void testAddRowAction() {
    ClientAction action = new AddRowActionBuilder(null, "testGrid").build();
    ClientAction actionTop = new AddRowActionBuilder(RowPosition.TOP, "testGrid").build();
    ClientAction actionBottom = new AddRowActionBuilder(RowPosition.BOTTOM, "testGrid", rowMap).build();
    ClientAction actionUp = new AddRowActionBuilder(RowPosition.UP, "testGrid", rowNode).build();
    ClientAction actionDown = new AddRowActionBuilder(RowPosition.DOWN, "testGrid", rowMap).build();

    // Assertions
    assertEquals("add-row", action.getType());
    assertEquals("testGrid", action.getTarget());
    assertEquals(0, action.getParameters().size());

    assertEquals("add-row-top", actionTop.getType());
    assertEquals("testGrid", actionTop.getTarget());
    assertEquals(0, actionTop.getParameters().size());

    assertEquals("add-row", actionBottom.getType());
    assertEquals("testGrid", actionBottom.getTarget());
    assertEquals(rowMap, actionBottom.getParameters().get("row"));

    assertEquals("add-row-up", actionUp.getType());
    assertEquals("testGrid", actionUp.getTarget());
    assertEquals(rowNode, actionUp.getParameters().get("row"));

    assertEquals("add-row-down", actionDown.getType());
    assertEquals("testGrid", actionDown.getTarget());
    assertEquals(rowMap, actionDown.getParameters().get("row"));

    checkSimpleClientActionBuilder("add-row", new AddRowActionBuilder());
  }

  /**
   * Build a copy-row action with ClientActionBuilder
   */
  @Test
  void testCopyRowAction() {
    ClientAction action = new CopyRowActionBuilder(null, "testGrid").build();
    ClientAction actionTop = new CopyRowActionBuilder(RowPosition.TOP, "testGrid").build();
    ClientAction actionBottom = new CopyRowActionBuilder(RowPosition.BOTTOM, "testGrid").build();
    ClientAction actionUp = new CopyRowActionBuilder(RowPosition.UP, "testGrid").build();
    ClientAction actionDown = new CopyRowActionBuilder(RowPosition.DOWN, "testGrid", "rowId").build();

    // Assertions
    assertEquals("copy-row", action.getType());
    assertEquals("testGrid", action.getTarget());

    assertEquals("copy-row-top", actionTop.getType());
    assertEquals("testGrid", actionTop.getTarget());

    assertEquals("copy-row", actionBottom.getType());
    assertEquals("testGrid", actionBottom.getTarget());

    assertEquals("copy-row-up", actionUp.getType());
    assertEquals("testGrid", actionUp.getTarget());

    assertEquals("copy-row-down", actionDown.getType());
    assertEquals("testGrid", actionDown.getTarget());
    assertEquals("rowId", actionDown.getParameters().get("selectedRow"));

    checkSimpleClientActionBuilder("copy-row", new CopyRowActionBuilder());
  }

  /**
   * Build a move-row action with ClientActionBuilder
   */
  @Test
  void testMoveRowAction() {
    ClientAction action = new MoveRowActionBuilder(null, "testGrid").build();
    ClientAction actionTop = new MoveRowActionBuilder(RowPosition.TOP, "testGrid").build();
    ClientAction actionBottom = new MoveRowActionBuilder(RowPosition.BOTTOM, "testGrid").build();
    ClientAction actionUp = new MoveRowActionBuilder(RowPosition.UP, "testGrid").build();
    ClientAction actionDown = new MoveRowActionBuilder(RowPosition.DOWN, "testGrid", "rowId").build();

    // Assertions
    assertEquals("move-row-bottom", action.getType());
    assertEquals("testGrid", action.getTarget());

    assertEquals("move-row-top", actionTop.getType());
    assertEquals("move-row-bottom", actionBottom.getType());
    assertEquals("move-row-up", actionUp.getType());
    assertEquals("move-row-down", actionDown.getType());
    assertEquals("testGrid", actionDown.getTarget());
    assertEquals("rowId", actionDown.getParameters().get("selectedRow"));

    checkSimpleClientActionBuilder("move-row-bottom", new MoveRowActionBuilder(RowPosition.BOTTOM));
  }

  /**
   * Build an update-row action with ClientActionBuilder
   */
  @Test
  void testUpdateRowAction() {
    ClientAction actionNode = new UpdateRowActionBuilder("testGrid", rowNode).build();
    ClientAction actionMap = new UpdateRowActionBuilder("testGrid", rowMap).build();
    ClientAction actionNodeRow = new UpdateRowActionBuilder("testGrid", "rowId", rowNode).build();
    ClientAction actionMapRow = new UpdateRowActionBuilder("testGrid", "rowId", rowMap).build();

    // Assertions
    assertEquals("update-row", actionNode.getType());
    assertEquals("testGrid", actionNode.getTarget());
    assertEquals(rowNode, actionNode.getParameters().get("row"));

    assertEquals("update-row", actionMap.getType());
    assertEquals("testGrid", actionMap.getTarget());
    assertEquals(rowMap, actionMap.getParameters().get("row"));

    assertEquals("update-row", actionNodeRow.getType());
    assertEquals("testGrid", actionNodeRow.getTarget());
    assertEquals("rowId", actionNodeRow.getParameters().get("rowId"));
    assertEquals(rowNode, actionNodeRow.getParameters().get("row"));

    assertEquals("update-row", actionMapRow.getType());
    assertEquals("testGrid", actionMapRow.getTarget());
    assertEquals("rowId", actionMapRow.getParameters().get("rowId"));
    assertEquals(rowMap, actionMapRow.getParameters().get("row"));

    checkSimpleClientActionBuilder("update-row", new UpdateRowActionBuilder());
  }

  /**
   * Build a delete-row action with ClientActionBuilder
   */
  @Test
  void testDeleteRowAction() {
    ClientAction action = new DeleteRowActionBuilder("testGrid").build();
    ClientAction actionRow = new DeleteRowActionBuilder("testGrid", "rowId").build();

    // Assertions
    assertEquals("delete-row", action.getType());
    assertEquals("testGrid", action.getTarget());
    assertEquals(0, action.getParameters().size());

    assertEquals("delete-row", actionRow.getType());
    assertEquals("testGrid", actionRow.getTarget());
    assertEquals("rowId", actionRow.getParameters().get("rowId"));

    checkSimpleClientActionBuilder("delete-row", new DeleteRowActionBuilder());
  }

  /**
   * Build a select-all-rows action with ClientActionBuilder
   */
  @Test
  void testSelectAllRowsAction() {
    ClientAction action = new SelectAllRowsActionBuilder("testGrid").build();

    // Assertions
    assertEquals("select-all-rows", action.getType());
    assertEquals("testGrid", action.getTarget());
    assertEquals(0, action.getParameters().size());

    checkSimpleClientActionBuilder("select-all-rows", new SelectAllRowsActionBuilder());
  }

  /**
   * Build an unselect-all-rows action with ClientActionBuilder
   */
  @Test
  void testUnselectAllRowsAction() {
    ClientAction action = new UnselectAllRowsActionBuilder("testGrid").build();

    // Assertions
    assertEquals("unselect-all-rows", action.getType());
    assertEquals("testGrid", action.getTarget());
    assertEquals(0, action.getParameters().size());

    checkSimpleClientActionBuilder("unselect-all-rows", new UnselectAllRowsActionBuilder());
  }

  /**
   * Build an update-cell action with ClientActionBuilder
   */
  @Test
  void testUpdateCellAction() {
    CellData cellData = new CellData("Test");
    ClientAction action = new UpdateCellActionBuilder(address, cellData).build();

    // Assertions
    assertEquals("update-cell", action.getType());
    assertEquals(address, action.getAddress());
    assertNull(action.getTarget());
    assertTrue(action.getSilent());
    assertTrue(action.getAsync());
    assertEquals(cellData, action.getParameters().get("data"));
    checkSimpleClientActionBuilder("update-cell", new UpdateCellActionBuilder());
  }

  /**
   * Build an add-chart-series action with ClientActionBuilder
   */
  @Test
  void testAddChartSeriesAction() {
    ClientAction action = new AddChartSeriesActionBuilder("targetChart", chartSeries).build();
    ClientAction addressedAction = new AddChartSeriesActionBuilder(address, chartSeries).build();
    ClientAction actionArray = new AddChartSeriesActionBuilder("targetChart", chartSeriesArray).build();
    ClientAction addressedActionArray = new AddChartSeriesActionBuilder(address, chartSeriesArray).build();

    // Assertions
    assertEquals("add-chart-series", action.getType());
    assertEquals("targetChart", action.getTarget());
    assertEquals(chartSeries, action.getParameters().get("series"));

    assertEquals("add-chart-series", addressedAction.getType());
    assertNull(addressedAction.getTarget());
    assertEquals(address, addressedAction.getAddress());
    assertEquals(chartSeries, addressedAction.getParameters().get("series"));

    assertEquals("add-chart-series", actionArray.getType());
    assertEquals("targetChart", actionArray.getTarget());
    assertEquals(chartSeriesArray, actionArray.getParameters().get("series"));

    assertEquals("add-chart-series", addressedActionArray.getType());
    assertNull(addressedActionArray.getTarget());
    assertEquals(address, addressedActionArray.getAddress());
    assertEquals(chartSeriesArray, addressedActionArray.getParameters().get("series"));

    checkSimpleClientActionBuilder("add-chart-series", new AddChartSeriesActionBuilder());
  }

  /**
   * Build a replace-chart-series action with ClientActionBuilder
   */
  @Test
  void testReplaceChartSeriesAction() {
    ClientAction action = new ReplaceChartSeriesActionBuilder("targetChart", chartSeries).build();
    ClientAction addressedAction = new ReplaceChartSeriesActionBuilder(address, chartSeries).build();
    ClientAction actionArray = new ReplaceChartSeriesActionBuilder("targetChart", chartSeriesArray).build();
    ClientAction addressedActionArray = new ReplaceChartSeriesActionBuilder(address, chartSeriesArray).build();

    // Assertions
    assertEquals("replace-chart-series", action.getType());
    assertEquals("targetChart", action.getTarget());
    assertEquals(chartSeries, action.getParameters().get("series"));

    assertEquals("replace-chart-series", addressedAction.getType());
    assertNull(addressedAction.getTarget());
    assertEquals(address, addressedAction.getAddress());
    assertEquals(chartSeries, addressedAction.getParameters().get("series"));

    assertEquals("replace-chart-series", actionArray.getType());
    assertEquals("targetChart", actionArray.getTarget());
    assertEquals(chartSeriesArray, actionArray.getParameters().get("series"));

    assertEquals("replace-chart-series", addressedActionArray.getType());
    assertNull(addressedActionArray.getTarget());
    assertEquals(address, addressedActionArray.getAddress());
    assertEquals(chartSeriesArray, addressedActionArray.getParameters().get("series"));

    checkSimpleClientActionBuilder("replace-chart-series", new ReplaceChartSeriesActionBuilder());
  }

  /**
   * Build a replace-chart-series action with ClientActionBuilder
   */
  @Test
  void testRemoveChartSeriesAction() {
    ClientAction action = new RemoveChartSeriesActionBuilder("targetChart", chartSeries).build();
    ClientAction addressedAction = new RemoveChartSeriesActionBuilder(address, chartSeries).build();
    ClientAction actionArray = new RemoveChartSeriesActionBuilder("targetChart", chartSeriesArray).build();
    ClientAction addressedActionArray = new RemoveChartSeriesActionBuilder(address, chartSeriesArray).build();
    // Assertions
    assertEquals("remove-chart-series", action.getType());
    assertEquals("targetChart", action.getTarget());
    assertEquals(chartSeries, action.getParameters().get("series"));

    assertEquals("remove-chart-series", addressedAction.getType());
    assertNull(addressedAction.getTarget());
    assertEquals(address, addressedAction.getAddress());
    assertEquals(chartSeries, addressedAction.getParameters().get("series"));

    assertEquals("remove-chart-series", actionArray.getType());
    assertEquals("targetChart", actionArray.getTarget());
    assertEquals(chartSeriesArray, actionArray.getParameters().get("series"));

    assertEquals("remove-chart-series", addressedActionArray.getType());
    assertNull(addressedActionArray.getTarget());
    assertEquals(address, addressedActionArray.getAddress());
    assertEquals(chartSeriesArray, addressedActionArray.getParameters().get("series"));

    checkSimpleClientActionBuilder("remove-chart-series", new RemoveChartSeriesActionBuilder());
  }


  /**
   * Build an add-points action with ClientActionBuilder
   */
  @Test
  void testAddPointsAction() {
    DataList dataList = new DataList();
    ClientAction action = new AddPointsActionBuilder("targetChart", dataList).build();
    ClientAction addressedAction = new AddPointsActionBuilder(address, dataList).build();

    // Assertions
    assertEquals("add-points", action.getType());
    assertEquals("targetChart", action.getTarget());
    assertEquals(dataList, action.getParameters().get("data"));

    assertEquals("add-points", addressedAction.getType());
    assertNull(addressedAction.getTarget());
    assertEquals(address, addressedAction.getAddress());
    assertEquals(dataList, addressedAction.getParameters().get("data"));
    checkSimpleClientActionBuilder("add-points", new AddPointsActionBuilder());
  }

  /**
   * Build an add-class action with ClientActionBuilder
   */
  @Test
  void testAddCssClassAction() {
    ClientAction action = new AddCssClassActionBuilder("targetSelector", "class1", "class2").build();

    // Assertions
    assertEquals("add-class", action.getType());
    assertEquals("targetSelector", action.getTarget());
    assertEquals("class1 class2", action.getParameters().get("targetAction"));
    assertTrue(action.getAsync());
    assertTrue(action.getSilent());

    checkSimpleClientActionBuilder("add-class", new AddCssClassActionBuilder());
  }

  /**
   * Build a remove-class action with ClientActionBuilder
   */
  @Test
  void testRemoveCssClassAction() {
    ClientAction action = new RemoveCssClassActionBuilder("targetSelector", "class1", "class2").build();

    // Assertions
    assertEquals("remove-class", action.getType());
    assertEquals("targetSelector", action.getTarget());
    assertEquals("class1 class2", action.getParameters().get("targetAction"));
    assertTrue(action.getAsync());
    assertTrue(action.getSilent());

    checkSimpleClientActionBuilder("remove-class", new RemoveCssClassActionBuilder());
  }

  /**
   * Build a toggle-class action with ClientActionBuilder
   */
  @Test
  void testToggleCssClassAction() {
    ClientAction action = new ToggleCssClassActionBuilder("targetSelector", "class1", "class2").build();

    // Assertions
    assertEquals("toggle-class", action.getType());
    assertEquals("targetSelector", action.getTarget());
    assertEquals("class1 class2", action.getParameters().get("targetAction"));
    assertTrue(action.getAsync());
    assertTrue(action.getSilent());

    checkSimpleClientActionBuilder("toggle-class", new ToggleCssClassActionBuilder());
  }

  /**
   * Build a confirm action with ClientActionBuilder
   */
  @Test
  void testConfirmAction() {
    ClientAction action = new ConfirmActionBuilder("targetMessage").build();
    ClientAction actionWithMessage = new ConfirmActionBuilder("title confirm", "description confirm").build();

    // Assertions
    assertEquals("confirm", action.getType());
    assertEquals("targetMessage", action.getTarget());

    assertEquals("confirm", actionWithMessage.getType());
    assertNull(actionWithMessage.getTarget());
    assertEquals("title confirm", actionWithMessage.getParameters().get("title"));
    assertEquals("description confirm", actionWithMessage.getParameters().get("message"));

    checkSimpleClientActionBuilder("confirm", new ConfirmActionBuilder());
  }

  /**
   * Build a dialog action with ClientActionBuilder
   */
  @Test
  void testDialogAction() {
    ClientAction action = new DialogActionBuilder("targetMessage").build();

    // Assertions
    assertEquals("dialog", action.getType());
    assertEquals("targetMessage", action.getTarget());

    checkSimpleClientActionBuilder("dialog", new DialogActionBuilder());
  }

  /**
   * Check a simple client action builder
   * @param type Action type
   * @param actionBuilder Action builder to test
   */
  private void checkSimpleClientActionBuilder(String type, ClientActionBuilder actionBuilder) {
    assertEquals(type, actionBuilder.build().getType());
  }
}
