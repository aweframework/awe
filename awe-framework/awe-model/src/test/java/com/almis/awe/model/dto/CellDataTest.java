package com.almis.awe.model.dto;

import com.almis.awe.model.entities.screen.component.grid.Column;
import com.almis.awe.model.type.CellDataType;
import com.almis.awe.model.util.data.DateUtil;
import org.junit.jupiter.api.Test;
import org.springframework.util.SerializationUtils;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.math.BigDecimal;
import java.sql.Clob;
import java.util.Base64;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * CellData DTO tests
 *
 * @author pgarcia
 */
class CellDataTest {

  // Prepare
  Double doubleValue = 23.0D;
  Integer integerValue = 23;
  Long longValue = 23L;
  Float floatValue = 23.0F;
  BigDecimal decimal = new BigDecimal(23);
  BigDecimal bigDecimal = new BigDecimal(234234223);
  Date dateValue = new GregorianCalendar(1978, Calendar.OCTOBER, 23).getTime();
  Date bigDateValue = new GregorianCalendar(2022, Calendar.JANUARY, 11).getTime();
  Boolean booleanValue = true;
  Boolean nullBoolean = null;
  Integer nullInteger = null;
  String textValue = "tutu";
  String anotherTextValue = "lala";
  ArrayNode jsonValue = JsonNodeFactory.instance.arrayNode()
    .add(longValue)
    .add(integerValue)
    .add(textValue);
  ObjectNode anotherJsonValue = JsonNodeFactory.instance.objectNode()
    .put("long", longValue)
    .put("integer", integerValue)
    .put("text", textValue)
    .putPOJO("pojo", new CellData(longValue));

  /**
   * Test of cell data null
   *
   * @throws Exception Test error
   */
  @Test
  void testCellDataNull() throws Exception {
    // Run
    CellData decimalData = new CellData(decimal);
    CellData nullData = new CellData();
    CellData anotherNullData = nullData.copy();
    CellData nullDataBoolean = new CellData(booleanValue);
    nullDataBoolean.setValue(nullBoolean);
    CellData nullDataInteger = new CellData(integerValue);
    nullDataInteger.setValue(nullInteger);

    // Assert
    assertEquals(nullData, anotherNullData);
    assertNull(nullData.getValue());
    assertNull(nullData.getObjectValue());
    assertNull(nullData.getDoubleValue());
    assertNull(nullData.getIntegerValue());
    assertEquals(nullData, SerializationUtils.deserialize(SerializationUtils.serialize(nullData)));
    assertEquals(0, nullData.compareTo(anotherNullData));
    assertEquals(0, nullDataInteger.compareTo(nullDataBoolean));
    assertTrue(nullDataInteger.compareTo(decimalData) < 0);

    assertTrue(nullData.isEmpty());
    assertTrue(nullDataInteger.isEmpty());
  }

  /**
   * Test of cell data
   */
  @Test
  void testCellDataBigDecimal() {
    // Run
    CellData decimalData = new CellData(decimal);
    CellData bigDecimalData = new CellData(bigDecimal);

    // Assert
    assertNotEquals(decimalData, bigDecimalData);
    assertEquals(decimal, decimalData.getValue());
    assertEquals(decimal, decimalData.getObjectValue());
    assertEquals(doubleValue, decimalData.getDoubleValue(), 0.00001);
    assertEquals(integerValue, decimalData.getIntegerValue());
    assertEquals(decimalData, SerializationUtils.deserialize(SerializationUtils.serialize(decimalData)));
    assertTrue(decimalData.compareTo(bigDecimalData) < 0);
    assertFalse(decimalData.isEmpty());
  }

  /**
   * Test of cell data float
   */
  @Test
  void testCellDataFloat() {
    // Run
    CellData floatData = new CellData(floatValue);
    CellData anotherFloatData = new CellData(decimal.floatValue());
    CellData nullData = new CellData();

    // Assert
    assertEquals(floatData, anotherFloatData);
    assertEquals(floatValue, floatData.getValue());
    assertEquals(floatValue, floatData.getObjectValue());
    assertEquals(doubleValue, floatData.getDoubleValue(), 0.00001);
    assertEquals(integerValue, floatData.getIntegerValue());
    assertEquals(floatData, SerializationUtils.deserialize(SerializationUtils.serialize(floatData)));
    assertEquals(0, floatData.compareTo(anotherFloatData));
    assertTrue(floatData.compareTo(nullData) > 0);
    assertFalse(floatData.isEmpty());
  }

  /**
   * Test of cell data long
   */
  @Test
  void testCellDataLong() {
    // Run
    CellData longData = new CellData(longValue);
    CellData bigLongData = new CellData(bigDecimal.longValue());

    // Assert
    assertNotEquals(longData, bigLongData);
    assertEquals(longValue, longData.getValue());
    assertEquals(longValue, longData.getObjectValue());
    assertEquals(doubleValue, longData.getDoubleValue(), 0.00001);
    assertEquals(integerValue, longData.getIntegerValue());
    assertEquals(longData, SerializationUtils.deserialize(SerializationUtils.serialize(longData)));
    assertTrue(bigLongData.compareTo(longData) > 0);
    assertFalse(bigLongData.isEmpty());
  }

  /**
   * Test of cell data double
   */
  @Test
  void testCellDataDouble() {
    // Run
    CellData doubleData = new CellData(doubleValue);
    CellData bigDoubleData = new CellData(bigDecimal.doubleValue());

    // Assert
    assertNotEquals(doubleData, bigDoubleData);
    assertEquals(doubleValue, doubleData.getValue());
    assertEquals(doubleValue, doubleData.getObjectValue());
    assertEquals(doubleValue, doubleData.getDoubleValue(), 0.00001);
    assertEquals(integerValue, doubleData.getIntegerValue());
    assertEquals(doubleData, SerializationUtils.deserialize(SerializationUtils.serialize(doubleData)));
    assertTrue(doubleData.compareTo(bigDoubleData) < 0);
    assertFalse(doubleData.isEmpty());
  }

  /**
   * Test of cell data integer
   */
  @Test
  void testCellDataInteger() {
    // Run
    CellData integerData = new CellData(integerValue);
    CellData bigIntegerData = new CellData(bigDecimal.intValue());
    CellData nullData = new CellData();

    // Assert
    assertNotEquals(integerData, bigIntegerData);
    assertEquals(integerValue, integerData.getValue());
    assertEquals(integerValue, integerData.getObjectValue());
    assertEquals(doubleValue, integerData.getDoubleValue(), 0.00001);
    assertEquals(integerValue, integerData.getIntegerValue());
    assertEquals(integerData, SerializationUtils.deserialize(SerializationUtils.serialize(integerData)));
    assertTrue(bigIntegerData.compareTo(integerData) > 0);
    assertTrue(nullData.compareTo(integerData) < 0);
    assertFalse(bigIntegerData.isEmpty());
    assertFalse(bigIntegerData.compareTo(new CellData(textValue)) > 0);
  }

  /**
   * Test of cell data string
   */
  @Test
  void testCellDataString() {
    // Run
    CellData textData = new CellData(textValue);
    CellData anotherTextData = new CellData(anotherTextValue);

    // Assert
    assertNotEquals(textData, anotherTextData);
    assertEquals(textValue, textData.getValue());
    assertEquals(textValue, textData.getObjectValue());
    assertEquals(textValue, textData.getStringValue());
    assertNull(textData.getDoubleValue());
    assertNull(textData.getIntegerValue());
    assertEquals(textData, SerializationUtils.deserialize(SerializationUtils.serialize(textData)));
    assertTrue(textData.compareTo(anotherTextData) > 0);
    assertFalse(textData.isEmpty());
  }

  /**
   * Test of cell data string
   */
  @Test
  void testCellDataJson() {
    // Run
    CellData jsonData = new CellData(jsonValue);
    CellData anotherJsonData = new CellData(anotherJsonValue);

    // Assert
    assertNotEquals(jsonData, anotherJsonData);
    assertEquals(jsonValue, jsonData.getValue());
    assertEquals(jsonValue, jsonData.getObjectValue());
    assertEquals(jsonValue.toString(), jsonData.getStringValue());
    assertNull(jsonData.getDoubleValue());
    assertSame(0, jsonData.getIntegerValue());
    assertEquals(0, jsonData.compareTo((CellData) SerializationUtils.deserialize(SerializationUtils.serialize(jsonData))));
    assertEquals(0, anotherJsonData.compareTo((CellData) SerializationUtils.deserialize(SerializationUtils.serialize(anotherJsonData))));
    assertTrue(jsonData.compareTo(anotherJsonData) < 0);
    assertFalse(jsonData.isEmpty());
  }

  /**
   * Test of cell data date
   */
  @Test
  void testCellDataDate() {
    // Run
    CellData dateData = new CellData(dateValue);
    CellData bigDateData = new CellData(bigDateValue);
    CellData dateTextData = new CellData(DateUtil.jsonDate(dateValue));
    CellData anotherDateTextData = new CellData(DateUtil.dat2WebTimestamp(dateValue));

    // Assert
    assertEquals(dateData, dateTextData);
    assertEquals(DateUtil.jsonDate(dateValue), dateData.getValue());
    assertEquals(dateValue, dateData.getObjectValue());
    assertEquals(DateUtil.dat2WebTimestamp(dateValue), dateData.getStringValue());
    assertEquals(dateValue, dateData.getDateValue());
    assertNull(dateData.getDoubleValue());
    assertNull(dateData.getIntegerValue());
    assertEquals(dateData, SerializationUtils.deserialize(SerializationUtils.serialize(dateData)));
    assertEquals(dateTextData, SerializationUtils.deserialize(SerializationUtils.serialize(dateTextData)));

    assertEquals(DateUtil.jsonDate(dateValue), dateTextData.getValue());
    assertEquals(dateValue, dateTextData.getObjectValue());
    assertEquals(DateUtil.dat2WebTimestamp(dateValue), dateTextData.getStringValue());
    assertEquals(dateValue, dateTextData.getDateValue());
    assertEquals(dateValue, anotherDateTextData.getDateValue());
    assertNull(dateTextData.getDoubleValue());
    assertNull(dateTextData.getIntegerValue());

    assertTrue(dateData.compareTo(bigDateData) < 0);
    assertFalse(dateData.isEmpty());
  }

  /**
   * Test of cell data date
   */
  @Test
  void testCellDataCellData() {
    // Run
    CellData dateData = new CellData(dateValue);
    CellData dateDataCopy = new CellData(dateData);

    // Assert
    assertEquals(dateData, dateDataCopy);
    assertEquals(DateUtil.jsonDate(dateValue), dateDataCopy.getValue());
    assertEquals(dateValue, dateDataCopy.getObjectValue());
    assertEquals(DateUtil.dat2WebTimestamp(dateValue), dateDataCopy.getStringValue());
    assertEquals(dateValue, dateDataCopy.getDateValue());
    assertNull(dateDataCopy.getDoubleValue());
    assertNull(dateDataCopy.getIntegerValue());
    assertEquals(dateDataCopy, SerializationUtils.deserialize(SerializationUtils.serialize(dateDataCopy)));
    assertEquals(0, dateData.compareTo(dateDataCopy));
  }

  /**
   * Test of cell data integer
   */
  @Test
  void testCellDataIntegerTransform() {
    // Run
    CellData integerData = new CellData(integerValue);
    integerData.setSendStringValue(true);
    integerData.setStringValue(integerValue.toString());

    // Assert
    assertEquals(integerValue.toString(), integerData.getValue());
    assertEquals(integerValue, integerData.getObjectValue());
    assertEquals(doubleValue, integerData.getDoubleValue(), 0.00001);
    assertEquals(integerValue, integerData.getIntegerValue());
    assertEquals(integerData, SerializationUtils.deserialize(SerializationUtils.serialize(integerData)));
    assertFalse(integerData.isEmpty());
  }

  /**
   * Test of cell data double
   *
   * @throws Exception Test error
   */
  @Test
  void testCellDataObject() throws Exception {
    // Run
    Column column = Column.builder()
            .name("campo1")
            .charLength(20)
            .build();
    CellData columnData = new CellData(column);
    CellData anotherColumnData = columnData.copy();

    // Assert
    assertEquals(columnData, anotherColumnData);
    assertSame(column, columnData.getValue());
    assertSame(column, columnData.getObjectValue());
    assertNull(columnData.getDoubleValue());
    assertNull(columnData.getIntegerValue());
    assertEquals(0, columnData.compareTo((CellData) SerializationUtils.deserialize(SerializationUtils.serialize(columnData))));
    assertEquals(0, columnData.compareTo(anotherColumnData));
    assertFalse(columnData.isEmpty());
  }

  @Test
  void objectValueIsConvertedToTextOnlyWhenTheTextIsRead() {
    // Prepare
    CountingValue value = new CountingValue(" counted ");

    // Run
    CellData cell = new CellData(value);
    CellData copy = cell.copy();

    // Assert
    assertEquals(0, value.calls);
    assertSame(value, cell.getValue());
    assertSame(value, copy.getObjectValue());
    assertEquals("counted", cell.getStringValue());
    assertEquals("counted", copy.getStringValue());
    assertFalse(cell.isEmpty());
  }

  @Test
  void objectValueKeepsItsTextWhenItsTypeIsChanged() {
    // Run
    CellData cell = new CellData(Thread.State.RUNNABLE).setType(CellDataType.STRING);

    // Assert
    assertEquals("RUNNABLE", cell.getStringValue());
    assertEquals("RUNNABLE", cell.getValue());
    assertFalse(cell.isEmpty());
  }

  private static final class CountingValue implements java.io.Serializable {
    private final String text;
    private int calls;

    private CountingValue(String text) {
      this.text = text;
    }

    @Override
    public String toString() {
      calls++;
      return text;
    }
  }

  @Test
  void aClobIsStoredAsItsText() throws Exception {
    Clob clob = mock(Clob.class);
    when(clob.length()).thenReturn(11L);
    when(clob.getSubString(1, 11)).thenReturn("a long text");
    CellData cell = new CellData(clob);

    assertEquals(CellDataType.STRING, cell.getType());
    assertEquals("a long text", cell.getValue());
  }

  @Test
  void aJsonCellLargerThan64KbSurvivesSerialization() {
    // writeUTF stops at 65,535 bytes: a session holding a larger JSON could not be saved (#1016)
    ObjectNode largeJson = JsonNodeFactory.instance.objectNode().put("rows", "x".repeat(70_000));
    CellData largeData = new CellData(largeJson);

    CellData restored = (CellData) SerializationUtils.deserialize(SerializationUtils.serialize(largeData));

    assertEquals(CellDataType.JSON, restored.getType());
    assertEquals(largeJson, restored.getObjectValue());
  }

  @Test
  void aJsonCellSerializedBeforeTheLargeJsonFixIsStillRead() {
    // A JSON cell {"criterion":"legacy"} as stored in a session before #1016 (written with writeUTF)
    String legacySession = "rO0ABXNyACBjb20uYWxtaXMuYXdlLm1vZGVsLmR0by5DZWxsRGF0YT5aS4ExteZzAwAFWgAJcHJpbnRhYmxlWgAPc2VuZFN0"
      + "cmluZ1ZhbHVlTAALb2JqZWN0VmFsdWV0ABJMamF2YS9sYW5nL09iamVjdDtMAAtzdHJpbmdWYWx1ZXQAEkxqYXZhL2xhbmcvU3RyaW5nO0wABHR5"
      + "cGV0ACdMY29tL2FsbWlzL2F3ZS9tb2RlbC90eXBlL0NlbGxEYXRhVHlwZTt4cHcCAQB0ABZ7ImNyaXRlcmlvbiI6ImxlZ2FjeSJ9fnIAJWNvbS5h"
      + "bG1pcy5hd2UubW9kZWwudHlwZS5DZWxsRGF0YVR5cGUAAAAAAAAAABIAAHhyAA5qYXZhLmxhbmcuRW51bQAAAAAAAAAAEgAAeHB0AARKU09Odxg"
      + "AFnsiY3JpdGVyaW9uIjoibGVnYWN5In14";

    CellData restored = (CellData) SerializationUtils.deserialize(Base64.getDecoder().decode(legacySession));

    assertEquals(CellDataType.JSON, restored.getType());
    assertEquals(JsonNodeFactory.instance.objectNode().put("criterion", "legacy"), restored.getObjectValue());
  }
}
