package com.almis.awe.notifier.descriptor;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static com.almis.awe.notifier.descriptor.NotifierDescriptors.elements;
import static com.almis.awe.notifier.descriptor.NotifierDescriptors.module;
import static com.almis.awe.notifier.descriptor.NotifierDescriptors.screens;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * A button that launches a maintain whose target requires a permission declares that same permission, so a user
 * without it does not get an enabled button that fails on click
 */
@DisplayName("Button permissions")
class ButtonPermissionTest {

  private static final Set<String> MAINTAIN_ACTIONS = Set.of("maintain", "maintain-silent");
  private static final String BELL_ROW = "notification-panel#notification-[value]";

  private static Map<String, String> targetPermissions() throws Exception {
    Map<String, String> permissions = new LinkedHashMap<>();
    for (Element target : elements(module("global/Maintain.xml"), "target")) {
      permissions.put(target.getAttribute("name"), target.getAttribute("permission"));
    }
    return permissions;
  }

  /**
   * Buttons ("screen#button") of the module screens that launch a maintain, with the permission it requires
   */
  static Map<String, String> requiredPermissions() throws Exception {
    Map<String, String> permissions = targetPermissions();
    Map<String, String> required = new LinkedHashMap<>();
    for (String screen : screens()) {
      for (Element button : elements(module("screen/" + screen + ".xml"), "button", "context-button")) {
        // The row of the bell is a notification that can be read: it stays visible, and its maintain checks the permission
        if (BELL_ROW.equals(screen + "#" + button.getAttribute("id"))) {
          continue;
        }
        NodeList children = button.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
          if (children.item(i) instanceof Element action && "button-action".equals(action.getTagName())
            && "server".equals(action.getAttribute("type")) && MAINTAIN_ACTIONS.contains(action.getAttribute("server-action"))) {
            String permission = permissions.get(action.getAttribute("target-action"));
            assertThat(permission).as("target %s of %s", action.getAttribute("target-action"), screen).isNotNull();
            if (!permission.isBlank()) {
              required.put(screen + "#" + button.getAttribute("id"), permission);
            }
          }
        }
      }
    }
    return required;
  }

  static Stream<String> buttonKeys() throws Exception {
    return requiredPermissions().keySet().stream();
  }

  @Test
  @DisplayName("The buttons that launch a maintain with a permission are checked")
  void checksTheMaintainButtons() throws Exception {
    assertThat(requiredPermissions().keySet()).contains("notifications#button-mark-all-read", "subscriptions#CtxSubDel", "subscriptions#ButSubPnlUpd");
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("buttonKeys")
  @DisplayName("A button declares the permission of its maintain")
  void buttonDeclaresThePermissionOfItsMaintain(String key) throws Exception {
    String[] parts = key.split("#");
    Element button = elements(module("screen/" + parts[0] + ".xml"), "button", "context-button").stream()
      .filter(candidate -> parts[1].equals(candidate.getAttribute("id")))
      .findFirst().orElseThrow();
    assertThat(button.getAttribute("permission")).as(key).isEqualTo(requiredPermissions().get(key));
  }
}
