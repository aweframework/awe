package com.almis.awe.schemas;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.xml.transform.stream.StreamSource;
import java.io.StringReader;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The screen schema lets an info (the notification bell) show its unit as a count (default) or as a dot, and say what
 * the unit counts to a screen reader (#1013)
 */
@DisplayName("Info unit display in the screen schema")
class InfoUnitDisplaySchemaTest {

  private static void validate(String attributes) throws Exception {
    ScreenSchema.validator().validate(new StreamSource(new StringReader("<screen template=\"full\"><tag source=\"notification-panel\">"
      + "<info id=\"bell\" icon=\"lucide:bell\" unit=\"3\"" + attributes + "/></tag></screen>")));
  }

  @Test
  @DisplayName("An info accepts unit-display count and dot, with a unit-label, or none")
  void acceptsTheDisplays() {
    for (String attributes : new String[]{"", " unit-display=\"count\"", " unit-display=\"dot\" unit-label=\"LABEL_UNREAD\""}) {
      assertThatCode(() -> validate(attributes)).as(attributes).doesNotThrowAnyException();
    }
  }

  @Test
  @DisplayName("An info rejects another unit display")
  void rejectsAnotherDisplay() {
    assertThatThrownBy(() -> validate(" unit-display=\"ring\"")).hasMessageContaining("ring");
  }
}
