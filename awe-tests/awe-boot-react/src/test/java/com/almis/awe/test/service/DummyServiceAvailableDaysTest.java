package com.almis.awe.test.service;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Available days of the date range test screen: the Mondays, Wednesdays and Fridays of the current and the next month
 */
@Tag("integration")
class DummyServiceAvailableDaysTest {

  @Test
  void theAvailableDaysAreTheMondaysWednesdaysAndFridaysOfTheCurrentAndTheNextMonth() {
    assertThat(DummyService.availableDays(LocalDate.of(2026, 12, 10)))
      .startsWith("02/12/2026", "04/12/2026", "07/12/2026")
      .endsWith("27/01/2027", "29/01/2027")
      .hasSize(26);
  }
}
