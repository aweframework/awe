package com.almis.awe.service.access;

import com.almis.awe.exception.AWException;
import com.almis.awe.model.entities.menu.Option;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AccessSubjectsTest extends AccessServiceFixture {

  @Test
  void theAccessScreensReadThePrivateMenuOfTheConfiguredFile() throws AWException {
    // The fixture configures the private menu file as "private-other"
    assertThat(subjects.getMenu().getChildrenByType(Option.class))
      .extracting(Option::getName)
      .containsExactly("tools", "settings", "reports");
  }
}
