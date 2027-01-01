package com.almis.awe.service.report;

import com.almis.ade.api.ADE;
import com.almis.ade.api.bean.input.PrintBean;
import com.almis.ade.api.fluid.engine.generic.TemplateExporterBuilder;
import com.almis.awe.config.BaseConfigProperties;
import com.almis.awe.config.ServiceConfig;
import com.almis.awe.exception.AWException;
import com.almis.awe.model.constant.AweConstants;
import com.almis.awe.model.dto.FileData;
import com.almis.awe.model.dto.ServiceData;
import com.almis.awe.model.entities.Element;
import com.almis.awe.model.entities.actions.ClientAction;
import com.almis.awe.model.entities.screen.Screen;
import com.almis.awe.model.type.OutputFormatType;
import com.almis.awe.model.util.data.DateUtil;
import com.almis.awe.model.util.data.StringUtil;
import com.almis.awe.model.util.file.FileUtil;
import com.almis.awe.service.observation.ExecutionObserver;
import lombok.extern.slf4j.Slf4j;
import net.sf.jasperreports.engine.JREmptyDataSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import tools.jackson.databind.node.ObjectNode;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Generate the component controllers of the screen
 */
@Slf4j
public class ReportGenerator extends ServiceConfig {

  private static final String OTHER_FORMAT = "other";

  // Path of the file generated in each format, for the email of the report
  private static final List<String> REPORT_FILE_PARAMETERS = List.of("PdfNam", "XlsNam", "CsvNam", "DocNam", "TxtNam");

  // Autowired services
  private final ReportDesigner designer;
  private final ADE adeAPI;
  private final BaseConfigProperties baseConfigProperties;

  // Observer of the exports (metrics, traces...). Optional: without one the report is just generated
  private ExecutionObserver executionObserver = ExecutionObserver.NONE;

  /**
   * Autowired constructor
   *
   * @param reportDesigner       Report designer
   * @param adeAPI               ADE API
   * @param baseConfigProperties Base config properties
   */
  public ReportGenerator(ReportDesigner reportDesigner, ADE adeAPI, BaseConfigProperties baseConfigProperties) {
    this.designer = reportDesigner;
    this.adeAPI = adeAPI;
    this.baseConfigProperties = baseConfigProperties;
  }

  /**
   * Set the observer of the exports
   *
   * @param executionObserver Execution observer (optional, defined by the application when it needs one)
   */
  @Autowired(required = false)
  public void setExecutionObserver(ExecutionObserver executionObserver) {
    this.executionObserver = executionObserver == null ? ExecutionObserver.NONE : executionObserver;
  }

  /**
   * Output format as a low-cardinality tag: the lower-case name of a known format, {@value #OTHER_FORMAT} otherwise
   */
  private static String formatTag(String format) {
    return Arrays.stream(OutputFormatType.values())
      .map(type -> type.name().toLowerCase(Locale.ROOT))
      .filter(name -> name.equalsIgnoreCase(format))
      .findFirst()
      .orElse(OTHER_FORMAT);
  }

  /**
   * Files and parameters of a generated screen report
   *
   * @param reportFiles      Generated files
   * @param parameters       Report parameters
   * @param printLimitNotice Message for the user when some grid was cut at the print limit, null otherwise
   */
  public record GeneratedScreenReportContext(List<FileData> reportFiles, ObjectNode parameters, String printLimitNotice) {
    public GeneratedScreenReportContext(List<FileData> reportFiles, ObjectNode parameters) {
      this(reportFiles, parameters, null);
    }
  }

  /**
   * Generate a report and return client actions to download it
   *
   * @param screen Screen to generate
   * @return List of file data
   * @throws AWException Error generating report
   */
  public List<FileData> generateScreenReportFiles(Screen screen) throws AWException {
    return generateScreenReportContext(screen).reportFiles();
  }

  /**
   * Generate report files and explicit report parameters for downstream operations.
   *
   * @param screen Screen to generate
   * @return Generated files and parameters
   * @throws AWException Error generating report
   */
  public GeneratedScreenReportContext generateScreenReportContext(Screen screen) throws AWException {
    // Get screen parameters
    ObjectNode parameters = getMutableRequestParameters();

    // Only the files generated here are attached to the email. A missing parameter would be read from the request again
    REPORT_FILE_PARAMETERS.forEach(parameters::putNull);

    // Retrieve print formats
    List<String> printFormats = StringUtil.asList(parameters.get(AweConstants.PRINT_FORMATS));

    // Generate report structure
    List<Element> reportStructure = getReportStructure(screen, parameters);

    // Get currentDate
    String currentDate = DateUtil.dat2WebTimestamp(new Date());

    // Generate file name
    String screenTitle = getLocale(screen.getLabel());
    String fileName = StringUtil.fixFileName(screenTitle + "_" + currentDate);

    // Set report parameters in explicit parameter snapshot
    putRequestParameter(parameters, "ScrTit", screenTitle);
    putRequestParameter(parameters, "ScrTitFil", fileName);

    // Spreadsheet outputs get their own design only when some column is printable on spreadsheets only
    boolean spreadsheetDesignRequired = designer.needsSpreadsheetDesign(reportStructure, parameters);

    // Generate the requested formats, sharing the report design between formats with the same profile
    String basePath = StringUtil.getAbsolutePath(baseConfigProperties.getPaths().getReports(), baseConfigProperties.getPaths().getBase());
    Map<Boolean, TemplateExporterBuilder> buildersByProfile = new HashMap<>();
    Map<String, Integer> printCuts = new LinkedHashMap<>();
    List<FileData> reportFiles = new ArrayList<>();
    for (String format : printFormats) {
      boolean spreadsheetProfile = spreadsheetDesignRequired && ReportDesigner.isSpreadsheetFormat(format);
      TemplateExporterBuilder builderService = buildersByProfile.get(spreadsheetProfile);
      if (builderService == null) {
        ReportDesigner.ReportDesign design = designer.designReport(reportStructure, parameters, spreadsheetProfile);
        design.printCuts().forEach(cut -> printCuts.putIfAbsent(cut.grid(), cut.rows()));
        builderService = buildReport(design.printBean(), fileName);
        buildersByProfile.put(spreadsheetProfile, builderService);
      }
      TemplateExporterBuilder formatBuilder = builderService;
      reportFiles.add(executionObserver.observe(ExecutionObserver.ExecutionType.EXPORT, screen.getId(),
        Map.of("format", formatTag(format)), () -> generateReportFormat(formatBuilder, format, fileName, basePath, parameters)));
    }

    mergePropagatedRequestParameters(parameters);
    return new GeneratedScreenReportContext(reportFiles, parameters.deepCopy(), getPrintLimitNotice(printCuts));
  }

  /**
   * Message for the user when some grid was cut at the print limit: each grid once, though it is designed for every
   * output profile
   *
   * @param printCuts Rows printed by grid label
   * @return Message, null when no grid was cut
   */
  private String getPrintLimitNotice(Map<String, Integer> printCuts) {
    if (printCuts.isEmpty()) {
      return null;
    }
    return printCuts.entrySet().stream()
      .map(cut -> getLocale("PRINT_ROWS_LIMIT_NOTICE", String.valueOf(cut.getValue()), cut.getKey()))
      .collect(Collectors.joining(" "));
  }

  /**
   * Generate a report and return client actions to download it
   *
   * @param reportFiles Report files to download
   * @return Service data with the actions to download the generated reports
   * @throws AWException Error generating report
   */
  public ServiceData downloadScreenReportFiles(List<FileData> reportFiles) throws AWException {
    ServiceData serviceData = new ServiceData();
    for (FileData reportFile : reportFiles) {
      serviceData.addClientAction(new ClientAction("get-file").addParameter("filename", FileUtil.fileDataToString(reportFile)));
    }

    return serviceData;
  }

  /**
   * Retrieve the report structure of a screen
   *
   * @param screen     Screen to design
   * @param parameters Screen parameters
   * @return Report structure
   */
  private List<Element> getReportStructure(Screen screen, ObjectNode parameters) {
    return screen.getReportStructure(new ArrayList<>(), null, parameters, baseConfigProperties.getComponent().getDataSuffix());
  }

  /**
   * Build report
   *
   * @param printBean Print bean
   * @return Report exporter
   * @throws AWException Error building report
   */
  private TemplateExporterBuilder buildReport(PrintBean printBean, String fileName) throws AWException {
    try {
      // Generate file
      return adeAPI
              .printBean()
              .withJasper()
              .buildAndExport(printBean)
              .withName(fileName)
              .withPath(StringUtil.getAbsolutePath(baseConfigProperties.getPaths().getReports(), baseConfigProperties.getPaths().getBase()))
              .withDataSource(new JREmptyDataSource());
    } catch (Exception exc) {
      throw new AWException(getLocale("ERROR_TITLE_GENERATING_DOCUMENT_DATA"),
              getLocale("ERROR_MESSAGE_GENERATING_DOCUMENT_DATA"), exc);
    }
  }

  /**
   * Generate report format (Async)
   *
   * @param builderService template export builder
   * @param format         format
   * @param fileName       file name
   * @param basePath       base path
   * @return future with generate report action
   */
  public FileData generateReportFormat(TemplateExporterBuilder builderService, String format, String fileName, String basePath, ObjectNode parameters) {
    String mimeType = MediaType.APPLICATION_PDF_VALUE;
    String fullFileName = fileName;

    try {
      switch (OutputFormatType.valueOf(format.toUpperCase())) {
        case XLSX:
          builderService.toXlsx();
          mimeType = AweConstants.APPLICATION_EXCEL;
          fullFileName += ".xlsx";
          putRequestParameter(parameters, "XlsNam", Path.of(basePath, fullFileName).toString());
          break;
        case CSV:
          builderService.toCsv();
          mimeType = AweConstants.APPLICATION_EXCEL;
          fullFileName += ".csv";
          putRequestParameter(parameters, "CsvNam", Path.of(basePath, fullFileName).toString());
          break;
        case DOCX:
          builderService.toDocx();
          mimeType = AweConstants.APPLICATION_WORD;
          fullFileName += ".docx";
          putRequestParameter(parameters, "DocNam", Path.of(basePath, fullFileName).toString());
          break;
        case TEXT:
          builderService.toText();
          mimeType = MediaType.TEXT_PLAIN_VALUE;
          fullFileName += ".txt";
          putRequestParameter(parameters, "TxtNam", Path.of(basePath, fullFileName).toString());
          break;
        case PDF:
        default:
          builderService.toPDF();
          mimeType = MediaType.APPLICATION_PDF_VALUE;
          fullFileName += ".pdf";
          putRequestParameter(parameters, "PdfNam", Path.of(basePath, fullFileName).toString());
          break;
      }
    } catch (Exception exc) {
      log.error("Error generating report file ({}): {}{}", format, basePath, fullFileName, exc);
    }

    // Generate file data
    File reportFile = new File(basePath + fullFileName);
    FileData fileData = new FileData(fullFileName, reportFile.length(), mimeType);
    storeHistoricReport(reportFile);
    fileData.setBasePath(basePath);

    // Log report
    log.debug("Report file ({}) generated: {}{}", mimeType, basePath, fullFileName);

    // Generate client action with file data
    return fileData;
  }

  /**
   * Store historic report in historic report path
   *
   * @param reportFile Report to store
   */
  private void storeHistoricReport(File reportFile) {
    // Retrieve file date and database
    Date reportDate = new Date(reportFile.lastModified());
    String database = getSessionDatabase();
    String reportDateFormatted = DateUtil.dat2SqlDateString(reportDate);

    // Generate historic directory
    File historicPath = Path.of(StringUtil.getAbsolutePath(baseConfigProperties.getPaths().getReportsHistoric(), baseConfigProperties.getPaths().getBase()), reportDateFormatted, Optional.ofNullable(database).orElse("")).toFile();
    try {
      Files.createDirectories(historicPath.toPath());
      Files.copy(reportFile.toPath(), Path.of(historicPath.getAbsolutePath(), reportFile.getName()));
    } catch (IOException exc) {
      // Log report
      log.error("Historic report file ({}) NOT generated on {}", reportFile.getAbsolutePath(), historicPath.getAbsolutePath(), exc);
    }
  }

  /**
   * Retrieve session database (safely)
   *
   * @return Session database
   */
  private String getSessionDatabase() {
    try {
      return getSession().getParameter(String.class, AweConstants.SESSION_DATABASE);
    } catch (Exception exc) {
      return "";
    }
  }
}
