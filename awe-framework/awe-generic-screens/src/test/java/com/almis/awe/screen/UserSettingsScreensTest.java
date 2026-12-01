package com.almis.awe.screen;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The Profile and Security tabs of the user settings (#1013), in both clients: cards with a title and a description, a help
 * on each field, Lucide icons and one save per card. Every id, target and validation of the screen is kept.
 */
@DisplayName("User settings screens")
class UserSettingsScreensTest {

  private static final String ANGULAR = "application/awe/screen/users/settings.xml";
  private static final String REACT = "application/awe-react/screen/notifications/settings.xml";
  private static final Set<String> FIELDS = Set.of("name", "email", "OldPas", "Pas", "RetPas");

  private Document load(String path) throws Exception {
    try (InputStream stream = getClass().getClassLoader().getResourceAsStream(path)) {
      assertThat(stream).as(path).isNotNull();
      DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
      factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
      return factory.newDocumentBuilder().parse(stream);
    }
  }

  private List<Element> elements(Document document, String tag) {
    NodeList nodes = document.getElementsByTagName(tag);
    List<Element> list = new ArrayList<>();
    for (int i = 0; i < nodes.getLength(); i++) {
      list.add((Element) nodes.item(i));
    }
    return list;
  }

  private List<String> ids(Document document, String tag) {
    return elements(document, tag).stream().map(element -> element.getAttribute("id")).toList();
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {ANGULAR, REACT})
  @DisplayName("Every id and target of the profile and security panels is kept")
  void keepsIdsAndTargets(String path) throws Exception {
    Document screen = load(path);
    assertThat(ids(screen, "criteria")).contains("name", "email", "OldPas", "Pas", "RetPas", "enable2fa", "totp-enabled");
    assertThat(ids(screen, "button")).contains("updateUserData", "updatePassword");
    assertThat(ids(screen, "tag-list")).contains("2fa-code-list");
    assertThat(ids(screen, "image")).contains("qr-code");
    assertThat(Stream.concat(elements(screen, "button-action").stream(), elements(screen, "dependency-action").stream())
      .map(action -> action.getAttribute("target-action")))
      .contains("updateUserData", "UsrUpdPwd", "update2faStatus", "generate2faSecret");
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {ANGULAR, REACT})
  @DisplayName("The avatar is uploaded and saved in both clients")
  void avatarInBothClients(String path) throws Exception {
    Document screen = load(path);
    assertThat(ids(screen, "criteria")).contains("CrtAvatar");
    assertThat(elements(screen, "button-action").stream().map(action -> action.getAttribute("target-action"))).contains("saveUserAvatar");
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {ANGULAR, REACT})
  @DisplayName("Each field has a help, and every icon is a Lucide one")
  void fieldsHaveHelpAndLucideIcons(String path) throws Exception {
    Document screen = load(path);
    for (Element criteria : elements(screen, "criteria")) {
      if (FIELDS.contains(criteria.getAttribute("id"))) {
        assertThat(criteria.getAttribute("help")).as("help of %s", criteria.getAttribute("id")).isNotBlank();
      }
    }
    for (Element element : elements(screen, "*")) {
      if (element.hasAttribute("icon")) {
        assertThat(element.getAttribute("icon")).as("icon of %s", element.getTagName()).startsWith("lucide:");
      }
    }
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {ANGULAR, REACT})
  @DisplayName("Profile and security are cards with a title: no divider rule")
  void cardsHaveATitle(String path) throws Exception {
    Document screen = load(path);
    assertThat(elements(screen, "window")).hasSizeGreaterThanOrEqualTo(4)
      .allSatisfy(window -> assertThat(window.getAttribute("label")).isNotBlank());
    assertThat(elements(screen, "tag").stream().map(tag -> tag.getAttribute("type"))).doesNotContain("hr");
  }
}
