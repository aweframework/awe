package com.almis.awe.service;

import com.almis.awe.config.BaseConfigProperties;
import com.almis.awe.config.ServiceConfig;
import com.almis.awe.exception.AWException;
import com.almis.awe.model.dto.FileData;
import com.almis.awe.model.dto.ServiceData;
import com.almis.awe.model.type.AnswerType;
import com.almis.awe.model.type.PrintActionType;
import com.almis.awe.model.util.data.StringUtil;
import com.almis.awe.model.util.file.FileUtil;
import com.almis.awe.service.report.ReportGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * QueryService Class
 * <p>
 * AWE Data Engine
 * Provides generate function to get application data
 * </p>
 *
 * @author Pablo GARCIA
 */
@Slf4j
public class ReportService extends ServiceConfig {

  // Constants
  private static final String ERROR_TITLE_VIEWING_PDF_FILE = "ERROR_TITLE_VIEWING_PDF_FILE";

  // Autowired services
  private final MaintainService maintainService;
  private final MenuService menuService;
  private final ReportGenerator reportGenerator;
  private final BaseConfigProperties baseConfigProperties;

  /**
   * Autowired constructor
   *
   * @param maintainService Maintain service
   * @param menuService     menu service
   * @param reportGenerator report generator
   * @param baseConfigProperties Base configuration properties
   */
  public ReportService(MaintainService maintainService, MenuService menuService, ReportGenerator reportGenerator,
                       BaseConfigProperties baseConfigProperties) {
    this.maintainService = maintainService;
    this.menuService = menuService;
    this.reportGenerator = reportGenerator;
    this.baseConfigProperties = baseConfigProperties;
  }

  /**
   * Print current screen
   *
   * @param screenName  Screen name
   * @param printAction Print action
   * @return Screen print status
   * @throws AWException Error generating reports
   */
  public ServiceData printScreen(String screenName, String printAction) throws AWException {
    // Generate the files and explicit report parameters
    ReportGenerator.GeneratedScreenReportContext reportContext = reportGenerator.generateScreenReportContext(menuService.getScreen(screenName));

    // Launch the print action
    ServiceData result;
    if (PrintActionType.valueOf(printAction) == PrintActionType.MAIL) {
      // Server-only: a client would choose the files of the server it attaches
      result = maintainService.launchPrivateMaintain("SndRep", reportContext.parameters());
    } else {
      result = reportGenerator.downloadScreenReportFiles(reportContext.reportFiles());
    }

    // Tell the user when some grid was cut at the print limit, instead of the success message
    if (reportContext.printLimitNotice() != null) {
      result.setType(AnswerType.INFO).setMessage(reportContext.printLimitNotice());
    }
    return result;
  }

  /**
   * Retrieve a report file to view it. The path comes from the client, so only the files of the reports and historic
   * reports folders can be read
   *
   * @param filePath absolute file path
   * @return Pdf file as FileData
   * @throws AWException The file is not in the folders of the reports
   */
  public ServiceData viewPdfFile(String filePath) throws AWException {
    ServiceData serviceData = new ServiceData();
    Path path = Path.of(filePath).toAbsolutePath().normalize();
    Resource resource = new FileSystemResource(path);
    try {
      if (!isReport(path)) {
        log.warn("Report request rejected: the path is not under a reports folder");
        throw new AWException(this.getLocale(ERROR_TITLE_VIEWING_PDF_FILE));
      }
      FileData fileData = null;
      if (resource.exists()) {
        File pdfFile = resource.getFile();
        fileData = new FileData(pdfFile.getName(),
          resource.contentLength(),
          "application/pdf")
          .setBasePath(pdfFile.getParent());
      }
      serviceData.setData(fileData);
    } catch (IOException exc) {
      log.error(this.getLocale(ERROR_TITLE_VIEWING_PDF_FILE), exc);
      throw new AWException(this.getLocale(ERROR_TITLE_VIEWING_PDF_FILE), exc);
    }
    return serviceData;
  }

  private boolean isReport(Path path) throws IOException {
    BaseConfigProperties.Paths paths = baseConfigProperties.getPaths();
    for (String folder : List.of(paths.getReports(), paths.getReportsHistoric())) {
      if (FileUtil.isWithin(path, Path.of(StringUtil.getAbsolutePath(folder, paths.getBase())).toAbsolutePath().normalize())) {
        return true;
      }
    }
    return false;
  }
}
