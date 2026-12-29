package com.almis.awe.service.data.builder;

import com.almis.awe.model.dto.DataList;
import com.almis.awe.model.dto.FilterColumn;
import com.almis.awe.model.dto.SortColumn;
import com.almis.awe.model.entities.Global;
import com.almis.awe.model.entities.queries.Field;
import com.almis.awe.model.pojo.NoAttributes;
import com.almis.awe.model.pojo.Planet;
import com.almis.awe.model.type.CellDataType;
import com.almis.awe.model.util.data.DataListUtil;
import com.almis.awe.model.util.data.DateUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.text.SimpleDateFormat;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class DataListBuilderTest {

  /**
   * Test of check public addresses
   *
   * @throws Exception Test error
   */
  @Test
  void testBuilderFilterDataList() throws Exception {
    // Prepare
    DataListBuilder builder = new DataListBuilder();
    builder.addColumn("test1", Arrays.asList("value1", "value2", "asdzz3", "val", "aaaaa5", "tutu"), "STRING");
    builder.addColumn("test2", Arrays.asList("asasa1", "value2", "asdzz3", "val", "value5"), "STRING");
    builder.addColumn("test3", Arrays.asList("asasa1", "value2", "value3", "val", "aaaaa5", "lere"), "STRING");
    builder.filter("test2", "val");

    // Run
    DataList output = builder.build();

    // Assert
    assertEquals(3, output.getRows().size());
    assertEquals(3L, output.getRecords());
  }

  /**
   * Test of check public addresses
   *
   * @throws Exception Test error
   */
  @Test
  void testBuilderFilterListDataList() throws Exception {
    // Prepare
    DataListBuilder builder = new DataListBuilder();
    builder.addColumn("test1", Arrays.asList("value1", "value2", "asdzz3", "val", "aaaaa5", "tutu"), "STRING");
    builder.addColumn("test2", Arrays.asList("asasa1", "value2", "asdzz3", "val", "value5"), "STRING");
    builder.addColumn("test3", Arrays.asList("asasa1", "value2", "value3", "val", "aaaaa5", "lere"), "STRING");
    builder.filter(Collections.singletonList(new FilterColumn("test2", "as")));

    // Run
    DataList output = builder.build();

    // Assert
    assertEquals(2, output.getRows().size());
    assertEquals(2L, output.getRecords());
  }

  /**
   * Test of check data list utilities
   *
   * @throws Exception Test error
   */
  @Test
  void testDataListUtilFilterDataList() throws Exception {
    // Prepare
    DataListBuilder builder = new DataListBuilder();
    builder.addColumn("test1", Arrays.asList("value1", "value2", "asdzz3", "val", "aaaaa5", "tutu"), "STRING");
    builder.addColumn("test2", Arrays.asList("asasa1", "value2", "asdzz3", "val", "value5"), "STRING");
    builder.addColumn("test3", Arrays.asList("asasa1", "value2", "value3", "val", "aaaaa5", "lere"), "STRING");

    // Run
    DataList output = builder.build();
    DataListUtil.filter(output, new FilterColumn("test2", "value2"), new FilterColumn("test1", "val"));

    // Assert
    assertEquals(2, output.getRows().size());
    assertEquals(2L, output.getRecords());
  }

  /**
   * Test of check data list utilities
   *
   * @throws Exception Test error
   */
  @Test
  void testDataListBuilderMergeDataLists() throws Exception {
    // Prepare
    DataListBuilder builder = new DataListBuilder();
    builder.addColumn("test1", Arrays.asList("value1", "value2", "asdzz3", "val", "aaaaa5", "tutu"), "STRING");
    builder.addColumn("test2", Arrays.asList("asasa1", "value2", "asdzz3", "val", "value5"), "STRING");
    builder.addColumn("test3", Arrays.asList("asasa1", "value2", "value3", "val", "aaaaa5", "lere"), "STRING");

    DataListBuilder builder2 = new DataListBuilder();
    builder2.addColumn("test1", Arrays.asList("value1", "value2", "value2", "asdzz3", "val", "aaaaa5", "tutu"), "STRING");
    builder2.addColumn("test2", Arrays.asList("asasa1", "value2", "value2", "asdzz3", "val", "value5"), "STRING");
    builder2.addColumn("test3", Arrays.asList("asasa1", "value2", "value2", "value3", "val", "aaaaa5", "lere"), "STRING");

    // Run
    DataListBuilder builder3 = new DataListBuilder();
    builder3.addDataList(builder.setRecords(15L).build());
    builder3.addDataList(builder2.setRecords(22L).build());
    DataList output = builder3.build();

    // Assert
    assertEquals(13, output.getRows().size());
    assertEquals(37L, output.getRecords());
  }

  /**
   * Test of sort data list of integers
   * with null values at FIRST and DESC sort
   *
   * @throws Exception Test error
   */
  @Test
  void testSortIntegerDescNullsFirst() throws Exception {
    // Prepare datalist
    DataList dataList = new DataListBuilder().addColumn("col1", Arrays.asList(1, 2, null, null, 5), CellDataType.INTEGER.toValue()).build();
    // Prepare sort column list
    List<SortColumn> sortColumnList = Collections.singletonList(new SortColumn("col1", "desc"));
    // Run
    DataListUtil.sort(dataList, sortColumnList, true);
    // Assert
    assertNull(dataList.getRows().get(0).get("col1").getObjectValue());
    assertEquals(1, dataList.getRows().get(dataList.getRows().size() - 1).get("col1").getObjectValue());
  }

  /**
   * Test of sort data list of integers
   * with null values at LAST and ASC sort
   *
   * @throws Exception Test error
   */
  @Test
  void testSortIntegerAscNullsLast() throws Exception {
    // Prepare datalist
    DataList dataList = new DataListBuilder().addColumn("col1", Arrays.asList(1, 2, null, null, 5), CellDataType.INTEGER.toValue()).build();
    // Prepare sort column list
    List<SortColumn> sortColumnList = Collections.singletonList(new SortColumn("col1", "asc"));
    // Run
    DataListUtil.sort(dataList, sortColumnList);
    // Assert
    assertEquals(1, dataList.getRows().get(0).get("col1").getObjectValue());
    assertNull(dataList.getRows().get(dataList.getRows().size() - 1).get("col1").getObjectValue());
  }

  /**
   * Test of sort data list of Double
   * with null values at LAST and ASC sort
   *
   * @throws Exception Test error
   */
  @Test
  void testSortDoubleAscNullsLast() throws Exception {
    // Prepare datalist
    DataList dataList = new DataListBuilder().addColumn("col1", Arrays.asList(1.01, null, 2.223, null, 5.001), CellDataType.DOUBLE.toValue()).build();
    // Prepare sort column list
    List<SortColumn> sortColumnList = Collections.singletonList(new SortColumn("col1", "asc"));
    // Run
    DataListUtil.sort(dataList, sortColumnList);
    // Assert
    assertEquals(1.01, dataList.getRows().get(0).get("col1").getObjectValue());
    assertNull(dataList.getRows().get(dataList.getRows().size() - 1).get("col1").getObjectValue());
  }

  /**
   * Test of sort data list of String
   * with null values at LAST and DESC sort
   *
   * @throws Exception Test error
   */
  @Test
  void testSortStringDescNullsLast() throws Exception {
    // Prepare datalist
    DataList dataList = new DataListBuilder().addColumn("col1", Arrays.asList("Hola", null, "Holaaa", "Adios", null, "Ok"), CellDataType.STRING.toValue()).build();
    // Prepare sort column list
    List<SortColumn> sortColumnList = Collections.singletonList(new SortColumn("col1", "desc"));
    // Run
    DataListUtil.sort(dataList, sortColumnList, false);
    // Assert
    assertEquals("Ok", dataList.getRows().get(0).get("col1").getObjectValue());
    assertNull(dataList.getRows().get(dataList.getRows().size() - 1).get("col1").getObjectValue());
  }

  /**
   * Test of sort data list of Date
   * with null values at LAST and DESC sort
   *
   * @throws Exception Test error
   */
  @Test
  void testSortDateDescNullsLast() throws Exception {
    // Prepare datalist
    SimpleDateFormat formatter = new SimpleDateFormat("dd/MM/yyyy");
    List<Date> dateList = new ArrayList<>();
    dateList.add(formatter.parse("10/08/1985"));
    dateList.add(null);
    dateList.add(formatter.parse("21/11/2019"));
    dateList.add(null);
    dateList.add(formatter.parse("01/01/1999"));

    DataList dataList = new DataListBuilder().addColumn("col1", dateList, CellDataType.DATE.toValue()).build();
    // Prepare sort column list
    List<SortColumn> sortColumnList = Collections.singletonList(new SortColumn("col1", "desc"));
    // Run
    DataListUtil.sort(dataList, sortColumnList, false);
    // Assert
    assertEquals(formatter.parse("21/11/2019"), dataList.getRows().get(0).get("col1").getObjectValue());
    assertNull(dataList.getRows().get(dataList.getRows().size()-1).get("col1").getObjectValue());
  }

  /**
   * Test of check data list utilities
   *
   * @throws Exception Test error
   */
  @Test
  void testDataListUtilFilterContainsDataList() throws Exception {
    // Prepare
    DataListBuilder builder = new DataListBuilder();
    builder.addColumn("test1", Arrays.asList("value1", "value2", "asdzz3", "val", "aaaaa5", "tutu"), "STRING");
    builder.addColumn("test2", Arrays.asList("asasa1", "value2", "asdzz3", "val", "value5"), "STRING");
    builder.addColumn("test3", Arrays.asList("asasa1", "value2", "value3", "val", "aaaaa5", "lere"), "STRING");

    // Run
    DataList output = builder.build();
    DataListUtil.filterContains(output, new FilterColumn("test2", "val"));

    // Assert
    assertEquals(3, output.getRows().size());
    assertEquals(3L, output.getRecords());
  }

  /**
   * Test datalist conversion to bean list
   *
   * @throws Exception Test error
   */
  @Test
  void testDataListToBeanList() throws Exception {
    // Prepare
    DataListBuilder builder = new DataListBuilder();
    builder.addColumn("name", Arrays.asList("Earth", "Mars", "Jupiter"), "STRING");
    builder.addColumn("rotationPeriod", Arrays.asList("1d 0h 0m", "1d 0h 37m", "0d 9h 56m"), "STRING");
    builder.addColumn("orbitalPeriod", Arrays.asList("365d 6h 0m", "687d", "12y"), "STRING");
    builder.addColumn("diameter", Arrays.asList(10000, 8121, 123121), "INTEGER");
    builder.addColumn("climate", Arrays.asList("mixed", "dry", "stormy"), "STRING");
    builder.addColumn("gravity", Arrays.asList("9,807 m/s²", "3,711 m/s²", "24,79 m/s²"), "STRING");
    builder.addColumn("terrain", Arrays.asList("solid", "solid", "gas"), "STRING");
    builder.addColumn("population", Arrays.asList(101231012312L, 0L, 0L), "LONG");
    builder.addColumn("terrestrial", Arrays.asList(true, true, false), "BOOLEAN");
    builder.addColumn("surfaceWater", Arrays.asList(80, 0.001, 0), "FLOAT");
    builder.addColumn("created", Arrays.asList("22/04/2014", "04/07/2014", "05/11/2014"), "STRING");
    builder.addColumn("edited", Arrays.asList(DateUtil.web2Date("22/04/2014"), DateUtil.web2Date("04/07/2014"), DateUtil.web2Date("05/11/2014")), "DATE");

    // Run
    DataList output = builder.build();

    // Generate bean list
    List<Planet> planetList = DataListUtil.asBeanList(output, Planet.class);

    // Assert
    assertEquals(3, planetList.size());
    assertEquals("3,711 m/s²", planetList.get(1).getGravity());
    assertTrue(planetList.get(0).isTerrestrial());
    assertFalse(planetList.get(2).isTerrestrial());
    assertNull(planetList.get(1).getOrbitalPeriod());
  }

  /**
   * Test null datalist conversion to bean list
   */
  @Test
  void testNullDataListToBeanList() {
    DataList output = null;
    // Generate bean list
    assertThrows(NullPointerException.class, () -> DataListUtil.asBeanList(output, Planet.class));
  }

  /**
   * Test datalist conversion to bean list
   */
  @Test
  void testDataListFromBeanList() {
    // Prepare
    List<Planet> planets = new ArrayList<>();
    planets.add(new Planet()
            .setName("Earth")
            .setRotationPeriod("1d 0h 0m")
            .setOrbitalPeriod("365d 6h 0m")
            .setDiameter("10000")
            .setClimate("mixed")
            .setGravity("9,807 m/s²")
            .setTerrain("solid")
            .setPopulation(101231012312L));
    planets.add(new Planet()
            .setName("Mars")
            .setRotationPeriod("1d 0h 37m")
            .setOrbitalPeriod("687d")
            .setDiameter("8121")
            .setClimate("dry")
            .setGravity("3,711 m/s²")
            .setTerrain("solid")
            .setPopulation(0L));
    planets.add(new Planet()
            .setName("Jupiter")
            .setRotationPeriod("0d 9h 56m")
            .setOrbitalPeriod("12y")
            .setDiameter("123121")
            .setClimate("stormy")
            .setGravity("24,79 m/s²")
            .setTerrain("gas")
            .setPopulation(0L));

    // Generate bean list
    DataList planetData = DataListUtil.fromBeanList(planets);

    // Assert
    assertEquals(3, planetData.getRows().size());
    assertEquals("3,711 m/s²", DataListUtil.getData(planetData,1, "gravity"));
  }

  /**
   * Test datalist conversion to bean list
   */
  @Test
  void testDataListFromBeanListExtraCases() {
    // Prepare
    List<Planet> planets = new ArrayList<>();

    // Generate bean list
    DataList planetData = DataListUtil.fromBeanList(planets);

    // Assert
    assertEquals(0, planetData.getRows().size());

    // Prepare
    List<NoAttributes> nones = new ArrayList<>();
    nones.add(new NoAttributes());
    nones.add(new NoAttributes());
    nones.add(new NoAttributes());
    nones.add(new NoAttributes());

    // Generate bean list
    DataList nonesData = DataListUtil.fromBeanList(nones);

    // Assert
    assertEquals(4, nonesData.getRows().size());
  }

  /**
   * Export as bean list a null datalist
   */
  @Test
  void asBeanListNull() {
    assertThrows(NullPointerException.class, () -> DataListUtil.asBeanList(null, null));
  }

  @Test
  void testBuilderSkipsNullFieldsInServiceQueryResult() throws Exception {
    // Prepare
    Field field = new Field();
    field.setId("first");
    DataListBuilder builder = new DataListBuilder()
      .setFieldList(Arrays.asList(field, null))
      .setServiceQueryResult(new String[]{"a", "b", "c", "d"});

    // Run
    DataList output = builder.build();

    // Assert
    assertEquals(2, output.getRows().size());
    assertEquals("a", output.getRows().get(0).get("first").getStringValue());
    assertEquals("c", output.getRows().get(1).get("first").getStringValue());
    assertEquals(2, output.getRows().get(0).size());
  }

  /**
   * An enumerated option without icon gives the same row as before the option icon (#993): its identifier, label and value
   */
  @Test
  void anEnumeratedOptionWithoutIconKeepsItsRow() throws Exception {
    DataList output = new DataListBuilder()
      .setEnumQueryResult(List.of(new Global().setLabel("LABEL_YES").setValue("1")))
      .build();

    assertEquals(Set.of("id", "label", "value"), output.getRows().get(0).keySet());
    assertEquals("LABEL_YES", output.getRows().get(0).get("label").getStringValue());
    assertEquals("1", output.getRows().get(0).get("value").getStringValue());
  }

  /**
   * The icon of an enumerated option reaches its row (#993), so the tabs of an enumerated show it
   */
  @Test
  void anEnumeratedOptionWithIconSendsItInItsRow() throws Exception {
    DataList output = new DataListBuilder()
      .setEnumQueryResult(List.of(new Global().setLabel("TAB_HISTORY").setValue("TabHis").setIcon("lucide:history")))
      .build();

    assertEquals(Set.of("id", "label", "value", "icon"), output.getRows().get(0).keySet());
    assertEquals("lucide:history", output.getRows().get(0).get("icon").getStringValue());
  }

  /**
   * The id is generated when the rows have none, and the datalist says it so the client does not take the position of a
   * row for the identifier of a record (#1081)
   */
  @Test
  void rowsWithoutIdAreMarkedAsGenerated() throws Exception {
    DataList generated = new DataListBuilder().addColumn("Code", List.of("A", "B"), "STRING").generateIdentifiers().build();
    DataList real = new DataListBuilder().addColumn("id", List.of("1", "2"), "STRING").generateIdentifiers().build();

    assertTrue(generated.isGeneratedIds());
    assertEquals(2, generated.getRows().get(1).get("id").getIntegerValue());
    assertFalse(real.isGeneratedIds());
    assertTrue(new DataListBuilder().addDataList(real).addDataList(generated).build().isGeneratedIds());
  }

  /**
   * A service that returns strings has its rows numbered, unless one of its fields is the id (#1081)
   */
  @Test
  void rowsOfAStringServiceAreMarkedUnlessTheyHaveAnIdField() throws Exception {
    assertTrue(stringServiceWithField("Code").isGeneratedIds());
    assertFalse(stringServiceWithField("id").isGeneratedIds());
  }

  private DataList stringServiceWithField(String name) throws Exception {
    Field field = new Field();
    field.setId(name);
    return new DataListBuilder().setFieldList(List.of(field)).setServiceQueryResult(new String[]{"a", "b"})
      .generateIdentifiers().build();
  }
}
