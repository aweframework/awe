package com.almis.awe.tools.controller;

import com.almis.awe.security.authorization.PermissionTargetAuthorizer;
import com.almis.awe.tools.service.FileManagerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.JsonNodeFactory;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Permissions of the file manager: reading needs file-manager.read and anything else file-manager.update
 */
@ExtendWith(MockitoExtension.class)
class FileManagerControllerTest {

  @Mock private FileManagerService service;
  @Mock private PermissionTargetAuthorizer authorizer;

  private final MockHttpServletRequest request = new MockHttpServletRequest();
  private final MockHttpServletResponse response = new MockHttpServletResponse();
  private FileManagerController controller;

  @BeforeEach
  void setUp() {
    controller = new FileManagerController(service, null, JsonMapper.shared(), authorizer);
  }

  private void post(String action) throws Exception {
    MockHttpServletRequest post = new MockHttpServletRequest();
    post.setContent(("{\"action\":\"" + action + "\"}").getBytes(StandardCharsets.UTF_8));
    controller.doPost("x", post, response);
  }

  @Test
  void withoutPermissionsNothingIsDone() {
    assertThrows(AccessDeniedException.class, () -> controller.home(response, request, null));
    assertThrows(AccessDeniedException.class, () -> controller.doGet("x", request, response));
    assertThrows(AccessDeniedException.class, () -> controller.doUploadPost(List.of(), request, response));
    assertThrows(AccessDeniedException.class, () -> post("list"));
    assertThrows(AccessDeniedException.class, () -> post("remove"));
    verifyNoInteractions(service);
  }

  @Test
  void aReaderOnlyReads() throws Exception {
    lenient().when(authorizer.hasPermissions("file-manager.read")).thenReturn(true);
    when(service.fileOperation(any())).thenReturn(JsonNodeFactory.instance.objectNode().put("result", "read"));

    assertThat(controller.home(response, request, null)).isEqualTo("fileManager");
    post("list");
    post("getContent");
    assertThat(response.getContentAsString()).isEqualTo("{\"result\":\"read\"}".repeat(2));
    for (String action : List.of("rename", "move", "copy", "remove", "edit", "createFolder", "changePermissions", "compress",
      "extract", "unknown", "")) {
      assertThrows(AccessDeniedException.class, () -> post(action), action);
    }
    assertThrows(AccessDeniedException.class, () -> controller.doUploadPost(List.of(), request, response));
  }

  @Test
  void anUpdaterWritesAndAnInvalidBodyIsAnUpdate() throws Exception {
    MockHttpServletRequest invalid = new MockHttpServletRequest();
    invalid.setContent("not json".getBytes(StandardCharsets.UTF_8));
    assertThrows(AccessDeniedException.class, () -> controller.doPost("x", invalid, response));

    when(authorizer.hasPermissions("file-manager.update")).thenReturn(true);
    when(service.fileOperation(any())).thenReturn(JsonNodeFactory.instance.objectNode().put("result", "done"));
    when(service.uploadFile(any(), any())).thenReturn(JsonNodeFactory.instance.objectNode().put("result", "stored"));

    post("remove");
    request.setMethod("POST");
    request.setContentType("multipart/form-data");
    controller.doUploadPost(List.of(), request, response);
    assertThat(response.getContentAsString()).isEqualTo("{\"result\":\"done\"}{\"result\":\"stored\"}");
  }
}
