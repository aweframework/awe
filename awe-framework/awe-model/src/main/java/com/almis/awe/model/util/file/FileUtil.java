package com.almis.awe.model.util.file;

import com.almis.awe.exception.AWException;
import com.almis.awe.model.dto.FileData;
import com.almis.awe.model.util.data.CompressionUtil;
import com.almis.awe.model.util.data.DataListUtil;
import com.almis.awe.model.util.data.StringUtil;
import org.springframework.util.MimeType;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.core.JacksonException;

import javax.crypto.KeyGenerator;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;

/**
 * FileUtil Class
 * File Utilities for AWE
 *
 * @author Pablo GARCIA - 19/JUL/2017
 */
public class FileUtil  {

  private static final String TOKEN_ALGORITHM = "HmacSHA256";
  // Not in the Base64 alphabet
  private static final String TOKEN_SEPARATOR = ".";
  private static final String DECODING_ERROR_TITLE = "Error decoding file from string";
  // Key and time the tokens are valid, always changed together
  private static final AtomicReference<TokenSettings> TOKEN_SETTINGS = new AtomicReference<>(
    new TokenSettings(randomKey(), Duration.ofHours(24)));

  private record TokenSettings(SecretKey key, Duration expiration) {
  }

  /**
   * FileUtil constructor
   */
  private FileUtil() {
  }

  /**
   * Extract safely content type
   * @param file Multipart file
   * @return Sanitized filename
   */
  public static String extractContentType(MultipartFile file) {
    return MimeType.valueOf(Objects.requireNonNull(file.getContentType())).toString();
  }

  /**
   * Sanitize filename
   * @param filename Filename
   * @return Sanitized filename
   */
  public static String sanitizeFileName(String filename) {
    return filename == null ? "" : filename.replaceAll(".*([\\\\/])(.*)", "$2");
  }

  /**
   * Fix an untrusted path
   * @param paths Untrusted paths
   * @return Normalized path
   */
  public static String fixUntrustedPath(String... paths) {
    List<String> fixedPaths = new ArrayList<>();
    for (String path : paths) {
      fixedPaths.add(path
        .replaceAll("\\.\\.[\\\\/]", "")
        .replaceAll("[\\\\/]", Matcher.quoteReplacement(File.separator)));
    }
    return Path.of(".", fixedPaths.toArray(new String[0])).normalize().toString();
  }

  /**
   * Check that a file is under a directory, once the symbolic links are followed. A file that does not exist is checked
   * by its closest existing folder
   * @param file      Absolute and normalized file
   * @param directory Absolute and normalized directory
   * @return The file is under the directory, and is not the directory itself
   * @throws IOException Error resolving the real paths
   */
  public static boolean isWithin(Path file, Path directory) throws IOException {
    if (!file.startsWith(directory) || file.equals(directory)) {
      return false;
    }
    // Without the directory there are no links to follow
    if (!Files.exists(directory)) {
      return true;
    }
    Path existing = file;
    while (!Files.exists(existing, LinkOption.NOFOLLOW_LINKS)) {
      existing = existing.getParent();
    }
    return existing.toRealPath().startsWith(directory.toRealPath());
  }

  /**
   * Set the key that signs the file tokens and the time they are valid. Every node of an application needs the same one, so that a token issued by
   * a node is valid in the others. Until it is set, a random key of this JVM is used
   * @param secret     Secret of the application
   * @param expiration Time a token is valid since it is issued
   */
  public static void setTokenSecret(String secret, Duration expiration) {
    // Own key derived from the secret, which has other uses
    byte[] key = sign(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), TOKEN_ALGORITHM), "awe-file-token");
    TOKEN_SETTINGS.set(new TokenSettings(new SecretKeySpec(key, TOKEN_ALGORITHM), expiration));
  }

  /**
   * Transform fileData into a signed token, which the client sends back to name the file
   * @param fileData File Data
   * @return File token
   * @throws AWException AWE exception
   */
  public static String fileDataToString(FileData fileData) throws AWException {
    try {
      String payload = Base64.getEncoder().encodeToString(CompressionUtil.compress(DataListUtil.getMapper().writeValueAsString(fileData)));
      String signed = payload + TOKEN_SEPARATOR + Instant.now().plus(TOKEN_SETTINGS.get().expiration()).getEpochSecond();
      return signed + TOKEN_SEPARATOR + getSignature(signed);
    } catch (JacksonException exc) {
      throw new AWException("Error encoding file into string", "There was an error trying to encode file data into string:\n" + fileData.getFileName(),  exc);
    }
  }

  /**
   * Transform a file token into fileData. Only the tokens signed by this application that have not expired are
   * accepted: the file data has the path of a file of the server
   * @param fileStringEncoded File token
   * @return FileData
   * @throws AWException The token is not valid, has expired or was not signed by this application
   */
  public static FileData stringToFileData(String fileStringEncoded) throws AWException {
    int separator = fileStringEncoded == null ? -1 : fileStringEncoded.lastIndexOf(TOKEN_SEPARATOR);
    if (separator < 0 || !MessageDigest.isEqual(
      getSignature(fileStringEncoded.substring(0, separator)).getBytes(StandardCharsets.UTF_8),
      fileStringEncoded.substring(separator + 1).getBytes(StandardCharsets.UTF_8))) {
      throw new AWException(DECODING_ERROR_TITLE, "The file token was not signed by this application");
    }
    // Signed, so it has the parts this application writes
    String expiresAt = fileStringEncoded.substring(fileStringEncoded.indexOf(TOKEN_SEPARATOR) + 1, separator);
    if (Instant.now().getEpochSecond() >= Long.parseLong(expiresAt)) {
      throw new AWException(DECODING_ERROR_TITLE, "The file token has expired");
    }
    return storedStringToFileData(fileStringEncoded);
  }

  /**
   * Transform a file token stored by the server into fileData, without checking its signature nor its expiration: it
   * also reads the tokens stored before they were signed. Never use it with a token sent by a client
   * @param fileStringEncoded File token stored by the server
   * @return FileData
   * @throws AWException The token is not valid
   */
  public static FileData storedStringToFileData(String fileStringEncoded) throws AWException {
    try {
      int separator = fileStringEncoded.indexOf(TOKEN_SEPARATOR);
      String payload = separator < 0 ? fileStringEncoded : fileStringEncoded.substring(0, separator);
      String content = CompressionUtil.decompress(Base64.getDecoder().decode(payload));
      return DataListUtil.getMapper().readValue(separator < 0 ? StringUtil.decompressJson(content) : content, FileData.class);
    } catch (JacksonException | IllegalArgumentException exc) {
      throw new AWException(DECODING_ERROR_TITLE, "There was an error trying to decode file data from string", exc);
    }
  }

  private static String getSignature(String payload) {
    return Base64.getUrlEncoder().withoutPadding().encodeToString(sign(TOKEN_SETTINGS.get().key(), payload));
  }

  private static byte[] sign(SecretKey key, String text) {
    try {
      Mac mac = Mac.getInstance(TOKEN_ALGORITHM);
      mac.init(key);
      return mac.doFinal(text.getBytes(StandardCharsets.UTF_8));
    } catch (GeneralSecurityException exc) {
      throw new IllegalStateException("File tokens cannot be signed", exc);
    }
  }

  private static SecretKey randomKey() {
    try {
      return KeyGenerator.getInstance(TOKEN_ALGORITHM).generateKey();
    } catch (GeneralSecurityException exc) {
      throw new IllegalStateException("File tokens cannot be signed", exc);
    }
  }
}
