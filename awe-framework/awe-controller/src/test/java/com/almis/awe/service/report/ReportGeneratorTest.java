package com.almis.awe.service.report;

import com.almis.ade.api.ADE;
import com.almis.ade.api.bean.input.PrintBean;
import com.almis.ade.api.fluid.engine.generic.TemplateExporterBuilder;
import com.almis.awe.config.BaseConfigProperties;
import com.almis.awe.model.constant.AweConstants;
import com.almis.awe.model.dto.FileData;
import com.almis.awe.model.entities.Element;
import com.almis.awe.model.entities.screen.Screen;
import com.almis.awe.service.observation.ExecutionObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportGeneratorTest {

  @Spy
  @InjectMocks
  private ReportGenerator reportGenerator;

  @Mock
  private ReportDesigner designer;

  @Mock(answer = Answers.RETURNS_DEEP_STUBS)
  private ADE adeAPI;

  @Mock
  private BaseConfigProperties baseConfigProperties;

  @Mock
  private Screen screen;

  private final List<Element> reportStructure = Collections.emptyList();
  private ObjectNode parameters;

  @BeforeEach
  void setUp() throws Exception {
    parameters = JsonNodeFactory.instance.objectNode();
    when(baseConfigProperties.getComponent()).thenReturn(new BaseConfigProperties.Component());
    when(baseConfigProperties.getPaths()).thenReturn(new BaseConfigProperties.Paths());
    when(screen.getReportStructure(any(), any(), any(), any())).thenReturn(reportStructure);
    when(designer.designReport(any(), any(), anyBoolean())).thenReturn(new ReportDesigner.ReportDesign(new PrintBean(), List.of()));

    doReturn(parameters).when(reportGenerator).getMutableRequestParameters();
    doReturn("Screen title").when(reportGenerator).getLocale(any());
    doNothing().when(reportGenerator).putRequestParameter(any(ObjectNode.class), anyString(), anyString());
    doNothing().when(reportGenerator).mergePropagatedRequestParameters(any());
    doReturn(new FileData()).when(reportGenerator).generateReportFormat(any(TemplateExporterBuilder.class), anyString(), anyString(), anyString(), any(ObjectNode.class));
  }

  @Test
  void generateScreenReportContextSharesOneDesignWhenNoColumnIsSpreadsheetOnly() throws Exception {
    parameters.set(AweConstants.PRINT_FORMATS, JsonNodeFactory.instance.arrayNode().add("PDF").add("XLSX").add("CSV"));
    when(designer.needsSpreadsheetDesign(reportStructure, parameters)).thenReturn(false);

    ReportGenerator.GeneratedScreenReportContext context = reportGenerator.generateScreenReportContext(screen);

    assertEquals(3, context.reportFiles().size());
    verify(designer, times(1)).designReport(reportStructure, parameters, false);
    verify(designer, never()).designReport(any(), any(), eq(true));
  }

  @Test
  void generateScreenReportContextDesignsSpreadsheetOutputsApartWhenSomeColumnIsSpreadsheetOnly() throws Exception {
    parameters.set(AweConstants.PRINT_FORMATS, JsonNodeFactory.instance.arrayNode().add("PDF").add("XLSX").add("CSV").add("DOCX"));
    when(designer.needsSpreadsheetDesign(reportStructure, parameters)).thenReturn(true);

    ReportGenerator.GeneratedScreenReportContext context = reportGenerator.generateScreenReportContext(screen);

    assertEquals(4, context.reportFiles().size());
    verify(designer, times(1)).designReport(reportStructure, parameters, false);
    verify(designer, times(1)).designReport(reportStructure, parameters, true);
  }

  @Test
  void generateScreenReportContextWithOnlyDocumentOutputsNeverDesignsForSpreadsheets() throws Exception {
    parameters.set(AweConstants.PRINT_FORMATS, JsonNodeFactory.instance.arrayNode().add("PDF"));
    when(designer.needsSpreadsheetDesign(reportStructure, parameters)).thenReturn(true);

    reportGenerator.generateScreenReportContext(screen);

    verify(designer, times(1)).designReport(reportStructure, parameters, false);
    verify(designer, never()).designReport(any(), any(), eq(true));
  }

  @Test
  void generateScreenReportContextReportsAGridCutAtThePrintLimitOnceAcrossProfiles() throws Exception {
    parameters.set(AweConstants.PRINT_FORMATS, JsonNodeFactory.instance.arrayNode().add("PDF").add("XLSX"));
    when(designer.needsSpreadsheetDesign(reportStructure, parameters)).thenReturn(true);
    List<ReportDesigner.PrintCut> cuts = List.of(new ReportDesigner.PrintCut("Themes", 100));
    when(designer.designReport(reportStructure, parameters, false)).thenReturn(new ReportDesigner.ReportDesign(new PrintBean(), cuts));
    when(designer.designReport(reportStructure, parameters, true)).thenReturn(new ReportDesigner.ReportDesign(new PrintBean(), cuts));
    doReturn("Only the first 100 rows of Themes were printed").when(reportGenerator).getLocale("PRINT_ROWS_LIMIT_NOTICE", "100", "Themes");

    ReportGenerator.GeneratedScreenReportContext context = reportGenerator.generateScreenReportContext(screen);

    assertEquals(2, context.reportFiles().size());
    assertEquals("Only the first 100 rows of Themes were printed", context.printLimitNotice());
  }

  @Test
  void theClientDoesNotChooseTheFilesOfTheEmail() throws Exception {
    List<String> names = List.of("PdfNam", "XlsNam", "CsvNam", "DocNam", "TxtNam");
    names.forEach(name -> parameters.put(name, "/etc/passwd"));
    parameters.set(AweConstants.PRINT_FORMATS, JsonNodeFactory.instance.arrayNode().add("PDF"));

    ObjectNode result = reportGenerator.generateScreenReportContext(screen).parameters();

    // Null and not absent: an absent parameter is read from the request
    names.forEach(name -> assertTrue(result.has(name) && result.get(name).isNull(), name));
  }

  @Test
  void generateScreenReportContextWithoutCutHasNoPrintLimitNotice() throws Exception {
    parameters.set(AweConstants.PRINT_FORMATS, JsonNodeFactory.instance.arrayNode().add("PDF"));

    ReportGenerator.GeneratedScreenReportContext context = reportGenerator.generateScreenReportContext(screen);

    assertNull(context.printLimitNotice());
  }

  @Test
  void eachExportedFormatIsObservedWithTheScreenAndItsFormat() throws Exception {
    List<String> observed = new ArrayList<>();
    reportGenerator.setExecutionObserver(new ExecutionObserver() {
      @Override
      public <T> T observe(ExecutionType type, String id, Map<String, String> tags, Execution<T> execution) throws com.almis.awe.exception.AWException {
        observed.add(type + ":" + id + ":" + tags);
        return execution.execute();
      }
    });
    when(screen.getId()).thenReturn("ScrRep");
    parameters.set(AweConstants.PRINT_FORMATS, JsonNodeFactory.instance.arrayNode().add("pdf").add("XLSX").add("<script>"));

    ReportGenerator.GeneratedScreenReportContext context = reportGenerator.generateScreenReportContext(screen);

    assertEquals(3, context.reportFiles().size());
    assertEquals(List.of("EXPORT:ScrRep:{format=pdf}", "EXPORT:ScrRep:{format=xlsx}", "EXPORT:ScrRep:{format=other}"), observed);
  }
}
