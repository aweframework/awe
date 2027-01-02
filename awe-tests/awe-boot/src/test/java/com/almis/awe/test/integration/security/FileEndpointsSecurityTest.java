package com.almis.awe.test.integration.security;

import com.almis.awe.config.BaseConfigProperties;
import com.almis.awe.config.SecurityConfigProperties;
import com.almis.awe.exception.AWEUnauthorizedException;
import com.almis.awe.model.component.AweElements;
import com.almis.awe.model.dto.FileData;
import com.almis.awe.model.util.data.StringUtil;
import com.almis.awe.model.util.file.FileUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The file endpoints need an authenticated user and a file token of the server, and the file manager its permissions.
 * The authorization mode of this application is off
 */
@Tag("integration")
@DisplayName("File endpoints security tests")
class FileEndpointsSecurityTest extends ScreenAccessSupport {

  @Autowired
  private SecurityConfigProperties securityConfigProperties;

  @Autowired
  private BaseConfigProperties baseConfigProperties;

  @Autowired
  private AweElements elements;

  private static RequestPostProcessor userWith(String... authorities) {
    return user("test").authorities(AuthorityUtils.createAuthorityList(authorities));
  }

  private String token(Path file) throws Exception {
    return FileUtil.fileDataToString(new FileData(file.getFileName().toString(), Files.size(file), "text/plain")
      .setBasePath(file.getParent().toString()));
  }

  @ParameterizedTest
  @ValueSource(strings = {"/file/text", "/file/stream", "/file/download", "/file/delete", "/file/stream/maintain/CleanUpSequence",
    "/file/download/maintain/CleanUpSequence", "/action/file-info", "/action/delete-file", "/action/get-file"})
  void anonymousRequestsAreRefused(String endpoint, @TempDir Path folder) throws Exception {
    Path file = Files.writeString(folder.resolve("a.txt"), "content");

    mockMvc.perform(post(endpoint).with(anonymous()).with(csrf())
        .contentType(MediaType.APPLICATION_JSON).content("{\"filename\":\"" + token(file) + "\"}"))
      .andExpect(status().isUnauthorized());
    assertThat(file).hasContent("content");
  }

  @Test
  void anonymousUploadIsRefused() throws Exception {
    mockMvc.perform(multipart("/file/upload").file(new MockMultipartFile("file", "a.txt", "text/plain", new byte[]{1}))
        .with(anonymous()).with(csrf()).param("address", "{}").param("destination", "").param("u", "1")
        .header("Authorization", "any"))
      .andExpect(status().isUnauthorized());
  }

  @Test
  void onlyAFileOfTheServerIsDownloaded(@TempDir Path folder) throws Exception {
    String token = token(Files.writeString(folder.resolve("a.txt"), "content"));
    String unsigned = token.substring(0, token.indexOf('.'));

    assertThat(mockMvc.perform(post("/file/download").with(userWith("ROLE_general")).with(csrf())
        .contentType(MediaType.APPLICATION_JSON).content("{\"d\":0,\"filename\":\"" + token + "\"}"))
      .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).isEqualTo("content");
    mockMvc.perform(post("/file/download").with(userWith("ROLE_general")).with(csrf())
        .contentType(MediaType.APPLICATION_JSON).content("{\"d\":0,\"filename\":\"" + unsigned + "\"}"))
      .andExpect(status().isUnauthorized());

    // Every node of the application signs with its master key
    FileUtil.setTokenSecret(securityConfigProperties.getMasterKey(), securityConfigProperties.getFileTokenExpiration());
    assertThat(FileUtil.stringToFileData(token).getFileName()).isEqualTo("a.txt");
  }

  @ParameterizedTest
  @ValueSource(strings = {"/file/stream/maintain/view-pdf-report", "/file/download/maintain/view-pdf-report"})
  void onlyTheReportsAreViewed(String endpoint, @TempDir Path folder) throws Exception {
    Path file = Files.writeString(folder.resolve("secret.txt"), "secret");

    assertThat(mockMvc.perform(post(endpoint).with(userWith("ROLE_general")).with(csrf())
        .contentType(MediaType.APPLICATION_JSON).content(objectMapper.createObjectNode().put("d", 0).put("filePath", file.toString()).toString()))
      .andExpect(status().isUnauthorized()).andReturn().getResponse().getContentAsString()).doesNotContain("secret");
  }

  @Test
  void aReportIsViewed() throws Exception {
    BaseConfigProperties.Paths paths = baseConfigProperties.getPaths();
    Path folder = Files.createDirectories(Path.of(StringUtil.getAbsolutePath(paths.getReports(), paths.getBase())));
    Path report = Files.writeString(folder.resolve("file-endpoints-security-test.pdf"), "report");
    try {
      mockMvc.perform(post("/file/stream/maintain/view-pdf-report").with(userWith("ROLE_general")).with(csrf())
          .contentType(MediaType.APPLICATION_JSON).content(objectMapper.createObjectNode().put("filePath", report.toAbsolutePath().toString()).toString()))
        .andExpect(status().isOk());
    } finally {
      Files.delete(report);
    }
  }

  @Test
  void theFileManagerNeedsItsPermission() throws Exception {
    String list = "{\"action\":\"list\",\"path\":\"/\"}";
    mockMvc.perform(post("/fm/list").with(userWith("ROLE_general")).with(csrf())
      .contentType(MediaType.APPLICATION_JSON).content(list)).andExpect(status().isForbidden());
    mockMvc.perform(post("/fm/list").with(userWith("ROLE_general", "PERM_file-manager.read")).with(csrf())
      .contentType(MediaType.APPLICATION_JSON).content(list)).andExpect(status().isOk());
  }

  @Test
  void onlyTheRemoteSchedulerReportsAFinishedTask() throws Exception {
    String refusal = elements.getLocaleWithLanguage(AWEUnauthorizedException.MESSAGE_KEY, elements.getLanguage());
    String report = "{\"task\":{\"taskId\":1,\"reportType\":0},\"taskExecution\":{\"taskId\":1}}";

    assertThat(launch("reportSchedulerTaskFinished", report, "PERM_scheduler.read")).contains(refusal);
    assertThat(launch("reportSchedulerTaskFinished", report, "PERM_scheduler.execute"))
      .contains("\"ok\"").doesNotContain("\"error\"");
    assertThat(launch("SchTskEmaRep", "{}", "PERM_scheduler.execute")).contains(refusal);
  }

  private String launch(String target, String content, String permission) throws Exception {
    return mockMvc.perform(post("/action/maintain/" + target).with(userWith(permission)).with(csrf())
      .contentType(MediaType.APPLICATION_JSON).content(content)).andReturn().getResponse().getContentAsString();
  }
}
