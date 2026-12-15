---
id: criteria
title: Criterios
---

:::tip Pruébalo en vivo

Prueba los criterios con controles en vivo en el [catálogo de componentes](../components/criteria.mdx): las entradas reales de AWE y el XML que las produce. Cada familia tiene su propia área de pruebas: [entradas de texto](../components/criteria-text.mdx), [números y fechas](../components/criteria-numbers.mdx), [selectores y sugerencias](../components/criteria-selects.mdx), [casilla y radio](../components/criteria-checkbox-radio.mdx) y [subida de archivos](../components/criteria-upload.mdx).

:::

Los elementos de criterio son componentes de ventana que pueden obtener la entrada del usuario y enviarla al servidor de aplicaciones (lógica de negocio).

<img alt="Criteria" src={require('@docusaurus/useBaseUrl').default('img/Criteria.png')} />

## Cómo funcionan {#how-does-it-work}

Internamente, un criterio tiene 2 atributos básicos para administrar la información que se envía al servidor y la información que se muestra al usuario:

* **seleccionado:** Los valores seleccionados del criterio. Estos valores **serán** enviados al servidor.
* **valores:** Los valores disponibles del criterio. Estos valores **_no_** serán enviados al servidor. Es una lista de *valores* y *etiquetas* que se mostrarán al usuario para elegir.

### Prioridades {#priorities}

Los valores **seleccionados** pueden ser completados de varias maneras. Esta es una lista de prioridades con estas maneras:

1. **variable** - Estos son los valores enviados desde otra pantalla
2. **screen target** - Los valores devueltos por el objetivo de la pantalla son la prioridad más alta de la lista
3. **`initial-load="value"`** - Los valores recuperados de consulta siguen los valores objetivo de la pantalla
4. **sesión** - Valores almacenados en sesión
5. **propiedad** - Valores almacenados en la propiedad
6. **valor** - Valores estáticos definidos en el atributo de valor

## Esqueleto de XML {#xml-skeleton}

```xml 
<criteria id="[identifier]" component="[component]" label="[label]" placeholder="[placeholder]" style="[classes]"
          initial-load="[initial-load]" server-action="[server-action]" target-action="[target-action]" 
          variable="[variable]" value="[value]" session="[session]" property="[property]"
          validation="[validation]" readonly="[read-only]" size="[size]" unit="[unit]" icon="[icon]"  
          printable="[printable]" help="[help]" help-image="[help-image]" 
          optional="[optional]" area-rows="[area-rows]" number-format="[number-format]" capitalize="[capitalize]"
          strict="[strict]" checked="[checked]" group="[group]" show-slider="[slider]" destination="[destination]">
  <dependency... />
</criteria>
```

## Estructura de criterios {#criteria-structure}

| Elemento                        | Uso             | Varias instancias | Descripción                                                     |
| ------------------------------- | --------------- | ----------------- | --------------------------------------------------------------- |
| [criteria](#general-attributes) | **Obligatorio** | No                | Nodo global de los criterios. Define los atributos del criterio |
| [dependency](dependencies.md)   | Opcional        | Si                | Lista de dependencias adjuntas al criterio                      |

### Atributos generales {#general-attributes}

| Atributo             | Uso             | Tipo    | Descripción                                                                                     | Valores                                                                                                                                                                                                                                                                                                                 |
| -------------------- | --------------- | ------- | ----------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| id                   | **Obligatorio** | String  | Identificador de criterio. Con fines de referencia                                              |                                                                                                                                                                                                                                                                                                                         |
| component            | **Obligatorio** | String  | Tipo de criterio                                                                                | Ver [componentes](#components)                                                                                                                                                                                                                                                                                          |
| label                | Opcional        | String  | Texto del criterio (fuera del criterio)                                                         | **Nota:** Puedes usar literales [i18n](i18n-internationalization.md)                                                                                                                                                                                                                                              |
| placeholder | Opcional        | String  | Texto del criterio (dentro del criterio)                                                        | **Nota:** Puedes usar literales [i18n](i18n-internationalization.md)                                                                                                                                                                                                                                              |
| style                | Opcional        | String  | Clases CSS del criterio                                                                            | Ver [posicionamiento de Bootstrap](http://getbootstrap.com/css/#grid-example-basic) para el tamaño del criterio                                                                                                                                                                                                         |
| initial-load        | Opcional        | String  | Llamada de acción al servidor para cargar los datos de criterio (se lanza al cargar la ventana) | `enum` (para [enumerado](enumerate-definition.md)), `query` (para llamada de consulta [query call](query-definition.md) cargando los valores **[values](#how-does-it-work)** parte del criterio) o `value` (para llamada de consulta [query call](query-definition.md) cargando el **[seleccionado](#how-does-it-work)** parte del criterio) |
| server-action        | Opcional        | String  | Llamada de acción del servidor                                                                  | Ver [lista de acciones del servidor](actions.md#server-actions)                                                                                                                                                                                                                                                         |
| target-action        | Opcional        | String  | Destino para llamar al servidor                                                                 |                                                                                                                                                                                                                                                                                                                         |
| max                  | Opcional        | Entero  | Número máximo de valores                                                                        | **Nota:** El valor predeterminado se establece en la propiedad `var.def.rpp` en el archivo base.properties                                                                                                                                                                                                              |
| autoload     | Opcional        | Boolean | Iniciar acción de destino cuando la pantalla ha sido inicializada                               | **Nota:** El valor predeterminado es `false`                                                                                                                                                                                                                                                                            |
| autorefresh        | Opcional        | Entero  | Ejecuta la acción del objetivo cada X segundos                                                  | **Nota:** El valor está en segundos                                                                                                                                                                                                                                                                                     |
| variable             | Opcional        | String  | Parámetro para rellenar el valor del criterio                                                   | **Identificador** de un criterio en la **pantalla anterior**                                                                                                                                                                                                                                                            |
| value                | Opcional        | String  | Valor por defecto del criterio                                                                  |                                                                                                                                                                                                                                                                                                                         |
| session              | Opcional        | String  | Variable de sesión para cargar el criterio                                                          | Identificador de la variable de sesión                                                                                                                                                                                                                                                                                             |
| property             | Opcional        | String  | Variable de propiedad para cargar el criterio                                                         | Identificador de la variable de propiedad                                                                                                                                                                                                                                                                                            |
| validation           | Opcional        | String  | Reglas de validación                                                                            | Ver [validación](../guides/validation-guide.md)                                                                                                                                                                                                                                                                         |
| readonly         | Opcional        | Boolean | Establecer criterio como sólo lectura                                                           | El valor predeterminado es `false`                                                                                                                                                                                                                                                                                      |
| size                 | Opcional        | String  | Tamaño del criterio                                                                             | `sm` (por defecto), `md` o `lg`.                                                                                                                                                                                                                                                                                           |
| unit                 | Opcional        | String  | Texto de unidad de criterio                                                                     | **Nota:** Puedes usar literales [i18n](i18n-internationalization.md)                                                                                                                                                                                                                                              |
| icon                 | Opcional        | String  | Identificador de icono                                                                          | **Nota:** Puedes consultar todos los conjuntos de iconos en la pantalla [icons](icons.md)                                                                                                                                                                                                                                                        |
| printable           | Opcional        | String  | Comprobar si el criterio es imprimible                                                          | `true` (por defecto) o `false`. **Nota:** `excel` solo tiene efecto en las [columnas de grid](grids.md#printing-columns)                                                                                                                                                                                                             |
| help                | Opcional        | String  | Texto de ayuda para el criterio                                                                     | **Nota:** Puedes usar literales [i18n](i18n-internationalization.md)                                                                                                                                                                                                                                              |
| help-image      | Opcional        | String  | Imagen de ayuda para el criterio                                                                    | Esta **debe** ser una ruta de imagen                                                                                                                                                                                                                                                                                    |
| left-label   | Opcional        | Entero  | Pon la etiqueta a la izquierda **y** dale un tamaño en caracteres                               | El valor por defecto está vacío (la etiqueta está arriba en lugar de izquierda). Si está definido, el valor debe ser un número de caracteres para la etiqueta. La etiqueta se muestra a la izquierda desde el punto de corte `sm` (576 px) y arriba por debajo de él. Su ancho es el número de caracteres por los píxeles por carácter del tamaño del criterio (7 px en `sm`, 8 px en `md` y 10 px en `lg`) en ambos motores                                                                                                                                                           |
| keep-on-reload | Opcional      | Booleano | La pestaña del navegador guarda el valor que recibe el criterio al generarse la pantalla, y la petición de la pantalla lo vuelve a enviar cuando la pantalla se abre sin un valor para él | Recargar el navegador no envía valores, así que una pantalla de detalle que lee el registro que muestra de la pantalla anterior (un criterio oculto con `variable`) lo pierde: con `keep-on-reload="true"` vuelve a abrir el mismo registro. Gana el valor que envía la pantalla de la que viene el usuario. El valor se guarda por pestaña (`sessionStorage`) y por opción de pantalla, en ambos motores. El valor por defecto es `false` |

Los atributos `help` y `help-image` muestran un tooltip cuando el usuario se detiene sobre la etiqueta del criterio (junto
a ella aparece un icono de ayuda). Ambos motores lo muestran en todos los criterios, incluidos los checkbox, los radio,
los checkbox de botones y los radio de botones, y también en los [botones](button.md) y en las cabeceras de las
[columnas del grid](grids.md#column-attributes).

Para dejar a mano los criterios menos frecuentes de una búsqueda, colócalos en el bloque `<advanced>` de su ventana: ver
[búsqueda avanzada](window.md#advanced-search).

### Atributos específicos {#specific-attributes}

| Atributo                | Criterio                                                                      | Tipo    | Descripción                                                                          | Valores                                                                                                                                                           |
| ----------------------- | ----------------------------------------------------------------------------- | ------- | ------------------------------------------------------------------------------------ | ----------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| optional                | [Seleccionar](#select-criterion)                                              | Boolean | Permite seleccionar un valor vacío                                                   | El valor predeterminado es `false`                                                                                                                                |
| area-rows           | [Textarea](#textarea-criterion)                                               | Entero  | Número de filas del área de texto                                                    | El valor predeterminado es `3`                                                                                                                                    |
| number-format          | [Numeric](#numeric-criterion)                                                 | String  | Formato del número                                                                   | Ver [plugin autonumeric](http://www.decorplanit.com/plugin/)                                                                                                           |
| capitalize             | [Seleccionar](#select-criterion), [Sugerencia](#suggest-criterion)            | Boolean | Poner la primera letra de las opciones en mayúsculas y las otras en minúsculas       | El valor predeterminado es `false`                                                                                                                                |
| strict                | [Sugerencia](#suggest-criterion)                                              | Boolean | Permitir al usuario sólo seleccionar los valores de la lista                         | El valor predeterminado es `true`                                                                                                                            |
| check-target            | [Sugerencia](#suggest-criterion)                                              | String  | Acción de destino a lanzar si la etiqueta no está definida al sugerir inicialización | El valor predeterminado es el definido en `target-action`                                                                                                         |
| checked              | [Caja de verificación](#checkbox-criterion), [Radio](#radio-button-criterion) | Boolean | Marcar el criterio como comprobado inicialmente                                      | El valor predeterminado es `false`                                                                                                                                |
| group                   | [Caja de verificación](#checkbox-criterion), [Radio](#radio-button-criterion) | String  | Grupo del criterio (para fines de validación y gestión)                              |                                                                                                                                                                   |
| show-slider      | [Numeric](#numeric-criterion)                                                 | Boolean | Se utiliza para mostrar el deslizador gráfico del componente                         | **Nota:** Sólo aplicar en criterios numéricos                                                                                                                     |
| destination             | [Cargador](#uploader-criterion)                                               | String  | Carpeta relativa de destino para subir el archivo                                    |                                                                                                                                                                   |
| drop-zone               | [Cargador](#uploader-criterion) | Boolean | Muestra un área para arrastrar y soltar el archivo, y una vista previa de las imágenes | El valor predeterminado es `false` |
| capture                 | [Cargador](#uploader-criterion) | String  | Añade un botón para hacer una foto con la cámara del dispositivo | `user` (cámara frontal) o `environment` (cámara trasera) |
| show-weekends           | [Date](#date-criterion)                                                       | Boolean | Para activar o desactivar los días de fin de semana                                  | El valor predeterminado es `true`                                                                                                                            |
| show-future-dates        | [Date](#date-criterion)                                                       | Boolean | Para activar o desactivar los días futuros después del valor de fecha seleccionado   | El valor predeterminado es `true`                                                                                                                            |
| date-format             | [Date](#date-criterion)                                                       | String  | Para establecer el formato de la fecha que desea mostrar                             | El valor predeterminado es `dd/MM/yyyy`. **Nota:** Ver el formato en el siguiente enlace [link](https://bootstrap-datepicker.readthedocs.org/en/latest/options.html) |
| date-show-today-button | [Date](#date-criterion)                                                       | Boolean | Para mostrar o no el botón para seleccionar la fecha de hoy                          | El valor predeterminado es `true`                                                                                                                            |
| date-view-mode        | [Date](#date-criterion)                                                       | String  | Selecciona 'days', 'months' o 'years' para establecer la magnitud mínima a mostrar     | El valor predeterminado es `days`                                                                                                                                 |
| time-format | [Time](#time-criterion) | String | Formato de la hora que desea mostrar | `HH:mm`, `HH:mm:ss`, `hh:mm a` o `hh:mm:ss a`. El valor predeterminado es `HH:mm:ss`. Solo motor React |
| presets                 | [Rango de fechas](#date-range-criterion) | String  | Preajustes rápidos que se muestran bajo el rango, separados por comas o espacios | `TODAY`, `YTD`, `ALL` o un periodo hacia atrás desde hoy (`7D`, `2W`, `1M`, `3M`, `12M`, `3Y`...). Por defecto no se muestra ningún preajuste |
| default-to              | [Rango de fechas](#date-range-criterion) | String  | Valor que toma un fin vacío cuando el usuario elige el inicio | `today`. Por defecto el fin queda vacío |

## Componentes {#components}

### Criterios de texto {#text-criterion}

Entrada de texto básica.

<img alt="textCriterion" src={require('@docusaurus/useBaseUrl').default('img/textCriterion.png')} />

### Criterio de contraseña {#password-criterion}

Entrada de texto básica, pero los caracteres escritos no se muestran al usuario.

<img alt="Password" src={require('@docusaurus/useBaseUrl').default('img/Password.png')} />

Mientras las mayúsculas están bloqueadas, ambos motores marcan el campo con un color de aviso y un icono de flecha. El
estado sale de la última tecla pulsada en la página, así que el aviso aparece aunque el usuario activara el bloqueo antes
de llegar al campo.

En ambos motores el campo tiene un botón para mostrar u ocultar la contraseña en su extremo derecho (un icono de ojo,
"Mostrar contraseña" / "Ocultar contraseña"), accesible con el teclado y desactivado mientras el criterio es de solo
lectura. Solo cambia cómo se dibuja el campo: el valor, la validación y el parámetro enviado no cambian. Un campo
demasiado estrecho para alojar el botón sin tapar el texto (menos de 6rem, como una contraseña con una etiqueta a la
izquierda larga en una columna estrecha) lo oculta. La página de inicio de sesión mantiene su propio botón, y una columna
de contraseña de un grid no tiene botón.

### Criterio de área de texto {#textarea-criterion}

Criterio que permite al usuario insertar un texto grande y nuevas líneas.

<img alt="Textarea" src={require('@docusaurus/useBaseUrl').default('img/Textarea.png')} />

### Criterio oculto {#hidden-criterion}

Criterio oculto. Es útil enviar valores estáticos a una consulta o como elemento de fórmula.

### Criterio numérico {#numeric-criterion}

Criterio que permite insertar números formateados.

<img alt="numericCriterion" src={require('@docusaurus/useBaseUrl').default('img/numericCriterion.png')} />

Criterio numérico con deslizador activado

<img alt="Deslizador_numérico" src={require('@docusaurus/useBaseUrl').default('img/Numeric_slider.png')} />

#### Atributo de formato numérico {#number-format-attribute}

Este atributo se utiliza para formatear el criterio numérico y el deslizador. Se especifica en el formato de objeto json.

| Atributo            | Uso      | Tipo    | Descripción                                                                                                                                                                                  | Valores                                                                                   |
| ------------------- | -------- | ------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------- |
| min                 | Opcional | Number  | El valor mínimo posible                                                                                                                                                                      | Ej: `{min: 5}`                                                                            |
| max                 | Opcional | Number  | El valor máximo posible                                                                                                                                                                      | Ej: `{max: 5}`                                                                            |
| aSign               | Opcional | String  | Símbolo de moneda deseado                                                                                                                                                                    | Ej: `{aSign: ' €'}`                                                                       |
| pSign               | Opcional | String  | Controla la colocación del símbolo de moneda                                                                                                                                                 | pSign: 'p' para prefijo o pSign: 's' para sufijo (**predeterminado**)                     |
| aPad                | Opcional | Boolean | Controla el relleno de los decimales                                                                                                                                                         | **true** rellena siempre los decimales con ceros; **false** (**por defecto**) no aplica relleno |
| precision           | Opcional | Number  | Número de decimales                                                                                                                                                                           | **Nota:** Los mil & separadores decimales no pueden ser los mismos                        |
| step                | Opcional | Number  | Paso de incremento deslizante                                                                                                                                                                | Ej: `{step: 5}`                                                                           |
| ticks               | Opcional | Matriz  | Utilizado para definir los valores de ticks en el deslizador. Las marcas de marca son indicadores que indican valores especiales en el rango. Esta opción sobrescribe las opciones min y max | Ej: `{ticks: [-1000, -500, 0, 500, 1000]}`                                                |
| ticks_labels | Opcional | Matriz  | Define las etiquetas debajo de las marcas de tick. Acepta entrada HTML                                                                                                                       | Ej: `{ticks_labels: ['-$1000', '-$500', '$0', '$500', '$1000']}`                          |

> **Nota:** Puedes ver todos los atributos de autonumeric [aquí](http://www.decorplanit.com/plugin/) y los atributos deslizantes [aquí](https://github.com/seiyria/bootstrap-slider#options)

#### Ejemplos de formato numérico {#number-format-examples}

```xml
number-format="{min: 0, max: 100, step: 0.01, precision: 2, aSign:' £', pSign:'s', aPad:true}"
---
number-format="{min: -1000, max: 1000, step: 10, precision: 2, aSign:' $', pSign:'s', aPad:true,  
ticks: [-1000, -500, 0, 500, 1000], ticks_labels: ['-$1000', '-$500', '$0', '$500', '$1000']}"
```

### Criterio de fecha {#date-criterion}

Permite seleccionar una fecha con un calendario.

<img alt="dateCriterio" src={require('@docusaurus/useBaseUrl').default('img/dateCriteron.png')} />

Los motores AngularJS y React aplican las mismas opciones al criterio de fecha y a las columnas de fecha de un *grid*:

* `date-format` define el formato de la fecha que se muestra **y** del valor que el cliente envía al servidor y espera
  recibir de él. Por defecto es `dd/mm/yyyy`. Los símbolos son los del plugin bootstrap-datepicker (`d`, `dd`, `m`, `mm`,
  `M`, `MM`, `yy`, `yyyy`...), así que `yyyy-mm-dd` envía `2024-03-15`.
* `date-view-mode` con el valor `months` o `years` hace que el calendario seleccione un mes o un año. Úsalo con un
  formato sin día (`mm/yyyy` o `yyyy`).
* `show-weekends="false"` deshabilita los sábados y los domingos.
* `show-future-dates="false"` deshabilita las fechas posteriores a la fecha que tiene el criterio cuando arranca la
  pantalla.
* `date-show-today-button="false"` oculta el botón que selecciona el día de hoy.

### Criterio de hora {#time-criterion}

Permite seleccionar una hora con un selector de tiempo.

<img alt="TimeCriterion" src={require('@docusaurus/useBaseUrl').default('img/TimeCriterion.png')} />

El atributo `time-format` (solo motor React) define cómo se muestra la hora:

| Formato      | Muestra                       | Valor enviado al servidor |
|--------------|-------------------------------|---------------------------|
| `HH:mm`      | `14:30`                       | `14:30`                   |
| `HH:mm:ss`   | `14:30:15` (por defecto)      | `14:30:15`                |
| `hh:mm a`    | `02:30 PM` (reloj de 12 horas) | `14:30`                  |
| `hh:mm:ss a` | `02:30:15 PM` (reloj de 12 horas) | `14:30:15`            |

El valor que envía el cliente es siempre una hora en formato de 24 horas, y solo lleva segundos cuando el formato los incluye.

```xml
<criteria label="PARAMETER_TIME" id="Time" component="time" time-format="HH:mm"/>
```

### Criterio de rango de fechas {#date-range-criterion}

Permite seleccionar un periodo (una fecha de inicio y una fecha de fin) en un solo criterio. La fecha de fin no puede ser
anterior a la de inicio (se permite un fin abierto salvo que el criterio sea `required`, que exige ambas fechas). El
usuario puede escribir las fechas, elegirlas en el calendario o hacer clic en uno de los preajustes rápidos.

```xml
<criteria id="Period" component="date-range" label="PERIOD" presets="1M,3M,YTD,12M,3Y,ALL"/>
```

El criterio envía **dos parámetros** al servidor, con el nombre del identificador del criterio y los sufijos `.from`
y `.to`. Ambos son fechas en formato `dd/MM/yyyy` (un `null` cuando la fecha está vacía), de modo que un criterio con
identificador `Period` envía `Period.from` y `Period.to`, y una query los lee como cualquier otro parámetro:

```xml
<query id="OrdersByPeriod">
  <table id="Orders"/>
  <field id="OrderDate"/>
  <where>
    <and>
      <filter left-field="OrderDate" condition="ge" right-variable="PeriodFrom"/>
      <filter left-field="OrderDate" condition="le" right-variable="PeriodTo"/>
    </and>
  </where>
  <variable id="PeriodFrom" type="DATE" name="Period.from"/>
  <variable id="PeriodTo" type="DATE" name="Period.to"/>
</query>
```

El atributo **[value](#general-attributes)** es una lista de las dos fechas por defecto separadas por una coma
(`value="01/01/2026,31/01/2026"`); una primera fecha vacía (`value=",31/01/2026"`) deja abierto el inicio. También
acepta uno de los códigos de preajuste de abajo (`value="YTD"`): el servidor lo convierte en sus dos fechas a partir de
la fecha del servidor, y el criterio se abre con ese preajuste marcado como activo. Restablecer y restaurar vuelven a ese
rango.

El atributo `default-to` indica el valor que toma un fin vacío cuando el usuario elige el inicio. Con
`default-to="today"` el fin se rellena con la fecha actual, de modo que el usuario ve el periodo completo y la query
recibe ambas fechas; el usuario puede cambiar o borrar el fin, y se vuelve a rellenar la próxima vez que se elige el
inicio con el fin vacío. Un inicio posterior a hoy deja el fin vacío. Por defecto el fin queda vacío (un rango abierto).

```xml
<criteria id="Period" component="date-range" label="PERIOD" default-to="today"/>
```

Una carga inicial de query (`initial-load="query"` con un `target-action`) da los días que el usuario puede elegir,
como hace el [criterio de fecha filtrada](#filtered-date-criterion): la columna `value` de cada fila del destino es un
día disponible, y ambos calendarios (inicio y fin) desactivan el resto de días, desde antes del primero hasta después
del último. Una fecha escrita a mano fuera de la lista se ignora (no se guarda y no se muestra error de validación). El
rango guarda sus propias fechas aparte (su atributo `value` sigue indicando las de por defecto). Con días disponibles,
`default-to` se ignora: puede que hoy no sea uno de ellos.

```xml
<criteria id="Period" component="date-range" label="PERIOD" initial-load="query" target-action="AvailableDays"/>
```

Una carga inicial de valor (`initial-load="value"`) rellena el rango con la columna `value` de las dos primeras filas de
su destino: la primera fila es la fecha de inicio y la segunda la fecha de fin.

El atributo **[presets](#specific-attributes)** define los preajustes rápidos. Cada código se muestra como un botón que
rellena ambas fechas a partir de la fecha actual, y el preajuste activo se desactiva en cuanto se edita una de las fechas:

| Preajuste              | Rango                                            |
|------------------------|--------------------------------------------------|
| `TODAY`                | Hoy                                              |
| `YTD`                  | Desde el 1 de enero del año actual hasta hoy     |
| `ALL`                  | Borra ambas fechas (sin filtro de periodo)       |
| `<n>D`, `<n>W`         | Los últimos `n` días o semanas hasta hoy         |
| `<n>M`, `<n>Y`         | Los últimos `n` meses o años hasta hoy (`1M`, `3M`, `12M`, `3Y`...) |

La etiqueta de un preajuste es el [locale](i18n-internationalization.md) `DATE_RANGE_PRESET_` seguido de su código
(`DATE_RANGE_PRESET_YTD`), que AWE proporciona para `TODAY`, `1W`, `1M`, `3M`, `6M`, `YTD`, `12M`, `3Y` y `ALL`; cualquier
otro código muestra el propio código salvo que definas su locale. Los locales `DATE_RANGE_FROM` y `DATE_RANGE_TO` son
los marcadores de posición de los dos campos, y `VALIDATOR_MESSAGE_DATE_RANGE` el mensaje de validación.

> **Nota**: Las fechas son siempre `dd/MM/yyyy`: los atributos `date-format`, `show-weekends`, `show-future-dates` y
> `date-view-mode` del [criterio de fecha](#date-criterion) no se aplican al rango de fechas.

### Criterio de fecha filtrado {#filtered-date-criterion}

Permite seleccionar una fecha con un calendario de una lista de fechas filtradas.

<img alt="Filtrado Date.ong" src={require('@docusaurus/useBaseUrl').default('img/FilteredDate.ong.png')} />

### Seleccionar criterio {#select-criterion}

Muestra una lista y permite al usuario seleccionar un elemento.

<img alt="Seleccionar" src={require('@docusaurus/useBaseUrl').default('img/Select.png')} />

### Criterios sugeridos {#suggest-criterion}

Permite al usuario buscar un valor escribiendo algunos caracteres del valor buscar.

<img alt="Sugerencia" src={require('@docusaurus/useBaseUrl').default('img/Suggest.png')} />

> **Nota:** El texto *escrito* se envía al servidor como `suggest` parámetro, pero sólo cuando la consulta se utiliza para rellenar las opciones. De lo contrario, el id de la sugerencia debería utilizarse como de costumbre.
> 
> **Importante:** los atributos `initial-load="query"` o `initial-load="enum"` no deben utilizarse con este componente, ya que busca los valores mientras se escribe. Si desea establecer un valor inicial en el componente de sugerencia, debe usar el atributo `target` de la pantalla o el atributo `variable` del criterio.
> 
> El atributo `check-target` hará que se lance una consulta cuando se inicialice el criterio **solo si** los datos del criterio tienen el campo `value` pero no el campo `label` (es decir, si el componente de sugerencia se ha cargado con una consulta `target` al cargar la pantalla, pero solo con un campo en lugar de un campo compuesto con los campos `value` y `label`).

Las opciones de un criterio sugerido se pueden agrupar: cuando las filas de su consulta llevan un campo `group` (una
clave de idioma, que traduce el cliente), la lista muestra una cabecera por grupo, en el orden de la primera opción de
cada grupo, y debajo las opciones del grupo. Una cabecera no se puede elegir y las flechas del teclado la saltan; la
opción elegida muestra su propio `label`. Las opciones de una consulta sin `group` se muestran como siempre. Por ejemplo,
un servicio que busca perfiles y usuarios a la vez responde:

```json
[
  {"value": "profile:1", "label": "ADM - Administrator", "group": "PARAMETER_PROFILE"},
  {"value": "user:1", "label": "test - Manager", "group": "PARAMETER_USER"}
]
```

### Seleccionar sugerencia de VS {#select-vs-suggest}

| Seleccionar                                                                              | Sugerencia                                                                  |
| ---------------------------------------------------------------------------------------- | --------------------------------------------------------------------------- |
| La lista de valores es "fijada"                                                          | La lista puede cambiar cada vez que interactúa con el componente            |
| La lista se carga cuando entra en la ventana                                             | La lista se carga cuando interactúa con el componente                       |
| Filtrado en el cliente                                                                   | Se puede filtrar en cliente y servidor                                      |
| Tienes que usarlo cuando la lista de valores es pequeña y con un número fijo de valores. | Se puede utilizar con listas grandes y pequeñas                             |
| Usar atributo "max"=0                                                                    | Utilice el atributo "max" para limitar los datos devueltos por el servidor. |
|                                                                                          | Debe utilizar la variable "sugerir" para filtrar.                           |
| No se utiliza cuando hay interrelaciones entre criterios                                 | Uso forzoso cuando hay interrelaciones con otros criterios.                 |

### Múltiples criterios de selección {#multiple-select-criterion}

Muestra una lista y permite al usuario seleccionar algunos elementos.

<img alt="Multiselección" src={require('@docusaurus/useBaseUrl').default('img/Multiselect.png')} />

#### Opciones con descripción y opciones que no se pueden elegir {#options-with-a-description-and-options-that-cannot-be-chosen}

Las filas de la consulta de un `select` o de un `select-multiple` pueden traer dos campos opcionales, en los dos motores:

| Campo         | Efecto                                                                                                         |
|---------------|----------------------------------------------------------------------------------------------------------------|
| `description` | Una línea atenuada bajo el nombre de la opción (una clave de locale o un texto), por ejemplo por qué no se puede elegir |
| `disabled`    | `true` o `1`: la opción aparece en la lista pero no se puede elegir (se marca como deshabilitada para las tecnologías de asistencia). Un valor ya elegido se puede quitar |

Las filas sin ellos se muestran como siempre. Con el campo `group` (ver el [criterio sugerido](#suggest-criterion)) las
opciones también se pueden agrupar. Por ejemplo, el selector de tareas padre del editor de tareas del planificador
responde:

```json
[
  {"value": 13, "label": "Conciliación bancaria", "group": "SCREEN_TEXT_TASK_EDITOR_GROUP_CHOSEN", "description": "OK o aviso"},
  {"value": 16, "label": "Envío de remesas SEPA", "group": "SCREEN_TEXT_TASK_EDITOR_GROUP_BLOCKED", "disabled": true,
   "description": "Lanza en OK · Dependencia circular: ya se lanza después de esta tarea"}
]
```

### Múltiples criterios de sugerencia {#multiple-suggest-criterion}

Permite al usuario buscar algunos valores escribiendo algunos caracteres de los valores buscar.

<img alt="Multisugerir" src={require('@docusaurus/useBaseUrl').default('img/Multisuggest.png')} />

> **Nota:** El texto *escrito* se envía al servidor como `suggest` parámetro.

### Criterio de lista de selección dual (picklist) {#picklist-criterion}

Funciona de forma similar a un criterio de selección múltiple, pero es más intuitivo.

<img alt="Picklist" src={require('@docusaurus/useBaseUrl').default('img/PickList.png')} />

Para rellenar la lista de selección dual, el componente utiliza las siguientes columnas en una consulta:

| Atributo    | Uso             | Tipo   | Descripción         | Valores                                                                                                           |
| ----------- | --------------- | ------ | ------------------- | ----------------------------------------------------------------------------------------------------------------- |
| value       | **Obligatorio** | String | Identificador del elemento  | Valor del elemento (valor enviado al servidor)                                                                              |
| label       | **Obligatorio** | String | Título del elemento       | Título del elemento  **Nota:** Puedes usar literales [i18n](i18n-internationalization.md)                         |
| description | Opcional        | String | Descripción del elemento | Descripción del elemento  **Nota:** Puedes usar literales [i18n](i18n-internationalization.md)                   |
| unit        | Opcional        | String | Texto de unidad del elemento   | Texto mostrado a la derecha del elemento **Nota:** Puedes usar literales [i18n](i18n-internationalization.md) |
| icon        | Opcional        | String | Icono del elemento        | Icono mostrado a la izquierda de la descripción **Nota:** Puedes consultar todos los conjuntos de iconos en la pantalla [icons](icons.md)        |
| image      | Opcional        | String | Imagen del elemento       | URL de la imagen mostrada a la izquierda del elemento                                                                     |

> **Nota**: la lista de selección dual (picklist) solo está disponible en el nuevo motor `AWE React`

### Criterios de checkbox {#checkbox-criterion}

Muestra una casilla de verificación. Envía un `1` (o el valor definido en el atributo **[value](#general-attributes)**) si está marcado o `0` si está desmarcado.

<img alt="Casillas" src={require('@docusaurus/useBaseUrl').default('img/Checkboxes.png')} />

Con `style="switch"` (se puede combinar con las clases de columna, por ejemplo `style="col-xs-12 col-sm-6 switch"`) los
dos motores dibujan la casilla como un interruptor: una pista con un tirador y la etiqueta a su lado. Envía los mismos
valores (`1`, o el atributo **value**, cuando está activado y `0` cuando no), la tecla Espacio lo cambia, se anuncia como
interruptor (`role="switch"`) con su estado y se deshabilita mientras el criterio es de solo lectura.

```xml
<criteria label="PARAMETER_ACTIVE" id="Sta" component="checkbox" value="1" style="col-xs-12 col-sm-6 switch" />
```

Añada `switch-end` para una lista de ajustes, uno por fila: la etiqueta (con su icono de ayuda) al principio de la fila y
el interruptor al final, en los dos motores. Úselo con `no-label` y una columna de todo el ancho:

```xml
<criteria label="PARAMETER_LAUNCH_DEPENDENCIES_WARN" id="LchDepWrn" component="checkbox"
          style="col-xs-12 no-label switch switch-end" help="HELP_TASK_EDITOR_LAUNCH_ON_WARNING" />
```

### Criterio del botón de radio {#radio-button-criterion}

Muestra un botón de radio. Es una monoselección. Envía el atributo **[value](#general-attributes)** del elemento seleccionado entre todos los botones de radio con el mismo atributo **[grupo](#specific-attributes)**.

<img alt="Radios" src={require('@docusaurus/useBaseUrl').default('img/Radios.png')} />

> **Nota:** Si queremos que un grupo de botones de radio sea requerido, todos los botones de radio que están dentro del grupo deben tener validación="requerido"

### Criterio de la casilla de verificación de botón (línea) {#button-checkbox-criterion-line}

Similar a una [casilla de verificación](#checkbox-criterion) pero tiene una apariencia de botón. Envía un `1` (o el valor definido en el atributo **[value](#general-attributes)**) si está marcado o `0` si está desmarcado.

<img alt="ButtonCheckbox" src={require('@docusaurus/useBaseUrl').default('img/ButtonCheckbox.png')} />

### Criterio del botón de radio (línea) {#radio-button-criterion-line}

Similar a un [botón de radio](#radio-button-criterion) pero tiene una apariencia de botón. Es una monoselección. Envía el atributo **[value](#general-attributes)** del elemento seleccionado entre todos los botones de radio con el mismo atributo **[grupo](#specific-attributes)**.

<img alt="Radio Botón" src={require('@docusaurus/useBaseUrl').default('img/ButtonRadio.png')} />

Con opciones propias (un `initial-load` de un enumerado o de una consulta), un criterio de radio de botones es un único
grupo de botones unidos, uno por opción, en ambos motores: envía el valor de la opción elegida, y la opción de su
`value` empieza elegida cuando tiene `checked="true"`:

```xml
<criteria id="subject-type" label="SCREEN_TEXT_ACCESS_SUBJECT_TYPE" component="button-radio"
          initial-load="enum" target-action="access-subject-types" value="user" checked="true"/>
```

Su `label` se muestra encima de los botones, como la etiqueta de cualquier otro criterio, para que quede alineado con
los criterios de su fila. Sin opciones, cada criterio de radio de botones es un botón de su propio `value`, y los criterios con el mismo `group`
forman el grupo, como los botones de radio anteriores (así los dibuja el motor AngularJS).

#### Tarjetas de opción {#choice-cards}

Con opciones y `style="awe-choice-cards"` (se puede combinar con las clases de columna, p. ej.
`style="col-xs-12 awe-choice-cards"`), ambos motores dibujan las opciones como tarjetas en lugar de botones unidos: cada
tarjeta muestra el `icon`, la `label` (en negrita) y la `description` (línea atenuada) de su opción, con una marca en su
esquina superior derecha, y la tarjeta elegida tiene el borde primario y el fondo primario suave. Las tarjetas se
reparten el ancho del criterio en tantas columnas como quepan y pasan a otra línea. Envía el mismo valor que los botones
unidos y mantiene la etiqueta encima.

Es un grupo de opciones (`role="radiogroup"`, con la etiqueta del criterio como nombre) cuyas tarjetas son opciones con
su descripción como descripción accesible: solo la tarjeta elegida está en el orden de tabulación, las flechas mueven la
elección y las tarjetas se deshabilitan mientras el criterio es de solo lectura.

El icono y la descripción salen de la fila de cada opción: una opción de enumerado tiene `icon` pero no descripción, así
que cargue las opciones de una consulta cuyas filas traigan `value`, `label`, `icon` y `description` (las etiquetas y las
descripciones pueden ser claves de idioma):

```xml
<criteria id="TskWhn" label="SCREEN_TEXT_TASK_EDITOR_WHEN" component="button-radio" style="col-xs-12 awe-choice-cards"
          initial-load="query" target-action="getTaskEditorWhenOptions" value="0"/>
```

#### Chips {#chips}

Con opciones y `style="awe-chips"`, ambos motores dibujan las opciones como píldoras que pasan de línea (de la altura de
un control, totalmente redondeadas) en lugar de botones unidos, para elegir entre varias opciones cortas (los
preajustes de una repetición): la píldora elegida tiene el fondo primario y una marca delante de su etiqueta. Envía el
mismo valor y mantiene la etiqueta encima. Es un grupo de opciones con el nombre de la etiqueta del criterio: solo la
píldora elegida está en el orden de tabulación, las flechas mueven la elección y las píldoras se desactivan mientras el
criterio es de solo lectura. El `title` de una opción (si su fila lo trae) es su nombre accesible y su tooltip.

```xml
<criteria id="SchPre" label="SCREEN_TEXT_TASK_EDITOR_REPETITION" component="button-radio" style="col-xs-12 awe-chips"
          initial-load="enum" target-action="TskEdtPre" value="DAY"/>
```

### Criterios de color {#color-criterion}

Criterios de color. Es útil para obtener el valor hexadecimal de color con un selector de color widget.

<img alt="Selector de color" src={require('@docusaurus/useBaseUrl').default('img/ColorPicker.png')} />

### Criterio del cargador {#uploader-criterion}

Criterio útil para enviar archivos al servidor. Una vez subidos, los archivos pueden ser gestionados por los procesos del servidor

<img alt="Criterio de subida" src={require('@docusaurus/useBaseUrl').default('img/UploaderCriterion.png')} />

El cargador tiene dos atributos opcionales, disponibles tanto en el cliente AngularJS como en el de React:

- `drop-zone="true"` muestra un área de arrastre con borde discontinuo y una pista. El usuario puede soltar un archivo
  sobre ella (el diálogo de archivos sigue funcionando, y el botón **Elegir** sigue siendo accesible con el teclado).
  Cuando el archivo es una imagen raster (PNG, JPEG, GIF, WebP, BMP o AVIF) se muestra una vista previa. Los demás
  archivos, incluidas las imágenes SVG, se suben sin vista previa.
- `capture="user|environment"` añade un botón **Hacer foto** que abre la cámara del dispositivo en los navegadores
  móviles (`user` para la cámara frontal, `environment` para la trasera) y muestra una vista previa de la foto. Los
  navegadores sin cámara recurren al diálogo de archivos habitual.

Ambas opciones envían el archivo con la misma petición de subida que el botón **Elegir**, de modo que el servidor sigue
validando el tipo y el tamaño del archivo (`uploadMaxSize`). La vista previa se genera en el navegador a partir del
archivo seleccionado y se libera cuando se borra o se sustituye el archivo, o se cierra la pantalla. Los atributos se
ignoran en un cargador de solo lectura.

### Criterio de vista de texto {#text-view-criterion}

Este criterio simplemente muestra un texto, que puede ser recuperado de una variable, un parámetro, una consulta o incluso cargado de dependencias.

<img alt="TextView" src={require('@docusaurus/useBaseUrl').default('img/TextView.png')} />

## Ejemplos {#examples}

### Múltiples sugerencias con icono {#multiple-suggest-with-icon}

```xml
<criteria label="PARAMETER_USER" component="suggest-multiple" id="..." icon="user" initial-load="query" target-action="..."    
          style="col-xs-12 col-sm-6 col-lg-3"/>
```

<img alt="Sugerir icono" src={require('@docusaurus/useBaseUrl').default('img/SuggestWithIcon.png')} />

### Grupo de botones de radio {#radio-button-group}

```xml
<criteria component="radio" label="PARAMETER_RADIO_1" id="RadBox1" group="RadBox" variable="RadBox" 
          value="Radio1" style="col-xs-6 col-sm-2 col-lg-1 no-label" validation="required" checked="true"/>
<criteria component="radio" label="PARAMETER_RADIO_2" id="RadBox2" group="RadBox" variable="RadBox" 
          value="Radio2" style="col-xs-6 col-sm-2 col-lg-1 no-label" readonly="true"/>
<criteria component="radio" label="PARAMETER_RADIO_3" id="RadBox3" group="RadBox" variable="RadBox" 
          value="Radio3" style="col-xs-6 col-sm-2 col-lg-1 no-label"/>
```

<img alt="Radios" src={require('@docusaurus/useBaseUrl').default('img/Radios.png')} />

### Texto requerido sin etiqueta, con marcador de posición y con icono {#required-text-without-label-with-placeholder-and-with-icon}

```xml
<criteria placeholder="SCREEN_TEXT_USER" component="text" icon="user" id="user" validation="required" 
          style="col-xs-6 col-sm-4 col-md-2"/>
```

<img alt="Usuario" src={require('@docusaurus/useBaseUrl').default('img/UserName.png')} />

### Seleccionar múltiple con dos valores preseleccionados {#select-multiple-with-two-preselected-values}

```xml
<criteria component="select-multiple" id="user" label="PARAMETER_USER" icon="user" initial-load="query" 
          target-action="..." style="col-xs-12 col-sm-6 col-lg-3" value="1, 2" validation="required"/>
```

<img alt="Seleccionar múltiples preseleccionados" src={require('@docusaurus/useBaseUrl').default('img/SelectMultiplePreselected.png')} />

Por defecto el campo de un select múltiple tiene la altura de un control, en ambos clientes. Muestra los chips de los
valores elegidos que caben, en el orden de las opciones (una etiqueta que no cabe termina en puntos suspensivos y se ve
completa en un tooltip), y un contador `+3` cuando algunos no caben. El contador es un botón: abre un popover con todos
los valores elegidos y un botón para quitar cada uno, y Escape, un clic fuera, un scroll o un cambio de tamaño lo
cierran. Los criterios opcionales tienen además un icono para limpiar; los chips no tienen icono de quitar propio.

El atributo `display` elige cómo muestra sus valores un `select-multiple` o un `suggest-multiple`:

| Valor | Muestra | Por defecto en |
|-------|---------|----------------|
| `summary` | Una línea: los chips que caben y el contador `+N` descrito arriba | `select-multiple` |
| `chip` | Cada valor como un chip con su propio icono de quitar; el campo crece con los valores | `suggest-multiple` |
| `toggles` | Cada opción como una píldora conmutable, pulsada para las elegidas, en lugar de una lista (solo `select-multiple`) | — |

```xml
<!-- Todos los valores elegidos a la vista, aunque el campo crezca -->
<criteria component="select-multiple" id="user" display="chip" .../>
<!-- Un suggest que se mantiene en una línea, para una barra de filtros -->
<criteria component="suggest-multiple" id="portfolio" display="summary" .../>
```

`display="toggles"` conviene para pocas opciones cortas, como los días de la semana («L M X J V S D»): cada píldora es un
botón conmutable (`aria-pressed`) en el orden de tabulación, que se pulsa con un clic, Espacio o Intro, en un grupo con
el nombre de la etiqueta del criterio. Sus valores son las opciones pulsadas, en el orden de las opciones. Cargue las
opciones de una consulta cuyas filas traigan un `title` (el nombre completo, «lunes») además de `value` y `label`: el
título es el nombre accesible y el tooltip de la píldora.

```xml
<criteria component="select-multiple" id="SchWkd" label="PARAMETER_TASK_EDITOR_WEEK_DAYS" display="toggles"
          initial-load="query" target-action="getTaskEditorWeekDayOptions" optional="true"/>
```

### Ejemplo de criterio de color {#color-criterion-sample}

```xml
<criteria label="PARAMETER_COLOR" id="Col" variable="Col" component="color" 
          style="col-xs-6 col-sm-3 col-lg-2" value="#d5db89" />

```

<img alt="Color2" src={require('@docusaurus/useBaseUrl').default('img/ColorPicker2.png')} />

### Ejemplo de criterio de carga {#uploader-criterion-sample}

```xml
<criteria label="PARAMETER_UPLOADER" id="Upl" component="uploader" validation="required" 
          style="col-xs-12 col-sm-6 col-lg-4" destination="testModule">
```

<img alt="Criterio del cargador2" src={require('@docusaurus/useBaseUrl').default('img/UploaderCriterion2.png')} />

### Cargador con zona de arrastre y captura de cámara {#uploader-with-drop-zone-and-camera-capture}

```xml
<criteria label="PARAMETER_UPLOADER" id="Photo" component="uploader" destination="photos"
          style="col-xs-12 col-sm-6 col-lg-4" drop-zone="true" capture="environment"/>
```
