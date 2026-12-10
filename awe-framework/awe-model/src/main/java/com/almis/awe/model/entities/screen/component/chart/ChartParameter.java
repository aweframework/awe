package com.almis.awe.model.entities.screen.component.chart;

import com.almis.awe.model.type.ChartParameterType;
import com.almis.awe.model.util.data.ListUtil;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonValue;
import com.thoughtworks.xstream.annotations.XStreamAlias;
import com.thoughtworks.xstream.annotations.XStreamAsAttribute;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import lombok.experimental.SuperBuilder;

import java.io.Serial;
import java.util.*;

/**
 * ChartParameter Class
 * <p>
 * Used to parse a chart parameter or parameter list with XStream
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
@XStreamAlias("chart-parameter")
public class ChartParameter extends AbstractChart {

  @Serial
  private static final long serialVersionUID = -7098280839924260785L;
  private static final String ECHARTS_ENGINE = "echarts";

  // Parameter name
  @XStreamAlias("name")
  @XStreamAsAttribute
  private String name;

  // Parameter value
  @JsonIgnore
  @XStreamAlias("value")
  @XStreamAsAttribute
  private String value;

  // Engine of the option: "echarts" sends it as a native ECharts option, otherwise it is a Highcharts option
  @JsonIgnore
  @XStreamAlias("engine")
  @XStreamAsAttribute
  private String engine;

  /**
   * Whether the parameter is a native ECharts option, which is written into the ECharts model as it is
   *
   * @return Native ECharts option
   */
  @JsonIgnore
  public boolean isEchartsNative() {
    return ECHARTS_ENGINE.equalsIgnoreCase(engine);
  }

  @Override
  public ChartParameter copy() {
    return this.toBuilder()
      .elementList(ListUtil.copyList(getElementList()))
      .build();
  }

  /**
   * Add chart parameter to node parent
   *
   * @param model Map with controller attributes of parent
   */
  public void addParameterModel(Map<String, Object> model) {
    if (model != null) {
      model.put(getName(), getParameterValue(model));
    }
  }

  /**
   * Returns the chart parameter node
   *
   * @param model Parent node
   * @return Parameter element string
   */
  @JsonValue
  public Object getParameterValue(Map<String, Object> model) {
    // Add dependency element value
    if (this.getType() != null) {
      switch (ChartParameterType.valueOf(getType().toUpperCase())) {
        case BOOLEAN:
          return Boolean.parseBoolean(getValue());
        case INTEGER:
          return Integer.valueOf(getValue());
        case LONG:
          return Long.valueOf(getValue());
        case FLOAT:
          return Float.valueOf(getValue());
        case DOUBLE:
          return Double.valueOf(getValue());
        case ARRAY:
          return getParameterArray(model);
        case OBJECT:
          return getParameterObject(model);
        case NULL:
          return null;
        case STRING:
        default:
          return getValue();
      }
    }
    return getValue();
  }

  /**
   * Returns the chart parameter list for a json arrayNode
   *
   * @param model Json node parent
   * @return ArrayNode
   */
  public List<Object> getParameterArray(Map<String, Object> model) {
    // Get array node if it has already the parameter
    List<Object> modelList = (List<Object>) (model.containsKey(getName()) ? model.get(getName()) : new ArrayList<>());

    // Get chart parameter list
    Optional.ofNullable(getParameterList())
      .orElse(Collections.emptyList())
      .forEach(parameter -> modelList.add(parameter.getParameterValue(model)));

    return modelList;
  }

  /**
   * Returns the chart parameter list for a json ObjectNode
   *
   * @param model Json node parent
   * @return ObjectNode
   */
  public Map<String, Object> getParameterObject(Map<String, Object> model) {
    // Get array node if it has already the parameter
    Map<String, Object> objectMap = (Map<String, Object>) (model.containsKey(getName()) ? model.get(getName()) : new HashMap<>());

    // Get elements (columns)
    Optional.ofNullable(getParameterList())
      .orElse(Collections.emptyList())
      .forEach(parameter -> objectMap.put(parameter.getName(), parameter.getParameterValue(objectMap)));

    return objectMap;
  }
}
