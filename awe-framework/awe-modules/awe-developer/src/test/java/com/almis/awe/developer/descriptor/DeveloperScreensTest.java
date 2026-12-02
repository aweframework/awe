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

  private static Element window(String label) throws Exception {
    return elements(module("screen/local-manager.xml"), "window").stream()
      .filter(element -> label.equals(element.getAttribute("label"))).findFirst()
      .orElseThrow(() -> new AssertionError(label + " not found"));
  }

  private static Element editor() throws Exception {
    return byId("CrdTraLit", "card");
  }

  private static List<String> ids(Element parent, String... tags) {
    NodeList nodes = parent.getElementsByTagName("*");
    List<String> ids = new ArrayList<>();
    for (int i = 0; i < nodes.getLength(); i++) {
      Element element = (Element) nodes.item(i);
      if (List.of(tags).contains(element.getTagName()) && !element.getAttribute("id").isEmpty()) {
        ids.add(element.getAttribute("id"));
      }
    }
    return ids;
  }

  private static boolean hasStyle(Element element, String style) {
    return List.of(element.getAttribute("style").split("\s+")).contains(style);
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

  @Test
  @DisplayName("The editor is a card whose header actions hold the format switch, then one From / Swap / To / Translate row")
  void editorHasOneTranslateRow() throws Exception {
    Element editor = editor();
    assertThat(editor.getElementsByTagName("tab").getLength()).as("no tabs in the editor").isZero();
    assertThat(hasStyle(editor, "awe-card-panel")).as("window-header look").isTrue();
    Element format = byId("FormatSelector", "criteria");
    assertThat(format.getAttribute("component")).isEqualTo("button-radio");
    assertThat(hasStyle((Element) format.getParentNode(), "awe-card-header-actions")).isTrue();
    assertThat(((Element) format.getParentNode().getParentNode()).getAttribute("id")).isEqualTo("CrdTraLit");
    assertThat(ids(editor, "criteria", "button")).containsSubsequence("FormatSelector", "CrtLitLanFro", "ButSwtLng",
      "CrtLitLanTo", "ButTraTxt", "ButTraMrk", "litTxt", "litMrk", "ButLitSav");
  }

  @Test
  @DisplayName("From, swap, To and Translate are the children of one compact row (awe-field-row), not grid columns")
  void selectsRowIsCompact() throws Exception {
    for (String id : List.of("CrtLitLanFro", "CrtLitLanTo")) {
      Element select = byId(id, "criteria");
      assertThat(hasStyle((Element) select.getParentNode(), "awe-field-row")).as(id).isTrue();
      assertThat(select.getAttribute("style")).as(id).doesNotContain("col-");
    }
    for (String id : List.of("ButSwtLng", "ButTraTxt", "ButTraMrk")) {
      assertThat(hasStyle((Element) byId(id, "button").getParentNode(), "awe-field-row")).as(id).isTrue();
    }
  }

  @Test
  @DisplayName("The title of the editor card is a query of the selected translation, reloaded when the selection changes")
  void editorTitleFollowsTheSelection() throws Exception {
    Element editor = editor();
    assertThat(editor.getAttribute("initial-load")).isEqualTo("query");
    assertThat(editor.getAttribute("target-action")).isEqualTo("GetTraTit");
    assertThat(editor.getAttribute("title")).isEmpty();
    long reloads = elements(module("screen/local-manager.xml"), "dependency-action").stream()
      .filter(action -> "CrdTraLit".equals(action.getAttribute("target")) && "filter".equals(action.getAttribute("type"))).count();
    assertThat(reloads).isPositive();
    assertThat(elements(module("global/Queries.xml"), "query")).extracting(q -> q.getAttribute("id")).contains("GetTraTit");
  }

  @Test
  @DisplayName("Save is in the actions of the card, at the end of its body")
  void saveIsInTheCardActions() throws Exception {
    Element actions = (Element) byId("ButLitSav", "button").getParentNode();
    assertThat(hasStyle(actions, "awe-card-actions")).isTrue();
    assertThat(hasStyle(actions, "awe-card-actions-end")).isTrue();
    assertThat(((Element) actions.getParentNode()).getAttribute("id")).isEqualTo("CrdTraLit");
  }

  @Test
  @DisplayName("The editor takes five shares against four of the translations, enough for three languages in both engines;"
    + " the grid still expands (a grid that does not expand is cut to its header in both engines)")
  void editorTakesMostOfTheHeight() throws Exception {
    assertThat(hasStyle(window("TITLE_TRANSLATIONS"), "expand-4x")).isTrue();
    assertThat(hasStyle(byId("GrdTraLit", "grid"), "expand")).isTrue();
    assertThat(hasStyle(editor(), "expand-5x")).isTrue();
  }

  @Test
  @DisplayName("The translations grid spends its height on rows, with a language chip instead of a flag")
  void translationsGridShowsOnlyRows() throws Exception {
    Element translations = byId("GrdTraLit", "grid");
    assertThat(translations.getAttribute("show-toolbar")).isEqualTo("false");
    List<String> names = new ArrayList<>();
    NodeList columns = translations.getElementsByTagName("column");
    for (int i = 0; i < columns.getLength(); i++) {
      Element column = (Element) columns.item(i);
      names.add(column.getAttribute("name"));
      assertThat(column.getAttribute("component")).as(column.getAttribute("name")).isNotEqualTo("image");
      if ("lite".equals(column.getAttribute("name"))) {
        assertThat(column.getAttribute("width")).isEqualTo("*");
      }
      if ("LanCod".equals(column.getAttribute("name"))) {
        assertThat(column.getAttribute("status-field")).isEqualTo("LanTon");
      }
    }
    assertThat(names).contains("idio", "LanCod", "LanTon", "LanTxt", "lite").doesNotContain("LanImg");
  }

  @Test
  @DisplayName("Both texts expand in a vertical expandible of the card, so the editor takes the height left above Save")
  void textsFillTheCard() throws Exception {
    assertThat(hasStyle(editor(), "expand")).isTrue();
    for (String id : List.of("litTxt", "litMrk")) {
      Element text = byId(id, "criteria");
      assertThat(hasStyle(text, "expand")).as("%s expands", id).isTrue();
      Element body = (Element) text.getParentNode();
      assertThat(hasStyle(body, "expand")).as("%s body expands", id).isTrue();
      assertThat(hasStyle(body, "expandible-vertical")).as("%s body is vertical", id).isTrue();
      assertThat(hasStyle(body, "row")).as("%s is not in the row of the selects", id).isFalse();
    }
  }

  @Test
  @DisplayName("The folder status is the first row of the center content, under the title, not in the header buttons")
  void folderStatusIsUnderTheTitle() throws Exception {
    Element status = (Element) byId("CrtPth", "criteria").getParentNode();
    Element parent = (Element) status.getParentNode();
    assertThat(parent.getAttribute("source")).isEqualTo("center");
    Element first = null;
    for (int i = 0; i < parent.getChildNodes().getLength() && first == null; i++) {
      if (parent.getChildNodes().item(i) instanceof Element element) {
        first = element;
      }
    }
    assertThat(first).isNotNull();
    assertThat(first.getAttribute("style")).contains("awe-status-line");
    assertThat(first.getAttribute("id")).isEqualTo(status.getAttribute("id"));
    assertThat(((Element) byId("ButPthChg", "button").getParentNode()).getAttribute("style")).contains("awe-status-line");
  }

  @Test
  @DisplayName("Selecting another literal unselects the translations and clears both editors, so Save cannot write a stale text")
  void changingTheLiteralClearsTheEditor() throws Exception {
    Element flag = byId("FlgStoLit", "criteria");
    NodeList dependencies = flag.getElementsByTagName("dependency");
    boolean found = false;
    for (int i = 0; i < dependencies.getLength(); i++) {
      Element dependency = (Element) dependencies.item(i);
      List<String> triggers = new ArrayList<>();
      NodeList elements = dependency.getElementsByTagName("dependency-element");
      for (int j = 0; j < elements.getLength(); j++) {
        Element element = (Element) elements.item(j);
        triggers.add(element.getAttribute("id") + ":" + element.getAttribute("event"));
      }
      List<String> actions = new ArrayList<>();
      NodeList nodes = dependency.getElementsByTagName("dependency-action");
      for (int j = 0; j < nodes.getLength(); j++) {
        Element action = (Element) nodes.item(j);
        actions.add(action.getAttribute("type") + ":" + action.getAttribute("target"));
      }
      if (triggers.contains("GrdStrLit:select-row") && actions.contains("unselect-all-rows:GrdTraLit")) {
        found = true;
        assertThat(actions).contains("reset:litTxt", "reset:litMrk");
      }
    }
    assertThat(found).as("literal change dependency").isTrue();
  }

  @Test
  @DisplayName("Save reloads the selected translation after the maintain, so both formats show the saved value")
  void saveReloadsTheEditors() throws Exception {
    NodeList nodes = byId("ButLitSav", "button").getElementsByTagName("button-action");
    List<String> actions = new ArrayList<>();
    for (int i = 0; i < nodes.getLength(); i++) {
      Element action = (Element) nodes.item(i);
      actions.add(action.getAttribute("target-action"));
    }
    assertThat(actions).containsExactly("LitSav", "GetSelectedLocale");
  }
}
