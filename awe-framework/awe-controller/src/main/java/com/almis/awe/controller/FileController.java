package com.almis.awe.controller;

import com.almis.awe.config.ServiceConfig;
import com.almis.awe.exception.AWEUnauthorizedException;
import com.almis.awe.exception.AWException;
import com.almis.awe.model.dto.FileData;
import com.almis.awe.model.dto.ServiceData;
import com.almis.awe.model.util.file.FileUtil;
import com.almis.awe.security.authorization.TargetKind;
import com.almis.awe.security.authorization.TargetLaunchAuthorizer;
import com.almis.awe.security.authorization.TargetLaunchAuthorizerChain;
import com.almis.awe.service.EncodeService;
import com.almis.awe.service.FileService;
import com.almis.awe.service.MaintainService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.node.ObjectNode;

import java.util.Objects;

/**
 * Manage template request
 */
@RestController
@RequestMapping("/file")
@Slf4j
public class FileController extends ServiceConfig {

  // Autowired services
  private final FileService fileService;
  private final MaintainService maintainService;
  private final EncodeService encodeService;
  private final TargetLaunchAuthorizer targetLaunchAuthorizer;

  // Service of the log viewer: its permission is the one the text and stream files need
  private static final String LOG_VIEWER_SERVICE = "getLogFile";

  // Service of the delete-file action: its permission is the one the delete endpoint needs
  private static final String DELETE_FILE_SERVICE = "deleteFile";

  /**
   * Autowired constructor
   *
   * @param fileService            File service
   * @param maintainService        Maintain service
   * @param encodeService          Encode service
   * @param targetLaunchAuthorizer Authorizer of the targets launched by a client
   */
  public FileController(FileService fileService, MaintainService maintainService, EncodeService encodeService,
                        TargetLaunchAuthorizerChain targetLaunchAuthorizer) {
    this.fileService = fileService;
    this.maintainService = maintainService;
    this.encodeService = encodeService;
    this.targetLaunchAuthorizer = Objects.requireNonNull(targetLaunchAuthorizer,
      "targetLaunchAuthorizer is required: pass the TargetLaunchAuthorizerChain bean");
  }

  /**
   * Check that the client has the permission of the service an endpoint stands for
   *
   * @param serviceId Service
   * @throws AWException The authorizers refuse the service
   */
  private void authorize(String serviceId) throws AWException {
    if (!targetLaunchAuthorizer.authorize(serviceId, TargetKind.SERVICE)) {
      throw new AWEUnauthorizedException(getLocale(AWEUnauthorizedException.TITLE_KEY),
        getLocale(AWEUnauthorizedException.MESSAGE_KEY));
    }
  }

  /**
   * Retrieve text file
   *
   * @param parameters Parameters
   * @return File content
   * @throws AWException Error retrieving file
   */
  @PostMapping("/text")
  public ResponseEntity<String> getFileAsText(@RequestBody ObjectNode parameters) throws AWException {
    // Only the users allowed to read logs
    authorize(LOG_VIEWER_SERVICE);

    // Initialize parameters
    getRequest().setParameterList(parameters);

    // Get path and content-type
    String path = encodeService.decodeSymmetric(getRequest().getParameterAsString("path"));
    String contentType = getRequest().getParameterAsString("content-type");

    // Retrieve file
    return fileService.getTextFile(path, contentType);
  }

  /**
   * Retrieve generic file stream
   *
   * @param parameters Parameters
   * @return File content
   * @throws AWException Error retrieving file
   */
  @PostMapping("/stream")
  public ResponseEntity<FileSystemResource> getFileAsStream(@RequestBody ObjectNode parameters) throws AWException {
    // Only the users allowed to read logs
    authorize(LOG_VIEWER_SERVICE);

    // Initialize parameters
    getRequest().setParameterList(parameters);

    // Get path and content-type
    String path = encodeService.decodeSymmetric(getRequest().getParameterAsString("path"));
    String contentType = getRequest().getParameterAsString("content-type");

    // Retrieve file
    return fileService.getFileStream(path, contentType);
  }

  /**
   * Retrieve generic file stream
   *
   * @param parameters Parameters
   * @param targetId   Maintain target id
   * @return File content
   * @throws AWException Error retrieving file
   */
  @PostMapping("/stream/maintain/{targetId}")
  public ResponseEntity<FileSystemResource> getFileAsStreamPOST(@RequestBody ObjectNode parameters,
                                                                @PathVariable("targetId") String targetId) throws AWException {
    // Initialize parameters
    getRequest().setParameterList(parameters);

    // Launch maintain
    ServiceData serviceData = maintainService.launchMaintain(targetId);

    // Retrieve file
    return fileService.getFileStream((FileData) serviceData.getData());
  }

  /**
   * Retrieve file for download
   *
   * @param parameters Parameters
   * @return File content
   * @throws AWException Error retrieving file
   */
  @PostMapping("/download")
  public ResponseEntity<byte[]> downloadFile(@RequestBody ObjectNode parameters) throws AWException {
    // Initialize parameters
    getRequest().setParameterList(parameters);

    // Retrieve file
    return fileService.downloadFile(FileUtil.stringToFileData(getRequest().getParameterAsString("filename")), getRequest().getParameter("d").asInt(0));
  }

  /**
   * Retrieve file for download
   *
   * @param parameters Parameters
   * @param targetId   Maintain target
   * @return File content
   * @throws AWException Error retrieving file
   */
  @PostMapping("/download/maintain/{targetId}")
  public ResponseEntity<byte[]> downloadFileMaintain(@RequestBody ObjectNode parameters,
                                                     @PathVariable("targetId") String targetId) throws AWException {
    // Initialize parameters
    getRequest().setTargetAction(targetId);
    getRequest().setParameterList(parameters);

    // Launch maintain
    ServiceData serviceData = maintainService.launchMaintain(targetId);

    // Retrieve file
    return fileService.downloadFile((FileData) serviceData.getData(), getRequest().getParameter("d").asInt(0));
  }

  /**
   * Retrieve file for download
   *
   * @param parameters Parameters
   * @return File content
   * @throws AWException Error retrieving file
   */
  @PostMapping("/delete")
  public ServiceData deleteFile(@RequestBody ObjectNode parameters) throws AWException {
    authorize(DELETE_FILE_SERVICE);

    // Initialize parameters
    getRequest().setParameterList(parameters);

    // Get path and content-type
    String fileName = getRequest().getParameterAsString("filename");

    // Retrieve file
    return fileService.deleteFile(FileUtil.stringToFileData(fileName));
  }

  /**
   * Handle error
   *
   * @param exc Exception to handle
   */
  @ExceptionHandler(AWException.class)
  @ResponseStatus(HttpStatus.UNAUTHORIZED)
  public void handleAWException(AWException exc) {
    log.error(exc.getTitle() + "\n" + exc.getMessage(), exc);
  }
}
