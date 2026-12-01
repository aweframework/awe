package com.almis.awe.developer.descriptor;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static com.almis.awe.developer.descriptor.DeveloperDescriptors.MODULE;
import static com.almis.awe.developer.descriptor.DeveloperDescriptors.elements;
import static com.almis.awe.developer.descriptor.DeveloperDescriptors.module;
import static com.almis.awe.developer.descriptor.DeveloperDescriptors.screens;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The developer screen (#1014): one local-manager screen, with the new literal and the project folder in side panels
 */
@DisplayName("Developer screens")
class DeveloperScreensTest {

  private static final List<String> REMOVED = List.of("path-manager", "new-local");

  private static Element byId(String id, String... tags) throws Exception {
    return elements(module("screen/local-manager.xml"), tags).stream()
      .filter(element -> id.equals(element.getAttribute("id"))).findFirst()
      .orElseThrow(() -> new AssertionError(id + " not found"));
  }

  private static String read(String file) throws Exception {
    try (InputStream stream = DeveloperScreensTest.class.getClassLoader().getResourceAsStream(MODULE + file)) {
      assertThat(stream).as(file).isNotNull();
      return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
    }
  }

  @Test
  @DisplayName("The module has only the local-manager screen, and nothing names the removed ones")
  void removedScreensAreGone() throws Exception {
    assertThat(screens()).containsExactly("local-manager");
    for (String file : List.of("screen/local-manager.xml", "global/Maintain.xml", "global/Queries.xml", "global/Services.xml")) {
      for (String screen : REMOVED) {
        assertThat(read(file)).as("%s names %s", file, screen).doesNotContain("\"" + screen + "\"");
      }
    }
  }

  @Test
  @DisplayName("The new literal and the project folder are side panels opened from the screen")
  void sidePanelsExist() throws Exception {
    assertThat(elements(module("screen/local-manager.xml"), "side-panel")).extracting(panel -> panel.getAttribute("id"))
      .containsExactlyInAnyOrder("PnlLit", "PnlPth");
    assertThat(elements(module("screen/local-manager.xml"), "button-action").stream()
      .filter(action -> "dialog".equals(action.getAttribute("type"))).map(action -> action.getAttribute("target")).toList())
      .contains("PnlLit", "PnlPth");
  }

  @Test
  @DisplayName("Deleting a literal asks for a confirmation before the maintain")
  void deleteAsksConfirmation() throws Exception {
    Element delete = byId("CtxLitDel", "context-button");
    NodeList nodes = delete.getElementsByTagName("button-action");
    List<Element> actions = new ArrayList<>();
    for (int i = 0; i < nodes.getLength(); i++) {
      actions.add((Element) nodes.item(i));
    }
    assertThat(actions).extracting(action -> action.getAttribute("type")).startsWith("confirm", "server");
    assertThat(actions.get(1).getAttribute("target-action")).isEqualTo("LitDel");
    assertThat(byId(actions.get(0).getAttribute("target"), "message").getAttribute("message")).isNotBlank();
  }
}
