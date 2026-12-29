---
id: grids
title: Grids
---

:::tip Pruébalo en vivo

Prueba el grid y el grid en árbol con controles en vivo en el [catálogo de componentes](../components/grid.mdx): los componentes reales de AWE, datos de ejemplo y el XML que los produce.

:::

Los *grids* son el componente principal de AWE para mostrar las listas de datos. Se definen con *grid* y *columns*:

* El **grid** es el contenedor de la lista de datos. Tiene la consulta a cargar y un conjunto de atributos para definir el comportamiento del grid.
* Cada **columna** contiene la fuente de los datos de la lista de datos, la etiqueta de la columna y otros atributos para administrar cada celda de columna.

También hay una etiqueta **group-header** que se utiliza para mostrar una cabecera de segundo nivel sobre un grupo de encabezados de columnas.

<img alt="Grid" src={require('@docusaurus/useBaseUrl').default('img/Grid.png')} />

## Esqueleto de XML {#xml-skeleton}

Para definir un **grid** o un **treegrid** en AWE debe seguir la siguiente estructura:

```xml
<grid id="[grid-identifier]" ...>
  <column ... ></column>
  ...
  <group-header ...>
    <column ...></column>
    ...
  </group-header>
  ...
  <button ... > ... </button>
  ...
  <context-button ...> ... </context button>
  ...
  <row-detail> ... </row-detail>
  ...
  <search ... />
  <quick-filter ... />
  <toolbar-criteria ... > ... </toolbar-criteria>
</grid>
```
## Estructura de grid {#grid-structure}

```xml
<grid id="[grid-id]" style="[grid-style]" 
      multiselect="[grid-is-multiselect]" checkbox-multiselect="[checkbox-multiselectable]" editable="[grid-is-editable]" send-operations="[grid-is-multioperation]" initial-load="[initial-load]" server-action="[server-action]" target-action="[target-action]" max="[elements-per-page] pagination-disabled="[pagination-disabled]"">
...
</grid>
```

### Atributos generales {#general-attributes}

| Atributo               | Uso             | Tipo    | Descripción                                                                                                                                     | Valores                                                                                                                                                    |
| ---------------------- | --------------- | ------- | ----------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------- |
| id                     | **Obligatorio** | String  | Grid identifier. Con fines de referencia                                                                                                        |                                                                                                                                                            |
| label                  | Opcional        | String  | Título de grid (sólo para imprimir)                                                                                                       | **Nota:** Puedes usar literales [i18n](i18n-internationalization.md)                                                                                 |
| style                  | Opcional        | String  | Clases CSS de Grid                                                                                                                              |                                                                                                                                                            |
| initial-load          | Opcional        | String  | Llamada de acción del servidor para cargar los datos del grid. Sólo soporta el valor de `query`                                      |                                                                                                                                                            |
| server-action          | Opcional        | String  | Llamada de acción del servidor                                                                                                                  | Ver [lista de acciones del servidor](actions.md#server-actions)                                                                                            |
| target-action          | Opcional        | String  | Destino para llamar al servidor                                                                                                                 |                                                                                                                                                            |
| max                    | Opcional        | Entero  | Número máximo de elementos a recuperar **por página**                                                                                           | `0` muestra todas las filas en una sola página, sin paginador. Por defecto: `30`                                                                           |
| pagination-disabled | Opcional        | Boolean | Deshabilitado el elemento de paginación del grid                                                                                        | **Nota:** Valor predeterminado `false`                                                                                                                     |
| pager-values      | Opcional        | String  | Activar paginador de grid. Establecer la lista de valores con el número de filas por página                                               | **Ejemplo:** `pager-value="5,25,50,100"`                                                                                                                   |
| load-all            | Opcional        | Boolean | Cargar todos los valores del grid y ordenar y paginar localmente                                                                        | **Nota:** El valor predeterminado es `false`                                                                                                               |
| send-all            | Opcional        | Boolean | Enviar todos los valores del grid al servidor en lugar de a los seleccionados. (Las seleccionadas se enviarán el parámetro `.selected`) | **Nota:** El valor predeterminado es `false`                                                                                                               |
| help                  | Opcional        | String  | Texto de ayuda para el grid                                                                                                               | **Nota:** Puedes usar literales [i18n](i18n-internationalization.md)                                                                                 |
| help-image        | Opcional        | String  | Imagen de ayuda para el grid                                                                                                              | Esta **debe** ser una ruta de imagen                                                                                                                       |
| icon-loading        | Opcional        | String  | Establecer el icono de carga                                                                                                                    | `skeleton`, `skeleton-dim`, `spinner`, `square`, `circles`, `carpet`, `dots`, `folding`, `squarebar`, `circlebar`, `cubes`, `icon`, `custom`, `none`. Por defecto: la propiedad [`awe.application.component.grid-icon-loading`](../properties#awe.application.component.grid-icon-loading) (`skeleton`). `skeleton` muestra filas de relleno con las columnas del grid en la primera carga y en cada recarga; indica otro valor para desactivarlo en este grid. `skeleton-dim` las muestra en la primera carga, y una recarga con filas visibles las mantiene, atenuadas y no clicables (`aria-busy="true"`), en lugar de sustituirlas; con cualquier otro icono el grid conserva su icono en la primera carga y en las recargas |
| row-numbers        | Opcional        | Boolean | Indica si se muestran los números de fila                                                                                                              | El valor predeterminado es `true`                                                                                                                     |
| row-height             | Opcional        | Entero  | Establece la altura de la fila en píxeles (mínima si hay columnas con varias líneas). Sin él, el motor AngularJS toma la altura de fila de la densidad (una línea de texto y el padding vertical de celda de la densidad) y la actualiza al cambiar la densidad                                                                                                                    |                                                                                                                                                            |
| validate-on-save       | Opcional        | Boolean | Establezca `false` para evitar validar la fila seleccionada al pulsar el botón `save`                                                                  | El valor predeterminado es `true`                                                                                                                     |
| empty-icon             | Opcional        | String  | Icono del [estado vacío](#empty-state) del grid                                                                                                        | El valor predeterminado es `inbox`. Consulte [iconos](icons.md)                                                                                       |
| empty-title            | Opcional        | String  | Título del [estado vacío](#empty-state) del grid                                                                                                       | **Nota:** Puede usar archivos [i18n](i18n-internationalization.md) (locales). Por defecto: un título traducido "No se han encontrado registros"      |
| empty-text             | Opcional        | String  | Texto del [estado vacío](#empty-state) del grid                                                                                                        | **Nota:** Puede usar archivos [i18n](i18n-internationalization.md) (locales). Por defecto: un texto explicativo traducido                             |
| empty-action           | Opcional        | String  | Identificador de un botón del grid que se ofrece en el [estado vacío](#empty-state)                                                                    | El estado vacío muestra un botón con la etiqueta y el icono de ese botón, que ejecuta sus acciones                                                    |
| show-toolbar            | Opcional        | Boolean | Muestra la [barra de herramientas](#toolbar) del grid, con el diálogo de columnas y el botón de maximizar                                              | Por defecto `true`. Use `false` para desactivarla (los [filtros rápidos](#quick-filters) del grid se siguen mostrando)                                                                                                      |
| show-columns-button     | Opcional        | Boolean | Muestra el botón de columnas de la [barra de herramientas](#toolbar). Si se oculta, se ignora la disposición de columnas que guardó el usuario (no se aplica ni se guarda) | Por defecto `true`. `show-toolbar="false"` también lo oculta |
| show-maximize-button    | Opcional        | Boolean | Muestra el botón de maximizar de la [barra de herramientas](#toolbar) | Por defecto `true`. `show-toolbar="false"` también lo oculta |
| send-when-hidden        | Opcional        | Boolean | Envía los valores del grid (sus columnas, sus valores seleccionados y sus filas seleccionadas) con las peticiones de la pantalla mientras el grid está oculto por una [dependencia](dependencies.md) `show`/`hide` sobre el grid. Con `false` un grid oculto no envía ninguno, así que dos grids de una pantalla que se muestran de uno en uno pueden usar los mismos nombres de columna (el visible es el que leen los destinos; los nombres de columna de un grid son únicos en el grid). Ambos motores | Por defecto `true` |
| toolbar-labels          | Opcional        | String  | Qué botones del final de la [barra de herramientas](#toolbar) muestran su etiqueta: `true` (todos), `false` (ninguno, solo el icono con la etiqueta como tooltip) o una lista separada por comas de `group-by`, `saved-searches`, `columns` y `maximize`. Vea [etiquetas de los botones](#toolbar-labels) | Por defecto: [`grid-toolbar-labels`](../properties.md#awe.application.component.grid-toolbar-labels) (`false`, solo icono) |
| columns-panel           | Opcional        | String  | Cómo muestra la [barra de herramientas](#toolbar) las columnas: un popover anclado al botón de columnas, un diálogo modal o un [panel lateral](side-panel.md) anclado al borde derecho | `popover`, `dialog` o `side-panel`. Por defecto: [`grid-columns-panel`](../properties.md#awe.application.component.grid-columns-panel) (`popover`) |
| move-rows               | Opcional        | Boolean | Añade una columna inicial con un asa para [mover las filas arrastrándolas](#drag-and-drop). No disponible en grids en árbol | El valor predeterminado es `false` |
| saved-searches          | Opcional        | Boolean | Muestra el menú [Búsquedas guardadas](#saved-searches) en la barra de herramientas: cada usuario guarda y aplica los filtros de columna, la ordenación, el filtro rápido y la búsqueda del grid | El valor predeterminado es `false` |

### Barra de herramientas {#toolbar}

Todos los grids muestran una barra de herramientas, tanto en el motor AngularJS como en el de React, con dos botones:

- **Columnas** abre un popover anclado al botón con la lista de columnas del grid. El usuario muestra u oculta cada
  columna y la sube o la baja (con las flechas o arrastrando su asa); la cabecera muestra cuántas columnas están
  visibles («N de M visibles»).
- **Maximizar** hace que el grid ocupe el área de contenido de la pantalla, como el botón de maximizar de una ventana o una pestaña: el grid crece con una animación, la cabecera y el menú de la aplicación siguen visibles y el resto de la pantalla se desvanece hasta que se restaura el grid.

El popover no tiene fondo: el grid sigue visible y cada cambio se aplica a él de inmediato. Su pie tiene tres acciones:

| Acción | Efecto |
|---|---|
| *Restaurar predeterminado* | Vuelve a la definición del XML de la pantalla y elimina la disposición que guardó el usuario |
| *Cancelar* | Deshace los cambios hechos desde que se abrieron las columnas (o desde el último *Restaurar predeterminado*) y las cierra |
| *Guardar* | Guarda la disposición actual para el usuario y cierra las columnas. Mientras guarda, el botón muestra un indicador de carga y *Guardando…* y está deshabilitado. Si no se puede guardar, siguen abiertas |

El botón de cierre (x), Esc y un clic fuera cierran el popover y conservan los cambios; el foco vuelve al botón
*Columnas*. Ya no existe la acción *Mostrar todas*: marque cada columna oculta.

Los cambios solo se conservan para las siguientes visitas cuando el usuario elige *Guardar*. La disposición
guardada pertenece al usuario, así que le acompaña en otros navegadores y dispositivos, y se almacena en la tabla
`AweUsrGrdCnf` (una fila por usuario, pantalla y grid; la crea una migración de base de datos). *Restaurar
predeterminado* la elimina. El usuario siempre se toma de la sesión. La disposición se aplica al generar la pantalla: el
grid se envía con su `columnModel` original más un `columnLayout` (el orden de las columnas y las ocultas), de modo que
el primer pintado ya está personalizado.

Algunas reglas mantienen válida una disposición guardada cuando cambia la pantalla:

- Las columnas ocultas en el XML (`hidden="true"`, por ejemplo las claves) nunca aparecen en el diálogo.
- Las columnas con `initial-hidden="true"` aparecen en el diálogo pero empiezan ocultas mientras el usuario no tiene
  disposición guardada, y *Restaurar predeterminado* las oculta de nuevo. Una disposición guardada prevalece, salvo para
  una columna añadida después a la pantalla, que empieza oculta. Solo la aplica el motor React.
- Las columnas con `locked="true"` no se pueden ocultar ni mover: el diálogo las lista marcadas y deshabilitadas, y
  conservan la posición que les da el XML sea cual sea la disposición guardada. `locked` prevalece sobre
  `initial-hidden`. Solo lo aplica el motor React.
- Las [columnas de botón](#button-column-component) (`component="button"`) son acciones, no datos: nunca aparecen en el
  diálogo ni cuentan en su contador, siempre se muestran donde las pone el XML y se ignoran sus entradas en una
  disposición guardada.
- Los identificadores de columna que ya no existen se ignoran, y una columna añadida al XML aparece visible en su
  posición del XML.
- Una columna solo se puede reordenar dentro de su propio `group-header`, y las columnas sin grupo entre sí; una columna
  nunca sale de su grupo, aunque la disposición guardada lo indique. Los grupos no se reordenan como bloques.
- Las cabeceras de grupo se calculan a partir de las columnas visibles de cada grupo, de modo que ocultar cualquier
  columna de un grupo (también la primera) mantiene las cabeceras alineadas, y un grupo sin columnas visibles no se
  muestra.

Con `columns-panel="dialog"` las columnas se abren en un diálogo modal, y con `columns-panel="side-panel"` en un panel
anclado al borde derecho de la pantalla, ambos con el mismo contenido que el popover. Mantienen el foco del teclado
dentro, se cierran con Esc, con su botón de cierre (x) o con un clic fuera, y devuelven el foco al botón *Columnas*.
Los grids que no definen `columns-panel` usan la propiedad de aplicación
[`awe.application.component.grid-columns-panel`](../properties.md#awe.application.component.grid-columns-panel)
(`popover` por defecto), de modo que una aplicación puede mostrar las columnas de todos sus grids en un diálogo modal o
en un panel lateral.

```xml
<grid id="UserGrid" columns-panel="side-panel" server-action="data" target-action="UserList">
  <column label="USER" name="user" />
</grid>
```

Use `show-toolbar="false"` para que un grid no tenga barra de herramientas; entonces siempre usa la definición del XML.

```xml
<grid id="UserGrid" show-toolbar="false" server-action="data" target-action="UserList">
  <column label="USER" name="user" />
</grid>
```

Para mantener la barra de herramientas pero ocultar uno de sus botones, use `show-columns-button="false"` o
`show-maximize-button="false"`. `show-toolbar="false"` sigue siendo el interruptor general y oculta ambos. Un grid sin
el botón de columnas también usa siempre la definición del XML: la disposición que guardó el usuario no se aplica ni se
guarda.

```xml
<grid id="UserGrid" show-columns-button="false" show-maximize-button="false" server-action="data" target-action="UserList">
  <column label="USER" name="user" />
</grid>
```

#### Etiquetas de los botones de la barra de herramientas {#toolbar-labels}

Los botones del final de la barra de herramientas (*Agrupar por*, *Búsquedas guardadas*, *Columnas* y *Maximizar*)
muestran por defecto solo su icono, en ambos motores. Su etiqueta se mantiene como tooltip (`title`) y como nombre
accesible (`aria-label`) del botón. La propiedad de aplicación
[`awe.application.component.grid-toolbar-labels`](../properties.md#awe.application.component.grid-toolbar-labels)
(`false` por defecto) lo fija para todos los grids; asígnele `true` para volver a mostrar las etiquetas. El atributo
`toolbar-labels` del grid sobrescribe la propiedad en ese grid y permite elegir los botones uno a uno:

| Valor                         | Botones del final                                                   |
|-------------------------------|---------------------------------------------------------------------|
| `true`                        | Todos muestran su etiqueta                                          |
| `false`                       | Todos muestran solo su icono                                        |
| Una lista separada por comas  | Los de la lista muestran su etiqueta, los demás solo su icono       |

Los nombres de la lista son `group-by` (*Agrupar por*), `saved-searches` (*Búsquedas guardadas*), `columns`
(*Columnas*) y `maximize` (*Maximizar*), en cualquier orden y con espacios opcionales tras las comas. El esquema rechaza
cualquier otro nombre y el servidor lo ignora con un aviso en el log. La propiedad sigue siendo `true` o `false`: no
admite lista.

```xml
<grid id="UserGrid" toolbar-labels="saved-searches" saved-searches="true" server-action="data" target-action="UserList">
  <column label="USER" name="user" />
</grid>
```

Las exportaciones a Excel y PDF y la impresión usan las columnas del XML de la pantalla, no la disposición del usuario.

### Búsqueda {#search}

Un grid puede mostrar un campo de búsqueda al principio de su [barra de herramientas](#toolbar), antes de sus
[filtros rápidos](#quick-filters): una caja de texto con un icono de búsqueda que filtra el grid mientras el usuario
escribe, por ejemplo *Usuario, nombre, email o perfil…*. Declare un `<search>` dentro del grid. Funciona en **los dos
motores de cliente**.

```xml
<grid id="GrdUsrAdm" style="expand" initial-load="query" server-action="data" target-action="UsrLst">
  <search id="CrtUsrTxt" placeholder="SCREEN_TEXT_USER_SEARCH"/>
  <quick-filter id="CrtUsrSta" initial-load="query" target-action="UsrStaCnt" value=""/>
  <column label="PARAMETER_USER" name="Nom" />
  ...
</grid>
```

| Atributo    | Uso             | Tipo   | Descripción                                                                                  | Valores |
|-------------|-----------------|--------|----------------------------------------------------------------------------------------------|---------|
| id          | **Obligatorio** | String | Identificador de la búsqueda, y nombre del parámetro que envía su texto con el grid          |         |
| placeholder | Opcional        | String | Texto que se muestra en el campo vacío                                                       | **Nota:** Puede utilizar los ficheros de [i18n](i18n-internationalization.md) (locales) |
| label       | Opcional        | String | Nombre accesible del campo, que leen los lectores de pantalla. No se muestra                 | **Nota:** Puede utilizar los ficheros de [i18n](i18n-internationalization.md) (locales). Por defecto `BUTTON_SEARCH` |
| value       | Opcional        | String | Texto del campo al abrir la pantalla                                                         | Por defecto: vacío, el grid sin filtrar |

**Valor.** La búsqueda **no tiene consulta propia**: no tiene `server-action` ni `target-action`. Es un criterio de la
pantalla, así que su texto se envía con cada petición del grid (su propio `target-action`) como una variable con el nombre
de su `id`, y la consulta del grid lo lee como cualquier criterio. Haga opcionales sus filtros, para que una búsqueda
vacía deje el grid sin filtrar; con `STRINGB` el texto se busca en cualquier parte del campo, e `ignorecase="true"` no
distingue mayúsculas de minúsculas. Para buscar en varios campos, ponga sus filtros en un `<or>`:

```xml
<query id="UsrLst">
  ...
  <where>
    <and>
      <or>
        <filter left-field="OpeNam" condition="like" right-variable="search" ignorecase="true" optional="true"/>
        <filter left-field="l1_nom" condition="like" right-variable="search" ignorecase="true" optional="true"/>
        <filter left-field="EmlAdr" condition="like" right-variable="search" ignorecase="true" optional="true"/>
      </or>
    </and>
  </where>
  <variable id="search" type="STRINGB" name="CrtUsrTxt" optional="true"/>
</query>
```

**Comportamiento.**

- Al escribir se filtra el grid tras una pausa corta (300 ms); <kbd>Intro</kbd> lo filtra al momento (y no envía la
  pantalla). El grid no se vuelve a filtrar con el texto que ya muestra.
- Mientras tiene texto, el campo muestra un botón de borrar; el botón y <kbd>Esc</kbd> lo vacían y filtran el grid al
  momento.
- Como cualquier filtrado del grid, una búsqueda recarga también los [filtros rápidos](#quick-filters), así que sus
  recuentos la siguen: dé a la consulta de las opciones los mismos filtros de búsqueda.
- Es un campo `type="search"` con su nombre accesible (`label`), el anillo de foco de los campos y los tokens de los
  campos en los modos claro y oscuro y las densidades cómoda y compacta.
- La barra de herramientas muestra la búsqueda también cuando el grid usa `show-toolbar="false"`: solo se ocultan los
  controles de agrupación de filas y los botones de columnas y maximizar.
- Declare como mucho una por grid; solo se usa la primera.

### Filtros rápidos {#quick-filters}

Un grid puede ofrecer unos pocos filtros predefinidos como un grupo de botones (un control segmentado) al principio de su
[barra de herramientas](#toolbar), cada uno con su recuento, por ejemplo **Todos 128 · Bloqueados 3 · Sin 2FA 41 ·
Inactivos 12**. Declare un `<quick-filter>` dentro del grid. Funciona en **los dos motores de cliente**.

```xml
<grid id="GrdUsrAdm" style="expand" initial-load="query" server-action="data" target-action="UsrLst">
  <quick-filter id="CrtUsrSta" initial-load="query" target-action="UsrStaCnt" value=""/>
  <column label="PARAMETER_USER" name="Nom" />
  ...
</grid>
```

| Atributo      | Uso             | Tipo   | Descripción                                                                                              | Valores |
|---------------|-----------------|--------|----------------------------------------------------------------------------------------------------------|---------|
| id            | **Obligatorio** | String | Identificador del filtro rápido, y nombre del parámetro que envía su valor con el grid                   |         |
| initial-load  | **Obligatorio** | String | De dónde salen las opciones                                                                              | `query` (lo habitual, para obtener los recuentos) o `enum` |
| target-action | **Obligatorio** | String | Consulta o enumerado que devuelve las opciones                                                           |         |
| server-action | Opcional        | String | Acción de servidor que recarga las opciones                                                              | Por defecto `data` |
| value         | Opcional        | String | Opción elegida al abrir la pantalla                                                                      | Por defecto: vacío, la opción con valor vacío (*Todos*) |
| label         | Opcional        | String | Nombre del filtro rápido. El control segmentado solo lo lee (lectores de pantalla); un `dropdown` lo muestra antes de la opción elegida (*Origen: Todos*) y un `date-range` solo lo lee | **Nota:** Puede usar los ficheros de [i18n](i18n-internationalization.md) (locales). Por defecto `SCREEN_TEXT_FILTERS` |
| display       | Opcional        | String | Cómo lo muestra la barra: un [control segmentado](#quick-filters), un [botón desplegable](#dropdown-and-date-range-quick-filters) o un [botón de rango de fechas](#dropdown-and-date-range-quick-filters) | `segmented` (por defecto), `dropdown` o `date-range` |

**Opciones.** El destino devuelve una fila por opción, en el orden en que se muestran:

| Campo   | Uso         | Descripción |
|---------|-------------|-------------|
| `value` | Obligatorio | Valor de la opción, que se envía al elegirla. La opción con valor vacío (normalmente la primera, *Todos*) deja el grid sin filtrar |
| `label` | Obligatorio | Texto de la opción. **Nota:** Puede usar los ficheros de [i18n](i18n-internationalization.md) (locales) |
| `count` | Opcional    | Número que se muestra tras la etiqueta. Sin él la opción muestra solo su etiqueta |
| `tone`  | Opcional    | Color del recuento: `danger`, `warning`, `success` o `info`. Sin él el recuento se muestra atenuado |

La consulta de las opciones recibe los valores de la pantalla, como cualquier consulta, así que sus recuentos pueden
seguir a los demás filtros del grid. Por ejemplo, los usuarios *Todos* y *Bloqueados*, como la unión de un recuento por
opción:

```xml
<query id="UsrStaCnt">
  <table id="ope"/>
  <constant value="1" type="INTEGER" alias="pos"/>
  <constant value="" alias="value"/>
  <constant value="QUICK_FILTER_ALL" alias="label"/>
  <field id="IdeOpe" function="CNT" alias="count"/>
  <constant value="" alias="tone"/>
  <union type="ALL" query="UsrStaCntLck"/>
  <order-by field="pos" type="ASC"/>
</query>
<query id="UsrStaCntLck">
  <table id="ope"/>
  <constant value="2" type="INTEGER" alias="pos"/>
  <constant value="1" alias="value"/>
  <constant value="QUICK_FILTER_LOCKED" alias="label"/>
  <field id="IdeOpe" function="CNT" alias="count"/>
  <constant value="danger" alias="tone"/>
  <where>
    <and>
      <filter left-field="PwdLck" condition="eq" right-variable="locked"/>
    </and>
  </where>
  <variable id="locked" type="INTEGER" value="1"/>
</query>
```

**Valor.** El filtro rápido es un criterio de la pantalla: su valor se envía con cada petición del grid como una variable
con el nombre de su `id`, así que la consulta del grid lo lee como cualquier criterio. Haga opcional su filtro, para que
el valor vacío de *Todos* deje el grid sin filtrar:

```xml
<query id="UsrLst">
  ...
  <where>
    <and>
      <filter left-field="PwdLck" condition="eq" right-variable="state" optional="true"/>
    </and>
  </where>
  <variable id="state" type="INTEGER" name="CrtUsrSta" optional="true"/>
</query>
```

**Comportamiento.**

- Al elegir una opción se filtra el grid; no hace falta ninguna dependencia.
- Cada filtrado del grid (una búsqueda, una acción de botón `filter` tras un mantenimiento, otra opción elegida) recarga
  también las opciones, así que los recuentos están siempre al día. La opción elegida se mantiene.
- Cuando ninguna opción tiene el valor del filtro rápido, se muestra elegida la primera.
- Las opciones son un grupo de radios: <kbd>Tab</kbd> llega a la opción elegida y las flechas mueven la elección (y
  filtran el grid). La opción con el foco muestra el anillo de foco.
- Sigue los modos claro y oscuro y las densidades cómoda y compacta, con los tokens del control segmentado.
- La barra de herramientas muestra los filtros rápidos también cuando el grid usa `show-toolbar="false"`: solo se ocultan
  los controles de agrupación de filas y los botones de columnas y maximizar.
- Un grid puede declarar varios filtros rápidos: la barra de herramientas los muestra en el orden del XML, cada uno con
  su propio grupo de botones. Cada uno es un criterio con su propio `id`, sus opciones y sus recuentos opcionales; todos
  se envían con el grid, elegir una opción en cualquiera de ellos filtra el grid y cada filtrado del grid los recarga
  todos, así los recuentos de uno siguen a los demás. Dé a cada uno un `label`, para que los lectores de pantalla
  distingan los grupos. Un grid con un solo filtro rápido funciona como antes.
- El primer filtro rápido es el principal: las [búsquedas guardadas](#saved-searches), la búsqueda por defecto y el
  contexto de la [barra de selección](#selection-bar) solo leen ese.
- Para opciones fijas sin recuento, apunte el destino a una consulta que lea un enumerado
  (`<query id="..." enumerated="...">` con los campos `value` y `label`).

#### Filtros rápidos desplegables y de rango de fechas {#dropdown-and-date-range-quick-filters}

Varios controles segmentados llenan pronto la barra. Un filtro rápido con `display="dropdown"` es en su lugar un botón
compacto, **Etiqueta: opción elegida** con un chevron (*Origen: Todos*), y `display="date-range"` es un botón de fechas
con el rango actual (*Cualquier fecha*, *Últimas 24 h*... o *01/11/2026 – 02/11/2026*). Ambos funcionan en **los dos
motores de cliente**.

```xml
<grid id="GrdExeAct" initial-load="query" server-action="data" target-action="getActivityExecutionList">
  <search id="CrtExeTsk" placeholder="SCREEN_TEXT_ACTIVITY_SEARCH"/>
  <quick-filter id="CrtExeQck" initial-load="query" target-action="getActivityStateCounts" label="PARAMETER_STATUS" value=""/>
  <quick-filter id="CrtExeOri" initial-load="query" target-action="getActivityOrigins" label="PARAMETER_ACTIVITY_ORIGIN" value=""
                display="dropdown"/>
  <quick-filter id="CrtExeWin" initial-load="query" target-action="getActivityWindows" label="PARAMETER_STARTED_AT" value=""
                display="date-range"/>
  ...
</grid>
```

**Desplegable.** El botón abre un menú con las opciones (y sus recuentos, con sus tonos); la elegida aparece marcada.
Elegir una opción filtra el grid exactamente como el control segmentado: las mismas opciones, el mismo valor enviado con
el grid, la misma recarga de los recuentos. Es un botón de menú: <kbd>Intro</kbd>, <kbd>Espacio</kbd> o las flechas lo
abren en la opción elegida, las flechas, <kbd>Inicio</kbd> y <kbd>Fin</kbd> se mueven, <kbd>Escape</kbd> lo cierra y
devuelve el foco al botón, y un clic fuera lo cierra.

**Rango de fechas.** Las opciones son los rangos predefinidos, con valores que entiende la consulta del grid (por
ejemplo las últimas horas `24`, `168`, `720`) y un valor vacío para *cualquier fecha*. El menú los lista junto a
**Rango personalizado…**, que muestra dos fechas (*Desde* y *Hasta*, el selector de fechas del motor) con **Borrar** y
**Aplicar**. El filtro rápido envía:

| Parámetro   | Valor |
|-------------|-------|
| `<id>`      | El rango predefinido elegido; `null` mientras hay un rango personalizado |
| `<id>.from` | Primer día del rango personalizado (`dd/MM/yyyy`); `null` sin rango personalizado o sin inicio |
| `<id>.to`   | Último día del rango personalizado (`dd/MM/yyyy`); `null` sin rango personalizado o sin fin |

Las dos fechas se llaman como las del [criterio de rango de fechas](criteria.md#date-range-criterion). Elegir un rango
predefinido borra el personalizado, **Aplicar** fija el rango (sin predefinido) y **Borrar** vuelve a la opción de valor
vacío. El fin del rango no puede ser anterior a su inicio, pero valide también ambos parámetros en el servidor: la
consulta o el servicio del grid los lee como cualquier otro parámetro.

```xml
<query id="getActivityExecutionList" service="getActivityExecutionList">
  ...
  <variable id="withinHours" type="INTEGER" name="CrtExeWin"/>
  <variable id="startFrom" type="STRINGN" name="CrtExeWin.from"/>
  <variable id="startTo" type="STRINGN" name="CrtExeWin.to"/>
</query>
```

### Criterios de la barra de herramientas {#toolbar-criteria}

Un grid puede mostrar criterios propios en su [barra de herramientas](#toolbar): un control de la vista del grid que no
filtra sus filas, como un interruptor que muestra las filas agrupadas en otro grid. Declare un `<toolbar-criteria>`
dentro del grid. Funciona en **ambos motores de cliente**.

```xml
<grid id="GrdExeAct" server-action="data" target-action="getActivityExecutionList" initial-load="query">
  <search id="CrtExeTsk" placeholder="SCREEN_TEXT_ACTIVITY_SEARCH"/>
  <quick-filter id="CrtExeQck" initial-load="query" target-action="getActivityStateCounts" value=""/>
  <toolbar-criteria id="ActGrpFlw" component="checkbox" label="PARAMETER_ACTIVITY_GROUP_BY_FLOW" style="switch no-label">
    <dependency>
      <dependency-element id="ActGrpFlw" condition="eq" value="1"/>
      <dependency-action type="filter" target="GrdExeRun"/>
    </dependency>
  </toolbar-criteria>
  ...
</grid>
```

Un `<toolbar-criteria>` es un [criterio](criteria.md) de cualquier componente (`checkbox` con `style="switch no-label"`,
`select`...) con sus atributos y su contenido: su valor, su carga inicial, sus dependencias y su menú contextual.
Funciona como cualquier criterio de la pantalla: su valor se envía con las peticiones de la pantalla como una variable con
el nombre de su `id` y sus dependencias se ejecutan cuando cambia. Solo cambia su sitio:

- La barra lo muestra al final, justo antes del botón *Columnas* (antes de *Maximizar* cuando el grid oculta
  *Columnas*), tras la búsqueda, los filtros rápidos y las Búsquedas guardadas, en el orden del XML.
- La barra se muestra para él también cuando el grid indica `show-toolbar="false"`, y un grid oculto lo oculta con su
  barra.
- Su `id` es único en la pantalla, como el de cualquier criterio. Cuando dos grids que se sustituyen muestran el mismo
  control (una lista y su vista en árbol), cada grid declara su propio criterio de la barra y los sincroniza con
  dependencias que leen un solo interruptor cada una, de modo que un cambio nunca vuelve al interruptor del que salió: la
  copia se activa cuando se activa el primer interruptor, y desactivar la copia restablece (reset) el primero (el valor de
  un interruptor desactivado está vacío, y un valor vacío no se copia):

```xml
<toolbar-criteria id="ActGrpFlwRun" component="checkbox" label="PARAMETER_ACTIVITY_GROUP_BY_FLOW" style="switch no-label">
  <dependency source-type="launcher" target-type="input" target-action="value">
    <dependency-element id="ActGrpFlw" condition="eq" value="1" alias="value"/>
  </dependency>
  <dependency>
    <dependency-element id="ActGrpFlwRun" condition="ne" value="1"/>
    <dependency-action type="reset" target="ActGrpFlw" silent="true"/>
  </dependency>
</toolbar-criteria>
```

### Autofiltro de columna {#column-autofilter}

Una columna puede ofrecer un filtro como el autofiltro de una hoja de cálculo: un embudo en su cabecera abre un menú
para ordenar el grid, elegir los valores que se muestran de una lista con sus recuentos o poner condiciones sobre texto,
números o fechas. Se activa por columna: declare `filter` en la `<column>`. El filtro se ejecuta **en el servidor**, en
la consulta del grid, así que filtra todas las filas (no solo la página mostrada) y mantiene la paginación en la base de
datos. Funciona en **los dos motores de cliente**, en grids normales, en árbol y con agrupación.

| Atributo      | Uso      | Tipo   | Descripción                                                                                        | Valores |
|---------------|----------|--------|----------------------------------------------------------------------------------------------------|---------|
| filter        | Opcional | String | Tipo del filtro, y el embudo en la cabecera                                                         | `values`, `text`, `number` o `date`. Por defecto: sin filtro (sin embudo) |
| filter-fields | Opcional | String | Campos de la consulta a los que se aplica el filtro, para una columna que muestra varios valores. Una fila cumple el filtro cuando lo cumple cualquiera de ellos (unidos por OR) | Identificadores de campo separados por comas. Por defecto: `sort-field`, si no `name` |

Lo que ofrece cada tipo en su menú:

| Tipo     | Menú |
|----------|------|
| `values` | Solo la lista de valores. |
| `text`   | La lista de valores y *Filtros de texto*: es igual a, no es igual a, comienza por, termina con, contiene, no contiene, filtro personalizado. |
| `number` | La lista de valores y *Filtros de número*: es igual a, no es igual a, es mayor (o igual) que, es menor (o igual) que, entre, filtro personalizado. |
| `date`   | La lista de valores como un árbol de año / mes / día y *Filtros de fecha*: es igual a, antes de, después de, entre, hoy, ayer, esta semana, mes pasado, este año, filtro personalizado. |

**Campo filtrado.** El filtro compara un campo de la consulta, no el texto que muestra la celda. El campo es el primero
de:

1. `filter-fields`, cuando la columna lo declara;
2. `sort-field`, el mismo campo por el que el servidor ordena la columna;
3. el `name` de la columna.

Así, una columna construida con un `computed`, un `compound` o un `translate` filtra por su `sort-field`, el campo simple
del que sale: la lista de valores muestra lo que ve el usuario (la etiqueta) y filtra por el código (el valor).

**Ejemplo.** La pantalla de prueba de búsqueda avanzada (`AdvSchTst`) declara un filtro en cuatro columnas de su grid:

```xml
<grid id="GrdAdvInl" style="expand" initial-load="query" server-action="data" target-action="AdvSchInlCst" max="10"
      saved-searches="true">
  <column label="PARAMETER_ADV_SCH_NAME" name="InlNam" sort-field="InlNam" align="left" charlength="20" filter="text"/>
  <column label="PARAMETER_ADV_SCH_STATUS" name="InlSta" sort-field="InlSta" align="left" charlength="12" filter="values"/>
  <column label="PARAMETER_ADV_SCH_COUNTRY" name="InlCtr" sort-field="InlCtr" align="left" charlength="14"/>
  <column label="COLUMN_ADV_SCH_AMOUNT" name="InlAmt" sort-field="InlAmt" align="right" charlength="12"
          component="numeric" number-format="{mDec: 2}" filter="number"/>
  <column label="COLUMN_ADV_SCH_CREATED" name="InlDat" sort-field="InlDatSrt" align="center" charlength="14"
          filter="date" filter-fields="InlDat"/>
</grid>
```

```xml
<query id="AdvSchInlCst" service="getAdvancedSearchCustomers">
  <field id="id" alias="InlIde"/>
  <field id="name" alias="InlNam"/>
  <field id="status" alias="InlSta" translate="AdvSchSta"/>
  <field id="country" alias="InlCtr" translate="AdvSchCtr"/>
  <field id="amount" alias="InlAmt"/>
  <field id="created" alias="InlDat"/>
  <field id="createdSort" alias="InlDatSrt"/>
  ...
</query>
```

El estado lista sus etiquetas traducidas y filtra por los códigos de estado. La columna de creación ordena por
`InlDatSrt` pero filtra por la fecha `InlDat`, por eso declara `filter-fields`.

**Lo que debe ofrecer la consulta.** El servidor comprueba cada campo filtrado contra los campos de la consulta del
grid, por su identificador (el alias, si no el id):

- Debe ser un campo de la consulta que se imprime: un campo marcado `noprint` se rechaza, para que un filtro no pueda
  sondear valores que la consulta nunca envía.
- Un campo con una función de agregado o de ventana no se puede filtrar (no se puede comparar en un `WHERE`).
- Un `computed` o un `compound` no es un campo de la consulta: filtre su columna por el campo del que sale
  (`sort-field` o `filter-fields`).

Un filtro que no cumple estas reglas (o cualquier filtro mal formado) se rechaza con un mensaje de error y la consulta no
se ejecuta. Por ejemplo, en la consulta de usuarios `UsrLst` la columna de icono *Bloqueado* es el compound `BlkIco`,
que sale del campo impreso `Lck`:

```xml
<column label="PARAMETER_BLOCKED" component="icon" name="BlkIco" sort-field="Lck" align="center" charlength="8"
        filter="values"/>
```

**Comportamiento.**

- El embudo se muestra con contorno mientras la columna no tiene un filtro en vigor y relleno mientras lo tiene. Pulsarlo
  nunca ordena la columna; la cabecera la sigue ordenando como antes. Las columnas sin `filter` se ven y se comportan
  exactamente como antes.
- El menú muestra, en este orden: ordenar ascendente y descendente (como la cabecera), *Borrar filtro de «etiqueta»*
  (desactivado sin filtro), el submenú del tipo y la lista de valores. *Aceptar* aplica el filtro; *Cancelar* y
  <kbd>Esc</kbd> cierran el menú sin cambios, y el foco vuelve al embudo.
- La lista de valores viene del servidor: los valores distintos del campo, con el número de filas de cada uno, entre las
  filas que dejan los **demás** filtros de columna (en cascada, como en una hoja de cálculo). Tiene una caja de búsqueda,
  *(Seleccionar todo)* (marcado, desmarcado o mixto), una casilla por valor y *(Vacías)* para los valores vacíos. Marcar
  todos los valores equivale a no filtrar.
- Se listan como mucho 1.000 valores; cuando hay más, una nota lo indica: escriba en la caja de búsqueda para encontrar
  los demás. La búsqueda recarga la lista tras una pausa corta.
- Una columna de fecha lista sus valores como un árbol de año / mes / día y compara días completos. Hoy, ayer, esta
  semana (de lunes a domingo), mes pasado y este año se envían como un *entre* de dos fechas.
- *Filtro personalizado…* edita dos condiciones unidas por *Y* u *O*. Una columna filtra por valores o por condiciones,
  no por ambos.
- Los números se escriben con el separador decimal de la aplicación (una coma en español, por ejemplo).
- Mientras alguna columna tiene un filtro, una fila **Filtrado por** bajo la barra de herramientas muestra un chip
  eliminable por columna filtrada (*Perfil: Operador, Consulta*; las tres primeras etiquetas y después *+N*) y **Quitar
  todos**. Quitar un chip o *Quitar todos* recarga el grid.
- Aplicar o borrar un filtro recarga el grid desde la página 1, también en los grids con `load-all="true"` (recargan sus
  filas del servidor).
- En una columna con `filter` no se ofrece el filtro de columna nativo de `enable-filters`: el autofiltro lo sustituye.
  Las demás columnas mantienen el filtro nativo.

**En el servidor.** El grid envía sus filtros en el parámetro `columnFilters` de cada petición, junto a `sort`, `page` y
`max` (dos peticiones con filtros distintos nunca comparten un resultado en caché). Las peticiones sin él se ejecutan
exactamente como antes.

- **Consultas de base de datos.** El motor añade una condición por columna filtrada al `WHERE` de la consulta (también
  cuando la consulta no tiene `<where>`), sobre la expresión del campo (campo de tabla, función o case), nunca sobre su
  alias. En una consulta con `UNION` filtra la unión completa. Los valores son constantes escapadas que construye
  QueryDSL, nunca texto concatenado; los `%` y `_` que escribe el usuario se buscan literalmente; las comparaciones de
  texto no distinguen mayúsculas de minúsculas; *entre* incluye los dos extremos. El recuento y la paginación usan el
  mismo `WHERE`, así que la paginación se mantiene en la base de datos.
- **Consultas de servicio, enumerado y cola.** Los mismos filtros se aplican en Java a la lista de datos de la consulta,
  antes de su ordenación y paginación. Un campo con `translate` se filtra por su código. Una consulta cuyo servicio
  gestiona su propia paginación no se filtra: el parámetro llega al servicio sin cambios.
- **Lista de valores.** El menú la carga con la acción de servidor `column-values`
  (`/action/column-values/<consulta del grid>`), que ejecuta la consulta del grid con las mismas comprobaciones de
  acceso que `data`. Las consultas de base de datos agrupan los valores en la base de datos; las demás agrupan su lista
  de datos en Java. Una consulta cuyo servicio gestiona su propia paginación no tiene lista de valores (la acción
  devuelve un error).
- **Impresión y exportación.** La impresión y las exportaciones a Excel y PDF de un grid mantienen sus filtros de
  columna.

:::note Límites
- Una columna cuyo `id` es un `compound` (una columna de icono, por ejemplo) lista como etiqueta de cada valor el texto
  de la celda completa, no la etiqueta del compound. Las columnas construidas con `translate` o `computed` listan sus
  etiquetas.
- Una columna con varios `filter-fields` lista los valores de sus campos, no las etiquetas de la columna.
- En las consultas de base de datos, la búsqueda en la lista de valores se ejecuta en la base de datos solo en las
  columnas `text` que listan sus valores tal cual (sin `translate` ni transformación); en el resto busca en las
  etiquetas de los primeros 10.000 valores.
- Una consulta de servicio con `post-process="false"` no se filtra.
- En las consultas de servicio, *(Vacías)* también deja los textos vacíos; en las de base de datos, solo los valores
  nulos.
:::

### Búsquedas guardadas {#saved-searches}

Con `saved-searches="true"` un grid muestra un menú **Búsquedas guardadas** al final de su
[barra de herramientas](#toolbar), antes de los botones de columnas y maximizar, en los dos motores. Funciona como las
[búsquedas guardadas de una ventana](window.md#saved-searches): cada usuario guarda, aplica, renombra y borra sus propias
búsquedas del grid, y ve las publicadas para su perfil. Los grids sin el atributo no muestran nada nuevo.

```xml
<grid id="GrdAdvInl" server-action="data" target-action="AdvSchInlCst" saved-searches="true">
  ...
</grid>
```

- **Qué se guarda.** El estado del grid: sus [filtros de columna](#column-autofilter) (con las etiquetas de sus chips),
  su ordenación, el valor de su [filtro rápido](#quick-filters) y el texto de su [búsqueda](#search). Aplicar una
  búsqueda restaura ese estado y recarga el grid desde la página 1. Los filtros y las columnas que ya no existen en la
  pantalla se descartan al aplicarla.
- **Qué guarda el servidor.** Solo esas claves. Comprueba cada filtro de columna con las reglas del parámetro
  `columnFilters` y contra la declaración de la columna (mismo tipo de `filter` y mismos campos), descarta los filtros de
  columnas que el grid no tiene y rechaza una búsqueda de más de 4.000 caracteres con el mensaje *La búsqueda tiene
  demasiados valores para guardarse*. Los campos de la consulta se comprueban al aplicar la búsqueda, como en cualquier
  petición del grid.
- **Quién publica.** Un usuario puede publicar búsquedas para un perfil cuando su menú le da acceso a la opción de la
  propiedad `awe.saved-search.publish-option` (por defecto `profiles`), como en las ventanas.
- **Almacenamiento.** La misma tabla `AweSavSch` que las búsquedas de las ventanas, con el id del grid en lugar del id
  de la ventana (los ids de los componentes son únicos en una pantalla). El usuario y el perfil se toman siempre de la
  sesión, y el grid debe existir en la pantalla con `saved-searches="true"`.
- La barra de herramientas muestra el menú también cuando el grid usa `show-toolbar="false"`.

**Búsqueda predeterminada.** Una búsqueda puede abrir el grid, como la
[búsqueda predeterminada de una ventana](window.md#saved-searches):

- *Abrir la pantalla con esta búsqueda*, en el diálogo de guardar, o **Usar como mi predeterminada** en **Gestionar
  búsquedas…** la convierte en la búsqueda predeterminada del usuario en ese grid. El menú la marca como
  **Predeterminada**. Puede ser una búsqueda propia o una publicada para el perfil del usuario.
- Un usuario que puede publicar marca una búsqueda publicada como predeterminada de su perfil con **Usar como
  predeterminada del perfil** (marcada **Predeterminada del perfil**). La del usuario gana a la del perfil.
- El servidor aplica la búsqueda predeterminada antes de la carga inicial: sus filtros de columna, su ordenación, su
  filtro rápido y su búsqueda llegan a la consulta, así que el grid se carga una sola vez, ya filtrado y ordenado, sin
  una segunda carga. Solo la aplica cuando la sesión no conserva nada de ese grid. Un chip junto a **Búsquedas
  guardadas** nombra la búsqueda predeterminada aplicada, hasta que se aplica otra búsqueda o se usa **Quitar todos**.
- **Quitar todos**, en los chips de los filtros de columna, devuelve el grid a los filtros y la ordenación del XML y
  oculta el chip; el filtro rápido y la búsqueda conservan sus valores. Aplicar la búsqueda predeterminada desde el menú
  lo vuelve a mostrar.
- Una búsqueda que nombra una columna que el grid ya no tiene se aplica sin ella, sin dar error.
- Cuando la ventana del grid también tiene una búsqueda predeterminada, las dos se aplican en la misma carga inicial: la
  ventana rellena sus criterios y el grid sus filtros de columna, su ordenación, su filtro rápido y su búsqueda.
- La búsqueda predeterminada no lleva la disposición de las columnas: las columnas visibles y su orden siguen siendo la
  preferencia del usuario de la [barra de herramientas](#toolbar).

Todo forma parte de `saved-searches="true"`: no hay un atributo nuevo, y un grid sin él no cambia. Usa el almacenamiento
de las predeterminadas de las ventanas, con el id del grid en lugar del id de la ventana (`AweUsrWinCnf.DefSavSch` y
`AweSavSch.Def`, migración Flyway `AWE_V1.6.1`), así que no necesita una migración propia.

### Estado vacío {#empty-state}

Un grid sin filas muestra un estado vacío en lugar de una tabla vacía, tanto en el motor AngularJS como en el de React. Se
compone de un icono, un título y un texto. Los textos por defecto están traducidos; utilice `empty-icon`, `empty-title` y
`empty-text` para cambiarlos. Mientras el grid se está cargando, no se muestra el estado vacío.

El atributo opcional `empty-action` apunta a un botón del grid (un `button` declarado dentro del grid). El estado vacío
ofrece un botón con la etiqueta y el icono del botón referenciado, y al hacer clic en él se ejecutan las acciones de ese
botón, por lo que puede usarse, por ejemplo, para limpiar los criterios de búsqueda.

```xml
<grid id="UserGrid" server-action="data" target-action="UserList"
      empty-icon="search" empty-title="GRID_NO_USERS" empty-text="GRID_NO_USERS_HELP" empty-action="ClearSearch">
  <column label="USER" name="user" />
  <button id="ClearSearch" label="BUTTON_CLEAR" icon="eraser" button-type="reset" />
</grid>
```


### Detalle de fila {#row-detail}

Un grid puede mostrar un área de detalle bajo cada fila. Con un elemento `<row-detail>` dentro del grid, cada fila empieza
con un botón que abre, bajo la fila y a lo ancho de todo el grid, un texto construido a partir de una plantilla con los
datos de la fila o un grid anidado alimentado con los datos de la fila (ver
[Detalle con un grid anidado](#detail-with-a-nested-grid)). Funciona en **ambos motores de cliente**, y un grid sin
`<row-detail>` se muestra exactamente igual que antes.

```xml
<grid id="GrdThemes" style="expand" initial-load="query" server-action="data" target-action="ThemeList" max="10">
  <column label="PARAMETER_ID" name="id" align="center" charlength="10"/>
  <column label="COLUMN_THEME" name="name" align="left" charlength="30"/>
  <column label="COLUMN_CODE" name="code" hidden="true"/>
  <column label="COLUMN_ACTIVE" name="active" hidden="true"/>
  <row-detail style="row-detail-card"><![CDATA[Theme: {name}
Code: {code}
Active: {active}]]></row-detail>
</grid>
```

El texto del elemento es la plantilla:

- Cada marcador `{name}` se sustituye por el campo `name` de la fila. Se puede usar cualquier campo de la fila, también los
  de las columnas ocultas (`hidden="true"`), de modo que el detalle puede mostrar datos que el grid no muestra.
- Cuando el campo es un objeto de celda, se muestra su etiqueta; si no la tiene, su valor.
- Un campo que la fila no tiene no muestra nada. Un texto entre llaves que no es un nombre de campo válido se mantiene tal
  cual.
- El detalle es **texto plano**: el HTML de la plantilla o de los datos se muestra como texto y nunca se interpreta.
- Se conservan los saltos de línea (los espacios consecutivos se reducen a uno). Utilice una sección `CDATA` para las
  plantillas de varias líneas y no sangre sus líneas.
- Declare un único `<row-detail>` por grid. Si hay más, solo se usa el primero.

El elemento `<row-detail>` admite estos atributos:

| Atributo | Uso | Tipo | Descripción | Valores |
|----------|-----|------|-------------|---------|
| style | Opcional | String | Clases CSS que se añaden al área de detalle de cada fila, junto a su propia clase `grid-row-detail` | Nombres de clase separados por espacios. **Ej.** `row-detail-card` |
| print | Opcional | Booleano | Imprime el detalle bajo cada fila cuando se imprime o exporta el grid (PDF, XLSX...). Véase [imprimir el detalle](#printing-the-detail) | El valor por defecto es `false` |

Las clases dan estilo a **toda el área** (fondo, borde, márgenes, tipografía); la plantilla sigue siendo texto plano, por
lo que no se puede dar estilo a sus partes por separado. Defina las clases en los estilos de su aplicación, por ejemplo:

```css
.grid-row-detail.row-detail-card {
  padding: 0.75rem 1rem;
  line-height: 1.7;
  border-left: 4px solid currentColor;
}
```

#### Detalle con un grid anidado {#detail-with-a-nested-grid}

En lugar de una plantilla, el `<row-detail>` puede contener un **grid de solo lectura**, por ejemplo los pedidos del
producto de la fila abierta. Declárelo dentro del `<row-detail>`:

```xml
<grid id="GrdProducts" style="expand" initial-load="query" server-action="data" target-action="ProductList" max="10">
  <column label="COLUMN_PRODUCT" name="name" align="left" charlength="30"/>
  <column label="COLUMN_PRODUCT_ID" name="product" hidden="true"/>
  <row-detail style="row-detail-card">
    <grid id="GrdOrders" server-action="data" target-action="OrdersOfProduct" max="10">
      <column label="COLUMN_ORDER" name="order" align="left" charlength="15"/>
      <column label="COLUMN_STATUS" name="status" align="center" charlength="10"/>
      <button id="ButOrdersHelp" label="BUTTON_HELP" icon="info-circle">
        <button-action type="confirm" target="OrdersHelpMsg"/>
      </button>
    </grid>
  </row-detail>
</grid>
```

o tráigalo de otra pantalla con un [include](include.md) cuyo origen contenga solo ese grid:

```xml
<row-detail style="row-detail-card">
  <include target-screen="ProductOrders" target-source="orders"/>
</row-detail>
```

El grid anidado es una definición de grid normal: las columnas, los componentes y estilos de columna, la ordenación, la
paginación y los botones (de la barra y columnas de botón) funcionan como en cualquier grid.

**Datos de la fila padre.** Cada petición de un grid anidado (sus cargas, ordenaciones y cambios de página, y las acciones
de sus botones) envía cada campo de la fila padre como un valor único con el nombre `<ParentGridId>.row.<column>`,
también los campos de las columnas ocultas. Su consulta los lee con una `<variable>` cuyo `name` es ese parámetro:

```xml
<query id="OrdersOfProduct">
  <table id="Orders"/>
  <field id="OrderId" alias="id"/>
  <field id="OrderCode" alias="order"/>
  <field id="Status" alias="status"/>
  <where>
    <and>
      <filter left-field="ProductId" condition="eq" right-variable="product"/>
    </and>
  </where>
  <variable id="product" type="INTEGER" name="GrdProducts.row.product"/>
</query>
```

Un objeto de celda de la fila padre se envía como su valor. Solo las peticiones de ese grid anidado llevan estos valores.

**Comportamiento del grid anidado.**

- Cada fila abierta tiene **su propia instancia** del grid anidado, con sus propios datos, página y orden: ordenar o
  paginar el grid anidado de una fila no cambia los demás.
- **No es un componente de la pantalla**: no se carga con la pantalla, se carga al abrir su fila y sus valores no forman
  parte de los valores del formulario de la pantalla (los demás botones y grids de la pantalla no los envían).
- El identificador de una instancia es `<nestedGridId>-<rowId>` (por ejemplo `GrdOrders-7`), y el de sus botones
  `<buttonId>-<rowId>`.
- La instancia se elimina al cerrar su fila y cuando el grid padre recarga sus datos (una nueva búsqueda, una recarga, o
  un cambio de página u orden que resuelve el servidor), de modo que no queda ningún estado anidado.
- El grid anidado tiene una altura fija de `18rem` en ambos motores; sus filas se desplazan dentro de él.

Comportamiento:

- Puede haber varias filas abiertas a la vez. El botón no selecciona la fila, y seleccionar una fila no abre su detalle.
- El botón es un botón nativo: se llega a él con la tecla `Tab` y funciona con `Enter` y `Espacio`. Expone `aria-expanded`
  (`true` mientras el detalle está abierto), `aria-controls` (el identificador del detalle) y una etiqueta traducida
  (*Mostrar el detalle de la fila* / *Ocultar el detalle de la fila*).
- Una recarga de los datos cierra todos los detalles: una nueva búsqueda, una recarga, o un cambio de página u orden que
  resuelve el servidor. En un grid que carga todas sus filas (`load-all="true"`), cambiar de página u ordenar en el cliente
  mantiene las filas abiertas.

:::note Límites
- El detalle es una plantilla o un grid anidado, nunca ambos: un `<row-detail>` con texto y un grid hace que la pantalla
  no se cargue y muestre un error.
- Los componentes de un detalle de fila se limitan a **un grid de solo lectura**, directamente o mediante un `include`.
  Cualquier otro componente, un grid `editable` o con `send-operations`, o una `<dependency>` dentro del `<row-detail>`
  hacen que la pantalla no se cargue y muestre un error. Los componentes fuera del detalle no pueden apuntar al grid
  anidado ni a sus botones (`target`).
- Los nombres de columna del grid anidado deben ser distintos de los de los demás grids de la pantalla, como en cualquier
  grid (el esquema de pantalla exige nombres de columna únicos).
- En el motor AngularJS la página de un grid anidado no debe superar las 50 filas (`max`); no se admiten páginas mayores.
- Los grids en árbol (`treegrid="true"`) no muestran el detalle de fila en ningún motor.
- En el motor AngularJS, cuando el grid tiene columnas congeladas (`frozen`), el detalle se muestra solo en la parte con
  desplazamiento; las filas de la parte congelada no crecen.
- El motor AngularJS coloca las filas de un grid con una altura fija, así que un grid con detalle de fila dibuja **todas
  las filas de su página** en lugar de virtualizarlas (el tamaño de página del grid, ver `max`, acota el coste).
:::

#### Imprimir el detalle {#printing-the-detail}

El detalle **no** se imprime salvo que el `<row-detail>` lo pida con `print="true"` (el valor por defecto es `false`, así que
imprimir un grid con detalle no cambia al actualizar). Con él, la impresión del grid (PDF, XLSX y los demás formatos)
escribe el detalle bajo cada fila impresa:

- **Plantilla:** el servidor la renderiza para cada fila con las mismas reglas de `{name}` que la pantalla, como texto
  plano en un bloque a lo ancho del grid. Un campo está disponible cuando el grid lo envía con los datos de impresión (una
  columna `sendable`, oculta o no).
- **Grid anidado:** el servidor ejecuta la consulta (`target-action`) del grid anidado **una vez por fila impresa**, con
  los valores de la fila como `<id del grid padre>.row.<columna>`, como hace la pantalla, e imprime sus filas como tabla.
  Imprime como columnas simples las columnas que el grid anidado imprimiría (`printable`, columnas ocultas y de botón como
  en cualquier grid), hasta su `max` filas por detalle (100 cuando no declara ninguno). Piense en el coste: un grid de 500
  filas ejecuta 500 consultas, por lo que un grid paginado en el servidor con un detalle anidado imprime como máximo 500
  filas (véase el [límite de impresión](../guides/print-guide.md#print-limit)).
- Un detalle hecho con un `include` no se imprime (el servidor no lo resuelve) y el grid se imprime sin él.
- Solo un nivel: un grid anidado no puede tener un detalle propio.
- Un grid que imprime su detalle no agrupa sus filas (la agrupación se ignora en los grids con `row-detail`).

Véase [qué imprime un grid](../guides/print-guide.md#what-a-printed-grid-shows) para el comportamiento en XLSX.

Las aplicaciones de prueba incluyen las pantallas *Row detail* y *Row detail with a grid* (países con los clientes de cada
país, directamente y mediante un include) en el menú de pruebas de la matriz.

## Estructura de columna {#column-structure}

```xml
<column label="[column-label]" name="[column-name]" sort-field="[sort-field]" align="[text-align]" 
        charlength="[column-width-chars]" component="[column-component]" >
  <dependency ...> ... </dependency>
  ...
</column>
```

### Atributos de columna {#column-attributes}

| Atributo   | Uso             | Tipo    | Descripción                                                                                                                                            | Valores                                                                          |
| ---------- | --------------- | ------- | ------------------------------------------------------------------------------------------------------------------------------------------------------ | -------------------------------------------------------------------------------- |
| name       | **Obligatorio** | String  | Identificador de columna. Con fines de referencia                                                                                                      |                                                                                  |
| sort-field | Opcional        | String  | Ordenar por campo (si no treegrid)                                                                                                                     |                                                                                  |
| filter     | Opcional        | String  | Muestra el embudo del [autofiltro de columna](#column-autofilter) en la cabecera                                                                        | `values`, `text`, `number` o `date`. Por defecto: sin filtro                     |
| filter-fields | Opcional     | String  | Campos de la consulta a los que se aplica el [autofiltro de columna](#column-autofilter), unidos por OR. Solo se usa con `filter`                        | Identificadores de campo separados por comas. Por defecto: `sort-field`, si no `name` |
| type       | Opcional        | String  | Tipo de campo (para fines de impresión)                                                                                                                | `string`, `integer`, `float` o `date`                                            |
| hidden     | Opcional        | Boolean | La columna **no** es visible en pantalla. Aun así puede imprimirse, véase [columnas de impresión](#printing-columns)                                                | El valor predeterminado es `false`                                               |
| initial-hidden | Opcional | Boolean | La columna empieza oculta cuando el usuario no tiene disposición guardada, pero aparece en las Columnas (solo motor React) | El valor predeterminado es `false` |
| locked     | Opcional        | Boolean | El usuario no puede ocultar ni mover la columna; aparece en las Columnas marcada y deshabilitada (solo motor React) | El valor predeterminado es `false` |
| printable | Opcional        | String  | Indica si la columna se incluye en el informe impreso. Véase [columnas de impresión](#printing-columns)                                                        | `true` (por defecto) o `false`                                                      |
| align      | Opcional        | String  | La columna **no es** visible                                                                                                                           | `left`, `center` o `right`                                                |
| width      | Opcional        | Entero  | Ancho de la columna en píxeles o en porcentaje.                                                                                                                     | Ej.: `width = "10"` o `width = "20%"` **Nota:** Puede usar el valor '*' para ajuste automático: la columna ocupa el resto del ancho del grid (se ignora su `charlength`), nunca menos que su `min-width`. |
| min-width  | Opcional        | Entero  | Ancho mínimo en píxeles de la columna con `width="*"`, en ambos motores: cuando las demás columnas ocupan el ancho del grid, mantiene este ancho y el grid se desplaza en horizontal en lugar de estrecharla. Se ignora en las demás columnas | Ej.: `min-width="200"`. Sin él la columna puede quedarse sin ancho |
| sortable   | Opcional        | Boolean | El campo es ordenable (si no es treegrid)                                                                                                              | El valor predeterminado es `true`                                           |
| movable    | Opcional        | Boolean | Permite mover la posición de la columna en el grid                                                                                               | El valor predeterminado es `true`                                           |
| sendable   | Opcional        | Boolean | Los datos de columna deben ser enviados al servidor                                                                                                    | El valor predeterminado es `true`                                           |
| charlength | Opcional        | Entero  | Ancho de columna en caracteres                                                                                                                         |                                                                                  |
| label      | Opcional        | String  | Etiqueta de columna                                                                                                                                    | **Nota:** Puedes usar literales [i18n](i18n-internationalization.md)       |
| style      | Opcional        | String  | Columna clase css                                                                                                                                      | Clase bruta a aplicar a la columna                                               |
| component  | Opcional        | String  | Tipo de columna (si editable)                                                                                                                          | Ver [componentes](criteria.md#components)                                        |
| permission | Opcional        | String  | Permisos que necesita el usuario para ver una columna de componente `button`, o de componente `link` con `button-action`. Sustituye a lo que se deduce de los targets de sus acciones. Consulta [elementos de pantalla](../security/permissions.md#screen-elements) | Identificadores de permiso separados por espacios, todos requeridos |
| max        | Opcional        | Entero  | Número máximo de registros a recuperar cuando la columna se inicializa con acción de destino                                                           | El valor predeterminado es `30`                                                  |
| visibility | Opcional        | Boolean | Visibilidad inicial del componente de columna                                                                                                          | El valor predeterminado es `true`                                           |
| frozen     | Opcional        | Boolean | Mantenga la columna fijada fuera del desplazamiento horizontal. **ADVERTENCIA**: No uses este atributo si el encabezado tiene más de una línea de alto. En el motor React las columnas congeladas se mueven a la izquierda y un grid con columnas congeladas mantiene sus filas de una línea (`wrap` y `max-lines` se ignoran); un encabezado agrupado o un grid de árbol todavía no congelan columnas en React | El valor predeterminado es `false`                                               |
| wrap       | Opcional        | Booleano | El texto de las celdas se divide en varias líneas y la fila crece para ajustarse. Ver [texto en varias líneas](#wrapping-text) | El valor por defecto es `false`                                                  |
| max-lines  | Opcional        | Entero  | Número máximo de líneas de una celda con texto en varias líneas; implica `wrap`. Ver [texto en varias líneas](#wrapping-text)   | Un número mayor que `0`                                                          |
| secondary-field  | Opcional | String   | Campo de la fila que se muestra bajo el valor principal, más pequeño y atenuado. Ver [segunda línea, estado y etiquetas](#secondary-line-status-and-chips) | Nombre de otro campo de la fila |
| export-secondary | Opcional | Booleano | Las exportaciones a hoja de cálculo (XLSX, CSV) añaden una columna con el campo secundario justo después de esta. Los documentos lo imprimen bajo el valor, véase [qué imprime un grid](../guides/print-guide.md#what-a-printed-grid-shows) | El valor por defecto es `false`                                                  |
| secondary-label  | Opcional | String   | Título de la columna secundaria exportada                                                                                       | Por defecto: la etiqueta de la columna. **Nota:** Puede usar archivos [i18n](i18n-internationalization.md) (locales) |
| status-field     | Opcional | String   | Campo de la fila con el tono de un estado: el valor se muestra como un punto del tono más el texto                              | `success`, `warning`, `danger`, `info`, `neutral`, `pending`                     |
| chips            | Opcional | Booleano | El valor es una lista que se muestra como etiquetas (chips)                                                                     | El valor por defecto es `false`                                                  |
| chip-separator   | Opcional | String   | Separador de los elementos de una columna `chips`                                                                               | El valor por defecto es `,`                                                      |
| max-chips        | Opcional | Entero   | Número de etiquetas que se muestran; el resto se agrupan en una etiqueta "+n"                                                   | Un número mayor que `0`                                                          |
| bar-min          | Opcional | Número   | Extremo inferior de la escala de una columna `progress`. Ver [opciones de la barra](#progress-bar-options) (solo motor React)   | El valor por defecto es `0`                                                      |
| bar-max          | Opcional | Número   | Extremo superior de la escala de una columna `progress`                                                                         | El valor por defecto es `100`                                                    |
| bar-second-field | Opcional | String   | Campo de la fila que se dibuja como una segunda barra, del mismo grosor, bajo la principal                                      | Nombre de otro campo de la fila                                                  |
| bar-stack-fields | Opcional | String   | Campos de la fila que se dibujan como segmentos consecutivos de la barra                                                        | Nombres de campos separados por comas                                            |
| bar-leaf-only    | Opcional | Booleano | En un grid en árbol, solo las hojas dibujan la barra                                                                            | El valor por defecto es `false`                                                  |
| avatar-field     | Opcional | Cadena   | Campo de la fila con el nombre (o las iniciales) a partir del que se construye el avatar previo al valor. Ver [avatar](#avatar)  | Nombre de otro campo de la fila                                                  |
| avatar-tone-field | Opcional | Cadena  | Campo de la fila con el tono del avatar                                                                                         | `primary`, `info`, `success`, `warning`, `danger`, `neutral`                     |
| swatch-field     | Opcional | Cadena   | Campo de la fila con un color que se dibuja como un círculo antes del valor, en el lugar del avatar. Ver [muestra de color](#swatch) | Un nombre de paleta de AWE 5 o un hexadecimal `#RGB` / `#RRGGBB`               |
| icon-field       | Opcional | Cadena  | Campo de la fila con un icono que se muestra antes del valor; con `status-field` ocupa el lugar del punto. Véase [icono](#icon) | Nombre de otro campo de la fila                                                  |

> **Nota:** Cuando una columna es editable (tiene un *componente*) todos los atributos de criterios pueden ser usados en la columna. Ver **[criterios atributos](criteria.md#criteria-structure)** para más referencias.

### Texto en varias líneas {#wrapping-text}

Por defecto el texto de una celda ocupa una sola línea y se corta con puntos suspensivos cuando no cabe en el ancho de la
columna. Una columna puede declarar que su texto se divide en varias líneas, y la fila crece para ajustarse a la celda más
alta. Funciona en **ambos motores de cliente** y un grid sin estos atributos se muestra exactamente igual que antes.

```xml
<grid id="GrdComments" style="expand" initial-load="query" server-action="data" target-action="CommentList">
  <column label="Code" name="code" align="left" charlength="8"/>
  <column label="Title" name="title" align="left" charlength="16" wrap="true"/>
  <column label="Description" name="description" align="left" charlength="30" max-lines="3"/>
</grid>
```

- `wrap="true"` muestra el texto completo en tantas líneas como necesite.
- `max-lines="N"` limita el texto a `N` líneas. Si el texto es más largo, la línea `N` termina en puntos suspensivos y el
  texto completo se muestra en un tooltip al pasar el ratón y al recibir el foco del teclado (se puede llegar a las celdas
  cortadas con la tecla `Tab` y `Esc` cierra el tooltip). `max-lines` implica `wrap`, salvo que la columna declare
  `wrap="false"`.
- El resto de columnas mantienen su única línea. La selección, la ordenación, la edición en línea y los atajos de teclado del
  grid funcionan como siempre con filas más altas.
- `row-height` es la altura **mínima** de las filas de un grid, tenga o no columnas de varias líneas, en ambos motores.
  Los grids en árbol lo ignoran.

Un texto que no se divide y no cabe en el ancho de su columna siempre expone su valor completo: en el motor React, las
celdas de texto y las cabeceras lo muestran como tooltip (el motor AngularJS ya lo hacía en las celdas).

:::note Límites
- Solo se divide el texto de las celdas estándar. Las celdas de columnas con `component` mantienen su propia disposición.
- El motor AngularJS coloca las filas de un grid con una altura fija, así que un grid con columnas de varias líneas dibuja
  **todas las filas de su página** en lugar de virtualizarlas (el tamaño de página del grid, ver `max`, acota el coste). Un
  grid con columnas congeladas (`frozen`) o un grid de árbol mantiene sus filas de una línea en ese motor.
:::

Las aplicaciones de prueba incluyen la pantalla *Wrapping cells* en el menú de pruebas de la matriz, con 100 filas de
columnas de varias líneas.

### Segunda línea, estado y etiquetas {#secondary-line-status-and-chips}

Una celda estándar puede mostrar más que su valor sin HTML en los datos: una segunda línea bajo el valor principal, un
estado (un punto de un tono más el texto) o una lista de etiquetas (chips). Funciona en **ambos motores de cliente**, las
filas crecen para ajustarse (también con [texto en varias líneas](#wrapping-text)) y un grid sin estos atributos se
muestra exactamente igual que antes.

<img alt="Grid con segunda línea, estados y etiquetas" src={require('@docusaurus/useBaseUrl').default('img/GridCellsSecondaryStatusChips.png')} />

```xml
<grid id="GrdUsers" style="expand" initial-load="query" server-action="data" target-action="UserList">
  <column label="User" name="user" charlength="30" secondary-field="login" export-secondary="true" secondary-label="Login"/>
  <column label="Status" name="status" charlength="18" status-field="tone"/>
  <column label="Teams" name="teams" charlength="24" chips="true" max-chips="2"/>
  <column label="Login" name="login" hidden="true"/>
  <column label="Tone" name="tone" hidden="true"/>
</grid>
```

| Atributo           | JSON              | Por defecto               | Descripción                                                                                        |
|--------------------|-------------------|---------------------------|----------------------------------------------------------------------------------------------------|
| `secondary-field`  | `secondaryField`  |                           | Nombre de otro campo de la fila, que se muestra bajo el valor principal, más pequeño y atenuado. Vacío: solo la línea principal |
| `export-secondary` | `exportSecondary` | `false`                   | Las exportaciones a hoja de cálculo (XLSX, CSV) añaden una columna con el campo secundario justo después de la principal. El PDF y los demás documentos imprimen la segunda línea bajo el valor, en la misma celda, diga lo que diga este atributo |
| `secondary-label`  | `secondaryLabel`  | la etiqueta de la columna | Título (clave i18n) de la columna secundaria exportada                                             |
| `status-field`     | `statusField`     |                           | Nombre de un campo de la fila con el tono: `success`, `warning`, `danger`, `info`, `neutral` o `pending` (el tono informativo con borde discontinuo, para un estado que espera, como una ejecución pendiente de confirmación). El tono se recorta y se pasa a minúsculas; un tono desconocido o vacío es `neutral` |
| `chips`            | `chips`           | `false`                   | El valor se divide por `chip-separator`, cada elemento se recorta, los vacíos se descartan y cada uno se muestra como una etiqueta |
| `chip-separator`   | `chipSeparator`   | `,`                       | Separador de los elementos de una columna `chips`                                                  |
| `max-chips`        | `maxChips`        |                           | Muestra las `N` primeras etiquetas y una etiqueta "+n" cuyo tooltip y etiqueta accesible listan los elementos ocultos |

- `chips` y `status-field` son excluyentes: con `chips="true"` el estado se ignora. `secondary-field` se combina con
  texto plano y con un estado.
- Las columnas con `component` ignoran las tres funciones, salvo `secondary-field` en una columna `component="progress"`:
  la barra se muestra arriba y el texto secundario debajo (por ejemplo una barra de duración con el tiempo transcurrido),
  y en una columna `component="link"`: el texto secundario va en una línea bajo el enlace, cortado con puntos suspensivos
  y con su texto completo como tooltip (por ejemplo la descripción de una tarea bajo su nombre).
- El tono de un estado nunca se transmite solo con el color: el punto siempre va con el texto.
- Un estado más largo que su columna termina en puntos suspensivos y su tooltip (`title`) muestra el texto completo.
- Los valores se muestran siempre como **texto, nunca como HTML**: un valor como `<b>bold</b>` se muestra literalmente.
- La ordenación y el filtrado usan el valor principal. Las exportaciones a hoja de cálculo escriben el valor principal y, con
  `export-secondary="true"`, el valor secundario en su propia columna, titulada con `secondary-label` y con el ancho y la
  alineación de la columna principal.

:::note Datos de los campos secundario y de estado
Los grids cargados por consulta leen los valores secundario y de estado de la fila en el servidor. Los grids cuyos datos de
impresión envía el cliente (grids `load-all`, editables o multioperación) envían, además de sus columnas, el campo
secundario y el campo de estado de las columnas impresas, así que no tienen que ser columnas del grid (también pueden
ser `hidden="true"`, como `login` en el ejemplo).
:::

#### Ejemplo: usuarios con su cuenta y su estado {#example-users-with-their-account-and-state}

La query devuelve los valores principales y los campos que leen las celdas: `account` para la segunda línea y `tone`
para el estado (el texto del estado se puede traducir; el tono no).

```xml
<query id="UserStateList">
  <table id="ope" alias="ope"/>
  <field id="IdeOpe" table="ope" alias="id"/>
  <field id="OpeNam" table="ope" alias="name"/>
  <field id="l1_nom" table="ope" alias="login"/>
  <field id="EmlAdr" table="ope" alias="email"/>
  <!-- Segunda línea: usuario y email en un solo campo -->
  <computed alias="account" format="[login] · [email]"/>
  <!-- Estado: el texto y su tono, calculados a partir del indicador de activo -->
  <case alias="state">
    <when left-field="l1_act" condition="eq">
      <right-operand><constant value="0" type="INTEGER"/></right-operand>
      <then><constant value="Inactive"/></then>
    </when>
    <else><constant value="Active"/></else>
  </case>
  <case alias="tone">
    <when left-field="l1_act" condition="eq">
      <right-operand><constant value="0" type="INTEGER"/></right-operand>
      <then><constant value="neutral"/></then>
    </when>
    <else><constant value="success"/></else>
  </case>
</query>
```

```xml
<grid id="GrdUserState" style="expand" initial-load="query" server-action="data" target-action="UserStateList">
  <column label="PARAMETER_USER" name="name" sort-field="name" charlength="30"
          secondary-field="account" export-secondary="true" secondary-label="PARAMETER_EMAIL"/>
  <column label="PARAMETER_STATUS" name="state" sort-field="state" charlength="16" status-field="tone"/>
  <!-- Los campos que leen las celdas, también como columnas ocultas (los necesita la exportación de los grids que envía el cliente) -->
  <column name="account" hidden="true"/>
  <column name="tone" hidden="true"/>
</grid>
```

Una lista en un solo campo (por ejemplo `Sales;Finance;Support`) se muestra como etiquetas; aquí con `;` como
separador y como mucho tres etiquetas más "+n":

```xml
<column label="PARAMETER_ROLES" name="roles" charlength="30" width="*" chips="true" chip-separator=";" max-chips="3"/>
```

#### Avatar {#avatar}

Una columna puede mostrar un pequeño avatar redondo con iniciales antes de su valor (y de su segunda línea), como la lista
de usuarios del sistema de diseño. El avatar se construye a partir de un campo de la fila con un nombre: el motor toma la
primera letra de su primera y de su última palabra que empiezan por una letra, en mayúsculas (`Carmen Fernández` es `CF`,
`Pat de la Vega` es `PV`, `admin` es `A`), la misma regla que el avatar de la cabecera de React.

```xml
<column label="PARAMETER_USER" name="FulNam" sort-field="FulNam" charlength="30" width="*"
        secondary-field="UsrSec" avatar-field="Ini" avatar-tone-field="IniTon"/>
<column name="Ini" hidden="true"/>
<column name="IniTon" hidden="true"/>
```

| Atributo            | JSON              | Por defecto | Descripción                                                                                                |
|---------------------|-------------------|-------------|------------------------------------------------------------------------------------------------------------|
| `avatar-field`      | `avatarField`     |             | Nombre de un campo de la fila con el nombre (o las iniciales separadas por espacios) a partir del que se construye el avatar. Vacío o sin letras: sin avatar, y un espacio vacío del mismo tamaño mantiene alineados los valores de la columna |
| `avatar-tone-field` | `avatarToneField` | `neutral`   | Nombre de un campo de la fila con el tono: `primary`, `info`, `success`, `warning`, `danger` o `neutral`. El tono se recorta y se pasa a minúsculas; un tono desconocido o vacío es `neutral` |

- Se combina con `secondary-field` y `status-field`; las columnas con un `component` lo ignoran.
- El avatar es decorativo (`aria-hidden`): el valor de la celda es su texto accesible. Sus iniciales son texto, nunca HTML.
- La ordenación, el filtrado, la impresión y la exportación usan solo el valor principal.
- Para dar a cada registro un color estable, calcula el tono a partir de su identificador en la consulta, por ejemplo su
  identificador módulo el número de tonos traducido con un grupo de enumerados (la pantalla de usuarios lo hace con
  `user-avatar-tone`):

```xml
<operation operator="MOD" alias="IniIdx">
  <field id="IdeOpe" table="ope"/>
  <constant value="6" type="INTEGER"/>
</operation>
<computed format="[IniIdx]" alias="IniTon" translate="user-avatar-tone"/>
```

#### Muestra de color {#swatch}

Una columna puede mostrar un pequeño círculo relleno con un color de la fila antes de su valor (y de su segunda línea), en
el lugar del avatar, como hace la pantalla de temas con el color primario de cada tema. El color se lee de un campo de la
fila: un nombre de paleta de AWE 5, que se dibuja con su tono `500` de los tokens de diseño
(`var(--awe-palette-<nombre>-500)`), o un color hexadecimal.

```xml
<column label="PARAMETER_THEME" name="NamVal" sort-field="NamVal" charlength="30" width="*"
        secondary-field="ThmSec" swatch-field="Pri"/>
<column name="Pri" hidden="true"/>
```

| Atributo       | JSON          | Descripción                                                                                                       |
|----------------|---------------|-------------------------------------------------------------------------------------------------------------------|
| `swatch-field` | `swatchField` | Nombre de un campo de la fila con el color: `red`, `orange`, `amber`, `yellow`, `lime`, `green`, `emerald`, `teal`, `cyan`, `sky`, `blue`, `indigo`, `violet`, `purple`, `fuchsia`, `pink`, `rose`, `slate`, `gray`, `zinc`, `neutral` o `stone` (recortado, en mayúsculas o minúsculas), o un hexadecimal `#RGB` / `#RRGGBB`. Cualquier otro valor no dibuja el círculo: un espacio vacío del mismo tamaño mantiene alineados los valores de la columna |

- Solo esos valores llegan al estilo del círculo: el cliente comprueba el valor contra los nombres de paleta y un patrón
  hexadecimal, de modo que un campo nunca puede inyectar otro CSS.
- Si la columna tiene también `avatar-field`, se muestra la muestra de color mientras la fila tenga un color válido, y el
  avatar en otro caso.
- Se combina con `secondary-field` y `status-field`; las columnas con un `component` lo ignoran.
- El círculo es decorativo (`aria-hidden`): el valor de la celda es su texto accesible. La ordenación, el filtrado, la
  impresión y la exportación usan solo el valor principal.

#### Icono {#icon}

Una columna puede mostrar un icono de la fila antes de su valor, como la columna de doble factor de la pantalla de
usuarios. El icono se lee de un campo de la fila (`lucide:shield-check`, `fa-check`... como cualquier icono de las
pantallas). Con `status-field` el icono ocupa el lugar del punto y el estado es una píldora: totalmente redondeada, con
un borde de su tono (discontinuo en `pending`), en ambos motores. Una fila sin icono muestra la píldora solo con su
texto. Con `secondary-field` se añade una línea bajo la píldora, como la hora de vencimiento de una ejecución en espera en
la pantalla Actividad del planificador:

```xml
<column label="PARAMETER_STATUS" name="ExeStaTxt" charlength="18" status-field="ExeStaTon" icon-field="ExeStaIcn"
        secondary-field="ExeDueLbl"/>
```

```xml
<column label="PARAMETER_2FA" name="2faTxt" sort-field="2fa" charlength="12" status-field="2faTon" icon-field="2faIcn"/>
<column name="2faTon" hidden="true"/>
<column name="2faIcn" hidden="true"/>
```

| Atributo     | JSON        | Por defecto | Descripción                                                                                                              |
|--------------|-------------|-------------|--------------------------------------------------------------------------------------------------------------------------|
| `icon-field` | `iconField` |             | Nombre de un campo de la fila con el icono. Vacío, o un nombre de Lucide desconocido: sin icono (y, en un estado, sin punto) |

- Se combina con `status-field`, `secondary-field` y `avatar-field`; las columnas con `chips="true"` o con un `component`
  lo ignoran.
- En una columna con `wrap` o `max-lines` el texto pasa a varias líneas con su icono. Con `secondary-field` y `max-lines`,
  la línea principal ocupa hasta `max-lines` líneas y termina en puntos suspensivos, con su texto completo al pasar el
  ratón y al recibir el foco.
- El icono es decorativo (`aria-hidden`): el valor de la celda es su texto accesible, así que da a cada fila un texto (por
  ejemplo `Activado` y `Desactivado`), no solo un icono.
- La ordenación, el filtrado, la impresión y la exportación usan solo el valor principal.
- La pantalla de usuarios calcula los tres campos en `UsrLst`: el texto traducido (`user-2fa-label`), el icono solo cuando
  el doble factor está activado y un tono constante `neutral`:

```xml
<case alias="2faIcn">
  <when left-field="enable2fa" left-table="ope" condition="eq" right-variable="One">
    <then><constant value="lucide:shield-check"/></then>
  </when>
  <else><constant value=""/></else>
</case>
<constant value="neutral" alias="2faTon"/>
```

Las aplicaciones de prueba incluyen la pantalla *Secondary line, status and chips* en el menú de pruebas de la matriz (la
columna del usuario tiene un avatar).

### Columnas de impresión {#printing-columns}

Cuando se imprime una pantalla (véase la [guía del motor de impresión](../guides/print-guide.md)), cada grid decide qué columnas van al informe mediante el atributo `printable` de la columna:

| `printable` | Impreso en PDF, DOCX y TEXT         | Impreso en XLSX y CSV               |
| ----------- | ----------------------------------- | ----------------------------------- |
| sin definir | Solo cuando la columna está en pantalla | Solo cuando la columna está en pantalla |
| `true`      | Siempre, incluso si `hidden="true"` | Siempre, incluso si `hidden="true"` |
| `excel`     | Nunca                               | Siempre, incluso si `hidden="true"` |
| `false`     | Nunca                               | Nunca                               |

Las [columnas de botón](#button-column-component) (`component="button"`) nunca se imprimen ni se exportan, sea cual sea
su valor de `printable`.

Los dos motores aplican estas reglas y el servidor las vuelve a aplicar, así que una columna con `printable="false"` nunca
está en el informe, envíe lo que envíe el cliente.

Lo que imprime cada columna (segundas líneas, estados, chips, barras de progreso, sparklines, texto con formato) se explica
en [qué imprime un grid](../guides/print-guide.md#what-a-printed-grid-shows).

«En pantalla» significa que la columna no es `hidden="true"` y que no se ha ocultado en tiempo de ejecución mediante una acción de dependencia `hide-column`. Declarar `printable="true"`, `printable="excel"` o `printable="false"` tiene prioridad sobre el estado de la pantalla.

Esto permite mostrar un valor con estilo en pantalla y exportar el valor sin formato:

```xml
<grid id="GrdAmounts" server-action="data" target-action="QryAmounts" load-all="true">
  <!-- Shown on screen with HTML styling, excluded from the report -->
  <column label="AMOUNT" name="Amount" align="right" charlength="20" printable="false"/>
  <!-- Hidden on screen, printed as a numeric value in every format -->
  <column label="AMOUNT" name="AmountRaw" align="right" charlength="20" hidden="true" type="float" printable="true"/>
  <!-- Hidden on screen, exported to the spreadsheet only -->
  <column label="INTERNAL_CODE" name="Code" charlength="10" hidden="true" printable="excel"/>
</grid>
```

Tenga en cuenta lo siguiente:

- Una columna impresa necesita sus datos en el cliente, por lo que debe ser `sendable` (el valor por defecto). Una columna `sendable="false"` aparece en la cabecera del informe con celdas vacías.
- Use `type` (`string`, `integer`, `float`, `date`) en las columnas impresas para que las celdas de la hoja de cálculo tengan el formato correcto.
- Las columnas dentro de un `group-header` mantienen su agrupación en el informe. Las columnas del grupo que no se imprimen en un formato se omiten, y la cabecera del grupo desaparece cuando ninguna de sus columnas se imprime.
- Cuando una petición de impresión mezcla formatos de hoja de cálculo y de documento y alguna columna es `printable="excel"`, AWE diseña el informe dos veces, una por cada tipo de salida. Los grids que se imprimen desde una consulta ejecutan esa consulta una vez por diseño.
- Los valores `all` y `tab`, admitidos por el esquema en versiones anteriores, se han eliminado. Sustituya `all` por `true`.

### Componentes de columna {#column-components}

| Componente           | Descripción                                                                                                           |
| -------------------- | --------------------------------------------------------------------------------------------------------------------- |
| text                | Componente de columna de texto. Ver el [criterio de texto](criteria.md#text-criterion)                               |
| password           | Componente de columna de contraseña. Ver el criterio de [contraseña](criteria.md#password-criterion)                  |
| textarea             | Textarea column component. See [textarea criterion](criteria.md#textarea-criterion)                                   |
| numeric              | Componente numérico de columna. Ver el [criterio numérico](criteria.md#numeric-criterion)                            |
| date                | Componente de columna de fecha. Ver el [criterio de fecha](criteria.md#date-criterion)                               |
| time               | Componente de columna de tiempo. Ver el [criterio de tiempo](criteria.md#time-criterion)                             |
| filtered-date       | Componente de columna de fecha filtrado. Ver el criterio de fecha [filtrado](criteria.md#filtered-date-criterion)     |
| select          | Seleccionar componente de columna. Ver [seleccionar el criterio](criteria.md#select-criterion)                        |
| suggest              | Sugerir componente de columna. Ver [criterio de sugerencia](criteria.md#suggest-criterion)                            |
| select-multiple | Seleccione un componente de columna múltiple. See [select multiple criterion](criteria.md#multiple-select-criterion)  |
| suggest-multiple     | Sugerir el componente de múltiples columnas. See [suggest multiple criterion](criteria.md#multiple-suggest-criterion) |
| checkbox              | Componente de columna Checkbox. See [checkbox criterion](criteria.md#checkbox-criterion)                              |
| radio                 | Componente de columna Radio: las opciones de una lista como una fila de botones de opción. Ver [componente de columna radio](#radio-column-component) |
| button-radio          | Componente de columna Radio: las opciones de una lista como una barra de botones unidos. Ver [componente de columna radio](#radio-column-component) |
| color                | Componente de columna de color. Ver el [criterio de color](criteria.md#color-criterion)                              |
| uploader             | Componente de columna del cargador. Ver el [criterio de carga de archivos](criteria.md#uploader-criterion)                   |
| text-view       | Componente de columna de vista de texto. Ver el [criterio de vista de texto](criteria.md#text-view-criterion)        |
| formatted-text     | Componente de columna de texto HTML. Ver [componente de texto formateado](#formatted-text-column-component)           |
| icon                 | Componente de columna de icono. Muestra el [icono](icons.md) cuyo nombre es el valor de la celda.                     |
| image               | Componente de columna de imagen. Utilícelo para mostrar imágenes en una columna.                                      |
| button               | Componente que permite al usuario hacer clic en un botón que lanza un conjunto de `button-action`                      |
| progress             | Componente de columna de progreso. Útil para mostrar una barra de progreso en una columna. Ver [progreso](#progress-column-component) |
| sparkline            | Componente de columna sparkline: un pequeño gráfico de línea, barras o área de una serie de números. Ver [componente de columna sparkline](#sparkline-column-component) |
| status-strip         | Componente de columna de tira de estados: una barra por estado (por ejemplo, las últimas ejecuciones de una tarea), con su etiqueta y su título como tooltip. Ver [componente de columna de tira de estados](#status-strip-column-component) |
| link                 | Componente de columna de enlace: abre la URL de la celda en una página nueva, o lanza los `button-action` de la columna. Ver [componente de columna de enlace](#link-column-component) |


### Estilo específico de fila {#specific-row-style}

Cuando necesite establecer un estilo específico para todas las celdas de una fila (p. ej.: cambiar el color de fondo), puede añadir un nuevo campo llamado `_style_` con el nombre del estilo CSS.

```xml
<query id="MyQuery" >
    <field id="_style_" alias="_style_" variable="styleClass"/>
    <variable id="styleClass" type="STRING" value="red"/>
</query>
```

### Clases de tema {#theme-classes}

AWE proporciona clases CSS listas para usar para dos aspectos habituales de un grid. Están disponibles en **ambos motores
de cliente y en todos los temas**, claros u oscuros, por lo que una aplicación no necesita escribir su propio CSS.

#### Grid sin fila de cabecera {#grid-without-header-row}

Añada la clase `grid-no-header` al `style` del grid. La fila de cabecera se oculta pero sigue participando en la
disposición de las columnas, de modo que estas mantienen sus anchos (`charlength` y `width`). Es útil para listas compactas.

```xml
<grid id="GrdCompactList" style="expand grid-no-header" initial-load="query" server-action="data" target-action="CompactList">
  <column label="Name" name="name" align="left" charlength="30"/>
  <column label="Description" name="description" align="left" charlength="40"/>
</grid>
```

:::note
La cabecera no está disponible para los lectores de pantalla mientras está oculta, ni tampoco los controles de
ordenación, filtro y menú de columna de la cabecera. Utilice la clase en grids que no los necesiten.
:::

#### Celdas coloreadas por escala (mapas de calor) {#colour-scaled-cells-heat-maps}

La consulta asigna una de las siguientes clases a cada celda con el atributo `style` de una
[celda compuesta](#standard-cell-without-components). Cada clase pinta toda la celda y establece su propio color de texto,
de modo que el texto mantiene un contraste de al menos 4,5:1 (WCAG AA) en todos los temas.

| Escala                        | Clases                                              | Úsela para                                  |
|-------------------------------|-----------------------------------------------------|---------------------------------------------|
| Secuencial (azul)             | `scale-seq-1` (la más baja) a `scale-seq-5` (la más alta) | Valores que van de bajos a altos      |
| Divergente, positiva (verde)  | `scale-pos-1` (la más baja) a `scale-pos-5` (la más alta) | Valores por encima de la referencia (p. ej. ganancias) |
| Divergente, negativa (roja)   | `scale-neg-1` (la más baja) a `scale-neg-5` (la más alta) | Valores por debajo de la referencia (p. ej. pérdidas)  |

Por ejemplo, una consulta que colorea el importe en la escala positiva o negativa según su valor:

```xml
<query id="Results">
  <table id="Results"/>
  <field id="Name" alias="name"/>
  <field id="Amount" alias="amount" noprint="true"/>
  <compound alias="result">
    <computed alias="value" format="[amount]"/>
    <computed alias="label" format="[amount]"/>
    <computed alias="style" format="[amount] &lt; -50 ? 'scale-neg-5' : [amount] &lt; 0 ? 'scale-neg-2' : [amount] &lt; 50 ? 'scale-pos-2' : 'scale-pos-5'" eval="true"/>
  </compound>
</query>
```

Las aplicaciones de prueba incluyen las pantallas *Grid without header* y *Colour scales* en el menú de la matriz de
pruebas, con un ejemplo de cada clase.

### Componentes de columna específicos {#specific-column-components}

Existen varios componentes desarrollados específicamente para ser utilizados en células de la red. Estos componentes necesitan una estructura especial en la consulta que los llene:

```xml
<compound alias="specialCell">
  <computed alias="value" format="xxx"/>  
  <computed alias="label" format="xxx" translate="EnumTranslate"/>
</compound>
```

Estas son las células que utilizan la estructura especial:

#### Celda estándar sin componentes {#standard-cell-without-components}

Cuando se envía una **estructura compuesta** a una celda estándar, se pueden utilizar los siguientes atributos:

| Atributo | Descripción                                                                                                               |
| -------- | ------------------------------------------------------------------------------------------------------------------------- |
| value    | Valor que se enviará al servidor                                                                                          |
| label    | Texto que se mostrará. Puedes usar [i18n](i18n-internationalization.md) archivos (locales)                                |
| title    | Texto a mostrar cuando mueve el ratón sobre el icono. Puedes usar [i18n](i18n-internationalization.md) archivos (locales) |
| style    | Clase CSS para formatear el contenido                                                                                     |

#### Componente de columna de vista de texto {#text-view-column-component}

Este componente es muy útil para mostrar un texto con estilo dentro de un grid con un icono. Los **atributos compuestos** para rellenar este componente son los siguientes:

| Atributo | Descripción                                                                                                                   |
| -------- | ----------------------------------------------------------------------------------------------------------------------------- |
| value    | Valor que se enviará al servidor                                                                                              |
| label    | Texto que se mostrará. Puedes usar [i18n](i18n-internationalization.md) archivos (locales)                                    |
| title    | Texto a mostrar cuando mueve el ratón sobre el icono. Puedes usar [i18n](i18n-internationalization.md) archivos (locales)     |
| icon     | Clase de icono. Puedes consultar todos los conjuntos de iconos en la pantalla [icons](icons.md)                                                         |
| unit     | Etiqueta unitaria (se muestra en la derecha de la celda). Puedes usar [i18n](i18n-internationalization.md) archivos (locales) |
| style    | Clase CSS para formatear el contenido                                                                                         |

#### Componente de columna de icono {#icon-column-component}

<img alt="IconColumn" src={require('@docusaurus/useBaseUrl').default('img/IconColumn.png')} />

Este componente es muy útil para mostrar un icono dentro de un grid. Los **atributos compuestos** para rellenar este componente son los siguientes:

| Atributo | Descripción                                                                                                               |
| -------- | ------------------------------------------------------------------------------------------------------------------------- |
| value    | Valor que se enviará al servidor                                                                                          |
| label    | Texto a mostrar cuando mueve el ratón sobre el icono. Puedes usar [i18n](i18n-internationalization.md) archivos (locales) |
| title    | Texto a mostrar cuando mueve el ratón sobre el icono. Puedes usar [i18n](i18n-internationalization.md) archivos (locales) |
| icon     | Clase de icono. Puedes consultar todos los conjuntos de iconos en la pantalla [icons](icons.md)                                                     |
| style    | Clase CSS para formatear el contenido                                                                                     |

#### Componente de columna de texto con formato {#formatted-text-column-component}

Este componente se utiliza para mostrar código HTML dentro de un grid. Funciona como una
[vista de texto](#text-view-column-component) (solo lectura, lanza un evento `click` y acepta `icon`, `unit` y `style`),
pero su etiqueta se pinta como HTML en lugar de como texto plano. La etiqueta no se traduce.

El HTML se sanea antes de mostrarse, de modo que los scripts, los manejadores de eventos y el resto de contenido activo
nunca llegan a la página. En el cliente React la etiqueta solo conserva las etiquetas de formato de texto (`b`,
`strong`, `i`, `em`, `u`, `s`, `small`, `mark`, `span`, `p`, `br`, `h1`-`h6`, listas, `code`, `pre`, `blockquote`...),
los enlaces y los atributos `class`, `href`, `target` y `title`. Se eliminan las imágenes, los marcos, los estilos en
línea y los enlaces `javascript:`. Es la misma política que la del texto de cualquier otra celda del grid.

#### Componente de columna de imagen {#image-column-component}

<img alt="Columna" src={require('@docusaurus/useBaseUrl').default('img/ImageColumn.png')} />

Este componente se utiliza para mostrar una imagen dentro de un grid. Los **atributos compuestos** para rellenar este componente son los siguientes:

| Atributo | Descripción                                                                                                               |
| -------- | ------------------------------------------------------------------------------------------------------------------------- |
| value    | Valor que se enviará al servidor                                                                                          |
| label    | Texto alternativo. Puedes usar [i18n](i18n-internationalization.md) archivos (locales)                                    |
| title    | Texto a mostrar cuando mueve el ratón sobre el icono. Puedes usar [i18n](i18n-internationalization.md) archivos (locales) |
| image   | Ruta de imagen                                                                                                            |
| style    | Clase CSS para formatear el contenido                                                                                     |

#### Componente de columna del botón {#button-column-component}

<img alt="Columna del botón" src={require('@docusaurus/useBaseUrl').default('img/DialogColumn.png')} />

Una columna de botón es un componente que permite lanzar un conjunto de `button-action` definido en columna.

| Atributo | Descripción                                                                                                               |
| -------- | ------------------------------------------------------------------------------------------------------------------------- |
| value    | Valor que se enviará al servidor                                                                                          |
| label    | Texto a mostrar en el botón. Puedes usar [i18n](i18n-internationalization.md) archivos (locales)                          |
| title    | Texto a mostrar cuando mueve el ratón sobre el botón. Puedes usar [i18n](i18n-internationalization.md) archivos (locales) |
| icon     | Clase de icono para mostrar en el botón. Puedes consultar todos los conjuntos de iconos en la pantalla [icons](icons.md)                           |
| style    | Clase CSS para formatear el contenido                                                                                     |

`label`, `title`, `icon` y `style` pueden ser atributos de la columna (iguales para todas las filas) o venir en los datos
de la celda (sustituyen a los de la columna). Los estilos `btn-*` y `no-label` de los [estilos del botón](button.md#button-styles)
también se aplican a los botones de la columna (`btn-ghost` para las acciones de fila). Un estilo `no-btn` de la celda (un
botón sin fondo) se dibuja como `btn-ghost` en ambos motores.

- **El botón actúa sobre su fila.** Un clic en el botón de una fila selecciona esa fila, y solo ella, antes de que se
  ejecuten sus acciones, de modo que las dependencias de la fila seleccionada (un panel lateral que se rellena con la
  fila, por ejemplo) y los parámetros que envían las acciones son los de esa fila. Una fila que ya es la única
  seleccionada se deja como está (una fila en edición sigue en edición). En un *grid* multiselección se deseleccionan
  las demás filas. Lo hacen los dos motores cliente.
- **Celdas solo con icono.** Un botón de celda sin etiqueta muestra solo su icono; su `title` (el de la celda, si no el
  de la columna) es su tooltip y su nombre accesible.
- **Las columnas de botón son acciones, no datos.** Nunca se listan en las Columnas de la [barra de herramientas](#toolbar)
  y nunca se imprimen ni se exportan (Excel, CSV, PDF, impresión), sea cual sea su valor de `printable`, en ambos motores
  y en el servidor. Las columnas de acciones de fila tampoco suelen ordenarse ni enviarse: `sortable="false" sendable="false"`.

Acciones de fila como en el sistema de diseño de AWE 5, un lápiz que edita la fila y unos puntos suspensivos que abren el
[menú contextual](context-menu.md#opening-the-menu-from-a-button) del *grid*:

```xml
<column name="EdtBtn" component="button" icon="lucide:pencil" title="BUTTON_EDIT" style="btn-ghost no-label"
        align="center" charlength="4" sortable="false" sendable="false">
  <button-action type="value" target="PnlMod" value="edit" />
  <button-action type="dialog" target="PnlUsr" />
</column>
<column name="MorBtn" component="button" icon="lucide:ellipsis" title="BUTTON_MORE_ACTIONS" style="btn-ghost no-label"
        align="center" charlength="4" sortable="false" sendable="false">
  <button-action type="show-context-menu" />
</column>
```

#### Componente de columna de enlace {#link-column-component}

Una columna de enlace muestra la celda como un enlace. Su `label` (el de la celda, si no su valor) es el texto del
enlace y su `title` el tooltip, como en una [columna de botón](#button-column-component): el `title` de la celda, si no
el atributo `title` de la columna, con o sin `button-action`; sin ningún título el enlace no tiene tooltip. Tanto el
label como el title pueden venir en los datos de la celda.

- **Sin `button-action`**, el valor de la celda es una URL que se abre en una página nueva (`target="_blank"`). El
  enlace lo avisa: un icono pequeño de enlace externo sigue a su texto, y los lectores de pantalla anuncian «(se abre
  en una pestaña nueva)» (locale `LINK_OPENS_IN_NEW_TAB`). Un enlace con `button-action` no tiene ninguno de los dos.
- **Con `button-action`**, el enlace los lanza como lo hace una [columna de botón](#button-column-component): un clic o
  la tecla Intro selecciona la fila del enlace, y solo ella, y después ejecuta las acciones, de modo que los parámetros
  que envían son los valores de esa fila. El enlace no tiene URL. El atributo `permission` y la autorización de las
  acciones se le aplican como a una columna de botón.

Ambos motores cliente lo dibujan. Un enlace que abre la pantalla del flujo de cada fila:

```xml
<column name="ExeRun" label="PARAMETER_ACTIVITY_FLOW_RUN" component="link" title="BUTTON_OPEN_RUN">
  <button-action type="screen" target="scheduler-flow-run" />
</column>
```

Con `secondary-field` el enlace muestra un campo de su fila en una línea debajo (ver
[segunda línea, estado y etiquetas](#secondary-line-status-and-chips)). Un enlace a cada tarea con su descripción, en la
columna que ocupa el resto del ancho y nunca más estrecha de 200 píxeles:

```xml
<column name="TskNam" label="PARAMETER_TASK" component="link" width="*" min-width="200" secondary-field="Des">
  <button-action type="screen" target="scheduler-task" />
</column>
```

#### Componente de columna radio {#radio-column-component}

Las columnas `radio` y `button-radio` muestran **todas las opciones de una lista en cada celda** y el usuario elige una
de ellas. Las opciones salen de la columna igual que en una columna `select`: con `initial-load` y `target-action` (por
ejemplo un enumerado, `enum`, o una consulta) y cada opción tiene un `value` y un `label`. El valor de la opción elegida
es el valor de la celda.

```xml
<enumerated>
  <group id="LevelOptions">
    <option label="Low" value="L"/>
    <option label="Medium" value="M"/>
    <option label="High" value="H"/>
  </group>
</enumerated>
```

```xml
<grid id="GrdTheme" style="expand" initial-load="query" server-action="data" target-action="ThemeList" send-all="true">
  <column label="Theme" name="name" align="left" charlength="30"/>
  <column label="Level" name="level" component="radio" initial-load="enum" target-action="LevelOptions" align="center" charlength="30"/>
  <column label="Mode" name="mode" component="button-radio" initial-load="enum" target-action="ModeOptions" align="center" charlength="30"/>
</grid>
```

| Atributo      | Descripción                                                                                                                  |
|---------------|------------------------------------------------------------------------------------------------------------------------------|
| initial-load  | Cómo se cargan las opciones: `enum` para un enumerado, `query` para una consulta                                              |
| target-action | Grupo del enumerado o consulta que proporciona las opciones (`value` y `label` de cada una)                                   |
| label         | Cabecera de la columna. Es también el nombre accesible del grupo de opciones de cada celda                                    |
| validation    | `required` exige una elección en cada fila                                                                                    |
| readonly      | Una columna o una celda de solo lectura no se puede cambiar                                                                   |

Para empezar con una elección, la consulta que rellena el grid devuelve el valor de la opción en un campo con el nombre de
la columna (aquí `level`, con `L`, `M` o `H`). Una fila en la que ese campo está vacío o es nulo empieza sin elección.

La columna se comporta como cualquier otra columna del grid: se puede ordenar, validar, editar e imprimir.

##### Aspecto de `radio` {#radio-look}

Cada opción es un botón de opción seguido de su etiqueta, y las opciones de una celda van en una línea. Cuando la
columna es estrecha, el motor React las reparte en varias líneas, mientras que el motor AngularJS las mantiene en una y
oculta lo que no cabe, así que da a la columna anchura suficiente (por ejemplo con `charlength`). El botón marcado tiene el
color primario del tema.

##### Aspecto de `button-radio` {#button-radio-look}

Las opciones de una celda son **una barra de botones unidos** (un control segmentado), como el
[criterio botón radio](criteria.md#radio-button-criterion-line): los botones contiguos comparten sus bordes, solo los dos
extremos de la barra son redondeados y la opción elegida aparece resaltada.

##### Teclado, validación y solo lectura {#keyboard-validation-and-read-only}

| Comportamiento | Descripción                                                                                                                                       |
|----------------|---------------------------------------------------------------------------------------------------------------------------------------------------|
| Teclado        | Las flechas izquierda y derecha mueven la elección entre las opciones de la celda (también las de arriba y abajo) y dan la vuelta en los extremos; `Tab` abandona la celda |
| Accesibilidad  | Las opciones de una celda son un `radiogroup` etiquetado con la etiqueta de la columna, y los radios de una fila comparten un nombre             |
| Validación     | Con `validation="required"` una fila sin elección no es válida                                                                                    |
| Solo lectura   | Una columna o una celda de solo lectura no se puede cambiar                                                                                       |

:::note
La opción elegida no se desmarca por sí sola, solo al elegir otra.
:::

##### Datos enviados al servidor {#data-sent-to-the-server}

El grid envía la columna igual que una columna `select`: una lista con un valor por fila (en el mismo orden que las demás
columnas), la opción elegida de cada fila y `null` para una fila sin elección:

```json
{
  "id": [12, 3, 7],
  "level": ["M", null, "H"],
  "level.selected": "H"
}
```

* `<columna>` contiene el valor elegido de cada fila enviada (todas las filas cuando el grid tiene `send-all`, las
  seleccionadas en caso contrario).
* `<columna>.selected` contiene el valor de las filas seleccionadas.
* `<columna>.editing` contiene el valor de las filas que se están editando, en los grids editables y de multioperación.

El objetivo de mantenimiento lee la lista como una variable con el nombre de la columna
(`<variable id="level" type="STRING" name="level"/>`).

#### Componente de columna de progreso {#progress-column-component}

<img alt="Progreso" src={require('@docusaurus/useBaseUrl').default('img/Progress.png')} />

El componente de progreso es muy útil para mostrar el estado de un trabajo, o una tarea.

| Atributo | Descripción                                                                                                               |
| -------- | ------------------------------------------------------------------------------------------------------------------------- |
| value    | Valor (en porcentaje (0-100) de la barra de progreso                                                                      |
| label    | Texto a mostrar en la barra de progreso (es decir, porcentaje)                                                            |
| title    | Texto a mostrar cuando mueve el ratón sobre el botón. Puedes usar [i18n](i18n-internationalization.md) archivos (locales) |
| style    | Clase CSS para formatear el contenido                                                                                     |

Una celda sin valor (vacía, como la envía el planificador para una ejecución que ha terminado) no dibuja barra, en los dos
motores: con un `secondary-field` solo queda su línea secundaria. En el motor React un valor `0` es una barra al 0 %; el
motor AngularJS tampoco dibuja barra para `0`.

##### Opciones de la barra de progreso {#progress-bar-options}

Por defecto una columna `progress` dibuja la barra de progreso de PrimeReact de la tabla anterior. Con cualquiera de los
atributos siguientes dibuja en su lugar una **barra de datos tras el número**: el número sigue visible, alineado a la derecha, sobre una barra
clara. El valor es un número (o un texto numérico) situado entre `bar-min` y `bar-max`, de modo que un valor `4.13` con
máximo `40` rellena el `10.325 %` de la celda, y un valor negativo rellena a la izquierda del cero. Funciona **solo en el motor React**; el motor AngularJS mantiene la barra de progreso
simple. La impresión y la exportación escriben el valor de la celda, nunca la barra.

| Atributo           | JSON             | Por defecto | Descripción                                                                                                              |
|--------------------|------------------|-------------|--------------------------------------------------------------------------------------------------------------------------|
| `bar-min`          | `barMin`         | `0`         | Extremo inferior de la escala                                                                                            |
| `bar-max`          | `barMax`         | `100`       | Extremo superior de la escala. Una escala donde `bar-max` no supera a `bar-min`, o que no es numérica, es de `0` a `100` |
| `bar-second-field` | `barSecondField` |             | Nombre de un campo de la fila que se dibuja como una segunda barra, con la misma escala y reglas de signo. Con ella la celda muestra dos barras finas redondeadas, una sobre otra |
| `bar-stack-fields` | `barStackFields` |             | Nombres de campos de la fila separados por comas. La barra dibuja un segmento por campo, uno tras otro desde el cero     |
| `bar-leaf-only`    | `barLeafOnly`    | `false`     | En un [grid en árbol](#tree-grid) solo las hojas dibujan la barra; el resto de filas muestran una celda vacía           |

- La barra ocupa la altura de la fila tras el número; con un segundo valor las dos barras finas redondeadas se reparten
  esa altura, la principal arriba (color de barra de datos) y la segunda abajo (neutra).
- El relleno va desde el cero hasta el valor. Los valores fuera de la escala se recortan a sus extremos. El cero es `0`
  recortado a la escala, y solo se muestra una línea de eje en él cuando la escala va de un número negativo a uno positivo (escala con signo). En
  una escala con signo el extremo del relleno sobre el eje es recto y solo el extremo exterior es redondeado.
- Los valores negativos usan el color negativo de la barra de datos y su número el color de texto de peligro; los
  positivos el color de la barra de datos. Un valor vacío o no numérico no dibuja nada.
- En `bar-stack-fields` solo los números positivos dibujan un segmento (los demás se omiten), cada segmento se corta al
  final de la escala y el color del segmento sigue la posición de su campo: primario, info, éxito, aviso y peligro, y
  luego vuelve a empezar.
- La barra es un `meter` para las tecnologías de apoyo (`aria-valuemin`, `aria-valuemax`, `aria-valuenow` y un texto con
  el valor tal como lo muestra la celda, que también se muestra como tooltip). Con un segundo valor el texto es
  `principal / segundo`, y con segmentos `total (parte + parte)`.
- En un grid plano todas las filas son hojas.

```xml
<!-- Un valor 4.13 sobre un máximo de 40: la barra rellena el 10.325 % -->
<column label="Uso" name="usage" component="progress" bar-max="40" align="center"/>

<!-- Barra con signo: -10 en una escala de -40 a 40 rellena del 37.5 % a la marca del cero en el centro -->
<column label="Variación" name="variation" component="progress" bar-min="-40" bar-max="40"/>

<!-- Segundo valor: la barra bajo la principal lee el campo "target" de la fila -->
<column label="Ventas" name="sales" component="progress" bar-max="200" bar-second-field="target"/>
<column label="Objetivo" name="target" hidden="true"/>

<!-- Segmentos apilados: uno por campo, desde el cero -->
<column label="Tickets" name="total" component="progress" bar-max="100" bar-stack-fields="open,blocked,closed"/>
<column label="Abiertos" name="open" hidden="true"/>
<column label="Bloqueados" name="blocked" hidden="true"/>
<column label="Cerrados" name="closed" hidden="true"/>

<!-- Grid en árbol: solo las hojas dibujan la barra -->
<column label="Progreso" name="done" component="progress" bar-leaf-only="true"/>
```

#### Componente de columna sparkline {#sparkline-column-component}

Un sparkline dibuja un pequeño gráfico de una serie de números dentro de la celda, de modo que se puede ver una
tendencia por fila (ventas por mes, carga por día) sin abrir un gráfico. El valor de la celda es un **array JSON de
números**, por ejemplo `[3, 5, -1, 8]`. La consulta puede devolverlo como texto o como una lista ya interpretada.

```xml
<column label="LOAD" name="load" component="sparkline" sparkline-type="bar" sparkline-negative-color="#d64550" charlength="14"/>
```

| Atributo                 | Descripción                                                                                                                  | Valores                                   |
| ------------------------ | ---------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------- |
| sparkline-type           | Dibujo de la serie: una línea continua, una barra por valor, o una línea con el área inferior rellena                          | `line` (por defecto), `bar` o `area`      |
| sparkline-color          | Color de la serie. Un valor que no sea un color simple se ignora                                                              | Cualquier color CSS, p. ej.: `#3b82f6`    |
| sparkline-negative-color | Color de los valores negativos: las barras por debajo de cero, o los tramos de la línea y del área que pasan por debajo de cero. Sin él, los valores negativos usan el color de la serie | Cualquier color CSS                       |
| sparkline-last-point     | Resalta el último punto de la serie: un punto en líneas y áreas, un contorno oscuro en barras                                  | `true` o `false` (por defecto)            |
| sparkline-min-max        | Marca con un punto el valor más bajo (rojo) y el más alto (verde) de la serie                                                  | `true` o `false` (por defecto)            |

Cómo se dibuja la serie:

* El gráfico es un SVG de 100 por 24 píxeles, dibujado igual por **los dos motores de cliente**. Da a la columna
  anchura suficiente (`charlength="14"` o más); la alineación de la celda (`align`) coloca el gráfico dentro de ella.
* **Barras** y **valores negativos**: las barras parten de la línea de cero, así que las negativas cuelgan por debajo.
  Las líneas y las áreas se escalan entre el valor más bajo y el más alto; se dibuja una fina línea gris de cero siempre
  que la serie tenga algún valor negativo.
* **Tooltip**: al pasar el ratón sobre un punto se ve su valor. Cada punto tiene una zona sensible tan ancha como su
  parte del gráfico.
* **Un solo valor**: las líneas y las áreas dibujan un punto, las barras dibujan una barra.
* **Serie vacía o no válida**: la celda queda vacía, sin error. Es el caso de un valor vacío, `[]`, un texto que no es
  JSON, un valor que no es una lista y una lista con algún elemento que no es un número.
* La celda es un componente de visualización: no es editable y no es una parada del tabulador (el gráfico no es
  enfocable), así que no interfiere con la navegación por teclado del grid.
* Se ha eliminado el antiguo plugin jQuery sparkline del cliente AngularJS; las aplicaciones que usaran sus clases CSS
  (`jqstooltip`, `stats-sparklines`) deben aportar las suyas.

#### Componente de columna de tira de estados {#status-strip-column-component}

Una tira de estados dibuja una lista ordenada de estados dentro de la celda, una barra por estado, de modo que un
historial por fila (las últimas ejecuciones de una tarea, las comprobaciones de un registro) se lee de un vistazo. El
valor de la celda es un **array JSON de elementos** `{"tone": "...", "label": "...", "title": "..."}` en el orden en que
se muestran (`title` es opcional). La
consulta puede devolverlo como texto o como una lista ya interpretada. La columna no tiene atributos propios.

```xml
<column label="HISTORY" name="history" component="status-strip" charlength="14"/>
```

```json
[{"tone": "success", "label": "OK", "title": "#4805 · 17/11/2026 06:05 · 58 s"},
 {"tone": "warning", "label": "Aviso", "title": "#4806 · 17/11/2026 07:05 · 1 min 40 s"},
 {"tone": "danger", "label": "Error"}]
```

| Clave del elemento | Descripción                                                                                                  | Valores                                                              |
| ------------------ | ------------------------------------------------------------------------------------------------------------ | -------------------------------------------------------------------- |
| tone               | Tono del estado: el color de su barra. Cualquier otro tono, o ninguno, se dibuja como `neutral`              | `success`, `warning`, `danger`, `info` o `neutral`                   |
| label              | Texto del estado: el comienzo del tooltip de su barra y la palabra que se cuenta en el texto accesible. Obligatorio | Cualquier texto no vacío (tradúcelo en la consulta o en el servicio) |
| title              | Detalle opcional que distingue las barras del mismo estado (por ejemplo, el número, la fecha y la duración de una ejecución): se muestra en el tooltip en una segunda línea, bajo la etiqueta y no se cuenta en el texto accesible. Cualquier otro valor se ignora | Cualquier texto no vacío |

Cómo se dibuja la tira:

* Los dos motores de cliente dibujan la misma tira con los tokens de componente `--awe-status-strip-<tone>` (el tono
  medio de la paleta en modo claro, el color de estado en modo oscuro; el tono neutro usa el color de texto atenuado).
* **No solo por el color**: todas las barras tienen la misma altura, como en las páginas de estado, y usan los tokens
  `--awe-status-strip-*`; la etiqueta de cada barra es su tooltip y la tira lee el recuento por etiqueta.
* **Tooltip**: al pasar el ratón sobre una barra se ve su etiqueta y, en una segunda línea, su título si lo tiene
  (`OK` sobre `#4805 · 17/11/2026 06:05 · 58 s`). Es el tooltip de cada motor (`Tooltip` de PrimeReact en React, el tooltip de
  celda del grid en AngularJS), no el `title` nativo del navegador, y aparece a los 500 ms, la mitad del retardo habitual
  de la ayuda; una vez visible, al pasar a otra barra se actualiza al instante.
* **Accesibilidad**: la tira es una sola imagen cuyo nombre accesible cuenta los estados por etiqueta, en el orden en que
  aparece cada etiqueta por primera vez, por ejemplo `3 OK, 1 Aviso, 1 Error`. No es enfocable, así que no interfiere con
  la navegación por teclado del grid.
* **Valor vacío o no válido**: la celda queda vacía, sin error. Es el caso de un valor vacío, `[]`, un texto que no es
  JSON, un valor que no es una lista y una lista con algún elemento que no es un objeto con una `label` no vacía.
* La celda es un componente de visualización: no es editable.

## Estructura de cabecera de grupo {#group-header-structure}

```xml
<group-header label="[group-header-label]" name="[group-header-name]">
  <column...> ... </column>
  ...
</group-header>
```

<img alt="Encabezado de grupo" src={require('@docusaurus/useBaseUrl').default('img/GroupHeader.png')} />

### Atributos de cabecera de grupo {#group-header-attributes}

| Atributo | Uso             | Tipo   | Descripción                                                 | Valores                                                                    |
| -------- | --------------- | ------ | ----------------------------------------------------------- | -------------------------------------------------------------------------- |
| name     | **Obligatorio** | String | Identificador de cabecera de grupo. Con fines de referencia |                                                                            |
| label    | Opcional        | String | Etiqueta de cabecera de grupo                               | **Nota:** Puedes usar literales [i18n](i18n-internationalization.md) |

## Grid básico {#basic-grid}

El grid básico es el grid estándar sin una estructura de árbol. Se puede definir como grid de una sola selección, grid multiselectivo, grid editable o grid multiopcional y combinaciones entre ellas.

<img alt="BasicGrid" src={require('@docusaurus/useBaseUrl').default('img/BasicGrid.png')} />

### Atributos básicos específicos del grid {#basic-grid-specific-attributes}

| Atributo        | Tipo    | Descripción                         | Valores                            |
| --------------- | ------- | ----------------------------------- | ---------------------------------- |
| show-totals | Boolean | Mostrar una línea con totalizadores | El valor predeterminado es `false` |
| row-numbers | Boolean | Mostrar los números de fila         | El valor predeterminado es `false` |

### Agrupación de filas {#row-grouping}

Un grid básico puede agrupar sus filas por una o varias columnas, en **los dos motores cliente**: cada grupo muestra una
fila con su valor, su número de filas y los agregados del grupo, se puede contraer y expandir, y termina con una fila de
subtotal. La barra de herramientas ofrece Expandir todo, Contraer todo y, con `group-selector="true"`, un panel
**Agrupar por** para cambiar la agrupación en tiempo de ejecución. Un grid sin estos atributos se muestra exactamente
como antes. La barra de herramientas mantiene su orden: la [búsqueda](#search), los [filtros rápidos](#quick-filters) y
los controles de agrupación al principio, y los botones de columnas y maximizar al final; `show-toolbar="false"` oculta
los controles de agrupación junto con los botones de columnas y maximizar.

```xml
<grid id="GrdSales" style="expand" initial-load="query" server-action="data" target-action="SalesByStore" max="10"
      group-by="region,country,city" group-selector="true" show-totals="true">
  <column label="Region" name="region" sort-field="region" charlength="24"/>
  <column label="Country" name="country" sort-field="country" charlength="14"/>
  <column label="City" name="city" sort-field="city" charlength="14"/>
  <column label="Store" name="store" sort-field="store" charlength="12"/>
  <column label="Sales" name="sales" sort-field="sales" align="right" charlength="12" component="numeric"
          number-format="{mDec: 0}" summary-type="sum"/>
  <column label="Average price" name="price" sort-field="price" align="right" charlength="14" component="numeric"
          number-format="{mDec: 2}" summary-type="avg"/>
</grid>
```

| Atributo          | JSON             | Por defecto | Descripción                                                                                              |
|-------------------|------------------|-------------|----------------------------------------------------------------------------------------------------------|
| `group-by`        | `groupBy`        |             | Nombres de columna separados por comas; cada uno es un nivel de agrupación, en orden. Los nombres que no son columnas se ignoran |
| `group-selector`  | `groupSelector`  | `false`     | La barra de herramientas muestra un botón **Agrupar por** cuyo panel cambia los niveles en tiempo de ejecución: *Sin agrupar*, o las columnas marcadas en el orden en que se marcan. Ofrece las columnas visibles con etiqueta y sin `summary-type` |
| `group-subtotals` | `groupSubtotals` | `true`      | Cada grupo expandido termina con una fila de subtotal. `false` la oculta                                  |

Los agregados usan el `summary-type` de las columnas (`sum`, `avg`, `max` o `min`) y su `number-format`; las columnas
sin él no muestran nada en las filas de grupo y de subtotal.

**Carga y paginación.** Un grid con `group-by` o `group-selector="true"` carga **todas las filas** de su consulta, como si
tuviera `load-all="true"`, sea cual sea su `load-all`: no se usa la paginación de servidor. Mientras las filas están
agrupadas el grid no pagina (el paginador se oculta, se muestran todos los grupos con desplazamiento y un grupo nunca se
parte entre páginas); con *Sin agrupar* vuelve a paginar sus filas en el cliente con su `max`. Expandir todo, Contraer
todo, el conmutador de un grupo y el panel Agrupar por trabajan sobre las filas cargadas, **sin llamar al servidor**.
Mantenga los grids agrupados en el tamaño que un grid `load-all` maneja bien.

**Comportamiento**, igual en los dos motores:

- Fila de grupo: el conmutador (chevron, con `aria-expanded`), el valor del grupo (la etiqueta de las celdas select y
  suggest; un valor vacío muestra *(vacío)* traducido) y `{count}`, las filas de datos del grupo, atenuado y tras un espacio en la primera
  columna visible, y los agregados en sus columnas. Fila de subtotal: `Subtotal {valor}` y los agregados.
- Clases para dar estilo por nivel: `grid-group-row grid-group-level-{n}` y `grid-subtotal-row grid-subtotal-level-{n}`
  (`n` desde 1). El estilo por defecto sangra y da peso a cada nivel con los tokens de diseño, en claro y oscuro.
- Los grupos empiezan expandidos. Un clic en una fila de grupo (o Intro y Espacio en su conmutador) lo expande o lo
  contrae y nunca la selecciona. Expandir todo y Contraer todo actúan sobre todos los grupos de todos los niveles y fijan
  el estado de los grupos que se muestren después: tras Contraer todo, los grupos que aparecen al expandir su padre
  también están contraídos. El estado de cada grupo se mantiene al ordenar y al recargar mientras los niveles no cambien.
- Orden: sin una ordenación sobre ellos, los grupos de cada nivel van por su valor, ascendente, con el grupo vacío al
  final. Ordenar por una columna de agrupación ordena su nivel por valor en ese sentido; ordenar por una columna con
  `summary-type` ordena los grupos de todos los niveles por ese agregado. Cualquier ordenación también ordena las filas
  de datos dentro de cada grupo.
- `show-totals="true"` mantiene el pie como el **total general** de todas las filas.
- Las filas de grupo y de subtotal son filas de presentación: no tienen casilla, número de fila, edición ni acciones del
  menú contextual. El modelo del grid conserva las filas de datos, así que la selección, los valores enviados al
  servidor son los de las filas de datos, sin grupos ni subtotales. La impresión y la exportación construyen sus propias
  filas de grupo y de subtotal a partir de ellas, véase [imprimir un grid agrupado](#printing-a-grouped-grid).
- Los filtros de columna (`enable-filters`) no se ofrecen mientras las filas están agrupadas, y vuelven con *Sin agrupar*.
- La agrupación se ignora en los grids de árbol y en los grids editables, `send-operations`, `move-rows` y `row-detail`.

**Límites conocidos:**

- Una columna con `summary-type` que es la primera columna visible muestra la etiqueta del grupo, no su agregado.
- Cambiar los niveles con el panel Agrupar por olvida los grupos expandidos o contraídos uno a uno.
- React: `max` sobre valores solo negativos da `0` (como su pie); AngularJS da el máximo real.
- AngularJS: el pie siempre suma, sea cual sea el `summary-type` (las filas de grupo y de subtotal sí lo usan); mientras
  las filas están agrupadas, la casilla de seleccionar todo de un grid multiselección selecciona las filas mostradas (no
  las de los grupos contraídos).

#### Imprimir un grid agrupado {#printing-a-grouped-grid}

Un grid agrupado se imprime con la agrupación que el usuario había elegido **en ese momento**: los dos motores envían las
columnas que agrupan las filas (también ninguna, cuando el usuario eligió *Sin agrupar*), y el servidor recurre a `group-by`
solo cuando el cliente no envía nada. La impresión muestra, para cada grupo, una fila con su valor, su número de filas y los
agregados de las columnas con `summary-type`, después sus filas y, cuando `group-subtotals` no es `false`, una fila de
subtotal; el total general va al final cuando `show-totals` está activo. Todos los grupos se imprimen expandidos. Véase
[qué imprime un grid](../guides/print-guide.md#what-a-printed-grid-shows) para los detalles y los límites.

Las aplicaciones de prueba incluyen la pantalla *Row grouping* en el menú de pruebas de la matriz (tres niveles, panel
Agrupar por y total general).


## Multiselección de grid {#multiselect-grid}

<img alt="MultiselectGrid" src={require('@docusaurus/useBaseUrl').default('img/MultiselectGrid.png')} />

### Atributos específicos de grid de selección múltiple {#multiselect-grid-specific-attributes}

| Atributo                | Tipo    | Descripción                                                                                     | Valores                            |
| ----------------------- | ------- | ----------------------------------------------------------------------------------------------- | ---------------------------------- |
| multiselect          | Boolean | Permitir seleccionar más de una línea                                                           | El valor predeterminado es `false` |
| checkbox-multiselect | Boolean | Permitir seleccionar más de una línea, pero haciendo clic en **solo** en las casillas laterales | El valor predeterminado es `false` |

### Conservar la selección tras una recarga {#keeping-the-selection}

Cuando un grid se vuelve a rellenar (una acción `filter`, un cambio de orden, un refresco automático...), sus filas
seleccionadas siguen seleccionadas si todavía están en el grid. Las filas se reconocen por su `id`, así que **la query
necesita un campo `id` con el identificador del registro**:

```xml
<query id="OrderList">
  <table id="Orders"/>
  <field id="OrderId" alias="id"/>
  <field id="OrderCode" alias="code"/>
</query>
```

Sin ese campo el servidor numera las filas (1, 2, 3...). Ese número es la posición de la fila y pasa a ser de otro
registro tras un borrado, una inserción o un cambio de orden, así que el motor React **limpia la selección** en cada
carga. Se aplica a los grids de selección simple y múltiple. El motor AngularJS sigue reconociendo las filas por ese
número: define el campo `id` en los grids cuyos botones actúan sobre las filas seleccionadas.

- Un grid de árbol se reconoce por su campo `tree-id`, así que conserva la selección cuando ese campo no es `id`.
- Una query de un enumerado no necesita el campo `id`: el número de cada opción es siempre el mismo.

### Grid no seleccionable {#non-selectable-grid}

| Atributo   | Tipo    | Descripción                                                                           | Valores                            |
| ---------- | ------- | ------------------------------------------------------------------------------------- | ---------------------------------- |
| selectable | Boolean | Permitir seleccionar filas al hacer clic en ellas. Con `false` el grid nunca selecciona una fila | El valor predeterminado es `true`  |

Con `selectable="false"` un clic en una fila ni la selecciona ni la deselecciona, ninguna fila se resalta (tampoco al pasar
el ratón) y no se muestra la columna de casillas de `multiselect`. Los eventos de las celdas (dependencias `click` y los
botones de las columnas) siguen disparándose. Úsalo en grids cuyas filas solo lanzan acciones, por ejemplo con una columna
de botones, donde el primer clic seleccionaba la fila y el siguiente la deseleccionaba.

- Un botón de celda sigue actuando sobre su propia fila: sus acciones y dependencias leen esa fila, que queda registrada
  como fila seleccionada del modelo, pero nunca se muestra como seleccionada.
- Las dependencias sobre el evento `select-row` del grid no se disparan con el clic en una fila.
- Soportado por el motor React; el motor AngularJS ignora el atributo. Los grids de árbol no se ven afectados.

## Grid de árbol {#tree-grid}

El grid de árbol es un grid que se puede expandir como árbol. Se puede definir como *árbol estándar*, *cargando árbol*, *árbol editable* o *árbol multiopción*, y combinaciones entre ellos.

La estructura de datos **necesita** un identificador **por fila**, y también un **identificador padre**, sin valor si la fila es una fila raíz (sin padre). El campo identificador debe definirse en el atributo tree-id del grid y el padre debe definirse en el atributo tree-parent.

<img alt="TreeGrid" src={require('@docusaurus/useBaseUrl').default('img/TreeGrid.png')} />

### Atributos específicos del grid del árbol {#tree-grid-specific-attributes}

| Atributo            | Tipo    | Descripción                         | Valores                                                          |
| ------------------- | ------- | ----------------------------------- | ---------------------------------------------------------------- |
| treegrid           | Boolean | Establecer grid como treegrid | El valor predeterminado es `false`                               |
| tree-id            | String  | Definir campo identificador         | El valor predeterminado es `id`                                  |
| tree-parent         | String  | Definir campo padre                 | El valor predeterminado es `parent`                               |
| tree-leaf       | String  | Definir el campo 'is leaf'          | El valor predeterminado es `isLeaf`                              |
| expand-column     | String  | Nombre de la columna a expandir     | Debe ser un identificador de columna                             |
| initial-level       | Entero  | Nivel inicial para expandir         | El valor predeterminado es `1`                                   |
| icon-expand | String  | Icono de una rama sin expandir      | **Nota:** Puedes consultar todos los conjuntos de iconos en la pantalla [icons](icons.md) |
| icon-collapse     | String  | Icono de una rama expandida         | **Nota:** Puedes consultar todos los conjuntos de iconos en la pantalla [icons](icons.md) |
| icon-leaf       | String  | Icono de una rama de hoja           | **Nota:** Puedes consultar todos los conjuntos de iconos en la pantalla [icons](icons.md) |

Un grid en árbol tiene la barra de herramientas (`<search>` y `<quick-filter>`), las celdas enriquecidas (`status-field`,
`secondary-field`), los botones de fila (`component="button"`) y la [barra de selección](#selection-bar) del grid plano,
en ambos motores. Con `multiselect="true"` cada fila tiene una casilla y la cabecera una casilla para seleccionar todas,
como en el grid plano, y las filas seleccionadas se envían y se cuentan del mismo modo. Cada fila se selecciona por sí
sola: seleccionar un padre no selecciona sus hijos.

Un grid en árbol con `load-all="true"` muestra todas sus filas en una sola página y no tiene paginador, en ambos
motores: una rama nunca se parte entre páginas.

## Grid editable {#editable-grid}

<img alt="Grilla editable" src={require('@docusaurus/useBaseUrl').default('img/EditableGrid.png')} />

### Atributos específicos del grid editable {#editable-grid-specific-attributes}

| Atributo | Tipo    | Descripción                            | Valores                            |
| -------- | ------- | -------------------------------------- | ---------------------------------- |
| editable | Boolean | Permite editar las filas de grid | El valor predeterminado es `false` |

### Mover filas {#moving-rows}

Un grid editable puede reordenar sus filas con cuatro acciones de cliente que mueven la fila seleccionada: `move-row-top`,
`move-row-up`, `move-row-down` y `move-row-bottom`. Consulta la página de [acciones](actions.md). Las filas conservan el nuevo
orden en el modelo del grid, así que ese es el orden que el grid envía al servidor cuando se guarda (usa
`send-all="true"` para enviar todas las filas y no solo las seleccionadas). El orden de las filas se guarda en la posición de los
valores de cada lista de columna, y una aplicación que quiera conservarlo debe guardar esa posición (por ejemplo en una columna
`order`).

```xml
<grid id="GrdSteps" editable="true" send-all="true" server-action="data" target-action="StepList">
  <column name="name" label="COLUMN_NAME" component="text"/>
  <button label="BUTTON_MOVE_ROW_UP" icon="angle-up" id="ButStepUp">
    <button-action type="move-row-up" target="GrdSteps" silent="true"/>
    <dependency target-type="enable" initial="true">
      <dependency-element id="GrdSteps" attribute="selectedRows" condition="eq" value="1"/>
    </dependency>
  </button>
</grid>
```

Con una fila seleccionada, ambos motores web también la mueven con el teclado mientras el grid tiene el foco:

| Teclas           | Acción            |
|------------------|-------------------|
| `Alt+ArrowUp`    | `move-row-up`     |
| `Alt+ArrowDown`  | `move-row-down`   |
| `Alt+Home`       | `move-row-top`    |
| `Alt+End`        | `move-row-bottom` |

Las acciones se ignoran cuando la fila ya está en esa posición, y los grids en árbol no las soportan. Los atajos
funcionan cuando el grid es `editable` o tiene [`move-rows`](#drag-and-drop).

#### Arrastrar y soltar {#drag-and-drop}

Con `move-rows="true"` el grid añade una columna inicial estrecha con un asa en cada fila, en ambos motores web. El
puntero muestra el cursor de mover sobre el asa. Arrastre una fila por su asa y una línea marca dónde caerá, antes o
después de la fila que hay bajo el puntero; al soltarla, la fila se mueve a esa posición. Solo el asa inicia el arrastre,
de modo que las celdas conservan la selección de texto y los clics. Los grids en árbol no muestran el asa.

```xml
<grid id="GrdSteps" move-rows="true" send-all="true" server-action="data" target-action="StepList">
  <column name="name" label="COLUMN_NAME" component="text"/>
</grid>
```

Al soltar, las filas se reordenan igual que con las acciones de mover fila: el modelo del grid conserva el nuevo orden en
sus `values` y la fila movida queda seleccionada. El motor AngularJS además almacena el evento `move-row`, como hacen las
acciones. El grid no necesita ser `editable`, y los atajos Alt+flecha anteriores siguen disponibles como alternativa de
teclado: el asa tiene una etiqueta accesible que los menciona. Los grids sin `move-rows` se ven y se comportan como antes.

## Multiopción de grid {#multioption-grid}

<img alt="Multiopción" src={require('@docusaurus/useBaseUrl').default('img/MultioptionGrid.png')} />

> **Nota:** El grid multiopción enviará una variable llamada `[GridId]-RowTyp` (donde `[GridId]` es el identificador del grid) que contiene la acción realizada en cada fila (`INSERT`, `UPDATE` o `DELETE` acciones)

### Atributos específicos de grid de múltiples opciones {#multioption-grid-specific-attributes}

| Atributo           | Tipo    | Descripción                                                                       | Valores                            |
| ------------------ | ------- | --------------------------------------------------------------------------------- | ---------------------------------- |
| send-operations | Boolean | Permite editar las filas de grid, pero enviando sólo las líneas modificadas | El valor predeterminado es `false` |

## Botones de grid {#grid-buttons}


Puede añadir elementos de botón para realizar acciones sobre los grids. Por ejemplo, un par de botones para insertar y borrar filas.

<img alt="Botones de grid" src={require('@docusaurus/useBaseUrl').default('img/GridButtons.png')} />

```xml
<grid id="GrdKeyLst" style="expand" initial-load="query" server-action="data" target-action="AweKeyLst" send-operations="true" editable="true" max="40">
  <column label="COLUMN_NAM" name="KeyNam" sort-field="KeyNam" align="left" charlength="20" component="text" validation="required">
    <dependency source-type="query" server-action="unique" target-action="AweKeyUni">
      <dependency-element id="GrdKeyLst" column="KeyNam" attribute="currentRowValue" />
    </dependency>
  </column>
  ...
  <button label="BUTTON_NEW" icon="plus-circle" id="ButGrdKeyLstAdd">
    <button-action type="add-row" target="GrdKeyLst" silent="true" />
  </button>
  <button label="BUTTON_DELETE" icon="trash" id="ButGrdKeyLstDel">
    <button-action type="delete-row" target="GrdKeyLst" silent="true" />
    <dependency target-type="enable" initial="true">
      <dependency-element id="GrdKeyLst" attribute="selectedRows" condition="==" value="1" />
    </dependency>
  </button>
</grid>
```

### Barra de selección {#selection-bar}

Los botones que actúan sobre las filas seleccionadas (Restablecer 2FA, Borrar...) pueden salir del pie y mostrarse en una
**barra de selección**: aparece entre la [barra de herramientas](#toolbar) y la cabecera del grid mientras hay una o
más filas seleccionadas, con un check, el número de filas seleccionadas (*2 seleccionados*) y esos botones al final,
pequeños y en el orden de la pantalla. Desaparece cuando no hay filas seleccionadas, también tras una recarga del grid
que [limpia la selección](#keeping-the-selection). Añade `selection="true"` a cada uno de esos botones. Funciona en **los dos motores de
cliente**.

```xml
<grid id="GrdUsrAdm" style="expand" initial-load="query" server-action="data" target-action="UsrLst" multiselect="true">
  <column label="PARAMETER_USER" name="Nom" />
  ...
  <button label="BUTTON_NEW_USER" icon="plus-circle" id="ButNew">...</button>
  <button label="BUTTON_RESET_2FA" icon="shield" id="ButRst2fa" selection="true">
    <button-action type="check-some-selected" target="GrdUsrAdm" />
    <button-action type="confirm" target="Rst2faMsg" />
    <button-action type="server" server-action="maintain" target-action="reset2fa" />
    <button-action type="filter" target="GrdUsrAdm" />
  </button>
  <button label="BUTTON_DELETE" icon="trash" id="ButDel" style="btn-danger" selection="true">
    <button-action type="check-some-selected" target="GrdUsrAdm" />
    <button-action type="confirm" target="DelMsg" />
    <button-action type="server" server-action="maintain" target-action="UsrDel" />
    <button-action type="filter" target="GrdUsrAdm" />
  </button>
</grid>
```

| Atributo  | Uso      | Tipo    | Descripción                                                                  | Valores                      |
|-----------|----------|---------|------------------------------------------------------------------------------|------------------------------|
| selection | Opcional | Boolean | El botón del grid se muestra en su barra de selección en lugar de en su pie | Valor por defecto: `false`   |

**Comportamiento.**

- Los botones conservan todo su comportamiento: sus acciones, dependencias (habilitar, mostrar...), confirmaciones y su
  id, así que los tests y los otros botones que los usan no cambian. Solo cambia su sitio. Los demás botones del grid
  siguen en el pie, y un grid sin botones de selección no tiene barra.
- Los botones son pequeños y sin borde (ghost); el destructivo es el botón con el estilo de peligro de AWE,
  `style="btn-danger"`, relleno con el color de peligro.
- El texto es el literal `SCREEN_TEXT_GRID_SELECTED_ROW` para una fila y `SCREEN_TEXT_GRID_SELECTED_ROWS` para más,
  con `{{count}}` para el número (`{{count}} seleccionados`).
- En un grid sin `multiselect` la barra muestra la fila seleccionada.
- Mientras hay filas seleccionadas, la barra ocupa la banda de la barra de herramientas del grid, con la misma altura,
  así que las filas y la cabecera nunca se mueven: cubre el buscador, el quick filter, las búsquedas guardadas y la
  agrupación, y los botones Columnas y Maximizar siguen a la derecha. En un grid sin barra de herramientas cubre la
  fila de cabeceras de columna y deja visible la casilla de seleccionar todo.
- Tras el recuento, un chip muestra el contexto de la selección: la etiqueta del quick filter activo (no la opción
  "todos") y el texto buscado, leído como `SCREEN_TEXT_FILTERED_BY` (`Filtrado por`). Filtrar o buscar borra la
  selección.
- Un botón de limpiar al inicio de la barra (`SCREEN_TEXT_GRID_CLEAR_SELECTION`, `Limpiar selección`) y la tecla Esc
  en el grid deseleccionan todas las filas, una o varias; mientras se edita una fila, Esc cancela la edición. Tras
  limpiar, el foco va al buscador del grid, o a la casilla de seleccionar todo si no tiene buscador.
- La barra es una región viva cortés (`aria-live="polite"`), así que los lectores de pantalla anuncian el número de
  filas seleccionadas; sus botones siguen al texto en el orden de tabulación y salen de él mientras la barra está
  oculta. Usa los tokens de resaltado de las filas seleccionadas en los modos claro y oscuro y en las densidades
  cómoda y compacta, y aparece con un fundido breve que se detiene con `prefers-reduced-motion`.

## Menú contextual {#context-menu}

Puede definir un menú de contexto dentro del grid para ayudar al usuario a realizar acciones con las filas seleccionadas. Ver [menú contextual](context-menu.md).

<img alt="Menú contextual de grid" src={require('@docusaurus/useBaseUrl').default('img/GridContextMenu.png')} />

## Variables {#variables}

El componente grid envía algunas variables específicas al servidor, dependiendo de su estado y atributos. Aquí está la lista de variables que pueden ser enviadas por el componente de grid:

| Variable                        | Tipo         | Condición                              | Descripción                                                                                                                                              |
| ------------------------------- | ------------ | -------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------- |
| _[GridName]_                    | Matriz       | Siempre                                | Lista de identificadores de líneas seleccionadas                                                                                                         |
| _[GridName]_-id                 | Matriz       | Siempre                                | Lista de identificadores de fila para registros con operaciones                                                                                          |
| _[ColumnName]_                  | Matriz       | `send-all="false"`                   | Lista de valores de columnas de líneas seleccionadas (para cada columna)                                                                                 |
| _[ColumnName]_                  | Matriz       | `send-all="true"`               | Lista de todos los valores de columna (para cada columna)                                                                                                |
| _[ColumnName]_.selected         | Valor/Matriz | Siempre                                | Lista de valores de columna de líneas seleccionadas (para cada columna). Si sólo hay una fila seleccionada, sólo enviará el valor en lugar de una matriz |
| _[GridName]_.selectedRowAddress | JsonNode     | Cuando sólo hay una línea seleccionada | Nodo Json con la dirección `address` de la fila seleccionada: vista, componente e id de fila (y `column` si una celda lanza la acción)                         |
| sort                            | Matriz       | Al ordenar                             | Lista de JsonNodes con la información de ordenamiento de grid (`id`: id de columna, `direction`: dirección de ordenación)                          |
| _[GridName]_.data               | JsonNode     | Siempre                                | Lista de información extra del grid (página, máximos registros, información de ordenación, etc.)                                                 |

El grid multioperación envía las variables de una manera diferente a los otros grids:

| Variable                        | Tipo         | Condición                              | Descripción                                                                                                                                              |
| ------------------------------- | ------------ | -------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------- |
| _[GridName]_                    | Entero       | `multioperation="true"`           | Número de operaciones enviadas                                                                                                                           |
| _[GridName]_.RowTyp             | Matriz       | `multioperation="true"`           | Lista de operaciones requeridas para cada columna (sólo para las filas con operaciones)                                                                  |
| _[GridName]_-id                 | Matriz       | Siempre                                | Lista de identificadores de fila para registros con operaciones                                                                                          |
| _[ColumnName]_                  | Matriz       | `multioperation="true"`           | Lista de valores de columna para filas con operaciones (para cada columna)                                                                               |
| _[ColumnName]_.selected         | Valor/Matriz | Siempre                                | Lista de valores de columna de líneas seleccionadas (para cada columna). Si sólo hay una fila seleccionada, sólo enviará el valor en lugar de una matriz |
| _[GridName]_.selectedRowAddress | JsonNode     | Cuando sólo hay una línea seleccionada | Nodo Json con la dirección `address` de la fila seleccionada: vista, componente e id de fila (y `column` si una celda lanza la acción)                         |
| sort                            | Matriz       | Al ordenar                             | Lista de JsonNodes con la información de ordenamiento de grid (`id`: id de columna, `direction`: dirección de ordenación)                          |
| _[GridName]_.data               | JsonNode     | Siempre                                | Lista de información extra del grid (página, máximos registros, información de ordenación, etc.)                                                 |

> **Nota:** Ver muestras de uso en [Definición de servicio](service-definition.md#load-beans-from-parameters)

**Acción lanzada desde una celda**

Cuando la acción la lanza un componente de una celda de la grid (un botón, un select, un checkbox, un texto...), esa fila
se selecciona antes y `[GridName].selectedRowAddress` lleva la dirección de la celda: `view`, `component` (la grid),
`row` (el id de la fila) y `column` (el id de la columna de la celda). Una acción que no viene de una celda de grid sigue
enviando la dirección de la fila seleccionada, sin `column`. Una grid `multiselect` mantiene las filas que seleccionó el
usuario y envía igualmente la dirección de la celda.

```json
{"view": "report", "component": "GrdUsr", "row": 4, "column": "Status"}
```

Un servicio puede leerla para saber qué celda hizo la llamada, por ejemplo para colorearla, como se muestra en
[Definición de servicio](service-definition.md#grid-cell-caller).
