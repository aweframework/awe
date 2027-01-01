package com.almis.awe.service;

import com.almis.awe.config.BaseConfigProperties;
import com.almis.awe.exception.AWException;
import com.almis.awe.model.component.AweElements;
import com.almis.awe.model.dto.FileData;
import com.almis.awe.model.dto.ServiceData;
import com.almis.awe.model.entities.actions.ClientAction;
import com.almis.awe.model.type.AnswerType;
import com.almis.awe.service.report.ReportGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationContext;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

  @InjectMocks
  ReportService reportService;

  @Mock
  ReportGenerator reportGenerator;

  @Mock
  MaintainService maintainService;

  @Mock
  MenuService menuService;

  @Mock
  BaseConfigProperties baseConfigProperties;

  @TempDir
  static File tempFolder;

  @Test
  void printScreen() throws Exception {
    // Mock
    ObjectNode parameters = JsonNodeFactory.instance.objectNode();
    ReportGenerator.GeneratedScreenReportContext reportContext = new ReportGenerator.GeneratedScreenReportContext(Arrays.asList(), parameters);
    when(reportGenerator.generateScreenReportContext(any())).thenReturn(reportContext);
    when(reportGenerator.downloadScreenReportFiles(anyList())).thenReturn(new ServiceData().setClientActionList(Arrays.asList(new ClientAction(), new ClientAction())));

    // Test
    ServiceData serviceData = reportService.printScreen("screen", "CREATE");

    // Verify
    verify(menuService, times(1)).getScreen(anyString());
    verify(reportGenerator, times(1)).generateScreenReportContext(any());
    verify(reportGenerator, times(1)).downloadScreenReportFiles(reportContext.reportFiles());
    verifyNoInteractions(maintainService);
    assertEquals(2, serviceData.getClientActionList().size());
    assertEquals(AnswerType.OK, serviceData.getType());
    assertEquals("", serviceData.getMessage());
  }

  @Test
  void printScreenCutAtThePrintLimitDownloadsTheFilesWithAnInfoMessage() throws Exception {
    ObjectNode parameters = JsonNodeFactory.instance.objectNode();
    ReportGenerator.GeneratedScreenReportContext reportContext =
      new ReportGenerator.GeneratedScreenReportContext(Arrays.asList(), parameters, "Only the first 100 rows of Themes were printed");
    when(reportGenerator.generateScreenReportContext(any())).thenReturn(reportContext);
    when(reportGenerator.downloadScreenReportFiles(anyList())).thenReturn(new ServiceData().setClientActionList(Arrays.asList(new ClientAction(), new ClientAction())));

    ServiceData serviceData = reportService.printScreen("screen", "CREATE");

    assertEquals(2, serviceData.getClientActionList().size());
    assertEquals(AnswerType.INFO, serviceData.getType());
    assertEquals("Only the first 100 rows of Themes were printed", serviceData.getMessage());
  }

  @Test
  void printScreenMailCutAtThePrintLimitSendsTheFilesWithAnInfoMessage() throws Exception {
    ObjectNode parameters = JsonNodeFactory.instance.objectNode();
    ReportGenerator.GeneratedScreenReportContext reportContext =
      new ReportGenerator.GeneratedScreenReportContext(Arrays.asList(), parameters, "Only the first 100 rows of Themes were printed");
    when(reportGenerator.generateScreenReportContext(any())).thenReturn(reportContext);
    when(maintainService.launchPrivateMaintain("SndRep", parameters)).thenReturn(new ServiceData().setTitle("Mail sent").setMessage("Mail sent"));

    ServiceData serviceData = reportService.printScreen("screen", "MAIL");

    verify(maintainService).launchPrivateMaintain("SndRep", parameters);
    assertEquals(AnswerType.INFO, serviceData.getType());
    assertEquals("Mail sent", serviceData.getTitle());
    assertEquals("Only the first 100 rows of Themes were printed", serviceData.getMessage());
  }

  @Test
  void printScreenMailUsesExplicitReportParameters() throws Exception {
    ObjectNode parameters = JsonNodeFactory.instance.objectNode().put("PdfNam", "/tmp/report.pdf");
    ReportGenerator.GeneratedScreenReportContext reportContext = new ReportGenerator.GeneratedScreenReportContext(Arrays.asList(), parameters);
    when(reportGenerator.generateScreenReportContext(any())).thenReturn(reportContext);
    when(maintainService.launchPrivateMaintain("SndRep", parameters)).thenReturn(new ServiceData());

    ServiceData serviceData = reportService.printScreen("screen", "MAIL");

    verify(reportGenerator).generateScreenReportContext(any());
    verify(maintainService).launchPrivateMaintain("SndRep", parameters);
    verify(reportGenerator, never()).downloadScreenReportFiles(anyList());
    assertEquals(new ServiceData().getClientActionList(), serviceData.getClientActionList());
  }

  @Test
  void onlyTheReportsAreViewed() throws AWException, IOException {
    BaseConfigProperties properties = new BaseConfigProperties();
    properties.getPaths().setBase(tempFolder.getAbsolutePath());
    when(baseConfigProperties.getPaths()).thenReturn(properties.getPaths());
    ApplicationContext context = mock(ApplicationContext.class);
    AweElements elements = mock(AweElements.class);
    when(context.getBean(AweElements.class)).thenReturn(elements);
    reportService.setApplicationContext(context);
    Path secret = Files.writeString(tempFolder.toPath().resolve("secret.pdf"), "secret");

    for (String folder : List.of("reports", "historicReports")) {
      Path report = Files.createFile(Files.createDirectories(tempFolder.toPath().resolve(folder)).resolve("dummy.pdf"));
      assertEquals("dummy.pdf", ((FileData) reportService.viewPdfFile(report.toString()).getData()).getFileName());
      assertThrows(AWException.class, () -> reportService.viewPdfFile(report.getParent() + "/../secret.pdf"));
    }
    assertThrows(AWException.class, () -> reportService.viewPdfFile(secret.toString()));
  }
}
