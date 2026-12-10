package com.almis.awe.model.entities.screen.component.chart.echarts;

import com.almis.awe.model.entities.screen.component.chart.AbstractChart;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Applies the {@code chart-parameter} elements of a chart element to its ECharts model.
 * <p>
 * The parameters are evaluated into the same raw Highcharts option tree that the Highcharts model uses, which is then
 * walked option by option. Each option is looked up in the translation table; options without a row are not applied
 * and are reported once.
 * </p>
 * <p>
 * The raw options of a series are also sent as the {@code userOptions} hint of the series, so that the format
 * templates can read them (including custom keys such as {@code fullname}) as {@code series.userOptions.<key>}.
 * </p>
 * <p>
 * The native ECharts parameters ({@code engine="echarts"}) are not translated: {@link #applyEcharts} writes them as
 * they are, once the element has been built, so that they win over everything else.
 * </p>
 */
final class HighchartsParameterTranslator {

  private final List<ParameterRule> rules;
  private final UnsupportedOptionReporter reporter;

  HighchartsParameterTranslator(UnsupportedOptionReporter reporter) {
    this(HighchartsParameterTable.rules(), reporter);
  }

  HighchartsParameterTranslator(List<ParameterRule> rules, UnsupportedOptionReporter reporter) {
    this.rules = rules;
    this.reporter = reporter;
  }

  /**
   * Translate the parameters of an element
   *
   * @param source Element that holds the {@code chart-parameter} children
   * @param scope  Kind of element
   * @param target Where to write the translation
   */
  void apply(AbstractChart source, ParameterScope scope, ParameterTarget target) {
    if (source.getParameterList() == null || source.getParameterList().isEmpty()) {
      return;
    }
    Map<String, Object> raw = EChartsMaps.map();
    source.addParameters(raw);
    target.reporter(reporter);
    walk(raw, new ArrayList<>(), scope, target);
    if (scope == ParameterScope.SERIES) {
      // The formats read any option of the series as series.userOptions, like the Highcharts ones do
      EChartsMaps.hints(target.options()).put("userOptions", raw);
    }
  }

  /**
   * Write the native ECharts parameters of an element into its built options. Nested objects are merged, any other
   * value replaces the built one. The AWE client hints cannot be written natively
   *
   * @param source  Element that holds the {@code chart-parameter} children
   * @param options Built ECharts options of the element
   */
  void applyEcharts(AbstractChart source, Map<String, Object> options) {
    Map<String, Object> raw = EChartsMaps.map();
    source.addEchartsParameters(raw);
    if (raw.remove(EChartsMaps.AWE) != null) {
      reporter.approximation("echarts:" + EChartsMaps.AWE, "ECharts chart-parameter '" + EChartsMaps.AWE
        + "' holds the AWE client hints and cannot be written natively; it is ignored by the ECharts model");
    }
    EChartsMaps.mergeOverrides(options, raw);
  }

  @SuppressWarnings("unchecked")
  private void walk(Map<String, Object> options, List<String> path, ParameterScope scope, ParameterTarget target) {
    for (Map.Entry<String, Object> entry : options.entrySet()) {
      path.add(entry.getKey());
      if (entry.getValue() instanceof Map<?, ?> nested) {
        walk((Map<String, Object>) nested, path, scope, target);
      } else {
        translate(path, entry.getValue(), scope, target);
      }
      path.remove(path.size() - 1);
    }
  }

  private void translate(List<String> path, Object value, ParameterScope scope, ParameterTarget target) {
    for (ParameterRule rule : rules) {
      Optional<List<String>> captures = rule.match(scope, path);
      if (captures.isPresent()) {
        if (value != null) {
          rule.apply(target, captures.get(), value);
        }
        return;
      }
    }
    reporter.parameter(scope, String.join(".", path));
  }
}
