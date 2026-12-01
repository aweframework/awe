---
id: notifier
title: Módulo de notificaciones
sidebar_label: Módulo de notificaciones
---

El módulo de notificación permite a tus usuarios suscribirse a las notificaciones en tu aplicación.

## Pasos para utilizarlo {#steps-to-use-it}

Para utilizar este módulo, se necesitan los siguientes pasos:

- Añade **las dependencias del módulo notificador de awe** al descriptor pom.xml.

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

- Agregue las pantallas de notificación en su archivo `private.xml`:

```xml
<option name="user-settings" screen="user-settings" invisible="true"/>
<option name="notifier" label="MENU_NOTIFIER" icon="flash">
  <option name="subscriptions" screen="subscriptions" label="MENU_NOTIFIER_SUBSCRIPTIONS" icon="ticket" />
  <option name="notifications" screen="notifications" label="MENU_NOTIFIER_NOTIFICATIONS" icon="bell" />
</option>
```

La pantalla de **notificaciones** busca y filtra las notificaciones del usuario (no leídas, tipo y tema) desde la barra de herramientas de su tabla, marca las seleccionadas como leídas o no leídas, y tiene **Marcar todas como leídas** (permiso `self.update`) en su cabecera. La pantalla de **suscripciones** lista los temas con una búsqueda y un filtro Todas / Activas / Inactivas, y crea y edita una suscripción en **un único panel lateral** (su nombre lo abre): ya no existen las pantallas `new-subscription` ni `update-subscription`, así que no las añada a su menú.

- Incluya la herramienta de notificación en el archivo `home_navbar.xml`:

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

La campana admite un atributo opcional `unit-display`, `count` (por defecto: el número de notificaciones no leídas, `99+` por encima de 99) o `dot` (un punto pequeño mientras haya algo sin leer). Póngalo en el info `notification-bell` de su propia pantalla `notification-panel`. El cliente React lo implementa; el cliente AngularJS lo ignora. Vea [Atributos de info](api/info.md#info-attributes).

- Configure el valor de la propiedad para añadir `awe-notifier` a la lista de módulos.

```properties
awe.application.module-list = APP, ..., awe-notifier, ..., awe
```

- Dé a los perfiles que gestionan las suscripciones los permisos `subscriptions.*` (solo los tiene el perfil de administrador); las notificaciones de un usuario no necesitan ningún permiso. Consulte [Permisos](security/permissions.md#catalog-resources).

- Si utiliza `flyway`, añada las tablas del notificador al módulo de migración:

```properties
awe.database.migration-modules=AWE,...,NOTIFIER,...
```

- Por último, añada las propiedades de nombre y correo del remitente (`from`) para establecer el remitente del correo de notificaciones:

```properties
awe.notifier.from-name=Notifier
awe.notifier.from-email=notifier-sender@test.com
```