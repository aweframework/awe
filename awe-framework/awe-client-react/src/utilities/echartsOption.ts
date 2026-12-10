import {translateLabel} from "./labels";
import {ChartLocale, FORMATTERS, formatNumber, formatTemplate, toEChartsTimeFormat} from "./chartFormat";
import {
  AWE,
  AweHints,
  BuiltSeries,
  DataPoint,
  ModelNode,
  ModelSeries,
  Point,
  PointParams,
  SERIES_INFO,
  SeriesInfo,
  SeriesLabel,
  Size,
  asArray,
  hintsOf,
  isByData,
  isPie,
  pointContext,
  withoutAwe
} from "./echartsContext";
import {roundBars} from "./echartsBars";
import {
  VISUAL_MAP_ROOM,
  bindTypedData,
  completeGauge,
  completeRadar,
  completeVisualMap,
  hasHorizontalVisualMap,
  heatmapCategories,
  isGauge,
  radarIndicators,
  withRangeBases
} from "./echartsChartTypes";
import {BuiltLegend, buildLegends, seriesNames} from "./echartsLegend";
import {fitPieLabels} from "./echartsPie";
import {ChartColors, applyChartColors} from "./echartsTheme";
import {BAR_RADIUS, applyModernStyle, donutTotal, styleBars, styleSeries} from "./echartsStyle";
import {TooltipEnvironment, TooltipHints, buildTooltip, createValueText} from "./echartsTooltip";

/**
 * Builds the Apache ECharts option of a chart from the `echartsModel` that the server sends beside the Highcharts
 * `chartModel`, and from the values of the component.
 *
 * The model is an ECharts option without data and without functions. Any object of it may carry an `awe` key with
 * client hints (see `EChartsModelBuilder` in awe-model); the hints are read here and removed before the option is given
 * to ECharts. The functions that ECharts needs (formatters, symbol sizes) are created here from those hints.
 *
 * `awe.theme` (blue, gray, dark-unica...) is ignored on purpose: the React client has never applied the Highcharts
 * themes, the look comes from the application theme.
 */

/**
 * Locale of the chart: the formats of numbers and dates, and the texts that the chart shows
 */
export interface OptionLocale extends ChartLocale {
  noData?: string;
  drillUpText?: string;
}

/**
 * Context to build the chart
 * @typedef {object} ChartContext
 * @property {function} t Translator
 * @property {object} locale Locale: decimalPoint, thousandsSep, noData and drillUpText
 * @property {number} width Width of the chart in pixels
 * @property {number} height Height of the chart in pixels
 * @property {{from: string, to: string}} [drill] Series that is replaced by a drilldown series
 * @property {function} [onBack] Called when the back control of the drilldown is clicked
 * @property {object} [colors] Colors of the chrome of the chart, resolved from the design tokens (see echartsTheme)
 * @property {boolean} [print] The chart is a static image (print, export): nothing is interactive
 */
export interface ChartContext {
  t: (key: string) => string;
  locale?: OptionLocale;
  width: number;
  height: number;
  drill?: {from: string; to: string} | null;
  onBack?: () => void;
  colors?: ChartColors | null;
  print?: boolean;
}

/**
 * Plot area of a chart without axes, in pixels
 * @typedef {object} PlotArea
 * @property {number} left Left side
 * @property {number} top Top side
 * @property {number} width Width
 * @property {number} height Height
 */
export interface PlotArea {
  left: number;
  top: number;
  width: number;
  height: number;
}

/**
 * Axis of the model
 */
export interface ModelAxis extends ModelNode {
  type?: string;
  name?: string;
  interval?: unknown;
  minInterval?: unknown;
  splitNumber?: unknown;
  scale?: boolean;
  data?: unknown[];
  boundaryGap?: unknown;
  axisLabel?: ModelNode & {rotate?: number};
}

/**
 * Title of the model
 */
export interface ModelTitle extends ModelNode {
  text?: string;
  subtext?: string;
  top?: unknown;
}

/**
 * Legend of the model
 */
export interface ModelLegend extends ModelNode {
  show?: boolean;
  orient?: string;
  left?: unknown;
  top?: unknown;
}

/**
 * `echartsModel` that the server sends: an ECharts option without data and without functions
 */
export interface ChartModel extends ModelNode {
  series?: ModelSeries[];
  xAxis?: ModelAxis | ModelAxis[];
  yAxis?: ModelAxis | ModelAxis[];
  title?: ModelTitle;
  legend?: ModelLegend;
  tooltip?: ModelNode;
  dataZoom?: ModelNode | ModelNode[];
  radar?: ModelNode | ModelNode[];
  visualMap?: ModelNode | ModelNode[];
  color?: string[];
}

/**
 * ECharts option that is built from the model and the values
 */
export interface ChartOption {
  [key: string]: unknown;
  backgroundColor: string;
  series: BuiltSeries[];
  graphic?: ModelNode[];
  xAxis?: ModelNode[];
  yAxis?: ModelNode[];
  legend?: BuiltLegend | BuiltLegend[];
}

/**
 * What the builders of the series, the axes and the layout know about the chart
 */
interface Environment extends ChartContext {
  values: Array<Record<string, unknown>>;
  inverted: boolean;
  hasTitle: boolean;
  tooltipHints: TooltipHints;
  palette: string[];
  indicators: unknown[];
  categoryAxes: {x: boolean; y: boolean};
  plotArea?: PlotArea | null;
}

type AxisKey = "xAxis" | "yAxis";
type Margin = {top: number; right: number; bottom: number; left: number};
type Layout = {bottom: number};
type Sizes = typeof LAYOUT | typeof SMALL_LAYOUT;

const TRANSPARENT = "rgba(0, 0, 0, 0)";
const MAX_SYMBOL_POINTS = 40;
const PIE_RADIUS_FACTOR = 0.8;
const DEFAULT_PIE_RADIUS = "75%";
const BUBBLE_SIZE = {min: 10, max: 50};
const TIME_LEVELS = ["year", "month", "day", "hour", "minute", "second", "millisecond"];
const MAX_LABELLED_CATEGORIES = 60;
const DAY_MS = 86400000;
const CATEGORY_LABEL = {
  fontSize: 11, charWidth: 7, labelPadding: 6, rotatedCharHeight: 4.7, maxRoom: 70, rotation: 45,
  // The rotated labels take at most this part of the height of the chart, and a band is never cut below this width
  maxRoomShare: 0.2, minWidth: 20
};

/**
 * Default colors of the series when the XML does not give a color and the tokens cannot be resolved (the server side SVG
 * of the PDFs, jsdom). It mirrors the light values of `--awe-color-chart-series-1..8` with the default primary (emerald),
 * for the renders without CSS: designTokensTest keeps it equal to tokens.css
 * @type {string[]}
 */
export const PALETTE: string[] = ["#059669", "#ea580c", "#0284c7", "#c026d3", "#65a30d", "#4f46e5", "#e11d48", "#0d9488"];

const LAYOUT = {
  margin: 16,
  title: 28,
  subtitle: 20,
  legend: 34,
  legendTitle: 18,
  verticalLegend: 120,
  slider: 50,
  titleOffset: 12
};

// A chart that is shorter than this is a small one (a dashboard panel): it uses smaller texts and margins, and its
// category labels are not rotated
const SMALL_HEIGHT = 260;

const SMALL_LAYOUT = {
  margin: 8,
  title: 22,
  subtitle: 16,
  legend: 26,
  legendTitle: 14,
  verticalLegend: 84,
  slider: 36,
  titleOffset: 12,
  titleFont: 13,
  subtitleFont: 11,
  legendFont: 11,
  legendItem: {itemWidth: 8, itemHeight: 8, itemGap: 8}
};

/**
 * Check if a chart is a small one
 * @param {{height: number}} size Size of the chart in pixels, 0 when it is not known
 * @returns {boolean} The chart is measured and is short
 */
function isSmall({height}: {height: number}): boolean {
  return height > 0 && height < SMALL_HEIGHT;
}

/**
 * Sizes of the title, the legend and the margins of a chart
 * @param {{height: number}} size Size of the chart in pixels, 0 when it is not known
 * @returns {object} Layout
 */
function layoutOf(size: {height: number}): Sizes {
  return isSmall(size) ? SMALL_LAYOUT : LAYOUT;
}

/**
 * Check if a node has an `awe` key at any depth
 * @param {*} node Node
 * @returns {boolean} The node has hints
 */
export function hasAweKeys(node: unknown): boolean {
  if (Array.isArray(node)) {
    return node.some(hasAweKeys);
  }
  if (node && typeof node === "object") {
    return Object.entries(node).some(([key, value]) => key === AWE || hasAweKeys(value));
  }
  return false;
}

/**
 * Remove the `awe` client hints of a node, at any depth. Functions and primitives are kept and the input is not changed
 * @param {*} node Node
 * @returns {*} Copy without hints
 */
export function stripAwe<T>(node: T): T {
  if (Array.isArray(node)) {
    return node.map(stripAwe) as T;
  }
  if (node && typeof node === "object" && Object.getPrototypeOf(node) === Object.prototype) {
    return Object.fromEntries(Object.entries(node)
      .filter(([key]) => key !== AWE)
      .map(([key, value]) => [key, stripAwe(value)])) as T;
  }
  return node;
}

/**
 * Find the drilldown series that a series opens
 * @param {object} model ECharts model
 * @param {string} seriesId Identifier of the series that was clicked
 * @returns {string|null} Identifier of the drilldown series, null when the series has no drilldown
 */
export function findDrilldownId(model: ChartModel | null | undefined, seriesId: string): string | null {
  const serie = asArray<ModelSeries>(model?.series).find(item => item.id === seriesId);
  const target = hintsOf(serie).drilldown as string | undefined;
  const exists = asArray<ModelSeries>((hintsOf(model).drilldown as {series?: ModelSeries[]} | undefined)?.series)
    .some(item => item.id === target);
  return target && exists ? target : null;
}

// ------------------------------------------------------------------------------------------------------------
// Series
// ------------------------------------------------------------------------------------------------------------

/**
 * Bind the component values to the points of a series. A series that brings its own rows (`awe.values`, sent by the
 * server render when the series reads another datasource) is bound to them instead
 * @param {object} serie Series of the model
 * @param {object[]} values Component values
 * @param {boolean} inverted The chart is inverted
 * @returns {Array} Points
 */
function bindData(serie: ModelSeries, values: Array<Record<string, unknown>>, inverted: boolean): Array<Point | DataPoint> {
  const {xValue, yValue, zValue, colorKey, values: ownValues} = hintsOf(serie);
  const hasZ = Boolean(zValue);
  const rows = asArray<Record<string, unknown>>(ownValues ?? values);
  if (isByData(serie)) {
    return rows.map(row => {
      const color = colorKey ? row[colorKey] : null;
      const point = {name: row[xValue as string], value: row[yValue as string] ?? null};
      return typeof color === "string" && color !== "" ? {...point, itemStyle: {color}} : point;
    });
  }
  return rows.map(row => {
    const x = row[xValue as string] ?? null;
    const y = row[yValue as string] ?? null;
    const point = inverted ? [y, x] : [x, y];
    return hasZ ? [...point, row[zValue as string] ?? null] : point;
  });
}

/**
 * Scale a percentage radius. The Highcharts size leaves room for the labels, the ECharts radius does not
 * @param {string|number|Array} radius Radius
 * @returns {string|number|Array} Scaled radius
 */
function scaleRadius(radius: Size | Size[]): Size | Size[] {
  if (Array.isArray(radius)) {
    return radius.map(scaleRadius) as Size[];
  }
  const percent = typeof radius === "string" && radius.endsWith("%") ? Number.parseFloat(radius) : Number.NaN;
  return Number.isFinite(percent) ? `${Math.round(percent * PIE_RADIUS_FACTOR * 100) / 100}%` : radius;
}

/**
 * Resolve the size of a bubble: pixels, or a percentage (`20%`) of the smaller dimension of the chart, like Highcharts
 * @param {number|string} value Size that the chart defines
 * @param {number} fallback Size when the value is missing or is not a size
 * @param {number} reference Smaller dimension of the chart, 0 when it is not known
 * @returns {number} Size in pixels
 */
function bubbleLimit(value: unknown, fallback: number, reference: number): number {
  if (Number.isFinite(value)) {
    return value as number;
  }
  const percent = typeof value === "string" && value.endsWith("%") ? Number.parseFloat(value) : Number.NaN;
  return Number.isFinite(percent) && reference > 0 ? percent / 100 * reference : fallback;
}

/**
 * Size of the bubbles, scaled between a minimum and a maximum from their z value
 * @param {Array} data Points with [x, y, z]
 * @param {{minSize: number|string, maxSize: number|string}} hints Range of the sizes that the chart may define
 * @param {{width: number, height: number}} environment Size of the chart
 * @returns {function(Array): number} Symbol size function
 */
function bubbleSize(data: Array<Point | DataPoint>, hints: AweHints, {width, height}: {width: number; height: number}): (point: Point) => number {
  const reference = Math.min(width, height) || 0;
  const range = {
    min: bubbleLimit(hints.minSize, BUBBLE_SIZE.min, reference),
    max: bubbleLimit(hints.maxSize, BUBBLE_SIZE.max, reference)
  };
  const zs = (data as Point[]).map(point => point[2] as number).filter(Number.isFinite);
  const min = Math.min(...zs);
  const max = Math.max(...zs);
  const middle = (range.min + range.max) / 2;
  return (point: Point): number => {
    const z = point?.[2] as number;
    if (!Number.isFinite(z) || max === min) {
      return middle;
    }
    return range.min + (z - min) / (max - min) * (range.max - range.min);
  };
}

/**
 * Give the fill of the markers to the symbols. ECharts draws the line and the area with the color of the symbols, so
 * they keep the color of the series (the palette one, unless the series has its own), and a gradient keeps its colors
 * @param {object} built Series for ECharts, which is changed
 * @param {string} [fill] Fill of the markers
 * @param {string} [color] Color of the series
 */
function applyMarkerFill(built: BuiltSeries, fill: string | undefined, color: unknown): void {
  if (fill === undefined) {
    return;
  }
  if (built.type === "line") {
    built.lineStyle = {color, ...built.lineStyle};
    if (built.areaStyle && built.areaStyle.color === undefined) {
      built.areaStyle = {...built.areaStyle, color};
    }
  }
  built.itemStyle = {...built.itemStyle, color: fill};
}

/**
 * Radius of the value end of the bars of a series that does not set it: the default one, unless the model rounds the
 * bars with the ECharts option itself
 * @param {object} serie Series of the model
 * @returns {number|undefined} Radius in pixels, undefined when the series is not a bar or the model has a radius
 */
function defaultRadius(serie: ModelSeries): number | undefined {
  return serie.type === "bar" && serie.itemStyle?.borderRadius === undefined ? BAR_RADIUS : undefined;
}

/**
 * Check if the default label of a series is its y value: lines, bars and points (a bubble labels its size and a range
 * its two values)
 * @param {object} serie Series of the model
 * @param {object} hints Hints of the series
 * @param {object} info Information of the series
 * @returns {boolean} The default label is the y value
 */
function labelsTheValue(serie: ModelSeries, hints: AweHints, info: SeriesInfo): boolean {
  return ["line", "bar", "scatter"].includes(serie.type as string) && hints.type !== "bubble" && !info.range;
}

/**
 * Write a number with the separators of the language, keeping its decimals; a text is written as it is
 * @param {*} value Value
 * @param {object} [locale] Decimal point and thousands separator
 * @returns {string} Text, empty when the value is neither a number nor a text
 */
function numberText(value: unknown, locale?: ChartLocale): string {
  if (typeof value === "number") {
    return formatNumber(value, undefined, locale);
  }
  return typeof value === "string" ? value : "";
}

/**
 * Build the data labels of a series: its label format, or the y value with the separators of the language like the
 * default data labels of Highcharts
 * @param {object} serie Series of the model
 * @param {object} hints Hints of the series
 * @param {object} info Information of the series
 * @param {object} environment Environment (inverted, locale)
 * @returns {object|undefined} Labels, undefined when the series keeps its own
 */
function seriesLabel(serie: ModelSeries, hints: AweHints, info: SeriesInfo, environment: Environment): SeriesLabel | undefined {
  const {inverted, locale} = environment;
  if (!serie.label) {
    return undefined;
  }
  if (hints.labelFormat) {
    return {
      ...serie.label,
      formatter: (params: PointParams) => formatTemplate(hints.labelFormat as string, pointContext(params, inverted, info), {locale, stripHtml: true})
    };
  }
  if (serie.label.formatter === undefined && labelsTheValue(serie, hints, info)) {
    return {...serie.label, formatter: (params: PointParams) => numberText(pointContext(params, inverted, info).y, locale)};
  }
  return undefined;
}

/**
 * Build a series of the option
 * @param {object} serie Series of the model
 * @param {object} environment Environment (values, inverted, t, locale, hasTitle)
 * @param {number} index Position of the series in the model, which gives its color
 * @returns {object} Series for ECharts
 */
function buildSeries(serie: ModelSeries, environment: Environment, index: number): BuiltSeries {
  const {values, inverted, t, locale, hasTitle, tooltipHints, palette} = environment;
  const hints = hintsOf(serie);
  const name = serie.name ? translateLabel(serie.name, t) : undefined;
  const data = bindTypedData(serie, values, {name, indicators: environment.indicators, categoryAxes: environment.categoryAxes}) ?? bindData(serie, values, inverted);
  const built: BuiltSeries = {...withoutAwe(serie), data};

  if (name) {
    built.name = name;
  }
  if (isGauge(serie)) {
    completeGauge(built, serie, values);
  }
  const info: SeriesInfo = {
    userOptions: hints.userOptions, silent: Boolean(serie.silent), valueSuffix: hints.valueSuffix,
    borderRadius: hints.borderRadius ?? defaultRadius(serie), range: hints.range
  };
  const label = seriesLabel(serie, hints, info, environment);
  if (label) {
    built.label = label;
  }
  if (!isByData(serie) && serie.colorBy !== "data") {
    // The colors are assigned here because the stacks are reversed later, which would swap them
    built.itemStyle = {color: palette[index % palette.length], ...serie.itemStyle};
  }
  if (hints.type === "bubble") {
    built.symbolSize = bubbleSize(data, hints, environment);
    built.itemStyle = {opacity: 0.6, ...built.itemStyle};
  }
  if (serie.type === "bar" && serie.label?.show) {
    built.label = {fontWeight: "bold", fontSize: 11, ...built.label};
  }
  if (hints.valueSuffix !== undefined) {
    built.tooltip = {...serie.tooltip, valueFormatter: createValueText(tooltipHints, locale as ChartLocale, hints.valueSuffix).write};
  }
  info.color = built.itemStyle?.color;
  // The area takes its gradient from the color of the series before the marker fill gives it a flat one
  styleSeries(built, serie, info.color, {
    markers: hints.markerFill !== undefined || serie.symbol !== undefined, maxPoints: MAX_SYMBOL_POINTS
  });
  // The palette color is resolved before the marker fill takes the color of the symbols
  applyMarkerFill(built, hints.markerFill, info.color ?? palette[index % palette.length]);
  SERIES_INFO.set(built, info);
  if (isPie(serie)) {
    if (data.length === 0 && serie.showEmptyCircle === undefined) {
      // ECharts draws a grey circle for an empty pie, which would cover the "No data" message
      built.showEmptyCircle = false;
    }
    layoutPie(built, serie, hasTitle, environment.plotArea, isSmall(environment));
    fitPieLabels(built, environment, isSmall(environment));
  }
  return built;
}

/**
 * Size and place a pie. A pie whose model gives its center (a semicircle) takes the geometry of
 * Highcharts: its center and its size are measured in the plot area. Otherwise the size is scaled down, because the
 * Highcharts plot area leaves room for the title and the legend, and a title lowers the pie
 * @param {object} built Series for ECharts, which is changed
 * @param {object} serie Series of the model
 * @param {boolean} hasTitle The chart has a title
 * @param {PlotArea|null} plotArea Plot area of the chart, null when the size of the chart is unknown
 * @param {boolean} small The chart is a small one: its pie takes the plot area, which leaves room for the title and the
 * legend, instead of the whole chart
 */
function layoutPie(built: BuiltSeries, serie: ModelSeries, hasTitle: boolean, plotArea: PlotArea | null | undefined, small: boolean): void {
  if (small && plotArea && serie.center === undefined) {
    built.center = [plotArea.left + plotArea.width / 2, plotArea.top + plotArea.height / 2];
    built.radius = plotRadius(serie.radius ?? DEFAULT_PIE_RADIUS, Math.min(plotArea.width, plotArea.height) / 2);
    return;
  }
  if (Array.isArray(serie.center) && plotArea) {
    built.center = [
      toPlotPixels(serie.center[0], plotArea.left, plotArea.width),
      toPlotPixels(serie.center[1], plotArea.top, plotArea.height)
    ];
    if (serie.radius !== undefined) {
      built.radius = plotRadius(serie.radius, Math.min(plotArea.width, plotArea.height) / 2);
    }
    return;
  }
  if (serie.radius !== undefined) {
    built.radius = scaleRadius(serie.radius);
  }
  if (hasTitle && serie.center === undefined) {
    built.center = ["50%", "54%"];
  }
}

/**
 * Turn a percentage radius into pixels of the plot area
 * @param {string|number|Array} radius Radius, or [inner, outer] radius
 * @param {number} half Half of the smaller side of the plot area
 * @returns {string|number|Array} Radius in pixels, or the value when it is not a percentage
 */
function plotRadius(radius: Size | Size[], half: number): Size | Size[] {
  if (Array.isArray(radius)) {
    return radius.map(value => plotRadius(value, half) as Size);
  }
  const percent = typeof radius === "string" && radius.trim().endsWith("%") ? Number.parseFloat(radius) : Number.NaN;
  return Number.isFinite(percent) ? percent / 100 * half : radius;
}

/**
 * Turn a coordinate of the plot area into pixels of the chart. Highcharts measures the center of a pie in the plot
 * area (a percentage of its size, or pixels from its corner), ECharts measures it in the whole chart, legend included
 * @param {string|number} value Percentage (`75%`) or pixels
 * @param {number} start Start of the plot area in pixels
 * @param {number} length Size of the plot area in pixels
 * @returns {string|number} Pixels of the chart, or the value when it is not a coordinate
 */
function toPlotPixels(value: unknown, start: number, length: number): unknown {
  if (typeof value === "string" && value.trim().endsWith("%")) {
    const percent = Number.parseFloat(value);
    return Number.isFinite(percent) ? start + percent / 100 * length : value;
  }
  const pixels = typeof value === "string" && value.trim() === "" ? Number.NaN : Number(value);
  return Number.isFinite(pixels) ? start + pixels : value;
}

/**
 * Share of a value in the total of its stack
 * @param {number} amount Value
 * @param {number} total Total of the stack
 * @returns {number|null} Percentage, null when the value is not a number
 */
function toPercent(amount: number, total: number | undefined): number | null {
  if (!Number.isFinite(amount)) {
    return null;
  }
  return total ? amount / total * 100 : 0;
}

/**
 * Turn percent stacked series into percentages of the total of their stack
 * @param {object[]} series Built series with their hints in the model order
 * @param {object[]} modelSeries Series of the model
 * @param {boolean} inverted The chart is inverted
 */
function normalizePercentStacks(series: BuiltSeries[], modelSeries: ModelSeries[], inverted: boolean): void {
  const xIndex = inverted ? 1 : 0;
  const yIndex = inverted ? 0 : 1;
  const totals = new Map<string, number>();
  const percent = series.filter((serie, index) => hintsOf(modelSeries[index]).stackPercent);
  percent.forEach(serie => (serie.data as Point[]).forEach(point => {
    const key = `${serie.stack}|${point[xIndex]}`;
    totals.set(key, (totals.get(key) || 0) + (Number.isFinite(point[yIndex]) ? point[yIndex] as number : 0));
  }));
  percent.forEach(serie => {
    serie.data = (serie.data as Point[]).map(point => {
      const total = totals.get(`${serie.stack}|${point[xIndex]}`);
      const copy = [...point];
      copy[yIndex] = toPercent(point[yIndex] as number, total);
      return copy;
    });
  });
}

/**
 * A horizontal chart whose bars lie on both sides of zero is a pyramid
 * @param {object[]} bars Built bar series
 * @returns {boolean} The bars are a pyramid
 */
function isPyramid(bars: BuiltSeries[]): boolean {
  const amounts = bars.flatMap(serie => (serie.data as Point[]).map(point => point[0] as number)).filter(Number.isFinite);
  return amounts.some(amount => amount < 0) && amounts.some(amount => amount > 0);
}

/**
 * Side of the end of a bar where its label goes, away from zero
 * @param {boolean} negative The bar is negative
 * @param {boolean} inverted The chart is inverted
 * @returns {string} Position of the label
 */
function barLabelPosition(negative: boolean, inverted: boolean): string {
  const [positive, below] = inverted ? ["right", "left"] : ["top", "bottom"];
  return negative ? below : positive;
}

/**
 * The data labels of the bars go outside the end of the bar, away from zero, like in Highcharts (inside when the bars are
 * stacked or form a pyramid). ECharts positions the label of a series as a whole, so the position goes in each point.
 * A position set by the model wins
 * @param {object[]} series Built series
 * @param {boolean} inverted The chart is inverted
 */
function placeBarLabels(series: BuiltSeries[], inverted: boolean): void {
  const bars = series.filter(serie => serie.type === "bar" && serie.label?.show && serie.label.position === undefined);
  const pyramid = inverted && isPyramid(bars);
  bars.forEach(serie => {
    if (pyramid) {
      serie.label = {...serie.label, position: "inside", color: "#ffffff"};
      return;
    }
    serie.data = (serie.data as Point[]).map(point => {
      const amount = point[inverted ? 0 : 1] as number;
      const negative = Number.isFinite(amount) && amount < 0;
      return {value: point, label: {position: serie.stack ? "inside" : barLabelPosition(negative, inverted)}};
    });
  });
}

/**
 * Highcharts draws the first series of a stack on top (reversed stacks), ECharts at the bottom: reverse the order of the
 * series that share a stack, leaving the other series where they are
 * @param {object[]} series Series
 * @returns {object[]} Series in the order for ECharts
 */
function reverseStacks(series: BuiltSeries[]): BuiltSeries[] {
  const groups = new Map<string, number[]>();
  series.forEach((serie, index) => {
    if (serie.stack) {
      groups.set(serie.stack, [...(groups.get(serie.stack) || []), index]);
    }
  });
  const result = [...series];
  groups.forEach(indexes => {
    if (indexes.length > 1) {
      indexes.forEach((index, position) => {
        result[index] = series[indexes[indexes.length - 1 - position]];
      });
    }
  });
  return result;
}

/**
 * Resolve the drilldown of the chart
 * @param {object} model ECharts model
 * @param {{from: string, to: string}} [drill] Drill state
 * @returns {{from: string, serie: object}|null} Series that replaces the one drilled
 */
function resolveDrill(model: ChartModel, drill: ChartContext["drill"]): {from: string; serie: ModelSeries} | null {
  const serie = asArray<ModelSeries>((hintsOf(model).drilldown as {series?: ModelSeries[]} | undefined)?.series)
    .find(item => item.id === drill?.to);
  return serie ? {from: (drill as {from: string}).from, serie} : null;
}

// ------------------------------------------------------------------------------------------------------------
// Axes
// ------------------------------------------------------------------------------------------------------------

/**
 * ECharts forces zero in value axes, Highcharts does not: let an axis that holds only lines or points fit its data
 * @param {object[]} users Built series that use the axis
 * @returns {boolean} The axis has to fit its data
 */
function fitsData(users: BuiltSeries[]): boolean {
  // An area that fills from the bottom of the axis does not need zero either
  return users.length > 0 && users.every(serie => (serie.type === "line" && (!serie.areaStyle ||
    serie.areaStyle.origin === "start")) || serie.type === "scatter");
}

/**
 * Build the label formatter of an axis
 * @param {object} axis Axis of the model
 * @param {object} environment Environment
 * @returns {function|object|undefined} Formatter
 */
function axisFormatter(axis: ModelAxis, environment: Environment): ((value: unknown) => string) | Record<string, string> | undefined {
  const hints = hintsOf(axis);
  if (FORMATTERS[hints.formatter as string]) {
    return FORMATTERS[hints.formatter as string] as (value: unknown) => string;
  }
  if (hints.labelFormat) {
    return (value: unknown) => formatTemplate(hints.labelFormat as string, {value}, {locale: environment.locale, stripHtml: true});
  }
  const levels = hints.dateTimeLabelFormats || {};
  const formats = TIME_LEVELS.filter(level => levels[level]).map(level => [level, toEChartsTimeFormat(levels[level])]);
  if (formats.length > 0) {
    return Object.fromEntries(formats);
  }
  // The numbers of a value axis with the separators of the language, which ECharts writes in English
  // Without the separators of the language (a language that the client does not know) ECharts writes the numbers
  const numeric = (axis.type === "value" || axis.type === "log") && axis.axisLabel?.formatter === undefined &&
    environment.locale?.decimalPoint !== undefined;
  return numeric ? (value: unknown) => numberText(value, environment.locale) : undefined;
}

const pointOf = (data: Point | DataPoint): Point | undefined => Array.isArray(data) ? data : data?.value as Point | undefined;

/**
 * Labels of a horizontal category axis: Highcharts shows every category and rotates the labels when they do not fit,
 * ECharts hides the ones that do not fit
 * @param {object} axis Axis of the model
 * @param {object[]} users Built series that use the axis
 * @param {object} environment Environment
 * @returns {{axisLabel: object, room: number}|null} Labels and the room that they need below the axis
 */
function categoryLabels(axis: {axisLabel?: ModelNode & {rotate?: number}}, users: BuiltSeries[], environment: Environment): {axisLabel: ModelNode & {rotate?: number}; room: number} | null {
  const names = new Set(users.flatMap(serie => serie.data.map(data => pointOf(data)?.[0]))
    .filter(name => name !== null && name !== undefined).map(String));
  if (names.size === 0 || names.size > MAX_LABELLED_CATEGORIES) {
    return null;
  }
  const label: ModelNode & {rotate?: number} = {interval: 0, fontSize: CATEGORY_LABEL.fontSize, ...axis.axisLabel};
  const longest = Math.max(...[...names].map(name => name.length));
  let room = 0;
  // The width is unknown until the chart is measured, so the labels are not rotated before that
  const crowded = environment.width > 0 && longest * CATEGORY_LABEL.charWidth + CATEGORY_LABEL.labelPadding > environment.width / names.size;
  if (label.rotate === undefined && crowded) {
    if (isSmall(environment)) {
      // The rotated labels would take the plot: the ones that overlap are hidden and the long ones are cut
      label.hideOverlap = true;
      label.overflow = "truncate";
      label.width = Math.max(CATEGORY_LABEL.minWidth, Math.floor(environment.width / names.size) - CATEGORY_LABEL.labelPadding);
    } else {
      label.rotate = CATEGORY_LABEL.rotation;
      const wanted = Math.min(CATEGORY_LABEL.maxRoom, Math.round(longest * CATEGORY_LABEL.rotatedCharHeight));
      room = Math.min(wanted, Math.round(environment.height * CATEGORY_LABEL.maxRoomShare) || wanted);
      if (room < wanted) {
        // The room is less than the labels need: the text of a rotated label is as long as its room divided by the sine
        label.overflow = "truncate";
        label.width = Math.round(room / Math.sin(CATEGORY_LABEL.rotation * Math.PI / 180));
      }
    }
  }
  return {axisLabel: label, room};
}

/**
 * Room that the data labels of the bars need at the end of a value axis. There is room before zero only when
 * there are negative bars, otherwise the axis would start below zero
 * @param {object[]} users Built series that use the axis
 * @param {boolean} horizontal The axis is the horizontal one
 * @returns {Array|undefined} Boundary gap
 */
function barLabelGap(users: BuiltSeries[], horizontal: boolean): Array<number | string> | undefined {
  const labelled = users.filter(serie => serie.type === "bar" && serie.label?.show && !serie.stack &&
    serie.label.position !== "inside");
  if (labelled.length === 0) {
    return undefined;
  }
  const amountIndex = horizontal ? 0 : 1;
  const negative = labelled.some(serie => serie.data.some(data => (pointOf(data)?.[amountIndex] as number) < 0));
  const gap = horizontal ? "18%" : "12%";
  return [negative ? gap : 0, gap];
}

/**
 * Build the axes of one direction
 * @param {object[]} axes Axes of the model
 * @param {string} key xAxis or yAxis
 * @param {object[]} series Built series
 * @param {object} environment Environment
 * @param {{bottom: number}} layout Extra room that the axes need, which the method increases
 * @returns {object[]} Axes for ECharts
 */
function buildAxes(axes: ModelAxis[], key: AxisKey, series: BuiltSeries[], environment: Environment, layout: Layout): ModelNode[] {
  return axes.map((axis, index) => {
    const users = series.filter(serie => !isPie(serie) && (serie[`${key}Index`] ?? 0) === index);
    const built = withoutAwe(axis);
    if (axis.name) {
      built.name = translateLabel(axis.name, environment.t);
    }
    if (axis.type === "time") {
      // Highcharts tick intervals are in milliseconds, which makes thousands of ticks in ECharts
      delete built.interval;
      if (built.minInterval === undefined && !hasLabelHints(axis) && hasWholeDays(users, key)) {
        // Points that are whole days must not get ticks between days ("18:00", "06:00")
        built.minInterval = DAY_MS;
      }
    }
    const axisLabel = buildAxisLabel(axis, key, users, environment, layout);
    if (Object.keys(axisLabel).length > 0) {
      built.axisLabel = axisLabel;
    }
    if (axis.type === "value") {
      Object.assign(built, valueAxisOptions(axis, key, users, environment));
    }
    if (axis.type === "category" && axis.data === undefined) {
      // The categories of a heatmap are the distinct values of its x and y
      const categories = heatmapCategories(users, key === "xAxis" ? 0 : 1);
      if (categories) {
        built.data = categories;
      }
    }
    return built;
  });
}

/**
 * Check if an axis has its own label or tick hints, which the day ticks must respect
 * @param {object} axis Axis of the model
 * @returns {boolean} The axis has hints
 */
function hasLabelHints(axis: ModelAxis): boolean {
  return axis.interval !== undefined || axis.splitNumber !== undefined || Object.keys(axis.axisLabel ?? {}).length > 0
    || Boolean(hintsOf(axis).formatter);
}

/**
 * Check if a time value is a whole day: midnight in the local time zone, where ECharts draws the day ticks (a UTC
 * midnight elsewhere would sit hours away from its tick). The value is a timestamp in milliseconds or a date string
 * @param {number|string|Date} value Value of a point
 * @returns {boolean} The value is a whole day
 */
function isWholeDay(value: unknown): boolean {
  const time = value instanceof Date ? value.getTime() : typeof value === "string" ? Date.parse(value) : value;
  if (typeof time !== "number" || !Number.isFinite(time)) {
    return false;
  }
  const date = new Date(time);
  return date.getHours() === 0 && date.getMinutes() === 0 && date.getSeconds() === 0 && date.getMilliseconds() === 0;
}

/**
 * Check if every point of the series that use a time axis is a whole day. An axis without points is not
 * @param {object[]} users Built series that use the axis
 * @param {string} key xAxis or yAxis
 * @returns {boolean} All the points are whole days
 */
function hasWholeDays(users: BuiltSeries[], key: AxisKey): boolean {
  // The first coordinate of a point goes to the xAxis, the second to the yAxis
  const index = key === "xAxis" ? 0 : 1;
  const times = users.flatMap(serie => serie.data.map(data => pointOf(data)?.[index]))
    .filter(time => time !== null && time !== undefined);
  return times.length > 0 && times.every(isWholeDay);
}

/**
 * Build the labels of an axis
 * @param {object} axis Axis of the model
 * @param {string} key xAxis or yAxis
 * @param {object[]} users Built series that use the axis
 * @param {object} environment Environment
 * @param {{bottom: number}} layout Extra room that the axes need, which the method increases
 * @returns {object} Labels
 */
function buildAxisLabel(axis: ModelAxis, key: AxisKey, users: BuiltSeries[], environment: Environment, layout: Layout): ModelNode {
  const axisLabel = {...axis.axisLabel};
  const formatter = axisFormatter(axis, environment);
  if (formatter) {
    axisLabel.formatter = formatter;
  }
  if (axis.type === "time" || axis.type === "value") {
    axisLabel.hideOverlap = true;
  }
  // The categories are on the horizontal axis (xAxis) unless the chart is inverted
  const categories = axis.type === "category" && key === "xAxis"
    ? categoryLabels({axisLabel}, users, environment) : null;
  if (categories) {
    Object.assign(axisLabel, categories.axisLabel);
    layout.bottom = Math.max(layout.bottom, categories.room);
  }
  return axisLabel;
}

/**
 * Options of a value axis: fit to the data, and room for the data labels of the bars
 * @param {object} axis Axis of the model
 * @param {string} key xAxis or yAxis
 * @param {object[]} users Built series that use the axis
 * @param {object} environment Environment
 * @returns {object} Options to add to the axis
 */
function valueAxisOptions(axis: ModelAxis, key: AxisKey, users: BuiltSeries[], environment: Environment): ModelNode {
  const options: ModelNode = {};
  if (axis.scale === undefined && fitsData(users)) {
    options.scale = true;
  }
  // The bars grow along the vertical axis, or along the horizontal one when the chart is inverted
  const horizontal = key === "xAxis";
  const gap = axis.boundaryGap === undefined && horizontal === environment.inverted
    ? barLabelGap(users, horizontal) : undefined;
  if (gap) {
    options.boundaryGap = gap;
  }
  return options;
}

// ------------------------------------------------------------------------------------------------------------
// Layout
// ------------------------------------------------------------------------------------------------------------

/**
 * Where a legend is drawn
 * @param {object} legend Legend of the model
 * @returns {string} bottom, top, left, right or none
 */
function legendSide(legend: ModelLegend | undefined): string {
  if (!legend || legend.show === false) {
    return "none";
  }
  if (legend.orient === "vertical") {
    return legend.left === "left" ? "left" : "right";
  }
  return legend.top === "bottom" ? "bottom" : "top";
}

/**
 * Add the room of the legend to the margins of the plot area
 * @param {{top: number, right: number, bottom: number, left: number}} margin Margins, which are changed
 * @param {string} legendPlace Side of the legend
 * @param {boolean} hasLegendTitle The legend has a title
 */
function addLegendMargin(margin: Margin, legendPlace: string, hasLegendTitle: boolean, layout: Sizes = LAYOUT): void {
  if (legendPlace === "top" || legendPlace === "bottom") {
    margin[legendPlace] += layout.legend + (hasLegendTitle ? layout.legendTitle : 0);
  } else if (legendPlace !== "none") {
    margin[legendPlace as keyof Margin] += layout.verticalLegend;
  }
}

/**
 * Plot area of a chart without axes: the chart without its margins, the legend and a title on top. A title placed in
 * the middle floats over the plot, like in Highcharts
 * @param {object} model ECharts model
 * @param {{width: number, height: number}} size Size of the chart
 * @returns {PlotArea|null} Plot area, null when the size of the chart is unknown
 */
function pieArea(model: ChartModel, {width, height}: {width: number; height: number}): PlotArea | null {
  if (!(width > 0 && height > 0)) {
    return null;
  }
  const layout = layoutOf({height});
  const margin = {top: layout.margin, right: layout.margin, bottom: layout.margin, left: layout.margin};
  if (model.title?.text && model.title.top !== "middle") {
    margin.top += layout.title + (model.title.subtext ? layout.subtitle : 0);
  }
  const legendPlace = legendSide(model.legend);
  addLegendMargin(margin, legendPlace, Boolean(hintsOf(model.legend).title) && legendPlace !== "none", layout);
  return {
    left: margin.left, top: margin.top,
    width: Math.max(width - margin.left - margin.right, 0), height: Math.max(height - margin.top - margin.bottom, 0)
  };
}

/**
 * Margins of the plot area. The title, the legend and the slider need room. The sides that the model sets (a native
 * ECharts grid) are the edges of the plot: the labels of the axes go outside them, so the outer bounds of those sides
 * are the edges of the chart
 * @param {object} model ECharts model
 * @param {string} legendPlace Side of the legend
 * @param {boolean} hasLegendTitle The legend has a title
 * @param {number} extraBottom Room that the labels of the axes need below the plot
 * @param {{height: number}} size Size of the chart
 * @returns {object} Grid
 */
function buildGrid(model: ChartModel, legendPlace: string, hasLegendTitle: boolean, extraBottom: number, size: {height: number}): ModelNode {
  const layout = layoutOf(size);
  const margin = {top: layout.margin, right: layout.margin, bottom: layout.margin, left: layout.margin};
  if (model.title?.text) {
    margin.top += layout.title;
  }
  if (model.title?.subtext) {
    margin.top += layout.subtitle;
  }
  addLegendMargin(margin, legendPlace, hasLegendTitle, layout);
  if (asArray<ModelNode>(model.dataZoom).some(zoom => zoom.type === "slider")) {
    margin.bottom += layout.slider;
  }
  margin.bottom += extraBottom;
  const explicit = (model.grid ?? {}) as ModelNode;
  const fixed = (Object.keys(margin) as Array<keyof Margin>).filter(side => Number.isFinite(explicit[side]));
  if (fixed.length === 0) {
    return {...explicit, ...margin, outerBoundsMode: "same"};
  }
  const outerBounds = {...margin};
  fixed.forEach(side => {
    outerBounds[side] = 0;
  });
  return {...margin, ...explicit, outerBoundsMode: "auto", outerBounds};
}

/**
 * Text drawn on the chart
 * @param {string} text Text
 * @param {object} position Position
 * @param {object} environment Environment
 * @param {object} [extra] Extra properties of the element
 * @returns {object} Graphic element
 */
function graphicText(text: string | undefined, position: ModelNode, environment: Environment, extra: ModelNode = {}): ModelNode {
  return {
    type: "text",
    ...position,
    style: {text, fontSize: 14},
    silent: !extra.onclick,
    ...extra
  };
}

/**
 * Position of the title of the legend, next to the legend
 * @param {string} place Side of the legend
 * @param {number} height Height of the chart
 * @returns {object} Position
 */
function legendTitlePosition(place: string, height: number): ModelNode {
  const layout = layoutOf({height});
  switch (place) {
    case "bottom":
      return {left: "center", bottom: layout.legend};
    case "top":
      return {right: layout.margin, top: layout.title + layout.margin};
    default:
      return {[place]: layout.margin, top: Math.max(height / 2 - 70, layout.margin)};
  }
}

// ------------------------------------------------------------------------------------------------------------
// Option
// ------------------------------------------------------------------------------------------------------------

/**
 * Hide the data labels that would be drawn over others (crowded bubbles, thin bars), unless the model sets the layout
 * of the labels
 * @param {object[]} series Series for ECharts, changed
 */
function hideOverlappingLabels(series: ModelNode[]): void {
  series.filter(serie => (serie.label as ModelNode | undefined)?.show && serie.labelLayout === undefined)
    .forEach(serie => {
      serie.labelLayout = {hideOverlap: true};
    });
}

/**
 * Build the title
 * @param {object} title Title of the model
 * @param {object} environment Environment
 * @returns {object} Title for ECharts
 */
function buildTitle(title: ModelTitle, environment: Environment): ModelNode {
  const built = withoutAwe(title);
  if (title.text) {
    built.text = translateLabel(title.text, environment.t);
  }
  if (title.subtext) {
    built.subtext = translateLabel(title.subtext, environment.t);
  }
  if (isSmall(environment)) {
    // A smaller title leaves room for the plot
    built.textStyle = {fontSize: SMALL_LAYOUT.titleFont, ...(built.textStyle as object)};
    built.subtextStyle = {fontSize: SMALL_LAYOUT.subtitleFont, ...(built.subtextStyle as object)};
  }
  const offsetY = hintsOf(title).offsetY;
  if (title.top === "middle" && Number.isFinite(offsetY) && environment.height > 0) {
    built.top = environment.height / 2 + (offsetY as number) - layoutOf(environment).titleOffset;
  }
  return built;
}

/**
 * Build all the series of the chart, with their data, labels and colors
 * @param {object[]} modelSeries Series of the model
 * @param {object} environment Environment
 * @returns {object[]} Series for ECharts, in the order of the model
 */
function buildAllSeries(modelSeries: ModelSeries[], environment: Environment): BuiltSeries[] {
  // Like Highcharts, only the series without a color of their own advance the palette
  let colored = 0;
  const built = modelSeries.map(serie => {
    const index = colored;
    if (!isByData(serie) && serie.colorBy !== "data" && !serie.itemStyle?.color) {
      colored += 1;
    }
    return buildSeries(serie, environment, index);
  });
  // A linked series takes the name of the one it is linked to
  seriesNames(modelSeries, environment.t).forEach((name, index) => {
    if (name) {
      built[index].name = name;
    }
  });
  normalizePercentStacks(built, modelSeries, environment.inverted);
  placeBarLabels(built, environment.inverted);
  return built;
}

/**
 * Build the control that goes back from a drilldown series
 * @param {object} model ECharts model
 * @param {{from: string}} drill Drill state
 * @param {object} environment Environment
 * @returns {object} Graphic element
 */
function drillBackControl(model: ChartModel, drill: {from: string}, environment: Environment): ModelNode {
  const original = asArray<ModelSeries>(model.series).find(serie => serie.id === drill.from);
  const name = translateLabel(original?.name || "", environment.t);
  const text = (environment.locale?.drillUpText || "{series.name}").replace("{series.name}", name);
  const {margin} = layoutOf(environment);
  return graphicText(text, {left: margin, top: margin}, environment,
    {onclick: () => environment.onBack?.(), cursor: "pointer"});
}

/**
 * Check if the server sent no model
 * @param {*} model Model
 * @returns {boolean} The model is missing or empty
 */
function isEmptyModel(model: unknown): model is null | undefined {
  return !model || typeof model !== "object" || Object.keys(model).length === 0;
}

/**
 * Build the axes and the zoom of a chart
 * @param {object} model ECharts model
 * @param {object[]} series Built series
 * @param {object} environment Environment
 * @param {{bottom: number}} layout Extra room that the axes need, which is increased
 * @returns {object} xAxis, yAxis and dataZoom, when the model has them
 */
function buildAxesOptions(model: ChartModel, series: BuiltSeries[], environment: Environment, layout: Layout): ModelNode {
  const options: ModelNode = {};
  const xAxis = asArray<ModelAxis>(model.xAxis);
  const yAxis = asArray<ModelAxis>(model.yAxis);
  if (xAxis.length > 0) {
    options.xAxis = buildAxes(xAxis, "xAxis", series, environment, layout);
  }
  if (yAxis.length > 0) {
    options.yAxis = buildAxes(yAxis, "yAxis", series, environment, layout);
  }
  if (model.dataZoom) {
    options.dataZoom = stripAwe(model.dataZoom);
  }
  return options;
}

/**
 * Check if the horizontal axis (the AWE x axis) is a time axis
 * @param {object} model ECharts model
 * @returns {boolean} The x axis shows dates
 */
function hasTimeXAxis(model: ChartModel): boolean {
  const axes = [...asArray<ModelAxis>(model.xAxis), ...asArray<ModelAxis>(model.yAxis)];
  return axes.find(axis => hintsOf(axis).axis === "x")?.type === "time";
}

/**
 * Check if an axis (the AWE x or y axis) is a category axis. An axis that the model does not declare counts as one
 * @param {object} model ECharts model
 * @param {string} axis x or y
 * @returns {boolean} The axis holds categories
 */
function isCategoryAxis(model: ChartModel, axis: string): boolean {
  const declared = [...asArray<ModelAxis>(model.xAxis), ...asArray<ModelAxis>(model.yAxis)].find(own => hintsOf(own).axis === axis);
  return declared?.type === undefined || declared.type === "category";
}

/**
 * Colors of the chart: the ones that the screen defines, the series tokens of the design system, or (when the colors of
 * the page cannot be resolved: a chart drawn without a DOM, for the print) the last-resort palette
 * @param {object} model ECharts model
 * @param {object|null} [colors] Resolved colors of the page
 * @returns {string[]} Colors
 */
function paletteOf(model: ChartModel, colors?: ChartColors | null): string[] {
  if (Array.isArray(model.color) && model.color.length > 0) {
    return model.color;
  }
  return colors?.series ?? PALETTE;
}

/**
 * Environment of the tooltip: what it needs to know about the chart and about each series, by its position in the
 * option
 * @param {object} model ECharts model
 * @param {object} environment Environment
 * @param {object[]} series Built series, in the order of ECharts
 * @returns {object} Environment of the tooltip
 */
function tooltipEnvironment(model: ChartModel, environment: Environment, series: BuiltSeries[]): TooltipEnvironment {
  return {
    inverted: environment.inverted,
    locale: environment.locale || {},
    timeX: hasTimeXAxis(model),
    infoOf: (params: PointParams) => SERIES_INFO.get(series[params.seriesIndex as number]) ?? {}
  };
}

/**
 * Build the ECharts option, with the colors of the chrome of the chart when the context has them
 * @param {object} model `echartsModel` sent by the server
 * @param {object[]} values Values of the component
 * @param {ChartContext} context Context
 * @returns {object} ECharts option
 */
export function buildEChartsOption(model: ChartModel | null | undefined, values: Array<Record<string, unknown>>, context: ChartContext): ChartOption {
  return applyChartColors(applyModernStyle(buildOption(model, values, context)), context.colors);
}

/**
 * Legend options of a small chart: it scrolls its legend, which keeps one row (or column) instead of taking the plot; a
 * static image cannot scroll, so it lists every entry
 * @param {Environment} environment Environment
 * @returns {object} Legend options, empty when the chart is not small
 */
function smallLegend(environment: Environment): ModelNode {
  if (!isSmall(environment)) {
    return {};
  }
  return {
    type: environment.print ? "plain" : "scroll",
    textStyle: {fontSize: SMALL_LAYOUT.legendFont}, ...SMALL_LAYOUT.legendItem
  };
}

/**
 * Graphic that depends on the data: the no data text when every series is empty, else the total of a donut, unless
 * the model turns it off. An empty donut shows the no data text, not a total of nothing on top of it
 * @param {object} model Model of the chart
 * @param {object[]} built Built series
 * @param {object[]} series Series of the option
 * @param {Environment} environment Environment
 * @param {function} noData Builds the no data text
 * @returns {object[]} Graphic elements
 */
function dataGraphic(model: ChartModel, built: BuiltSeries[], series: BuiltSeries[], environment: Environment, noData: () => ModelNode): ModelNode[] {
  if (built.every(serie => serie.data.length === 0)) {
    return [noData()];
  }
  const total = hintsOf(model).donutTotal === false ? null : donutTotal(series, environment);
  return total ? [total] : [];
}

/**
 * Build the ECharts option
 * @param {object} model `echartsModel` sent by the server
 * @param {object[]} values Values of the component
 * @param {ChartContext} context Context
 * @returns {object} ECharts option
 */
function buildOption(model: ChartModel | null | undefined, values: Array<Record<string, unknown>>, context: ChartContext): ChartOption {
  const environment: Environment = {
    inverted: false, hasTitle: false, tooltipHints: {}, palette: PALETTE, indicators: [], categoryAxes: {x: true, y: true}, ...context, values
  };
  const locale = environment.locale || {};
  const noData = () => graphicText(locale.noData, {left: "center", top: "middle"}, environment);

  if (isEmptyModel(model)) {
    console.warn("[WARNING] The chart has no echartsModel (the server could not translate it), it is shown empty");
    return {backgroundColor: TRANSPARENT, series: [], graphic: [noData()]};
  }

  environment.inverted = Boolean(hintsOf(model).inverted);
  environment.hasTitle = Boolean(model.title?.text);
  environment.tooltipHints = hintsOf(model.tooltip);
  environment.palette = paletteOf(model, context.colors);
  environment.categoryAxes = {x: isCategoryAxis(model, "x"), y: isCategoryAxis(model, "y")};
  environment.indicators = radarIndicators(asArray<ModelSeries>(model.series), values);
  environment.plotArea = pieArea(model, environment);
  const {t} = environment;

  // Series (a drilldown series replaces the one that was drilled)
  const drill = resolveDrill(model, environment.drill);
  const modelSeries = asArray<ModelSeries>(model.series).map(serie => drill?.from === serie.id ? (drill as {serie: ModelSeries}).serie : serie);
  const built = buildAllSeries(modelSeries, environment);
  styleBars(built);
  const stacked = reverseStacks(built);
  roundBars(stacked, environment);
  hideOverlappingLabels(stacked);
  // The bands go last: the series above are in the order of the model, which the legend and the stacks read
  const series = withRangeBases(stacked, environment);
  const layout = {bottom: 0};
  const option: ChartOption = {
    backgroundColor: (model.backgroundColor as string | undefined) ?? TRANSPARENT, color: environment.palette, aria: {enabled: true}, series,
    ...buildAxesOptions(model, series, environment, layout)
  };
  // A horizontal visual map goes below the labels of the axes, so its room adds to theirs
  if (model.visualMap && hasHorizontalVisualMap(model.visualMap)) {
    layout.bottom += VISUAL_MAP_ROOM;
  }
  const cartesian = Boolean(option.xAxis || option.yAxis);
  const graphic = [];

  if (model.radar) {
    option.radar = completeRadar(stripAwe(model.radar), environment.indicators);
  }
  if (model.visualMap) {
    option.visualMap = completeVisualMap(stripAwe(model.visualMap), series);
  }

  if (model.title) {
    option.title = buildTitle(model.title, environment);
  }
  if (model.tooltip) {
    option.tooltip = buildTooltip(model.tooltip, tooltipEnvironment(model, environment, series));
  }
  if (model.legend) {
    option.legend = buildLegends(model.legend, modelSeries, cartesian, t, smallLegend(environment), built);
  }

  const legendPlace = legendSide(model.legend);
  const legendTitle = hintsOf(model.legend).title;
  if (legendTitle && legendPlace !== "none") {
    graphic.push(graphicText(translateLabel(legendTitle, t), legendTitlePosition(legendPlace, environment.height),
      environment));
  }
  if (cartesian) {
    option.grid = buildGrid(model, legendPlace, graphic.length > 0, layout.bottom, environment);
  }
  if (drill) {
    graphic.push(drillBackControl(model, drill, environment));
  }
  graphic.push(...dataGraphic(model, built, series, environment, noData));
  if (graphic.length > 0) {
    option.graphic = graphic;
  }
  return option;
}
