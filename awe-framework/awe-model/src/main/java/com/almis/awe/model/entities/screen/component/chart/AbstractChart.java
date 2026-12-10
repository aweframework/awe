package com.almis.awe.model.entities.screen.component.chart;

import com.almis.awe.model.entities.screen.component.Component;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.thoughtworks.xstream.annotations.XStreamImplicit;
import com.thoughtworks.xstream.annotations.XStreamInclude;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ChartAxis Class
 * <p>
 * Used to parse a chart Axis tag with XStream
 * Generates a Chart widget
 * </p>
 * @author Pablo VIDAL - 21/OCT/2014
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@SuperBuilder(toBuilder = true)
@NoArgsConstructor
@Accessors(chain = true)
@XStreamInclude({Chart.class, ChartAxis.class, ChartLegend.class, ChartSerie.class, ChartTooltip.class})
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder(alphabetic = true)
public abstract class AbstractChart extends Component {

  @Serial
  private static final long serialVersionUID = 5791670373535530051L;

  // Chart Axis parameter list
  @JsonIgnore
  @XStreamImplicit
  private List<ChartParameter> parameterList;

  /**
   * Update node with the Highcharts chart parameters (the native ECharts ones are left out)
   *
   * @param model Json node of element
   */
  public void addParameters(Map<String, Object> model) {
    addParameters(model, false);
  }

  /**
   * Update node with the native ECharts chart parameters ({@code engine="echarts"})
   *
   * @param model Json node of element
   */
  public void addEchartsParameters(Map<String, Object> model) {
    addParameters(model, true);
  }

  private void addParameters(Map<String, Object> model, boolean echartsNative) {
    if (this.getParameterList() != null) {
      for (ChartParameter chartParameter : this.getParameterList()) {
        if (chartParameter.isEchartsNative() == echartsNative) {
          chartParameter.addParameterModel(model);
        }
      }
    }
  }

  /**
   * Get text parameter
   *
   * @param value
   * @return
   */
  protected Map<String, Object> getTextParameter(String value) {
    Map<String, Object> text = new HashMap<>();
    text.put("text", value);
    return text;
  }

  /**
   * Get label parameter
   *
   * @param format
   * @param formatter
   * @param rotation
   * @return
   */
  protected Map<String, Object> getLabelParameter(String format, String formatter, Float rotation) {
    Map<String, Object> label = new HashMap<>();
    if (format != null) {
      label.put("format", format);
    }
    if (formatter != null) {
      label.put("formatter", formatter);
    }
    if (rotation != null) {
      label.put("rotation", rotation);
    }
    return label;
  }
}
