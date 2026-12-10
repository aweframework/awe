package com.almis.awe.model.entities.screen.component.chart.echarts;

import com.almis.awe.model.entities.screen.component.chart.Chart;
import com.almis.awe.model.entities.screen.component.chart.ChartAxis;
import com.almis.awe.model.entities.screen.component.chart.ChartLegend;
import com.almis.awe.model.entities.screen.component.chart.ChartParameter;
import com.almis.awe.model.entities.screen.component.chart.ChartSerie;
import com.almis.awe.model.entities.screen.component.chart.ChartTooltip;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.almis.awe.model.entities.screen.component.chart.echarts.EChartsTestSupport.echarts;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@code chart-parameter engine="echarts"}: native ECharts options written as they are into the ECharts model
 */
class EChartsNativeParametersTest {

  private static Chart.ChartBuilder<?, ?> chart(String type) {
    return Chart.builder().id("chart").type(type);
  }

  private static ChartSerie.ChartSerieBuilder<?, ?> serie(String id) {
    return ChartSerie.builder().id(id).xValue("x").yValue("y");
  }

  private static ChartParameter parameter(String type, String name, String value, ChartParameter... children) {
    return ChartParameter.builder().type(type).name(name).value(value).parameterList(List.of(children)).build();
  }

  private static ChartParameter echartsParameter(String type, String name, String value, ChartParameter... children) {
    return ChartParameter.builder().engine("echarts").type(type).name(name).value(value)
      .parameterList(List.of(children)).build();
  }

  @Test
  void nativeSeriesOptionsReachTheSeriesAndWinOverTheTranslatedOnes() {
    List<String> messages = new ArrayList<>();
    ChartSerie bars = serie("c").type("column").parameterList(List.of(
      parameter("integer", "pointWidth", "10"),
      echartsParameter("integer", "barWidth", "30"),
      echartsParameter("integer", "barMinHeight", "3"))).build();

    JsonNode serie = echarts(chart("column").serieList(List.of(bars)).build(),
      new UnsupportedOptionReporter(messages::add)).at("/series/0");

    assertThat(serie.at("/barWidth").asInt()).isEqualTo(30);
    assertThat(serie.at("/barMinHeight").asInt()).isEqualTo(3);
    assertThat(messages).isEmpty();
  }

  @Test
  void childrenOfANativeObjectAreNativeAndMergeWithTheTranslatedObject() {
    ChartSerie bars = serie("c").type("column").parameterList(List.of(
      parameter("object", "dataLabels", null, parameter("boolean", "enabled", "true")),
      echartsParameter("object", "label", null,
        parameter("string", "position", "insideTop"),
        parameter("array", "offset", null, parameter("integer", "", "2"), parameter("integer", "", "-3"))))).build();

    JsonNode label = echarts(chart("column").serieList(List.of(bars)).build()).at("/series/0/label");

    assertThat(label.at("/show").asBoolean()).isTrue();
    assertThat(label.at("/position").asString()).isEqualTo("insideTop");
    assertThat(label.at("/offset/0").asInt()).isEqualTo(2);
    assertThat(label.at("/offset/1").asInt()).isEqualTo(-3);
  }

  @Test
  void nativeSeriesOptionsAreNotRemovedWhenTheSeriesIsFinished() {
    ChartSerie line = serie("a").type("line").parameterList(List.of(
      parameter("object", "marker", null, parameter("integer", "radius", "4")),
      echartsParameter("string", "symbol", "rect"))).build();

    JsonNode serie = echarts(chart("line").serieList(List.of(line)).build()).at("/series/0");

    assertThat(serie.at("/symbol").asString()).isEqualTo("rect");
    assertThat(serie.at("/symbolSize").asInt()).isEqualTo(8);
  }

  @Test
  void nativeChartOptionsAreWrittenAfterTheModelIsBuilt() {
    Chart chart = chart("line").chartLegend(ChartLegend.builder().enabled(true).build())
      .parameterList(List.of(
        echartsParameter("object", "legend", null, parameter("string", "top", "top")),
        echartsParameter("object", "grid", null, parameter("boolean", "containLabel", "true"))))
      .serieList(List.of(serie("a").build())).build();

    JsonNode model = echarts(chart);

    assertThat(model.at("/legend/top").asString()).isEqualTo("top");
    assertThat(model.at("/legend/left").asString()).isEqualTo("center");
    assertThat(model.at("/grid/containLabel").asBoolean()).isTrue();
  }

  @Test
  void nativeAxisLegendAndTooltipOptionsReachTheirElement() {
    Chart chart = chart("line")
      .xAxisList(List.of(ChartAxis.builder().type("category")
        .parameterList(List.of(echartsParameter("boolean", "boundaryGap", "false"))).build()))
      .yAxisList(List.of(ChartAxis.builder()
        .parameterList(List.of(echartsParameter("integer", "splitNumber", "4"))).build()))
      .chartLegend(ChartLegend.builder().enabled(true)
        .parameterList(List.of(echartsParameter("integer", "itemGap", "20"))).build())
      .chartTooltip(ChartTooltip.builder()
        .parameterList(List.of(echartsParameter("boolean", "confine", "true"))).build())
      .serieList(List.of(serie("a").build())).build();

    JsonNode model = echarts(chart);

    assertThat(model.at("/xAxis/0/boundaryGap").asBoolean(true)).isFalse();
    assertThat(model.at("/yAxis/0/splitNumber").asInt()).isEqualTo(4);
    assertThat(model.at("/legend/itemGap").asInt()).isEqualTo(20);
    assertThat(model.at("/tooltip/confine").asBoolean()).isTrue();
  }

  @Test
  void nativeOptionsAreNeitherTranslatedNorSentAsHighchartsOptions() {
    ChartSerie line = serie("a").parameterList(List.of(
      parameter("string", "fullname", "Series A"),
      echartsParameter("boolean", "connectNulls", "true"))).build();
    Chart chart = chart("line").parameterList(List.of(echartsParameter("boolean", "animation", "false")))
      .serieList(List.of(line)).build();

    JsonNode userOptions = echarts(chart).at("/series/0/awe/userOptions");
    Map<String, Object> highcharts = new HashMap<>();
    chart.addParameters(highcharts);

    assertThat(userOptions.at("/fullname").asString()).isEqualTo("Series A");
    assertThat(userOptions.has("connectNulls")).isFalse();
    assertThat(highcharts).doesNotContainKey("animation");
  }

  @Test
  void aNativeMarkLineOfASeriesDrawsTheReferenceLinesOfItsAxis() {
    ChartSerie bars = serie("c").type("column").parameterList(List.of(
      echartsParameter("object", "markLine", null, parameter("boolean", "silent", "true"),
        parameter("string", "symbol", "none"),
        ChartParameter.builder().type("array").name("data").parameterList(List.of(
          ChartParameter.builder().type("object").name("").parameterList(List.of(
            parameter("integer", "yAxis", "0"))).build())).build()))).build();

    JsonNode markLine = echarts(chart("column").serieList(List.of(bars)).build()).at("/series/0/markLine");

    assertThat(markLine.at("/symbol").asString()).isEqualTo("none");
    assertThat(markLine.at("/data/0/yAxis").asInt(-1)).isZero();
  }

  @Test
  void theReservedHintsKeyCannotBeWrittenNatively() {
    List<String> messages = new ArrayList<>();
    ChartSerie line = serie("a").parameterList(List.of(
      echartsParameter("object", "awe", null, parameter("string", "formatter", "evil")))).build();

    JsonNode serie = echarts(chart("line").serieList(List.of(line)).build(),
      new UnsupportedOptionReporter(messages::add)).at("/series/0");

    assertThat(serie.at("/awe/formatter").isMissingNode()).isTrue();
    assertThat(messages).singleElement().asString().contains("'awe'", "cannot be written natively");
  }
}
