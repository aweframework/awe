package com.almis.awe.model.entities.screen.component.chart;

import com.thoughtworks.xstream.XStream;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The {@code chart-parameter} children of a {@code chart-legend} read from the XML reach the parameters of the
 * legend, like those of the other chart elements (#1045)
 */
class ChartLegendParsingTest {

  @Test
  void parametersOfTheLegendAreReadFromTheXml() {
    XStream xStream = new XStream();
    xStream.autodetectAnnotations(true);
    xStream.processAnnotations(ChartLegend.class);
    xStream.allowTypesByWildcard(new String[]{"com.almis.awe.model.entities.**"});
    xStream.aliasSystemAttribute(null, "class");

    ChartLegend legend = (ChartLegend) xStream.fromXML("""
      <chart-legend enabled="true">
        <chart-parameter type="object" name="itemStyle">
          <chart-parameter type="string" name="fontSize" value="7px"/>
        </chart-parameter>
        <chart-parameter engine="echarts" type="integer" name="itemGap" value="20"/>
      </chart-legend>""");

    assertThat(legend.getParameterList()).extracting(ChartParameter::getName).containsExactly("itemStyle", "itemGap");
  }
}
