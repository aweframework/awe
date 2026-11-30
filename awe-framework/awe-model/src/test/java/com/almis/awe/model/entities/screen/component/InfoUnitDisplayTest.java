package com.almis.awe.model.entities.screen.component;

import com.thoughtworks.xstream.XStream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The unit-display and unit-label attributes of an info (the notification bell) are read from its element (#1013)
 */
class InfoUnitDisplayTest {

  private static XStream xStreamMarshaller;

  @BeforeAll
  static void beforeAll() {
    xStreamMarshaller = new XStream();
    xStreamMarshaller.autodetectAnnotations(true);
    xStreamMarshaller.processAnnotations(Info.class);
    xStreamMarshaller.allowTypesByWildcard(new String[]{"com.almis.awe.model.entities.**"});
    xStreamMarshaller.aliasSystemAttribute(null, "class");
  }

  private Info parse(String attributes) {
    return (Info) xStreamMarshaller.fromXML("<info id=\"bell\" " + attributes + "/>");
  }

  @Test
  @DisplayName("An info without the attributes has no unit display: the client shows the count")
  void defaultHasNoUnitDisplay() {
    assertThat(parse("").getUnitDisplay()).isNull();
  }

  @Test
  @DisplayName("unit-display and unit-label are parsed from the info element")
  void unitDisplayIsParsed() {
    Info info = parse("unit-display=\"dot\" unit-label=\"LABEL_UNREAD\"");
    assertThat(info.getUnitDisplay()).isEqualTo("dot");
    assertThat(info.getUnitLabel()).isEqualTo("LABEL_UNREAD");
  }

  @Test
  @DisplayName("The attributes survive copying the info")
  void unitDisplaySurvivesCopy() {
    assertThat(parse("unit-display=\"dot\"").copy().getUnitDisplay()).isEqualTo("dot");
  }
}
