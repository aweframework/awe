package com.almis.awe.notifier.descriptor;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static com.almis.awe.notifier.descriptor.NotifierDescriptors.MODULE;
import static com.almis.awe.notifier.descriptor.NotifierDescriptors.elements;
import static com.almis.awe.notifier.descriptor.NotifierDescriptors.module;
import static com.almis.awe.notifier.descriptor.NotifierDescriptors.screens;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The notifier screens (#1013): notifications and subscriptions with a toolbar and a row menu, one side panel for the
 * subscription, no window of criteria and no new / update screens
 */
@DisplayName("Notifier screens")
class NotifierScreensTest {

  private static Element byId(String screen, String id, String... tags) throws Exception {
    return elements(module("screen/" + screen + ".xml"), tags).stream()
      .filter(element -> id.equals(element.getAttribute("id"))).findFirst()
      .orElseThrow(() -> new AssertionError(id + " not found in " + screen));
  }

  private static List<String> attributes(String screen, String tag, String attribute) throws Exception {
    return elements(module("screen/" + screen + ".xml"), tag).stream().map(element -> element.getAttribute(attribute)).toList();
  }

  private static String read(String file) throws Exception {
    try (InputStream stream = NotifierScreensTest.class.getClassLoader().getResourceAsStream(MODULE + file)) {
      assertThat(stream).as(file).isNotNull();
      return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
    }
  }

  @Test
  @DisplayName("Every component id is unique in its screen: two components with one id collide as request parameters")
  void componentIdsAreUnique() throws Exception {
    for (String screen : screens()) {
      List<String> ids = elements(module("screen/" + screen + ".xml"), "*").stream()
        .filter(element -> !element.getTagName().startsWith("dependency") && !"button-action".equals(element.getTagName()))
        .map(element -> element.getAttribute("id")).filter(id -> !id.isBlank()).toList();
      assertThat(ids).as("ids of %s", screen).doesNotHaveDuplicates();
    }
  }

  @Test
  @DisplayName("The new and update subscription screens are gone, and no screen opens them")
  void removedScreensAreGone() throws Exception {
    assertThat(screens()).doesNotContain("new-subscription", "update-subscription")
      .contains("notifications", "subscriptions", "notification-panel", "notification-settings", "user-settings");
    for (String screen : screens()) {
      for (Element action : elements(module("screen/" + screen + ".xml"), "button-action")) {
        assertThat(action.getAttribute("target")).as("target of an action of %s", screen)
          .isNotIn("new-subscription", "update-subscription");
      }
    }
  }

  @Test
  @DisplayName("The notifications screen filters in the toolbar of its grid: no window of criteria")
  void notificationsFilterInTheToolbar() throws Exception {
    assertThat(elements(module("screen/notifications.xml"), "window")).extracting(window -> window.getAttribute("label"))
      .doesNotContain("SCREEN_TEXT_CRITERIA");
    Element grid = byId("notifications", "notification-list", "grid");
    assertThat(elements(module("screen/notifications.xml"), "search")).hasSize(1);
    assertThat(attributes("notifications", "quick-filter", "id")).containsExactlyInAnyOrder("unread", "type", "subscription");
    assertThat(grid.getAttribute("empty-title")).isNotBlank();
  }

  @Test
  @DisplayName("Mark all as read is the primary action of the header and launches its own maintain")
  void markAllAsRead() throws Exception {
    Element button = byId("notifications", "button-mark-all-read", "button");
    assertThat(button.getAttribute("style")).contains("btn-primary");
    assertThat(button.getAttribute("permission")).isEqualTo("self.update");
    assertThat(attributes("notifications", "button-action", "target-action")).contains("mark-all-notifications-read");
    Element target = elements(module("global/Maintain.xml"), "target").stream()
      .filter(candidate -> "mark-all-notifications-read".equals(candidate.getAttribute("name"))).findFirst().orElseThrow();
    assertThat(target.getAttribute("permission")).isEqualTo("self.update");
    assertThat(read("global/Services.xml")).contains("id=\"mark-all-notifications-read\"");
  }

  @Test
  @DisplayName("The ids of the unread notifications that mark all reads are a server-only query of the user, with every topic of the list")
  void markAllReadsTheUserUnreadIds() throws Exception {
    Element query = elements(module("global/Queries.xml"), "query").stream()
      .filter(candidate -> "user-unread-notification-ids".equals(candidate.getAttribute("id"))).findFirst().orElseThrow();
    assertThat(query.getAttribute("server-only")).isEqualTo("true");
    assertThat(((Element) query.getElementsByTagName("variable").item(0)).getAttribute("session")).isEqualTo("user");
    // email-only topics count: the query does not ask for the web flag of the subscription
    for (int i = 0; i < query.getElementsByTagName("filter").getLength(); i++) {
      assertThat(((Element) query.getElementsByTagName("filter").item(i)).getAttribute("left-field")).isNotEqualTo("SubNot");
    }
  }

  @Test
  @DisplayName("The type filter starts with an All option with an empty value, so nothing is shown as selected while it is not filtered")
  void typeFilterStartsWithAll() throws Exception {
    String group = elements(module("global/Queries.xml"), "query").stream()
      .filter(query -> "notification-type-options".equals(query.getAttribute("id"))).findFirst().orElseThrow().getAttribute("enumerated");
    Element first = (Element) elements(module("global/Enumerated.xml"), "group").stream()
      .filter(candidate -> group.equals(candidate.getAttribute("id"))).findFirst().orElseThrow().getElementsByTagName("option").item(0);
    assertThat(first.getAttribute("value")).isEmpty();
    assertThat(first.getAttribute("label")).isEqualTo("SCREEN_TEXT_NOTIFICATION_FILTER_ALL");
    // The label group that translates the type of a notification has no All option
    assertThat(group).isNotEqualTo("notification-label");
  }

  @Test
  @DisplayName("The subscription is one side panel, opened to create or to edit")
  void subscriptionSidePanel() throws Exception {
    assertThat(elements(module("screen/subscriptions.xml"), "side-panel")).extracting(panel -> panel.getAttribute("id"))
      .containsExactly("PnlSub");
    assertThat(elements(module("screen/subscriptions.xml"), "criteria").stream().map(criteria -> criteria.getAttribute("id")))
      .contains("acronym", "name", "description", "active");
    assertThat(attributes("subscriptions", "button-action", "target-action"))
      .contains("check-subscription", "new-subscription", "update-subscription", "delete-subscriptions");
    assertThat(attributes("subscriptions", "button-action", "target")).contains("PnlSub");
  }

  @Test
  @DisplayName("The button that opens the panel to create declares the create permission")
  void newSubscriptionDeclaresItsPermission() throws Exception {
    assertThat(byId("subscriptions", "ButNew", "button").getAttribute("permission")).isEqualTo("subscriptions.create");
  }

  @Test
  @DisplayName("Deleting a subscription asks for a confirmation before the maintain")
  void deleteAsksConfirmation() throws Exception {
    Element delete = byId("subscriptions", "CtxSubDel", "context-button");
    List<String> types = new java.util.ArrayList<>();
    for (int i = 0; i < delete.getElementsByTagName("button-action").getLength(); i++) {
      types.add(((Element) delete.getElementsByTagName("button-action").item(i)).getAttribute("type"));
    }
    assertThat(types).contains("confirm", "server");
    assertThat(types.indexOf("confirm")).isLessThan(types.indexOf("server"));
    assertThat(delete.getAttribute("permission")).isEqualTo("subscriptions.delete");
  }

  @Test
  @DisplayName("The subscription grid has its search and its active quick filter")
  void subscriptionGridToolbar() throws Exception {
    assertThat(elements(module("screen/subscriptions.xml"), "search")).hasSize(1);
    assertThat(attributes("subscriptions", "quick-filter", "id")).containsExactly("CrtSubAct");
  }

  @Test
  @DisplayName("The settings notifications are labelled Web / Email toggle buttons saved at once")
  void settingsToggles() throws Exception {
    assertThat(attributes("notification-settings", "button-action", "target-action"))
      .contains("toggle-web-subscription", "toggle-email-subscription");
    assertThat(read("screen/notification-settings.xml")).doesNotContain("list-group", "fa-bell", "fa-envelope");
  }

  @Test
  @DisplayName("The bell announces its unread count and can show it as a dot")
  void bellIsAccessible() throws Exception {
    Element bell = byId("notification-panel", "notification-bell", "info");
    assertThat(bell.getAttribute("icon")).isEqualTo("lucide:bell");
    assertThat(bell.getAttribute("title")).isNotBlank();
    assertThat(bell.getAttribute("unit-display")).isEqualTo("count");
    assertThat(read("screen/notification-panel.xml")).doesNotContain("pixel-admin", "fa-[icon]", "text-uppercase");
    assertThat(byId("notification-panel", "button-mark-all-read-bell", "button").getAttribute("permission")).isEqualTo("self.update");
  }
}
