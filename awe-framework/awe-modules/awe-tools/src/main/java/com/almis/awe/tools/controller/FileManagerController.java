package com.almis.awe.tools.controller;

import com.almis.awe.exception.AWException;
import com.almis.awe.security.authorization.PermissionTargetAuthorizer;
import com.almis.awe.tools.filemanager.enums.FileModeEnum;
import com.almis.awe.tools.service.FileManagerService;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.fileupload2.jakarta.servlet6.JakartaServletFileUpload;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.io.*;
import java.nio.file.Files;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Controller for File Manager
 *
 * @author jbellon
 */
@Controller
@RequestMapping("/fm")
@Slf4j
public class FileManagerController {

  // Autowired services
  private final FileManagerService service;
  private final ServletContext context;
  private final ObjectMapper mapper;
  private final PermissionTargetAuthorizer permissionAuthorizer;

  // Permissions of the file manager and the operations that only read
  private static final String READ_PERMISSION = "file-manager.read";
  private static final String UPDATE_PERMISSION = "file-manager.update";
  private static final Set<String> READ_OPERATIONS = Set.of(FileModeEnum.LIST.name(), FileModeEnum.GETCONTENT.name());

  /**
   * Autowired constructor
   *
   * @param service File manager service
   * @param context Servlet context
   * @param mapper  Object Mapper
   * @param permissionAuthorizer Authorizer of the permissions of the file manager
   */
  public FileManagerController(FileManagerService service, ServletContext context, ObjectMapper mapper,
                               PermissionTargetAuthorizer permissionAuthorizer) {
    this.service = service;
    this.context = context;
    this.mapper = mapper;
    this.permissionAuthorizer = permissionAuthorizer;
  }

  /**
   * Check that the user has a permission of the file manager. It gives access to the files of the server, so it is
   * refused in every authorization mode (also warn and off). The security filters answer 403 and audit the refusal
   *
   * @param permission Permission
   */
  private void authorize(String permission) {
    if (!permissionAuthorizer.hasPermissions(permission)) {
      throw new AccessDeniedException("The file manager requires " + permission);
    }
  }

  /**
   * Handler for home page
   *
   * @param response Response
   * @param request  Request
   * @param session  Session
   * @return Index page
   */
  @GetMapping("/home")
  public String home(HttpServletResponse response, HttpServletRequest request, HttpSession session) {
    authorize(READ_PERMISSION);
    return "fileManager";
  }

  /**
   * Get method
   *
   * @param request  HttpServletRequest
   * @param response HttpServletResponse
   * @throws IOException IO exception
   * @throws AWException AWE exception
   */
  @GetMapping("/{actionId}")
  public void doGet(@PathVariable String actionId, HttpServletRequest request, HttpServletResponse response) throws IOException, AWException {
    authorize(READ_PERMISSION);

    File file;

    // File action
    FileModeEnum mode = FileModeEnum.valueOf(request.getParameter("action").toUpperCase());
    switch (mode) {
      case DOWNLOAD:
        String preview = request.getParameter("preview");
        String path = request.getParameter("path");
        file = service.downloadFile(path, preview);
        break;
      case DOWNLOADMULTIPLE:
        String[] toFilename = request.getParameterValues("toFilename");
        String[] items = request.getParameterValues("items[]");
        file = service.downloadAsZipFile(toFilename, items);
        break;
      default:
        throw new AWException("Not implemented");
    }

    if (!file.isFile()) {
      // if not a file, it is a folder, show this error.
      response.sendError(HttpServletResponse.SC_NOT_FOUND, "Resource Not Found");
      return;
    }

    response.setHeader("Content-Type", context.getMimeType(file.getName()));
    response.setHeader("Content-Length", String.valueOf(file.length()));
    response.setHeader("Content-Disposition", "inline; filename=\"" + file.getName() + "\"");

    try (FileInputStream input = new FileInputStream(file);
         BufferedOutputStream output = new BufferedOutputStream(response.getOutputStream())) {

      byte[] buffer = new byte[8192];
      for (int length; (length = input.read(buffer)) > 0; ) {
        output.write(buffer, 0, length);
      }
    } catch (Exception ex) {
      log.error("Error opening resources", ex);
    } finally {
      // Clean temp zip files
      if (mode.equals(FileModeEnum.DOWNLOADMULTIPLE)) {
        try {
          // The zip has its own folder
          Files.deleteIfExists(file.toPath());
          Files.deleteIfExists(file.toPath().getParent());
        } catch (IOException ex) {
          log.error("Error deleting temporal zip", ex);
        }
      }
    }
  }

  /**
   * POST method
   *
   * @param request  HttpServletRequest
   * @param response HttpServletResponse
   * @throws IOException IO exception
   */
  @PostMapping("/{actionId}")
  public void doPost(@PathVariable String actionId, HttpServletRequest request, HttpServletResponse response) throws IOException {
    log.debug("doPost");
    ObjectNode params = requestParamsToJSON(request);
    String operation = params.path("action").asString("").toUpperCase(Locale.ROOT);
    authorize(READ_OPERATIONS.contains(operation) ? READ_PERMISSION : UPDATE_PERMISSION);

    JsonNode responseNode = null;
    try {
      responseNode = service.fileOperation(params);
    } catch (Exception exc) {
      log.error("Error handling post request {}", actionId, exc);
      try {
        responseNode = service.error(exc);
      } catch (Exception ex) {
        response.sendError(HttpStatus.INTERNAL_SERVER_ERROR.value(), ex.getMessage());
      }
    }

    writeResponse(response, responseNode);
  }

  /**
   * POST upload method
   *
   * @param files    Upload files
   * @param request  HttpServletRequest
   * @param response HttpServletResponse
   * @throws IOException Error uploading
   */
  @PostMapping("/uploadUrl")
  public void doUploadPost(@RequestParam("files") List<MultipartFile> files, HttpServletRequest request, HttpServletResponse response) throws IOException {
    log.debug("doUploadPost");
    authorize(UPDATE_PERMISSION);

    JsonNode responseNode = null;
    try {
      // if request contains multipart-form-data
      if (JakartaServletFileUpload.isMultipartContent(request)) {
        String destination = request.getParameter("destination");
        responseNode = service.uploadFile(destination, files);
      }
    } catch (Exception exc) {
      log.error("Error handling post request", exc);
      try {
        responseNode = service.error(exc);
      } catch (Exception ex) {
        response.sendError(HttpStatus.INTERNAL_SERVER_ERROR.value(), ex.getMessage());
      }
    }

    writeResponse(response, responseNode);
  }

  /**
   * Get parameters of request body as Json
   *
   * @param request Request
   * @return Parameters
   */
  private ObjectNode requestParamsToJSON(ServletRequest request) {
    ObjectNode paramJson = JsonNodeFactory.instance.objectNode();

    StringBuilder jb = new StringBuilder();
    String line;
    try {
      BufferedReader reader = request.getReader();
      while ((line = reader.readLine()) != null) {
        jb.append(line);
      }
      paramJson = (ObjectNode) mapper.readTree(jb.toString());

    } catch (Exception ex) {
      log.error("Error getting request parameters", ex);
    }
    return paramJson;
  }

  /**
   * Writes a JsonNode in the output
   *
   * @param response Response
   * @param node     Node
   * @throws IOException Error writing output
   */
  private void writeResponse(HttpServletResponse response, JsonNode node) throws IOException {
    response.setContentType("application/json");
    PrintWriter out = response.getWriter();
    out.print(node);
    out.flush();
  }
}
