---
id: chart-parameters
title: Chart parameters
---

The `chart-parameter` element adds or overwrites options of a chart, written with the names of the Highcharts API. It
is the extension point of the chart XML: anything that the XML attributes do not cover (colors, data label styles,
markers, gradient fills, stack names, bar padding, tooltip formats...) is set with it.

Both engines (React and AngularJS) draw the charts with Apache ECharts and read the element in the same way: the server
translates the options that have an ECharts counterpart into the `echartsModel` of the chart. Every other option is
**ignored** and reported once, with a warning in the server log. In AWE 4 the AngularJS engine merged the options into
the Highcharts configuration as they were; in AWE 5 it applies only the translated ones, like the React engine.

This page lists which options are translated, which ones are approximated and which ones are ignored. The table is
derived from the translation table of the server (`HighchartsParameterTable` and `SeriesParameterRules` in
`awe-model`).

## The element

| Attribute | Use          | Type   | Description                                                                                            |
| --------- | ------------ | ------ | ------------------------------------------------------------------------------------------------------ |
| type      | **Required** | String | `string`, `integer`, `long`, `float`, `double`, `boolean`, `array`, `object` or `null`                 |
| name      | **Required** | String | Name of the Highcharts option. Use an empty name for the items of an `array`                           |
| value     | Optional     | String | Value of the option. `object` and `array` parameters hold nested `chart-parameter` elements instead   |
| engine    | Optional     | String | `echarts` makes it a [native ECharts option](#native-echarts-options), written as it is. Without it, the name is a Highcharts option |

Nested `object` parameters build the path of an option: the option `dataLabels.style.fontSize` is written as three
nested parameters.

```xml
<chart-parameter type="object" name="dataLabels">
  <chart-parameter type="boolean" name="enabled" value="true"/>
  <chart-parameter type="object" name="style">
    <chart-parameter type="string" name="fontSize" value="11px"/>
  </chart-parameter>
</chart-parameter>
```

## Where to put a parameter

The element that holds the `chart-parameter` decides the scope of the option, which is the root of its path:

| Parent element                    | Scope   | Root of the option path                                  |
| --------------------------------- | ------- | -------------------------------------------------------- |
| `chart`                           | chart   | The Highcharts configuration (`title`, `colors`, `plotOptions`, `chart`...) |
| `x-axis`, `y-axis`                | axis    | The axis (`labels`, `dateTimeLabelFormats`, `gridLineWidth`...) |
| `chart-tooltip`                   | tooltip | The tooltip (`headerFormat`, `useHTML`...)                |
| `chart-legend`                    | legend  | The legend                                                |
| `chart-serie`                     | series  | The series (`color`, `dataLabels`, `marker`, `stack`...) |

The options of a series can be written in the series itself or, as defaults for all the series or for the series of a
type, in `plotOptions.series.*` and `plotOptions.<type>.*` of the chart scope (for example `plotOptions.pie.size`).
The options of the series override those of `plotOptions.<type>`, which override those of `plotOptions.series`.

The raw options of every series are also available to the [format language](chart-format.md) as
`series.userOptions.<name>`, including custom names such as `fullname`.

## Native ECharts options

With `engine="echarts"` the parameter is an option of the [Apache ECharts API](https://echarts.apache.org/en/option.html),
not a Highcharts one. The server does not translate it: it writes it as it is into the `echartsModel`, on the element
that holds it, after building the model. So it wins over the translated options, over the attributes of the XML and
over the defaults of the server. Use it for any ECharts option that the translation table does not cover, instead of
waiting for a new translation.

```xml
<chart-serie id="target" type="column" x-value="cat" y-value="val" label="Target">
  <chart-parameter engine="echarts" type="string" name="barGap" value="-100%"/>
  <chart-parameter engine="echarts" type="integer" name="barMinHeight" value="3"/>
  <chart-parameter engine="echarts" type="object" name="label">
    <chart-parameter type="string" name="position" value="insideTop"/>
  </chart-parameter>
</chart-serie>
```

- The children of a native `object` or `array` are native too: write `engine` only on the outer parameter.
- The element that holds the parameter is the root of the option, like with Highcharts options: a series option goes
  in `chart-serie`, an axis option in `x-axis` or `y-axis`, a legend option in `chart-legend`, a tooltip option in
  `chart-tooltip`, and the root options of the chart (`grid`, `dataZoom`, `toolbox`, `color`...) in `chart`.
- Objects are merged with what the server built (a native `label` keeps the `show` of `dataLabels.enabled`); any other
  value, arrays included, replaces it.
- Native options are not reported as untranslated, and they are not part of `series.userOptions` of the format
  language.
- The key `awe` holds the hints of AWE for the clients and cannot be written natively: it is ignored with a warning.
- ECharts overlaps bars (`barGap: "-100%"`) from the start of the slot of each category: give the overlapped series the
  same width (`barWidth` or `barMaxWidth`) to draw one bar exactly over the other.
- Values are plain JSON: ECharts callbacks (`formatter` functions...) cannot be written. Use the
  [format language](chart-format.md) for formats.
- The Highcharts margins and backgrounds of the chart (`chart.marginLeft`, `chart.plotBackgroundColor`,
  `chart.backgroundColor`...) are not translated. Write the native `grid` and `backgroundColor` in `chart`: each side
  of the `grid` (`top`, `right`, `bottom`, `left`) is the edge of the plot, with the labels of the axes outside it,
  and the sides that it does not set keep the room for the title, the legend and the labels. `grid.show` draws its
  `borderWidth`, `borderColor` and `backgroundColor`. The chart is transparent unless it sets `backgroundColor`.
- The Highcharts `plotLines` and `plotBands` of an axis are not translated. ECharts draws reference lines and shaded
  ranges as the `markLine` and `markArea` of a series, in the coordinates of its axes:

```xml
<chart-serie id="result" type="column" x-value="cat" y-value="val" label="Result">
  <chart-parameter engine="echarts" type="object" name="markLine">
    <chart-parameter type="boolean" name="silent" value="true"/>
    <chart-parameter type="string" name="symbol" value="none"/>
    <chart-parameter type="array" name="data">
      <chart-parameter type="object">
        <chart-parameter type="integer" name="yAxis" value="0"/>
      </chart-parameter>
    </chart-parameter>
  </chart-parameter>
</chart-serie>
```

### Native equivalents of Highcharts options {#native-equivalents}

These Highcharts options are not translated. Write their native ECharts option in the element of the second column:

| Highcharts option                                   | Element                | Native ECharts option                                       |
|-----------------------------------------------------|------------------------|-------------------------------------------------------------|
| `labels.style.fontFamily`, `labels.style.fontSize`  | `x-axis`, `y-axis`     | `axisLabel.fontFamily`, `axisLabel.fontSize`                |
| `title.style.fontSize` (axis)                       | `x-axis`, `y-axis`     | `nameTextStyle.fontSize`                                    |
| `min`, `max`                                        | `x-axis`, `y-axis`     | `min`, `max`                                                |
| `lineWidth`, `lineColor`                            | `x-axis`, `y-axis`     | `axisLine.show`, `axisLine.lineStyle.width`, `axisLine.lineStyle.color` |
| `tickWidth`, `tickLength`                           | `x-axis`, `y-axis`     | `axisTick.show`, `axisTick.lineStyle.width`, `axisTick.length` |
| `gridLineColor`, `gridLineDashStyle`                | `x-axis`, `y-axis`     | `splitLine.lineStyle.color`, `splitLine.lineStyle.type` (`solid`, `dashed`, `dotted`) |
| `dataLabels.style.fontFamily`                       | `chart-serie`          | `label.fontFamily`                                          |
| `size`, `innerSize` (pie)                           | `chart-serie`          | `radius`: an array with the inner and the outer radius      |
| `borderWidth` (pie, bar)                            | `chart-serie`          | `itemStyle.borderWidth`                                     |
| `title.style.*`, `subtitle.style.*`                 | `chart`                | `title.textStyle.*`, `title.subtextStyle.*`                 |
| `itemStyle.*` (legend)                              | `chart-legend`         | `textStyle.*`                                               |

The percentages of a native `radius` are relative to the size of the chart, while the Highcharts `innerSize` is
relative to `size`: a pie of `size` 60% with an `innerSize` of 50% is a `radius` of `["30%", "60%"]`.

```xml
<y-axis type="value">
  <chart-parameter engine="echarts" type="integer" name="max" value="100"/>
  <chart-parameter engine="echarts" type="object" name="splitLine">
    <chart-parameter type="object" name="lineStyle">
      <chart-parameter type="string" name="type" value="dotted"/>
    </chart-parameter>
  </chart-parameter>
  <chart-parameter engine="echarts" type="object" name="axisLabel">
    <chart-parameter type="integer" name="fontSize" value="9"/>
  </chart-parameter>
</y-axis>
```

## Translation table

The tables use these marks:

* **Translated**: the option has an ECharts counterpart and is applied.
* **Approximated**: the closest ECharts behavior is used. The server logs a warning once.
* **Ignored**: the option is dropped. The server logs a warning once.

### Chart scope

| Option                                   | Result          | Notes                                                                                         |
| ---------------------------------------- | --------------- | --------------------------------------------------------------------------------------------- |
| `title` (string) and `title.text`        | Translated      | Text of the title                                                                             |
| `title.align`                            | Translated      | Horizontal position of the title (`left`, `center`, `right`)                                  |
| `title.verticalAlign`                    | Translated      | Vertical position of the title (`top`, `middle`, `bottom`)                                    |
| `title.y`                                | Translated      | Vertical offset in pixels. ECharts cannot offset a title that is aligned to the middle, so the client applies it |
| `colors`                                 | Translated      | Palette of the chart. Replaces the default palette                                            |
| `plotOptions.pie.size`                   | Translated      | Outer radius of the pie (percentage or pixels)                                                |
| `plotOptions.pie.innerSize`              | Translated      | Inner radius of a donut. It is relative to `size`, like in Highcharts                         |
| `donutTotal`                             | Translated      | AWE option, not a Highcharts one: `false` hides the total written in the hole of a donut      |
| `chart.alignTicks`                       | Translated      | The ticks of the secondary value axes are aligned with the ones of the first axis             |
| `chart.alignThresholds`                  | Approximated    | Approximated by aligned ticks (`alignTicks`)                                                  |
| `tickAmount` (chart root)                | Ignored         | Dropped without a warning: it has no effect in Highcharts either. Set it in the axis          |
| `exporting.sourceWidth`, `exporting.sourceHeight` | Translated | Size in pixels of the image that `ChartService` renders on the server. A `px` suffix is accepted |
| `chart.width`, `chart.height`            | Translated      | Size of the server image when `exporting.sourceWidth`/`sourceHeight` are not set              |

### Series scope and `plotOptions`

Each of these options is valid in a `chart-serie` and in `plotOptions.series` and `plotOptions.<type>`.

| Option                                  | Result       | Notes                                                                                       |
| --------------------------------------- | ------------ | ------------------------------------------------------------------------------------------- |
| `dataLabels.enabled`                    | Translated   | Shows the data labels of the series                                                         |
| `dataLabels.format`                     | Translated   | [Format](chart-format.md) of the labels. HTML tags are removed                              |
| `dataLabels.distance`                   | Translated   | In a pie, a negative value puts the label inside the slice, otherwise it is the length of the leader line |
| `dataLabels.style.fontSize`             | Translated   |                                                                                             |
| `dataLabels.style.fontWeight`           | Translated   |                                                                                             |
| `dataLabels.style.color`                | Translated   |                                                                                             |
| `dataLabels.style.textShadow`           | Translated   | CSS form `<x> <y> [<blur>] <color>`. The keywords `contrast` and `none` are dropped         |
| `dataLabels.connectorColor`             | Translated   | Color of the leader line of a pie                                                           |
| `stack`                                 | Translated   | Name of the stack of the series. Series with the same name are stacked together             |
| `stacking`                              | Translated   | `normal` or `percent`. Other values are ignored                                             |
| `groupPadding`                          | Translated   | Gap between groups of columns. Converted to a percentage of the bar width                   |
| `pointPadding`                          | Translated   | Gap between the columns of a group. Converted to a percentage of the bar width              |
| `pointWidth`                            | Translated   | Width of the columns in pixels                                                              |
| `borderRadius`                          | Translated   | Pixels or percentage. The end of the bar that is away from zero is rounded, only in the outermost series of a stack |
| `color`                                 | Translated   | Color of the series                                                                         |
| `borderColor`                           | Translated   |                                                                                             |
| `borderWidth`                           | Translated   | Width of the border of the points, such as the slices of a pie                              |
| `colorKey`                              | Translated   | Pies: name of the column of the row with the color of each slice. Rows without one keep the palette color |
| `size`, `innerSize`                     | Translated   | Pies, only in `chart-serie`: sizes of that series, like `plotOptions.pie.size` and `innerSize`, which fill the missing one |
| `colorByPoint`                          | Translated   | Each point takes a color of the palette                                                     |
| `allowPointSelect`                      | Translated   | Points can be selected with a click                                                         |
| `lineWidth`                             | Translated   |                                                                                             |
| `dashStyle`                             | Translated   | Highcharts names are reduced to `solid`, `dashed` or `dotted`                               |
| `fillColor`                             | Translated   | Color of the area                                                                           |
| `fillColor.linearGradient.x1`, `y1`, `x2`, `y2` | Translated | Direction of the gradient. Vertical, from top to bottom, by default                  |
| `fillColor.stops`                       | Translated   | Colors of the gradient: array of `[offset, color]` pairs. Each stop carries its own alpha   |
| `threshold`                             | Approximated | `0` and `-Infinity` are translated. Any other threshold fills the area from zero            |
| `marker.enabled`                        | Translated   | `false` hides the symbols of a line and makes the points of a scatter invisible             |
| `marker.radius`                         | Translated   |                                                                                             |
| `marker.fillColor`                      | Translated   |                                                                                             |
| `marker.lineColor`                      | Translated   |                                                                                             |
| `marker.lineWidth`                      | Translated   |                                                                                             |
| `enableMouseTracking`                   | Translated   | `false` removes the series from the tooltip and from the mouse interaction                  |
| `showInLegend`                          | Translated   | `false` leaves the series out of the legend                                                 |
| `tooltip.valueSuffix`                   | Translated   | Suffix of the values of the series in the tooltip. Replaces the one of `chart-tooltip`      |
| `minSize`, `maxSize`                    | Translated   | Range of the bubble sizes, in pixels or as a percentage                                     |

These options are valid only in a `chart-serie`:

| Option          | Result     | Notes                                                                                                  |
| --------------- | ---------- | ------------------------------------------------------------------------------------------------------ |
| `linkedTo`      | Translated | `:previous` or the id of an earlier series. A linked series hides and shows with the series it is linked to, and has no legend entry |
| `legendIndex`   | Translated | Position of the series in the legend                                                                   |
| `keys`          | Translated | Binds the values of a point to `name`, `y` and `drilldown`, for [drilldown](chart.md#drilldown) charts |
| `fullname`      | Translated | Custom key of the screens. It does not change the chart, the formats read it as `series.userOptions.fullname` |

### Axis scope

| Option                       | Result     | Notes                                                                                           |
| ---------------------------- | ---------- | ----------------------------------------------------------------------------------------------- |
| `dateTimeLabelFormats.<unit>` | Translated | Date pattern of the labels of a time axis for one unit: `year`, `month`, `day`, `hour`, `minute`, `second`, `millisecond` |
| `labels.format`              | Translated | [Format](chart-format.md) of the labels. The value is `{value}`                                |
| `gridLineWidth`              | Translated | `0` hides the grid lines                                                                        |
| `tickAmount`                 | Translated | Approximate number of ticks of the axis                                                         |

### Tooltip scope

| Option          | Result  | Notes                                                                                               |
| --------------- | ------- | --------------------------------------------------------------------------------------------------- |
| `useHTML`       | Translated | The pieces of the tooltip are html blocks (table rows) joined as they are                        |
| `headerFormat`  | Translated | [Format](chart-format.md) of the header, shown once                                              |
| `pointFormat`   | Translated | Same as the `point-format` attribute                                                              |
| `footerFormat`  | Translated | [Format](chart-format.md) of the footer, shown once                                              |
| `style.fontSize` | Translated | Font size of the tooltip                                                                         |
| `distance`      | Ignored | The ECharts tooltip follows the pointer at a fixed offset. The server logs a warning                |

### Legend scope

No Highcharts option inside `chart-legend` is translated: the server reports them like any other option without
translation. Use the attributes of [`chart-legend`](chart.md#legend-element) or a
[native ECharts option](#native-echarts-options), for example the font of the legend items:

```xml
<chart-legend enabled="true">
  <chart-parameter engine="echarts" type="object" name="textStyle">
    <chart-parameter type="integer" name="fontSize" value="9"/>
    <chart-parameter type="string" name="fontFamily" value="Poppins"/>
  </chart-parameter>
</chart-legend>
```

### Everything else

Any option that is not in the tables is **ignored**. The first time the server finds it, it writes a warning:

```text
Highcharts chart-parameter 'plotOptions.series.shadow' has no ECharts translation yet (scope: chart); it is ignored by the ECharts model
```

Every option is reported once while the server runs (the server remembers up to 500 different options). Check the log
of the application after you migrate a screen, and either remove the options that are reported or change the
chart to use the attributes of the XML.

### Approximations that the server also reports

| Case                                                                     | Result in both engines                                        |
| ------------------------------------------------------------------------ | ------------------------------------------------------------- |
| Series type `arearange` and `areasplinerange`                            | A band in the React engine; a filled line in the AngularJS engine (warning) |
| A series `type` that is not in the table of chart types                   | Drawn as a line (warning)                                     |
| `crosshairs="yAxis"` in `chart-tooltip`                                  | Drawn as the pair of crosshairs of both axes (no warning)     |

## Examples

**Change the format of the labels of a date axis.**

```xml
<x-axis label="Dates" type="datetime">
  <chart-parameter type="object" name="dateTimeLabelFormats">
    <chart-parameter type="string" name="day" value="%Y-%m-%d"/>
  </chart-parameter>
</x-axis>
```

**Change the position of the title of a chart.**

```xml
<chart-parameter type="object" name="title">
  <chart-parameter type="string" name="align" value="center"/>
  <chart-parameter type="string" name="verticalAlign" value="middle"/>
  <chart-parameter type="integer" name="y" value="50"/>
</chart-parameter>
```

**Change the plot options of the pies of a chart.**

```xml
<chart-parameter type="object" name="plotOptions">
  <chart-parameter type="object" name="pie">
    <chart-parameter type="string" name="size" value="75%"/>
    <chart-parameter type="string" name="innerSize" value="40%"/>
    <chart-parameter type="object" name="dataLabels">
      <chart-parameter type="boolean" name="enabled" value="true"/>
      <chart-parameter type="integer" name="distance" value="-20"/>
      <chart-parameter type="object" name="style">
        <chart-parameter type="string" name="fontWeight" value="bold"/>
        <chart-parameter type="string" name="color" value="white"/>
        <chart-parameter type="string" name="textShadow" value="0px 1px 2px black"/>
      </chart-parameter>
    </chart-parameter>
  </chart-parameter>
</chart-parameter>
```

**Set the palette of a chart.** The items of an array have an empty name.

```xml
<chart-parameter type="array" name="colors">
  <chart-parameter type="string" name="" value="rgba(201,229,134,0.9)"/>
  <chart-parameter type="string" name="" value="rgba(140,172,65,0.9)"/>
  <chart-parameter type="string" name="" value="rgba(47,111,143,0.9)"/>
</chart-parameter>
```
