package com.almis.awe.model.entities.screen.component.chart.echarts;

import com.almis.awe.model.entities.screen.component.chart.Chart;
import com.almis.awe.model.entities.screen.component.chart.ChartParameter;
import com.almis.awe.model.entities.screen.component.chart.ChartSerie;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

import static com.almis.awe.model.entities.screen.component.chart.echarts.EChartsTestSupport.echarts;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pie options of #1044: sizes of each series, border width of the slices, color of a slice from its row and the
 * switch of the total in the hole of a donut
 */
class EChartsPieOptionsTest {

  private final List<String> messages = new ArrayList<>();

  private static ChartParameter parameter(String type, String name, String value) {
    return ChartParameter.builder().type(type).name(name).value(value).build();
  }

  private static ChartParameter object(String name, ChartParameter... children) {
    return ChartParameter.builder().type("object").name(name).parameterList(List.of(children)).build();
  }

  private static ChartSerie pie(String id, ChartParameter... parameters) {
    return ChartSerie.builder().id(id).type("pie").xValue("name").yValue("y").label(id)
      .parameterList(List.of(parameters)).build();
  }

  private JsonNode build(Chart.ChartBuilder<?, ?> chart) {
    return echarts(chart.id("C").type("pie").build(), new UnsupportedOptionReporter(messages::add));
  }

  @Test
  void eachSeriesHasItsOwnSizeWithTheInnerSizeRelativeToIt() {
    JsonNode series = build(Chart.builder().serieList(List.of(
      pie("inner", parameter("string", "size", "48%"), parameter("string", "innerSize", "46%")),
      pie("outer", parameter("string", "size", "76%"), parameter("string", "innerSize", "71%"))))).at("/series");

    assertThat(series.at("/0/radius").toString()).isEqualTo("[\"22.08%\",\"48%\"]");
    assertThat(series.at("/1/radius").toString()).isEqualTo("[\"53.96%\",\"76%\"]");
    assertThat(messages).isEmpty();
  }

  @Test
  void aSeriesSizeKeepsTheInnerSizeOfThePlotOptions() {
    JsonNode serie = build(Chart.builder()
      .parameterList(List.of(object("plotOptions", object("pie", parameter("string", "innerSize", "50%")))))
      .serieList(List.of(pie("s", parameter("string", "size", "60%"))))).at("/series/0");

    assertThat(serie.at("/radius").toString()).isEqualTo("[\"30%\",\"60%\"]");
  }

  @Test
  void borderWidthOfTheSeriesWinsOverThePlotOptions() {
    JsonNode style = build(Chart.builder()
      .parameterList(List.of(object("plotOptions", object("pie", parameter("float", "borderWidth", "1.5"),
        parameter("string", "borderColor", "#ffffff")))))
      .serieList(List.of(pie("s", parameter("float", "borderWidth", "2"))))).at("/series/0/itemStyle");

    assertThat(style.at("/borderWidth").asDouble()).isEqualTo(2);
    assertThat(style.at("/borderColor").asString()).isEqualTo("#ffffff");
    assertThat(messages).isEmpty();
  }

  @Test
  void colorKeyNamesTheColumnWithTheColorOfEachSlice() {
    JsonNode serie = build(Chart.builder().serieList(List.of(
      pie("p", parameter("string", "colorKey", "colorValue"))))).at("/series/0");

    assertThat(serie.at("/awe/colorKey").asString()).isEqualTo("colorValue");
    assertThat(messages).isEmpty();
  }

  @Test
  void donutTotalTurnsOffTheTotalInTheHole() {
    JsonNode model = build(Chart.builder().parameterList(List.of(parameter("boolean", "donutTotal", "false")))
      .serieList(List.of(pie("p"))));

    assertThat(model.at("/awe/donutTotal").asBoolean(true)).isFalse();
    assertThat(messages).isEmpty();
  }
}
