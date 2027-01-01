package com.almis.awe.test.integration.database;

import com.almis.awe.model.util.file.FileUtil;
import com.almis.awe.service.FileService;
import com.almis.awe.test.integration.AbstractSpringAppIntegrationTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.datasource.TransactionAwareDataSourceProxy;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import javax.sql.DataSource;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests for the avatar of {@code saveUserAvatar}: insert-or-update semantics for
 * {@code AweUserSettings}, one row per user (Slice 2, tasks 10-12).
 */
@Tag("integration")
@DisplayName("User settings maintain tests (avatar upsert)")
@WithMockUser(username = "test", password = "test", roles = {"ADMIN", "USER"})
@Transactional
class UserSettingsMaintainTest extends AbstractSpringAppIntegrationTest {

  @Autowired
  private DataSource dataSource;

  @Autowired
  private FileService fileService;

  private MockHttpSession session;

  @BeforeEach
  void setUp() throws Exception {
    session = new MockHttpSession();
    setSessionUser("test");
  }

  @AfterEach
  void cleanUp() throws Exception {
    deleteUserSettingsRow("test");
  }

  /**
   * When no AweUserSettings row exists for the session user, upsertUserAvatar must create
   * exactly one row with IdeUsrSet from nextIdForUserSettings, Ope from the session user, and
   * the given token.
   */
  @Test
  void testUpsertUserAvatarInsertsRowWhenAbsent() throws Exception {
    String token = stageAvatar("user-settings-avatar.png");

    saveUserAvatar(token);

    assertEquals(1, countUserSettingsRows("test"));
    assertEquals(token, getAvatarImage("test"));
  }

  /**
   * When a row already exists for the session user, upsertUserAvatar must update AvatarImage on
   * the existing row rather than inserting a duplicate.
   */
  @Test
  void testUpsertUserAvatarUpdatesExistingRow() throws Exception {
    String firstToken = stageAvatar("user-settings-first.png");
    String secondToken = stageAvatar("user-settings-second.png");

    saveUserAvatar(firstToken);
    saveUserAvatar(secondToken);

    assertEquals(1, countUserSettingsRows("test"));
    assertEquals(secondToken, getAvatarImage("test"));
  }

  /**
   * Upload an image to the avatar folder
   *
   * @return Token of the file
   */
  private String stageAvatar(String fileName) throws Exception {
    ByteArrayOutputStream image = new ByteArrayOutputStream();
    ImageIO.write(new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "png", image);
    return FileUtil.fileDataToString(fileService.uploadFile(
      new MockMultipartFile("file", fileName, "image/png", image.toByteArray()), "avatar"));
  }

  private void saveUserAvatar(String avatarToken) throws Exception {
    mockMvc.perform(post("/action/maintain/saveUserAvatar")
        .with(csrf())
        .session(session)
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"CrtAvatar\":\"" + avatarToken + "\"}")
        .accept(MediaType.APPLICATION_JSON))
      .andExpect(status().isOk());
  }

  /**
   * The token of a client is only stored by saveUserAvatar, which checks it
   */
  @Test
  void aClientCannotStoreATokenWithoutChecks() throws Exception {
    mockMvc.perform(post("/action/maintain/upsertUserAvatar")
      .with(csrf())
      .session(session)
      .contentType(MediaType.APPLICATION_JSON)
      .content("{\"avatarToken\":\"forged\"}")
      .accept(MediaType.APPLICATION_JSON));

    assertEquals(0, countUserSettingsRows("test"));
  }

  private void setSessionUser(String user) throws Exception {
    MvcResult mvcResult = mockMvc.perform(post("/session/set/user")
        .with(csrf())
        .param("value", user)
        .session(session))
      .andReturn();
    mvcResult.getResponse().getContentAsString();
  }

  private int countUserSettingsRows(String user) throws Exception {
    try (Connection connection = new TransactionAwareDataSourceProxy(dataSource).getConnection();
         PreparedStatement statement = connection.prepareStatement(
           "SELECT COUNT(*) FROM AweUserSettings WHERE Ope = ?")) {
      statement.setString(1, user);
      try (ResultSet resultSet = statement.executeQuery()) {
        resultSet.next();
        return resultSet.getInt(1);
      }
    }
  }

  private String getAvatarImage(String user) throws Exception {
    try (Connection connection = new TransactionAwareDataSourceProxy(dataSource).getConnection();
         PreparedStatement statement = connection.prepareStatement(
           "SELECT AvatarImage FROM AweUserSettings WHERE Ope = ?")) {
      statement.setString(1, user);
      try (ResultSet resultSet = statement.executeQuery()) {
        resultSet.next();
        return resultSet.getString(1);
      }
    }
  }

  private void deleteUserSettingsRow(String user) throws Exception {
    try (Connection connection = new TransactionAwareDataSourceProxy(dataSource).getConnection();
         PreparedStatement statement = connection.prepareStatement(
           "DELETE FROM AweUserSettings WHERE Ope = ?")) {
      statement.setString(1, user);
      statement.executeUpdate();
    }
  }
}
