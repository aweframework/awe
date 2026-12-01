package com.almis.awe.model.entities.screen.component.grid;

import com.thoughtworks.xstream.XStream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Attributes initial-hidden and locked of a grid column (issue #1017): they are read from the XML and reach the clients.
 */
class ColumnInitialHiddenLockedTest {

  private static XStream xStreamMarshaller;

  @BeforeAll
  static void beforeAll() {
    xStreamMarshaller = new XStream();
    xStreamMarshaller.autodetectAnnotations(true);
    xStreamMarshaller.processAnnotations(Column.class);
    xStreamMarshaller.allowTypesByWildcard(new String[]{"com.almis.awe.model.entities.**"});
    xStreamMarshaller.aliasSystemAttribute(null, "class");
  }

  private JsonNode toJson(String attributes) {
    Column column = (Column) xStreamMarshaller.fromXML("<column name=\"code\" label=\"CODE\" " + attributes + "/>");
    return JsonMapper.builder().build().valueToTree(column);
  }

  @Test
  @DisplayName("initial-hidden and locked are read from the XML and reach the JSON model")
  void attributesReachTheClients() {
    JsonNode json = toJson("initial-hidden=\"true\" locked=\"true\"");

    assertTrue(json.get("initialHidden").asBoolean());
    assertTrue(json.get("locked").asBoolean());
  }

  @Test
  @DisplayName("A column without the attributes is neither initially hidden nor locked")
  void attributesDefaultToFalse() {
    JsonNode json = toJson("");

    assertFalse(json.get("initialHidden").asBoolean());
    assertFalse(json.get("locked").asBoolean());
  }
}
