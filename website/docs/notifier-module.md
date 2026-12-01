---
id: notifier
title: Notifier Module
sidebar_label: Notifier Module
---

The notifier module allows your users to subscribe to notifications in your application.

## Steps to use it

To use this module, the following steps are necessary:

- Add **awe notifier dependencies** to pom.xml descriptor.

```xml
<dependencies>
...
  <dependency>
    <groupId>com.almis.awe</groupId>
    <artifactId>awe-notifier-spring-boot-starter</artifactId>
  </dependency>
...
</dependencies>
```

- Add the notifier screens into your `private.xml` file:

```xml
<option name="user-settings" screen="user-settings" invisible="true"/>
<option name="notifier" label="MENU_NOTIFIER" icon="flash">
  <option name="subscriptions" screen="subscriptions" label="MENU_NOTIFIER_SUBSCRIPTIONS" icon="ticket" />
  <option name="notifications" screen="notifications" label="MENU_NOTIFIER_NOTIFICATIONS" icon="bell" />
</option>
```

The **notifications** screen searches and filters the notifications of the user (unread, type and topic) from the toolbar of its grid, marks the selected ones as read or unread, and has **Mark all as read** (permission `self.update`) in its header. The **subscriptions** screen lists the topics with a search and an All / Active / Inactive filter, and creates and edits a subscription in **one side panel** (its name opens it): there are no `new-subscription` or `update-subscription` screens, so do not add them to your menu.

- Include the notifier tool into the `home_navbar.xml` file:

```xml
<tag type="ul" style="nav navbar-nav pull-right right-navbar-nav">
  ...
  <include target-screen="notification-panel" target-source="notification-panel"/>
  ...
</tag>
...
<info id="ButUsrAct" icon="user" initial-load="query" target-action="connectedUser">
  ...
  <include target-screen="notification-panel" target-source="user-settings"/>
  ...
</info>
```

The bell takes an optional `unit-display` attribute, `count` (default: the number of unread notifications, `99+` above 99) or `dot` (a small dot while there is anything unread). Set it on the `notification-bell` info of your own `notification-panel` screen. The React client implements it; the AngularJS client ignores it. See [Info attributes](api/info.md#info-attributes).

- Configure property value to add `awe-notifier` to module list.

```properties
awe.application.module-list = APP, ..., awe-notifier, ..., awe
```

- Give the profiles that manage the subscriptions the `subscriptions.*` permissions (only the administrator profile has them); the notifications of a user need no permission. See [Permissions](security/permissions.md#catalog-resources).

- If you are using `flyway`, add the notifier tables into the migration module:

```properties
awe.database.migration-modules=AWE,...,NOTIFIER,...
```

- Finally, add the `from` name and email properties to set the notification email sender:

```properties
awe.notifier.from-name=Notifier
awe.notifier.from-email=notifier-sender@test.com
```