package com.almis.awe.testing.selenium;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;

import javax.xml.xpath.XPathFactory;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The selectors of {@link AngularAweInstructions}: each component is located with the AWE attribute that identifies the
 * instance and the test hook that names the part, never with a library class.
 */
class AngularAweInstructionsTest {

  private AngularAweInstructions instructions;

  @BeforeEach
  void setUp() {
    instructions = new AngularAweInstructions();
  }

  @Test
  void shouldLocateCriteriaByTheirInputHook() {
    String criterion = instructions.getCriterionCss("Txt");

    assertThat(criterion).isEqualTo("[criterion-id='Txt']");
    assertThat(instructions.getCriterionInput(criterion))
      .hasToString("By.cssSelector: [criterion-id='Txt'] [data-testid='criterion-input']");
    assertThat(instructions.getDateCriterion(criterion))
      .hasToString("By.cssSelector: [criterion-id='Txt'] [data-testid='criterion-input']");
    assertThat(instructions.getCheckboxChecked("Chk", true))
      .hasToString("By.cssSelector: [criterion-id='Chk'] [data-testid='criterion-input']:checked");
    assertThat(instructions.getCheckboxChecked("Chk", false))
      .hasToString("By.cssSelector: [criterion-id='Chk'] [data-testid='criterion-input']:not(:checked)");
  }

  @Test
  void shouldLocateGridPartsByTheirHooksAndAweIdentifiers() {
    assertThat(instructions.getParentCss("Grd", null, null))
      .isEqualTo("[data-testid='grid'] [id='scope-Grd'] [data-testid='grid-header-checkbox']");
    assertThat(instructions.getParentCss("Grd", null, "Col")).isEqualTo(
      "[data-testid='grid'] [id='scope-Grd'] [data-testid='grid-row'][data-selected='true'] [data-testid='grid-cell'][column-id='Col'] ");
    assertThat(instructions.getParentCss("Grd", "R1", "Col")).isEqualTo(
      "[data-testid='grid'] [id='scope-Grd'] [data-testid='grid-row'][row-id='R1'] [data-testid='grid-cell'][column-id='Col'] ");
    // AngularJS edits the selected row, so its editors are located the same way
    assertThat(instructions.getEditingParentCss("Grd", "Col")).isEqualTo(instructions.getParentCss("Grd", null, "Col"));

    assertThat(instructions.getGridCell("Grd", "R1", "Col")).hasToString("By.xpath: "
      + "//*[@grid-id='Grd' or @tree-grid-id='Grd']//*[@data-testid='grid-row' and @row-id='R1']"
      + "//*[@data-testid='grid-cell' and @column-id='Col']");
    assertThat(instructions.getGridCell("Grd", null, "Col")).hasToString("By.xpath: "
      + "//*[@grid-id='Grd' or @tree-grid-id='Grd']//*[@data-testid='grid-row' and @data-selected='true']"
      + "//*[@data-testid='grid-cell' and @column-id='Col']");
    assertThat(instructions.getGridHeader("Grd", "Col")).hasToString("By.xpath: "
      + "//*[@grid-id='Grd' or @tree-grid-id='Grd']//*[@data-testid='grid-header-cell' and @column-id='Col']");
    assertThat(instructions.getGridScrollZone("Grd")).hasToString("By.xpath: "
      + "//*[@grid-id='Grd' or @tree-grid-id='Grd']//*[@data-testid='grid-viewport' and @data-container='body']");
    assertThat(instructions.getGridCellText("Grd", "R1", "Col", "abc")).hasToString("By.xpath: "
      + "//*[@grid-id='Grd' or @tree-grid-id='Grd']//*[@data-testid='grid-row' and @row-id='R1']"
      + "//*[@data-testid='grid-cell' and @column-id='Col']//text()[contains(.,'abc')]/..");
    assertThat(instructions.findGridCell(null, "abc")).hasToString("By.xpath: "
      + "//*[@data-testid='grid-row']//*[@data-testid='grid-cell']//text()[contains(.,'abc')]/..");
    assertThat(instructions.getGridCellButton("Grd", "R1", "Col")).hasToString("By.xpath: "
      + "//*[@grid-id='Grd' or @tree-grid-id='Grd']//*[@data-testid='grid-row' and @row-id='R1']"
      + "//*[@data-testid='grid-cell' and @column-id='Col']//button");
    // The button of a column in the row that contains a text (the row actions of a grid)
    assertThat(instructions.findGridRowButton("Grd", "abc", "Col")).hasToString("By.xpath: "
      + "(//*[@grid-id='Grd' or @tree-grid-id='Grd']//*[@data-testid='grid-row']"
      + "[.//*[@data-testid='grid-cell' and contains(normalize-space(.),'abc')]]"
      + "//*[@data-testid='grid-cell' and @column-id='Col']//button)[1]");
    // A row is selected by clicking on its cell
    assertThat(instructions.findGridRowSelection("Grd", "abc")).isEqualTo(instructions.findGridCell("Grd", "abc"));
    // A selected row is edited at once, so its text may be the value of an input
    assertThat(instructions.findSelectedGridRow("Grd", "abc")).hasToString("By.xpath: "
      + "//*[@grid-id='Grd' or @tree-grid-id='Grd']//*[@data-testid='grid-row' and @data-selected='true']"
      + "[.//*[@data-testid='grid-cell' and contains(normalize-space(.),'abc')] or .//input[@value='abc']]");
    assertThat(instructions.findGridSelectedRow("Grd", "abc")).isNull();
    assertThat(instructions.getGridSaveButton()).hasToString("By.cssSelector: [data-testid='grid-row-save']:not([disabled])");
    assertThat(instructions.getGridSaveButton("Grd")).hasToString("By.cssSelector: #Grd-grid-row-save:not([disabled])");
    assertThat(instructions.getGridLoaderSelector()).hasToString("By.cssSelector: [data-testid='grid-loader']");
    assertThat(instructions.getTreeButton("Tre", "R1")).hasToString(
      "By.cssSelector: [tree-grid-id='Tre'] [data-testid='grid-row'][row-id='R1'] [data-testid='tree-icon']");
    assertThat(instructions.getTreeButtonLoader())
      .hasToString("By.cssSelector: [data-testid='tree-icon'][data-loading='true']");
  }

  @Test
  void shouldLocateTheOptionsOfAGridQuickFilterByTheirValue() {
    assertThat(instructions.getGridQuickFilterOption("CrtSta", "locked")).hasToString("By.cssSelector: "
      + "[criterion-id='CrtSta'][data-testid='grid-quick-filter'] [data-testid='grid-quick-filter-option'][option-id='locked']");
    assertThat(instructions.getGridQuickFilterOptionChosen("CrtSta", "")).hasToString("By.cssSelector: "
      + "[criterion-id='CrtSta'][data-testid='grid-quick-filter'] [data-testid='grid-quick-filter-option'][option-id=''] "
      + "[data-testid='criterion-input']:checked");
  }

  @Test
  void shouldLocateTheSelectionBarOfAGridItsTextAndItsButtons() {
    assertThat(instructions.getGridSelectionBar("GrdUsr")).hasToString("By.cssSelector: "
      + "[data-testid='grid-selection-bar'][data-testid-owner='GrdUsr']");
    assertThat(instructions.getGridSelectionCount("GrdUsr")).hasToString("By.cssSelector: "
      + "[data-testid='grid-selection-bar'][data-testid-owner='GrdUsr'] [data-testid='grid-selection-count']");
    assertThat(instructions.getGridSelectionClear("GrdUsr")).hasToString("By.cssSelector: "
      + "[data-testid='grid-selection-bar'][data-testid-owner='GrdUsr'] [data-testid='grid-selection-clear']");
    assertThat(instructions.getGridSelectionButton("GrdUsr", "ButDel")).hasToString("By.cssSelector: "
      + "[data-testid='grid-selection-bar'][data-testid-owner='GrdUsr'] #ButDel:not([disabled])");
  }

  @Test
  void shouldLocateTheInputAndTheClearButtonOfAGridSearch() {
    assertThat(instructions.getGridSearch("CrtTxt")).hasToString("By.cssSelector: "
      + "[criterion-id='CrtTxt'][data-testid='grid-search']");
    assertThat(instructions.getGridSearchInput("CrtTxt")).hasToString("By.cssSelector: "
      + "[criterion-id='CrtTxt'][data-testid='grid-search'] [data-testid='criterion-input']");
    assertThat(instructions.getGridSearchClear("CrtTxt")).hasToString("By.cssSelector: "
      + "[criterion-id='CrtTxt'][data-testid='grid-search'] [data-testid='grid-search-clear']");
  }

  @Test
  void shouldLocateSelectPartsByTheirHooks() {
    String criterion = instructions.getCriterionCss("Sel");

    assertThat(instructions.getSelectChoice(criterion)).hasToString("By.cssSelector: [criterion-id='Sel'] [data-testid='select']");
    assertThat(instructions.getSelectChosen("Sel")).hasToString("By.cssSelector: [criterion-id='Sel'] [data-testid='select-value']");
    assertThat(instructions.getSelectMultipleTextContainer("Sel"))
      .hasToString("By.cssSelector: [criterion-id='Sel'] [data-testid='select-choice']");
    assertThat(instructions.getSelectLoader(criterion)).hasToString("By.cssSelector: [criterion-id='Sel'] [data-testid='loader']");
    assertThat(instructions.getSelectDropdownList()).hasToString("By.cssSelector: [data-testid='select-dropdown']");
    assertThat(instructions.getSelectDropdownListElements())
      .hasToString("By.cssSelector: [data-testid='select-dropdown'] [data-testid='select-option']");
    assertThat(instructions.getSelectDropdownListLastElement()).hasToString("By.xpath: "
      + "(//*[@data-testid='select-dropdown']//*[@data-testid='select-option'])[last()]");
    assertThat(instructions.getSelectResult("Yes")).hasToString("By.xpath: "
      + "//*[@data-testid='select-dropdown']//*[@data-testid='select-option'][contains(normalize-space(.),'Yes')]");
    assertThat(instructions.getSuggestInput(criterion))
      .hasToString("By.cssSelector: [data-testid='select-dropdown'] [data-testid='select-search']");
    assertThat(instructions.getSuggestMultipleInput(criterion))
      .hasToString("By.cssSelector: [criterion-id='Sel'] [data-testid='select-search']");
    assertThat(instructions.getSuggestMultipleChoiceClose(criterion))
      .hasToString("By.cssSelector: [criterion-id='Sel'] [data-testid='select-choice-close']");
    assertThat(instructions.multipleChoiceUsesPanel()).isFalse();
    assertThat(instructions.multipleChoiceClearsWithKeyboard()).isTrue();
  }

  @Test
  void shouldLocateDatepickerCellsByTheirHooksAndState() {
    assertThat(instructions.getDatepicker()).hasToString("By.cssSelector: [data-testid='datepicker']");
    assertThat(instructions.getActiveDatepicker())
      .hasToString("By.cssSelector: [data-testid='datepicker'] [data-selected='true']");
    assertThat(instructions.getCellFromDatepicker("day", "23")).hasToString("By.xpath: "
      + "//*[@data-testid='datepicker']//*[@data-testid='datepicker-day' and not(@data-outside-month='true')]//text()[.='23']/..");
    assertThat(instructions.getCellFromDatepicker("month", "Oct").toString()).contains("@data-testid='datepicker-month'");
    assertThat(instructions.getCellFromDatepicker("year", "1978").toString()).contains("@data-testid='datepicker-year'");
    assertThatThrownBy(() -> instructions.getCellFromDatepicker("decade", "1970"))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessageContaining("decade");
  }

  @Test
  void shouldLocateATabByItsValueWhateverTheLanguage() {
    assertThat(instructions.getTabByValue("Tab", "VAL")).hasToString("By.xpath: "
      + "//*[@criterion-id='Tab']//*[@data-testid='tab' and @id='tab-VAL']//*[@data-testid='tab-label']");
    assertThat(instructions.getTabActiveByValue("Tab", "VAL")).hasToString("By.xpath: "
      + "//*[@criterion-id='Tab']//*[@data-testid='tab' and @data-active='true' and @id='tab-VAL']"
      + "//*[@data-testid='tab-label']");
  }

  @Test
  void shouldLocateTabsByTheirHooksAndState() {
    assertThat(instructions.getTab("Tab"))
      .hasToString("By.cssSelector: [criterion-id='Tab'] [data-testid='tab-list'][data-disabled='false']");
    assertThat(instructions.getTab("Tab", "Lbl"))
      .hasToString("By.cssSelector: [criterion-id='Tab'] [data-testid='tab-label'][translate-multiple='Lbl']");
    assertThat(instructions.getTabActive("Tab", "Lbl")).hasToString("By.cssSelector: "
      + "[criterion-id='Tab'] [data-testid='tab'][data-active='true'] [data-testid='tab-label'][translate-multiple='Lbl']");
    assertThat(instructions.getTabMenu("Tab")).hasToString("By.cssSelector: "
      + "[criterion-id='Tab'] [data-testid='tab-list'][data-disabled='false'] [data-testid='tabdrop-toggle']");
    assertThat(instructions.getTabMenuDropdown("Tab")).hasToString("By.cssSelector: "
      + "[criterion-id='Tab'] [data-testid='tab-list'][data-disabled='false'] [data-testid='tabdrop-menu']");
    assertThat(instructions.getTabMenuDropdownOption("Tab", "Lbl")).hasToString("By.cssSelector: "
      + "[criterion-id='Tab'] [data-testid='tab-list'][data-disabled='false'] [data-testid='tabdrop-menu'] "
      + "[data-testid='tab-label'][translate-multiple='Lbl']");
  }

  @Test
  void shouldLocateMenusMessagesAndLoadersByTheirHooks() {
    assertThat(instructions.getMenuOption("Opt")).hasToString("By.cssSelector: [data-testid='menu-link'][name='Opt']");
    assertThat(instructions.getMenuOpenedChildren("Opt")).hasToString("By.xpath: "
      + "//*[@data-testid='menu-link' and @name='Opt']/following-sibling::*"
      + "[(@data-testid='menu-dropdown' or @data-testid='menu-submenu') and @data-open='true']");
    assertThat(instructions.getMenuDropdown()).hasToString("By.cssSelector: .mm-dropdown-first");
    assertThat(instructions.getContextButton("Ctx")).hasToString("By.cssSelector: [data-testid='context-menu'] "
      + "[data-testid='context-menu-option'][option-id='Ctx'] [data-testid='context-menu-link']:not([data-disabled='true'])");
    assertThat(instructions.getInfoButton("Inf"))
      .hasToString("By.cssSelector: [info-dropdown-id='Inf'] [data-testid='info-dropdown-toggle']");
    assertThat(instructions.getMessage("danger"))
      .hasToString("By.cssSelector: [data-testid='alert'][data-type='danger'] [data-testid='alert-close']");
    assertThat(instructions.getPopover())
      .hasToString("By.cssSelector: [data-testid='popover']:not([role='dialog']),[data-testid='help-popover'][data-open='true']");
    assertThat(instructions.getLoaderSelector())
      .hasToString("By.cssSelector: [data-testid='loader'],[data-testid='grid-loader']");
    assertThat(instructions.getLoadingBar()).hasToString("By.cssSelector: [data-testid='loading-bar']");
  }

  @Test
  void shouldKeepSelectorsBasedOnAweIdentifiers() {
    assertThat(instructions.getButton("ButOk")).hasToString("By.cssSelector: #ButOk:not([disabled])");
    assertThat(instructions.getRequiredPostLoginShellControls()).containsExactly(By.id("ButUsrAct"));
    assertThat(instructions.getOptionalPostLoginShellControls()).containsExactly(By.id("main-menu-toggle"), By.id("ButLogOut"));
    assertThat(instructions.containsText("some-class", "abc"))
      .hasToString("By.xpath: //*[contains(@class,'some-class')]//text()[contains(.,'abc')]/..");
  }

  @Test
  void shouldEscapeQuotesOfTheTextThatTestsSearch() throws Exception {
    assertThat(instructions.getGridCellText("Grd", "R1", "Col", "It's")).hasToString("By.xpath: "
      + "//*[@grid-id='Grd' or @tree-grid-id='Grd']//*[@data-testid='grid-row' and @row-id='R1']"
      + "//*[@data-testid='grid-cell' and @column-id='Col']//text()[contains(.,\"It's\")]/..");
    assertThat(instructions.getSelectResult("It's")).hasToString("By.xpath: "
      + "//*[@data-testid='select-dropdown']//*[@data-testid='select-option'][contains(normalize-space(.),\"It's\")]");
    assertThat(instructions.containsText("clazz", "It's")).hasToString("By.xpath: "
      + "//*[contains(@class,'clazz')]//text()[contains(.,\"It's\")]/..");

    List<By> locators = List.of(
      instructions.getGridCellText("Gr'd", "R'1", "Co'l", "a'b\"c"), instructions.findGridCell("Gr'd", "It's"),
      instructions.getGridHeader("Gr'd", "Co'l"), instructions.getGridCell("Gr'd", null, "Co'l"),
      instructions.getGridCellButton("Gr'd", "R'1", "Co'l"), instructions.findGridRowButton("Gr'd", "It's", "Co'l"),
      instructions.findGridRowLink("Gr'd", "It's", "Co'l"), instructions.getFlowGraphNode("a'b\"c", 2),
      instructions.getTabStartingWith("Ta'b", "It's"), instructions.getTabActiveStartingWith("Ta'b", "a'b\"c"),
      instructions.getGridScrollZone("Gr'd"), instructions.getCellFromDatepicker("day", "It's"),
      instructions.getMenuOpenedChildren("Op't"), instructions.getSelectResult("It's"),
      instructions.getSuggestResult("a'b\"c"), instructions.containsText("cla'ss", "It's"));
    for (By locator : locators) {
      String xpath = locator.toString().substring("By.xpath: ".length());
      assertThat(XPathFactory.newInstance().newXPath().compile(xpath)).as(xpath).isNotNull();
    }
  }
  @Test
  void shouldLocateTheSessionStepsThroughTheAngularShell() {
    assertThat(instructions.getLoggedUser()).hasToString("By.cssSelector: #ButUsrAct span.avatar-text");
    // The logout button is visible in the shell: there is no user menu to open
    assertThat(instructions.getUserMenuButtonId()).isNull();
    assertThat(instructions.logoutNeedsConfirmation()).isFalse();
    assertThat(instructions.getLoginScreenMarker()).hasToString("By.cssSelector: .slogan");
    assertThat(instructions.getLoginScreenText()).isEqualTo("Almis Web Engine");
  }

  @Test
  void shouldLocateTheTitleAndTheTextOfAMessageByItsType() {
    assertThat(instructions.getMessageTitle("warning")).hasToString(
      "By.cssSelector: [data-testid='alert'][data-type='warning'] [data-testid='alert-title']");
    assertThat(instructions.getMessageText("warning")).hasToString(
      "By.cssSelector: [data-testid='alert'][data-type='warning'] [data-testid='alert-message']");
  }

  @Test
  void shouldFindThePopoverOfATargetMessageOverItsComponent() {
    assertThat(instructions.getMessagePopover("Txt"))
      .hasToString("By.cssSelector: [data-testid='popover'][data-testid-owner='Txt']");
    assertThat(instructions.getMessagePopoverTitle("Txt"))
      .hasToString("By.cssSelector: [data-testid='popover'][data-testid-owner='Txt'] [data-testid='popover-title']");
    assertThat(instructions.getMessagePopoverText("Txt"))
      .hasToString("By.cssSelector: [data-testid='popover'][data-testid-owner='Txt'] [data-testid='popover-content']");
  }

  @Test
  void shouldLocateTheElementsOfTheCriteriaAndTheScreen() {
    assertThat(instructions.getMenuOptionItem("test"))
      .hasToString("By.cssSelector: [data-testid='menu-option'][option-name='test']");
    assertThat(instructions.getCriterionLabel("Unt")).hasToString("By.cssSelector: label[for='Unt']");
    assertThat(instructions.getCriterionUnit("Unt")).hasToString("By.cssSelector: [criterion-id='Unt'] .unit");
    assertThat(instructions.getValidationError()).hasToString("By.cssSelector: div.error-container");
    assertThat(instructions.getEnabledDatepickerDay())
      .hasToString("By.cssSelector: [data-testid='datepicker-day'][data-disabled='false']");
    assertThat(instructions.getActiveWizardStepNumber()).hasToString(
      "By.cssSelector: [data-testid='wizard-step'][data-active='true'] > span.wizard-step-number");
    assertThat(instructions.getActiveWizardStep("2")).hasToString("By.xpath: "
      + "//*[@data-testid='wizard-step' and @data-active='true']/span[contains(@class,'wizard-step-number') "
      + "and contains(normalize-space(.),'2')]");
    assertThat(instructions.getCheckboxOption("Grp", "Opt1")).hasToString(
      "By.cssSelector: [criterion-id='Opt1'] .input label,[criterion-id='Opt1']");
    assertThat(instructions.getTagList("tags")).hasToString("By.cssSelector: [awe-tag-list='tags'] span");
    assertThat(instructions.getChart("Chr")).hasToString(
      "By.cssSelector: [data-testid='chart'][chart-id='Chr'][data-rendered='true']");
    assertThat(instructions.getChartZoomed("Chr")).hasToString(
      "By.cssSelector: [data-testid='chart'][chart-id='Chr'][data-zoomed='true']");
    assertThat(instructions.getPivotTable("Pvt")).hasToString("By.cssSelector: #Pvt table.pvtTable");
    assertThat(instructions.getLogViewer()).hasToString("By.cssSelector: [data-testid='log-viewer']");
    assertThat(instructions.getFileViewer()).hasToString("By.cssSelector: [data-testid='file-viewer']");
    assertThat(instructions.getFlowGraphNode()).hasToString("By.cssSelector: [data-testid='flow-graph-node']");
    assertThat(instructions.getEmbeddedFrame()).hasToString("By.cssSelector: iframe");
    assertThat(instructions.getOpenDialog("PrnOpt")).hasToString(
      "By.cssSelector: [data-testid='dialog'][data-testid-owner='PrnOpt'][data-open='true']");
    assertThat(instructions.getDialogClose("PrnOpt")).hasToString(
      "By.cssSelector: [data-testid='dialog'][data-testid-owner='PrnOpt'] [data-testid='dialog-close']");
  }

  @Test
  void shouldLocateButtonsInAnyState() {
    assertThat(instructions.getAnyButton("ButAct")).hasToString("By.cssSelector: #ButAct");
    assertThat(instructions.getDisabledButton("ButAct")).hasToString("By.cssSelector: #ButAct[disabled]");
  }

  @Test
  void shouldLocateTheGridsTheContextMenuAndTheTreeRows() {
    assertThat(instructions.getGrid("Grd")).hasToString("By.cssSelector: [grid-id='Grd']");
    assertThat(instructions.getGridHeaderCheckboxSelected("Grd")).hasToString("By.cssSelector: "
      + "[data-testid='grid'] [id='scope-Grd'] [data-testid='grid-header-checkbox'][data-selected='true']");
    assertThat(instructions.getContextMenu()).hasToString("By.cssSelector: [data-testid='context-menu']");
    assertThat(instructions.getContextMenuMask()).hasToString("By.cssSelector: div.component-mask");
    assertThat(instructions.getGridPageSize()).hasToString("By.cssSelector: [data-testid='grid-page-size']");
    assertThat(instructions.getGridIcon("Grd", "Ico", "plus")).hasToString("By.cssSelector: "
      + "[grid-id='Grd'] [column-id='Ico'] [data-testid='column-icon'][data-icon~='fa-plus']");
    assertThat(instructions.getColumnSuccessIcon("Sta"))
      .hasToString("By.cssSelector: [column-id='Sta']:first-child span.text-success");
    assertThat(instructions.getTreeRow("Tre", "R1")).hasToString("By.cssSelector: [tree-grid-id='Tre'] [row-id='R1']");
    assertThat(instructions.getTreeRowIcon("Tre", "R1"))
      .hasToString("By.cssSelector: [tree-grid-id='Tre'] [row-id='R1'] [data-testid='tree-icon']");
    assertThat(instructions.getDeletedTreeRow("Tre", "R1"))
      .hasToString("By.cssSelector: [tree-grid-id='Tre'] .DELETE [row-id='R1']");
  }

  @Test
  void shouldLocateTheNthOptionOfTheOpenDropdown() {
    assertThat(instructions.getSelectOption(2)).hasToString(
      "By.xpath: (//*[@data-testid='select-dropdown']//*[@data-testid='select-option'])[2]");
  }

  @Test
  void shouldLocateThePaginatorInfoTheEmptyStateTheRadiosTheCellClassesAndTheDialogPanel() {
    assertThat(instructions.getGridPaginationInfo()).hasToString("By.cssSelector: [data-testid='grid-pagination-info']");
    assertThat(instructions.getButtonWithClass("ButId", "is-active")).hasToString("By.cssSelector: #ButId.is-active");
    assertThat(instructions.getGridPagination("Grd")).hasToString("By.cssSelector: [grid-id='Grd'] [data-testid='grid-pagination']");
    assertThat(instructions.getCriterion("Crt")).hasToString("By.cssSelector: [criterion-id='Crt']");
    assertThat(instructions.getGridGotoPage()).hasToString("By.cssSelector: [data-testid='grid-goto-page']");
    assertThat(instructions.getGridEmpty()).hasToString("By.cssSelector: [data-testid='grid-empty']");
    assertThat(instructions.getGridEmptyTitle()).hasToString("By.cssSelector: [data-testid='grid-empty-title']");
    assertThat(instructions.getGridEmptyText()).hasToString("By.cssSelector: [data-testid='grid-empty-text']");
    assertThat(instructions.getGridEmptyAction()).hasToString("By.cssSelector: [data-testid='grid-empty-action']");
    assertThat(instructions.getGridColumnsButton("Grd"))
      .hasToString("By.cssSelector: [data-testid='grid-toolbar'][data-testid-owner='Grd'] [data-testid='grid-columns-button']");
    assertThat(instructions.getGridMaximizeButton("Grd"))
      .hasToString("By.cssSelector: [data-testid='grid-toolbar'][data-testid-owner='Grd'] [data-testid='grid-maximize-button']");
    assertThat(instructions.getGridToolbarMaximized("Grd", true))
      .hasToString("By.cssSelector: [data-testid='grid-toolbar'][data-testid-owner='Grd'][data-maximized='true']");
    assertThat(instructions.getWindow("Win")).hasToString("By.cssSelector: [data-testid='window'][data-testid-owner='Win']");
    assertThat(instructions.getWindow("Win", false))
      .hasToString("By.cssSelector: [data-testid='window'][data-testid-owner='Win'][data-maximized='false']");
    assertThat(instructions.getWindowMaximizeButton("Win"))
      .hasToString("By.cssSelector: [data-testid='window'][data-testid-owner='Win'] [data-testid='window-maximize-button']");
    assertThat(instructions.getTabComponent("Tabs")).hasToString("By.cssSelector: [data-testid='tabs'][data-testid-owner='Tabs']");
    assertThat(instructions.getTabComponent("Tabs", false))
      .hasToString("By.cssSelector: [data-testid='tabs'][data-testid-owner='Tabs'][data-maximized='false']");
    assertThat(instructions.getTabMaximizeButton("Tabs"))
      .hasToString("By.cssSelector: [data-testid='tabs'][data-testid-owner='Tabs'] [data-testid='tab-maximize-button']");
    assertThat(instructions.getGridColumnsCounter("Grd", "24", "26")).hasToString("By.cssSelector: [data-testid='grid-columns-dialog']"
      + "[data-testid-owner='Grd'] [data-testid='grid-columns-counter'][data-visible='24'][data-total='26']");
    assertThat(instructions.getGridColumnsCheckbox("Grd", "col01")).hasToString("By.cssSelector: [data-testid='grid-columns-dialog']"
      + "[data-testid-owner='Grd'] [data-testid='grid-column-item'][column-id='col01'] [data-testid='grid-column-checkbox']");
    assertThat(instructions.getGridColumnsMoveUp("Grd", "col01")).hasToString("By.cssSelector: [data-testid='grid-columns-dialog']"
      + "[data-testid-owner='Grd'] [data-testid='grid-column-item'][column-id='col01'] [data-testid='grid-column-up']");
    assertThat(instructions.getGridColumnsSave("Grd")).hasToString("By.cssSelector: [data-testid='grid-columns-dialog']"
      + "[data-testid-owner='Grd'] [data-testid='grid-columns-save']");
    assertThat(instructions.getGridColumnsCancel("Grd")).hasToString("By.cssSelector: [data-testid='grid-columns-dialog']"
      + "[data-testid-owner='Grd'] [data-testid='grid-columns-cancel']");
    assertThat(instructions.getGridColumnsBusy("Grd"))
      .hasToString("By.cssSelector: [data-testid='grid-columns-dialog'][data-testid-owner='Grd'][aria-busy='true']");
    assertThat(instructions.getGridColumnsPanel("Grd", "popover"))
      .hasToString("By.cssSelector: [data-testid='grid-columns-dialog'][data-testid-owner='Grd'][data-type='popover']");
    assertThat(instructions.getGridGroupHeader("Grd", "Group A").toString()).contains("@data-testid='grid-group-header'")
      .contains("normalize-space(.), 'Group A'");
    assertThat(instructions.getGridRadioChecked("Grd", "1", "Rad", null, true).toString())
      .endsWith("[data-testid='criterion-input']:checked");
    assertThat(instructions.getGridRadioChecked("Grd", "1", "Rad", "B", true).toString())
      .endsWith("[data-testid='criterion-input'][value='B']:checked");
    assertThat(instructions.getGridRadioChecked("Grd", "1", "Rad", "B", false).toString())
      .endsWith("[data-testid='criterion-input'][value='B']:not(:checked)");
    assertThat(instructions.getGridRadioOption("Grd", "1", "Rad", "B").toString()).endsWith("[option-id='B']");
    assertThat(instructions.getGridCellWithClass("Grd", "1", "Col", "scale-seq-3").toString())
      .endsWith("/descendant-or-self::*[contains(concat(' ', normalize-space(@class), ' '), ' scale-seq-3 ')]");
    assertThat(instructions.getDialogPanel("Dlg")).hasToString(
      "By.cssSelector: [data-testid='dialog'][data-testid-owner='Dlg'][data-open='true'] > *");
  }

  @Test
  void shouldLocateTheSidePanelItsCloseButtonAndTheSizedChildOfItsLayer() {
    assertThat(instructions.getSidePanelCss("Pnl")).isEqualTo("[data-testid='side-panel'][data-testid-owner='Pnl']");
    assertThat(instructions.getOpenSidePanel("Pnl")).hasToString(
      "By.cssSelector: [data-testid='side-panel'][data-testid-owner='Pnl'][data-open='true']");
    assertThat(instructions.getSidePanelClose("Pnl")).hasToString(
      "By.cssSelector: [data-testid='side-panel'][data-testid-owner='Pnl'] [data-testid='side-panel-close']");
    assertThat(instructions.getSidePanelTitle("Pnl")).hasToString(
      "By.cssSelector: [data-testid='side-panel'][data-testid-owner='Pnl'] [data-testid='side-panel-title']");
    assertThat(instructions.getSidePanelSubtitle("Pnl")).hasToString(
      "By.cssSelector: [data-testid='side-panel'][data-testid-owner='Pnl'] [data-testid='side-panel-subtitle']");
    assertThat(instructions.getSidePanelTags("Pnl")).hasToString(
      "By.cssSelector: [data-testid='side-panel'][data-testid-owner='Pnl'] [data-testid='side-panel-tag']");
    assertThat(instructions.getSidePanelPanel("Pnl")).hasToString(
      "By.cssSelector: [data-testid='side-panel'][data-testid-owner='Pnl'][data-open='true'] > *");
    assertThat(instructions.getButtonCss("ButAct")).isEqualTo("#ButAct");
  }

  @Test
  void shouldLocateThePopoverAnchoredToAControlApartFromTheHelpAndMessagePopovers() {
    assertThat(instructions.getPopoverCss("Pop")).isEqualTo("[data-testid='popover'][data-testid-owner='Pop']");
    assertThat(instructions.getOpenPopover("Pop")).hasToString(
      "By.cssSelector: [data-testid='popover'][data-testid-owner='Pop'][data-open='true']");
    assertThat(instructions.getPopoverClose("Pop")).hasToString(
      "By.cssSelector: [data-testid='popover'][data-testid-owner='Pop'] [data-testid='popover-close']");
  }
  @Test
  void shouldLocateTheCardAndItsPartsByTheirHooks() {
    assertThat(instructions.getCardCss("Crd")).isEqualTo("[data-testid='card'][data-testid-owner='Crd']");
    assertThat(instructions.getCardValue("Crd")).hasToString(
      "By.cssSelector: [data-testid='card'][data-testid-owner='Crd'] [data-testid='card-value']");
    assertThat(instructions.getCardDelta("Crd")).hasToString(
      "By.cssSelector: [data-testid='card'][data-testid-owner='Crd'] [data-testid='card-delta']");
    assertThat(instructions.getCardDeltaText("Crd")).hasToString(
      "By.cssSelector: [data-testid='card'][data-testid-owner='Crd'] [data-testid='card-delta'] .awe-card-delta-text");
    assertThat(instructions.getCardProgress("Crd")).hasToString(
      "By.cssSelector: [data-testid='card'][data-testid-owner='Crd'] [data-testid='card-progress']");
    assertThat(instructions.getCardChip("Crd")).hasToString(
      "By.cssSelector: [data-testid='card'][data-testid-owner='Crd'] [data-testid='card-chip']");
    String body = "[data-testid='card'][data-testid-owner='Crd'] .awe-card-body ";
    assertThat(instructions.getCardBodyComponent("Crd", "Grd")).hasToString("By.cssSelector: " + body
      + "[criterion-id='Grd']," + body + "[grid-id='Grd']," + body + "[chart-id='Grd']," + body + "#Grd");
  }

  @Test
  void shouldLocateTheSparklineOfAGridCell() {
    assertThat(instructions.getGridSparkline("Grd", "1", "Col").toString()).endsWith(" svg.awe-sparkline");
    assertThat(instructions.getGridSparkline("Grd", "1", "Col").toString()).contains("Grd").contains("1").contains("Col");
  }

  @Test
  void shouldLocateTheRowsOfAGridAndTheRowDetailWithItsToggle() {
    assertThat(instructions.getGridRow("Grd", "12"))
      .hasToString("By.cssSelector: [grid-id='Grd'] [data-testid='grid-row'][row-id='12']");
    assertThat(instructions.getGridRowFirstCell("Grd", 2))
      .hasToString("By.xpath: ((//*[@grid-id='Grd']//*[@data-testid='grid-row'])[2]//*[@data-testid='grid-cell'])[1]");
    assertThat(instructions.getGridRowGrip("Grd", 2))
      .hasToString("By.xpath: (//*[@grid-id='Grd']//*[@data-testid='grid-row'])[2]//*[contains(concat(' ', normalize-space(@class), ' '), ' grid-row-grip ')]");
    assertThat(instructions.getGridRowSelected("Grd", "12", false))
      .hasToString("By.cssSelector: [grid-id='Grd'] [data-testid='grid-row'][row-id='12'][data-selected='false']");
    assertThat(instructions.getGridRowDetailToggle("Grd", "12"))
      .hasToString("By.cssSelector: [grid-id='Grd'] [data-testid='grid-row-detail-toggle'][row-id='12']");
    assertThat(instructions.getGridRowDetailToggle("Grd", null))
      .hasToString("By.cssSelector: [grid-id='Grd'] [data-testid='grid-row-detail-toggle']");
    assertThat(instructions.getGridRowDetail("Grd", "12"))
      .hasToString("By.cssSelector: [grid-id='Grd'] [data-testid='grid-row-detail'][row-id='12']");
    assertThat(instructions.getGridRowDetail("Grd", null))
      .hasToString("By.cssSelector: [grid-id='Grd'] [data-testid='grid-row-detail']");
    assertThat(instructions.getGridRowDetailWithClass("Grd", "12", "grid-row-detail row-detail-card"))
      .hasToString("By.cssSelector: [grid-id='Grd'] [data-testid='grid-row-detail'][row-id='12'].grid-row-detail.row-detail-card");
    assertThat(instructions.getGridRowDetailNestedGrid("Grd", "12", "GrdCus-12"))
      .hasToString("By.cssSelector: [grid-id='Grd'] [data-testid='grid-row-detail'][row-id='12'] [grid-id='GrdCus-12']");
  }
}
