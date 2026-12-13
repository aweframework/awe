package com.almis.awe.testing.utilities;

import com.almis.awe.testing.config.AweTestConfigProperties;
import com.almis.awe.testing.driver.Locator;
import com.almis.awe.testing.model.SeleniumModel;
import com.almis.awe.testing.model.types.FrontendType;
import com.almis.awe.testing.selenium.IAweFrontEndInstructions;
import com.almis.awe.testing.selenium.ReactAweInstructions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Interactive;
import org.opentest4j.AssertionFailedError;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

/**
 * A click on a select that is being drawn again (a dependency of another criterion reloads it) can be lost: the select is
 * clicked again, a bounded number of times, until its list opens (#1058)
 */
class SeleniumUtilitiesSelectClickTest {

  // The mocked browser answers at once: the waits look again every millisecond, and one that is not met ends after this
  // short timeout
  private static final Duration POLL_INTERVAL = Duration.ofMillis(1);
  private static final Duration TIMEOUT = Duration.ofMillis(30);

  @TempDir
  Path tempDir;

  private WebDriver driver;
  private SeleniumUtilities utilities;
  private IAweFrontEndInstructions instructions;

  @BeforeEach
  void setUp() {
    driver = mock(WebDriver.class, withSettings().extraInterfaces(TakesScreenshot.class, JavascriptExecutor.class, Interactive.class));
    when(driver.findElements(any(By.class))).thenReturn(Collections.emptyList());
    when(driver.findElement(any(By.class))).thenThrow(new NoSuchElementException("missing element"));
    when(((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES)).thenReturn(new byte[]{1, 2, 3});

    AweTestConfigProperties properties = new AweTestConfigProperties();
    properties.setFrontend(FrontendType.REACT);
    properties.setStartUrl("http://localhost:8080/");
    properties.setScreenshotPath(tempDir.toString());
    properties.setTimeout(TIMEOUT);
    SeleniumModel model = new SeleniumModel().setDriver(driver).setCurrentOption("unit-test").setProperties(properties);

    instructions = new ReactAweInstructions();
    instructions.setSeleniumModel(model);
    utilities = new SeleniumUtilities();
    utilities.setMaxPollInterval(POLL_INTERVAL);
    ReflectionTestUtils.setField(utilities, "properties", properties);
    ReflectionTestUtils.setField(utilities, "seleniumModel", model);
    ReflectionTestUtils.setField(utilities, "frontEndInstructions", instructions);
  }

  private WebElement show(By selector) {
    WebElement element = mock(WebElement.class);
    when(element.isDisplayed()).thenReturn(true);
    when(element.isEnabled()).thenReturn(true);
    By portSelector = Locator.from(selector).toBy();
    when(driver.findElement(argThat(portSelector::equals))).thenReturn(element);
    when(driver.findElements(argThat(portSelector::equals))).thenReturn(List.of(element));
    return element;
  }

  /**
   * A select whose list opens once the given number of clicks has been performed
   *
   * @return Clicks performed on the page
   */
  private AtomicInteger selectOpeningAfterClicks(int clicksToOpen) {
    show(instructions.getSelectChoice(instructions.getCriterionCss("Sel")));
    show(instructions.getSelectDropdownListFirstElement());
    AtomicInteger clicks = new AtomicInteger();
    doAnswer(invocation -> clicks.incrementAndGet()).when((Interactive) driver).perform(any());
    WebElement list = mock(WebElement.class);
    when(list.isDisplayed()).thenReturn(true);
    By dropdown = Locator.from(instructions.getSelectDropdownList()).toBy();
    when(driver.findElements(argThat(dropdown::equals)))
      .thenAnswer(invocation -> clicks.get() >= clicksToOpen ? List.of(list) : Collections.emptyList());
    when(driver.findElement(argThat(dropdown::equals))).thenAnswer(invocation -> {
      if (clicks.get() < clicksToOpen) {
        throw new NoSuchElementException("closed");
      }
      return list;
    });
    return clicks;
  }

  @Test
  void shouldClickTheSelectOnceWhenItsListOpens() {
    AtomicInteger clicks = selectOpeningAfterClicks(1);

    utilities.selectFirst("Sel");

    // The select and its first option
    assertThat(clicks).hasValue(2);
  }

  @Test
  void shouldClickTheSelectAgainWhenTheClickDidNotOpenItsList() {
    AtomicInteger clicks = selectOpeningAfterClicks(2);

    utilities.selectFirst("Sel");

    // The lost click, the one that opened the list and the first option
    assertThat(clicks).hasValue(3);
  }

  @Test
  void shouldFailSayingHowManyClicksWereMadeWhenTheListNeverOpens() {
    AtomicInteger clicks = selectOpeningAfterClicks(Integer.MAX_VALUE);

    assertThatThrownBy(() -> utilities.selectFirst("Sel"))
      .isInstanceOf(AssertionFailedError.class)
      .hasMessageContaining("after 3 clicks");
    assertThat(clicks).hasValue(3);
  }
}
