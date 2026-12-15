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
 * Pie options of #1044 that native ECharts options cannot set: the color of a slice from its row and the switch of the
 * total in the hole of a donut
 */
class EChartsPieOptionsTest {

  private final List<String> messages = new ArrayList<>();

  private static ChartParameter parameter(String type, String name, String value) {
    return ChartParameter.builder().type(type).name(name).value(value).build();
  }

  private static ChartSerie pie(String id, ChartParameter... parameters) {
    return ChartSerie.builder().id(id).type("pie").xValue("name").yValue("y").label(id)
      .parameterList(List.of(parameters)).build();
  }

  private JsonNode build(Chart.ChartBuilder<?, ?> chart) {
    return echarts(chart.id("C").type("pie").build(), new UnsupportedOptionReporter(messages::add));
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
