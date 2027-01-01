package com.almis.awe.model.util.file;

import com.almis.awe.exception.AWException;
import com.almis.awe.model.dto.FileData;
import com.almis.awe.model.util.data.CompressionUtil;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * File util tests
 */
class FileUtilTest {

  private static final Duration DAY = Duration.ofDays(1);

  @Test
  void sanitizeFileName() {
    assertEquals("tutu.zip", FileUtil.sanitizeFileName("allala/../tutu.zip"));
    assertEquals("", FileUtil.sanitizeFileName(null));
  }

  @Test
  void fixUntrustedPath() {
    assertEquals(Path.of("allala", "tutu.zip").toString(), FileUtil.fixUntrustedPath("allala/..\\tutu.zip"));
    assertEquals(Path.of("allala", "tutu", "alalal", "asdaas", "epa.txt").toString(), FileUtil.fixUntrustedPath("allala/../tutu\\../../", "/alalal\\../asdaas/../epa.txt"));
    assertEquals("", FileUtil.fixUntrustedPath());
  }

  @Test
  void fileTokenKeepsTheFileDataWhateverItsValues() throws Exception {
    // With the former encoding these separators added fields to the file data
    FileData fileData = new FileData("a=b|basePath=x|.png", 3L, "image/png", "avatar|basePath=/etc/")
      .setBasePath("@upload/");

    assertEquals(fileData, FileUtil.stringToFileData(FileUtil.fileDataToString(fileData)));
  }

  @Test
  void onlyTheTokensSignedByTheApplicationAreAccepted() throws Exception {
    String json = "fileName=passwd|basePath=/etc/|mimeType=text/plain";
    String unsigned = Base64.getEncoder().encodeToString(CompressionUtil.compress("\"" + json + "\""));
    String signature = FileUtil.fileDataToString(new FileData("a.txt", 1L, "text/plain")).replaceFirst("^[^.]*\\.", "");

    for (String token : new String[]{null, "", unsigned, unsigned + ".", unsigned + "." + signature}) {
      assertThrows(AWException.class, () -> FileUtil.stringToFileData(token));
    }
    // The tokens stored by the server before they were signed are still read from the store
    assertEquals("/etc/", FileUtil.storedStringToFileData(unsigned).getBasePath());
  }

  @Test
  void theTokensOfAnotherSecretAreRejected() throws Exception {
    FileUtil.setTokenSecret("one", DAY);
    String token = FileUtil.fileDataToString(new FileData("a.txt", 1L, "text/plain"));
    FileUtil.setTokenSecret("two", DAY);
    assertThrows(AWException.class, () -> FileUtil.stringToFileData(token));
    FileUtil.setTokenSecret("one", DAY);
    assertEquals("a.txt", FileUtil.stringToFileData(token).getFileName());
  }

  @Test
  void anExpiredTokenIsRejectedAndItsExpirationCannotBeChanged() throws Exception {
    FileData fileData = new FileData("a.txt", 1L, "text/plain");
    FileUtil.setTokenSecret("one", Duration.ZERO);
    String expired = FileUtil.fileDataToString(fileData);
    FileUtil.setTokenSecret("one", DAY);
    String[] parts = expired.split("\\.");
    String extended = parts[0] + "." + Instant.now().plus(DAY).getEpochSecond() + "." + parts[2];

    assertEquals("The file token has expired",
      assertThrows(AWException.class, () -> FileUtil.stringToFileData(expired)).getMessage());
    assertThrows(AWException.class, () -> FileUtil.stringToFileData(extended));
    // The server reads the tokens it stored whenever they were issued
    assertEquals(fileData, FileUtil.storedStringToFileData(expired));
  }
}
