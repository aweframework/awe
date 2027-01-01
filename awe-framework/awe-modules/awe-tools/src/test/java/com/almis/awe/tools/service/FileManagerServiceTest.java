package com.almis.awe.tools.service;

import com.almis.awe.config.BaseConfigProperties;
import com.almis.awe.tools.filemanager.utils.ZipFileUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FileManagerServiceTest {

  @Mock
  BaseConfigProperties.Filemanager filemanager;
  @InjectMocks
  private FileManagerService fileManagerService;
  @Mock
  private BaseConfigProperties baseConfigProperties;
  @TempDir
  Path baseDir;

  @Test
  void afterPropertiesSet() {
    when(baseConfigProperties.getFilemanager()).thenReturn(filemanager);
    when(filemanager.getBasePath()).thenReturn(baseDir.toString());
    fileManagerService.afterPropertiesSet();
    verify(filemanager, times(2)).getDateFormat();
  }

  @Test
  void afterPropertiesSetBadDirectory() {
    when(baseConfigProperties.getFilemanager()).thenReturn(filemanager);
    when(filemanager.getBasePath()).thenReturn("");
    assertThrows(IllegalArgumentException.class, () -> fileManagerService.afterPropertiesSet());
    verify(filemanager, times(0)).getDateFormat();
  }

  @Test
  void afterPropertiesSetBadDateFormat() {
    when(baseConfigProperties.getFilemanager()).thenReturn(filemanager);
    when(filemanager.getBasePath()).thenReturn(baseDir.toString());
    when(filemanager.getDateFormat()).thenReturn("");
    fileManagerService.afterPropertiesSet();
    verify(filemanager, times(3)).getDateFormat();
  }

  @Test
  void afterPropertiesSetGoodDateFormat() {
    when(baseConfigProperties.getFilemanager()).thenReturn(filemanager);
    when(filemanager.getBasePath()).thenReturn(baseDir.toString());
    when(filemanager.getDateFormat()).thenReturn("dd/MM/yyyy");
    fileManagerService.afterPropertiesSet();
    verify(filemanager, times(2)).getDateFormat();
  }

  @Test
  void listReturnsFilesAndFoldersOfPath() throws IOException {
    writeFile("docs/a.txt", "hello");
    Files.createDirectories(baseDir.resolve("docs/sub"));

    JsonNode response = serviceOnBaseDir().fileOperation(action("list").put("path", "docs"));

    List<JsonNode> elements = new ArrayList<>();
    response.get("result").forEach(elements::add);
    assertThat(elements).extracting(element -> element.get("name").asString())
      .containsExactlyInAnyOrder("a.txt", "sub");
    JsonNode file = elements.stream().filter(element -> "a.txt".equals(element.get("name").asString())).findFirst().orElseThrow();
    assertThat(file.get("type").asString()).isEqualTo("file");
    assertThat(file.get("size").asLong()).isEqualTo(5L);
    assertThat(file.get("date").asString()).matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}");
    JsonNode folder = elements.stream().filter(element -> "sub".equals(element.get("name").asString())).findFirst().orElseThrow();
    assertThat(folder.get("type").asString()).isEqualTo("dir");
    if (isPosix()) {
      assertThat(file.get("rights").asString()).matches("[r-][w-][x-][r-][w-][x-][r-][w-][x-]");
    }
  }

  @Test
  void listMissingPathReturnsError() {
    JsonNode response = serviceOnBaseDir().fileOperation(action("list").put("path", "missing"));

    assertError(response, "NoSuchFileException");
  }

  @Test
  void unknownActionReturnsError() {
    JsonNode response = serviceOnBaseDir().fileOperation(action("unknown"));

    assertError(response, "IllegalArgumentException");
  }

  @Test
  void renameMovesItemToNewName() throws IOException {
    writeFile("a.txt", "content");

    JsonNode response = serviceOnBaseDir().fileOperation(action("rename").put("item", "a.txt").put("newItemPath", "b.txt"));

    assertSuccess(response);
    assertThat(baseDir.resolve("a.txt")).doesNotExist();
    assertThat(baseDir.resolve("b.txt")).hasContent("content");
  }

  @Test
  void renameMissingItemReturnsError() {
    JsonNode response = serviceOnBaseDir().fileOperation(action("rename").put("item", "missing.txt").put("newItemPath", "b.txt"));

    assertError(response, "NoSuchFileException");
  }

  @Test
  void moveMovesEveryItemIntoNewPath() throws IOException {
    writeFile("a.txt", "a");
    writeFile("b.txt", "b");
    Files.createDirectories(baseDir.resolve("target"));
    ObjectNode params = action("move").put("newPath", "target");
    params.set("items", items("a.txt", "b.txt"));

    JsonNode response = serviceOnBaseDir().fileOperation(params);

    assertSuccess(response);
    assertThat(baseDir.resolve("a.txt")).doesNotExist();
    assertThat(baseDir.resolve("b.txt")).doesNotExist();
    assertThat(baseDir.resolve("target/a.txt")).hasContent("a");
    assertThat(baseDir.resolve("target/b.txt")).hasContent("b");
  }

  @Test
  void copySingleItemUsesSingleFilename() throws IOException {
    writeFile("a.txt", "a");
    Files.createDirectories(baseDir.resolve("target"));
    ObjectNode params = action("copy").put("newPath", "target").put("singleFilename", "copy.txt");
    params.set("items", items("a.txt"));

    JsonNode response = serviceOnBaseDir().fileOperation(params);

    assertSuccess(response);
    assertThat(baseDir.resolve("a.txt")).hasContent("a");
    assertThat(baseDir.resolve("target/copy.txt")).hasContent("a");
  }

  @Test
  void copyMultipleItemsKeepsFileNames() throws IOException {
    writeFile("a.txt", "a");
    writeFile("b.txt", "b");
    Files.createDirectories(baseDir.resolve("target"));
    ObjectNode params = action("copy").put("newPath", "target");
    params.set("items", items("a.txt", "b.txt"));

    JsonNode response = serviceOnBaseDir().fileOperation(params);

    assertSuccess(response);
    assertThat(baseDir.resolve("a.txt")).hasContent("a");
    assertThat(baseDir.resolve("b.txt")).hasContent("b");
    assertThat(baseDir.resolve("target/a.txt")).hasContent("a");
    assertThat(baseDir.resolve("target/b.txt")).hasContent("b");
  }

  @Test
  void copyToMissingFolderReturnsError() throws IOException {
    writeFile("a.txt", "a");
    ObjectNode params = action("copy").put("newPath", "missing");
    params.set("items", items("a.txt"));

    JsonNode response = serviceOnBaseDir().fileOperation(params);

    assertError(response, "NoSuchFileException");
  }

  @Test
  void removeDeletesFilesAndFolderTrees() throws IOException {
    writeFile("a.txt", "a");
    writeFile("folder/nested/b.txt", "b");
    ObjectNode params = action("remove");
    params.set("items", items("a.txt", "folder"));

    JsonNode response = serviceOnBaseDir().fileOperation(params);

    assertSuccess(response);
    assertThat(baseDir.resolve("a.txt")).doesNotExist();
    assertThat(baseDir.resolve("folder")).doesNotExist();
  }

  @Test
  void removeMissingItemReturnsError() {
    ObjectNode params = action("remove");
    params.set("items", items("missing.txt"));

    JsonNode response = serviceOnBaseDir().fileOperation(params);

    assertError(response, "NoSuchFileException");
  }

  @Test
  void editWritesContentAndGetContentReadsIt() {
    FileManagerService service = serviceOnBaseDir();

    JsonNode editResponse = service.fileOperation(action("edit").put("item", "notes.txt").put("content", "Some notes"));
    JsonNode contentResponse = service.fileOperation(action("getContent").put("item", "notes.txt"));

    assertSuccess(editResponse);
    assertThat(baseDir.resolve("notes.txt")).hasContent("Some notes");
    assertThat(contentResponse.get("result").asString()).isEqualTo("Some notes");
  }

  @Test
  void getContentOfMissingFileReturnsError() {
    JsonNode response = serviceOnBaseDir().fileOperation(action("getContent").put("item", "missing.txt"));

    assertError(response, "FileNotFoundException");
  }

  @Test
  void createFolderCreatesItOnlyOnce() {
    FileManagerService service = serviceOnBaseDir();

    JsonNode firstResponse = service.fileOperation(action("createFolder").put("newPath", "newFolder"));
    JsonNode secondResponse = service.fileOperation(action("createFolder").put("newPath", "newFolder"));

    assertSuccess(firstResponse);
    assertThat(baseDir.resolve("newFolder")).isDirectory();
    assertError(secondResponse, "Already exist");
  }

  @Test
  void compressZipsItemsIntoDestination() throws IOException {
    writeFile("a.txt", "a");
    writeFile("b.txt", "b");
    ObjectNode params = action("compress").put("compressedFilename", "archive.zip").put("destination", "");
    params.set("items", items("a.txt", "b.txt"));

    JsonNode response = serviceOnBaseDir().fileOperation(params);

    assertSuccess(response);
    assertThat(zipEntryNames(baseDir.resolve("archive.zip"))).contains("a.txt", "b.txt");
  }

  @Test
  void extractUnzipsItemIntoDestination() throws IOException {
    writeFile("a.txt", "a");
    FileManagerService service = serviceOnBaseDir();
    ObjectNode compressParams = action("compress").put("compressedFilename", "archive.zip").put("destination", "");
    compressParams.set("items", items("a.txt"));
    assertSuccess(service.fileOperation(compressParams));

    JsonNode response = service.fileOperation(action("extract").put("item", "archive.zip").put("destination", "extracted"));

    assertSuccess(response);
    assertThat(baseDir.resolve("extracted/a.txt")).hasContent("a");
  }

  @Test
  void downloadFileResolvesPathInsideBasePath() throws IOException {
    writeFile("docs/a.txt", "a");

    File file = serviceOnBaseDir().downloadFile("docs/a.txt", "false");

    assertThat(file).hasContent("a");
  }

  @Test
  void downloadAsZipFileZipsItemsIntoTempPath() throws IOException {
    writeFile("a.txt", "a");
    writeFile("b.txt", "b");
    Path tempDir = Files.createDirectories(baseDir.resolve("tmp"));

    File zipFile = serviceOnBaseDir(tempDir).downloadAsZipFile(new String[] { "bundle.zip" }, new String[] { "a.txt", "b.txt" });

    assertThat(zipFile.toPath().getFileName()).hasToString("bundle.zip");
    assertThat(zipFile.toPath().getParent()).hasParentRaw(tempDir);
    assertThat(zipEntryNames(zipFile.toPath())).contains("a.txt", "b.txt");
  }

  @Test
  void uploadFileWritesFilesIntoDestination() throws IOException {
    Files.createDirectories(baseDir.resolve("uploads"));
    MultipartFile file = mock(MultipartFile.class);
    when(file.getOriginalFilename()).thenReturn("upload.txt");
    when(file.getInputStream()).thenReturn(new ByteArrayInputStream("uploaded".getBytes(StandardCharsets.UTF_8)));

    JsonNode response = serviceOnBaseDir().uploadFile("uploads", List.of(file));

    assertSuccess(response);
    assertThat(baseDir.resolve("uploads/upload.txt")).hasContent("uploaded");
  }

  @Test
  void uploadFileWithoutFilesReturnsError() {
    JsonNode response = serviceOnBaseDir().uploadFile("uploads", Collections.emptyList());

    assertError(response, "file size = 0");
  }

  @Test
  void changePermissionsIsRejectedOnDosOnlyFileSystem() throws IOException {
    writeFile("a.txt", "hello");
    FileManagerService service = serviceOnBaseDir();
    service.detectFileSystem(Set.of("owner", "dos", "basic", "user"));

    JsonNode response = service.fileOperation(permissions("640", "rw-r-----", false, "a.txt"));

    assertError(response, "only valid in UNIX");
  }

  @Test
  void changePermissionsIsNotRejectedOnLinuxFileSystemThatAlsoSupportsDos() throws IOException {
    writeFile("a.txt", "hello");
    FileManagerService service = serviceOnBaseDir();
    // Views reported by the JDK on Linux: "dos" is supported too (#858)
    service.detectFileSystem(Set.of("owner", "dos", "basic", "posix", "user", "unix"));

    JsonNode response = service.fileOperation(permissions("640", "rw-r-----", false, "a.txt"));

    assertThat(response.get("result").path("error").asString("")).doesNotContain("only valid in UNIX");
  }

  @Test
  void changePermissionsAppliesPermissionsRecursivelyOnPosixFileSystem() throws IOException {
    assumeTrue(isPosix(), "Needs a POSIX file system");
    writeFile("docs/a.txt", "hello");
    String permsCode = "rwxr-x---";

    JsonNode response = serviceOnBaseDir().fileOperation(permissions("750", permsCode, true, "docs"));

    assertSuccess(response);
    assertThat(Files.getPosixFilePermissions(baseDir.resolve("docs"))).isEqualTo(PosixFilePermissions.fromString(permsCode));
    assertThat(Files.getPosixFilePermissions(baseDir.resolve("docs/a.txt"))).isEqualTo(PosixFilePermissions.fromString(permsCode));
  }

  /**
   * Every operation, with the paths of the client out of the base path
   */
  private List<ObjectNode> operationsOn(String outside, String outsideFolder) {
    ObjectNode move = action("move").put("newPath", outsideFolder);
    move.set("items", items("a.txt"));
    ObjectNode moveFrom = action("move").put("newPath", "");
    moveFrom.set("items", items(outside));
    ObjectNode copy = action("copy").put("newPath", "");
    copy.set("items", items(outside));
    ObjectNode copyAs = action("copy").put("newPath", "").put("singleFilename", outsideFolder + "/new.txt");
    copyAs.set("items", items("a.txt"));
    ObjectNode remove = action("remove");
    remove.set("items", items(outside));
    ObjectNode compress = action("compress").put("destination", "").put("compressedFilename", "new.zip");
    compress.set("items", items(outside));
    ObjectNode compressTo = action("compress").put("destination", outsideFolder).put("compressedFilename", "new.zip");
    compressTo.set("items", items("a.txt"));
    return List.of(move, moveFrom, copy, copyAs, remove, compress, compressTo,
      action("list").put("path", outsideFolder),
      action("getContent").put("item", outside),
      action("edit").put("item", outside).put("content", "changed"),
      action("rename").put("item", outside).put("newItemPath", "b.txt"),
      action("rename").put("item", "a.txt").put("newItemPath", outsideFolder + "/new.txt"),
      action("createFolder").put("newPath", outsideFolder + "/new"),
      action("extract").put("item", "a.txt").put("destination", outsideFolder + "/new"),
      permissions("777", "rwxrwxrwx", false, outside));
  }

  private void assertEveryOperationIsRejected(FileManagerService service, Path outsideDir, String folder) throws IOException {
    Path secret = Files.writeString(outsideDir.resolve("secret.txt"), "secret");
    writeFile("a.txt", "a");

    for (ObjectNode operation : operationsOn(folder + "/secret.txt", folder)) {
      assertThat(service.fileOperation(operation).get("result").path("error").asString(""))
        .as(operation.toString()).contains("out of the base path");
    }
    assertThrows(IllegalArgumentException.class, () -> service.downloadFile(folder + "/secret.txt", null));
    assertThat(service.uploadFile(folder, List.of(new MockMultipartFile("f", "new.txt", null,
      new byte[]{1}))).get("result").path("error").asString("")).contains("out of the base path");

    assertThat(outsideDir).isDirectoryContaining(path -> path.equals(secret));
    assertThat(outsideDir.resolve("new.txt")).doesNotExist();
    assertThat(secret).hasContent("secret");
    assertThat(baseDir.resolve("a.txt")).hasContent("a");
  }

  @Test
  void noOperationLeavesTheBasePath(@TempDir Path outsideDir) throws IOException {
    assertEveryOperationIsRejected(serviceOnBaseDir(), outsideDir, baseDir.relativize(outsideDir).toString());
  }

  @Test
  void noOperationFollowsALinkOutOfTheBasePath(@TempDir Path outsideDir) throws IOException {
    assumeTrue(isPosix(), "Needs symbolic links");
    Files.createSymbolicLink(baseDir.resolve("link"), outsideDir);

    assertEveryOperationIsRejected(serviceOnBaseDir(), outsideDir, "link");
  }

  @Test
  void theZipToDownloadNeverTouchesOtherTemporaryFiles(@TempDir Path tempDir) throws IOException {
    writeFile("a.txt", "a");
    ZipFileUtil.zip(tempDir.resolve("report.xlsx").toString(), List.of(baseDir.resolve("a.txt").toString()));
    byte[] report = Files.readAllBytes(tempDir.resolve("report.xlsx"));
    Files.createDirectories(tempDir.resolve("tmp"));
    Files.move(tempDir.resolve("report.xlsx"), tempDir.resolve("tmp/report.xlsx"));
    FileManagerService service = serviceOnBaseDir(tempDir.resolve("tmp"));

    for (String name : new String[]{"report.xlsx", "../report.xlsx"}) {
      File zip = service.downloadAsZipFile(new String[]{name}, new String[]{"a.txt"});
      assertThat(zip.toPath()).hasFileName("report.xlsx").isNotEqualTo(tempDir.resolve("tmp/report.xlsx"));
    }
    assertThat(tempDir.resolve("tmp/report.xlsx")).hasBinaryContent(report);
    assertThat(tempDir.resolve("report.xlsx")).doesNotExist();
  }

  @Test
  void anEncodedNameIsNotDecodedAfterTheCheck(@TempDir Path outsideDir) throws IOException {
    writeFile("a.txt", "a");
    Path jar = outsideDir.resolve("app.jar");
    ZipFileUtil.zip(jar.toString(), List.of(baseDir.resolve("a.txt").toString()));
    byte[] content = Files.readAllBytes(jar);
    String encoded = baseDir.relativize(outsideDir).toString().replace("/", "%2f").replace(".", "%2e") + "%2fapp.jar";
    FileManagerService service = serviceOnBaseDir(Files.createDirectories(baseDir.resolve("tmp")));

    ObjectNode compress = action("compress").put("destination", "").put("compressedFilename", encoded);
    compress.set("items", items("a.txt"));
    assertSuccess(service.fileOperation(compress));
    assertThat(baseDir.resolve(encoded)).exists();
    Files.delete(baseDir.resolve(encoded));
    service.fileOperation(action("extract").put("item", encoded).put("destination", "out"));
    assertThat(baseDir.resolve("out/a.txt")).doesNotExist();
    assertThat(service.downloadAsZipFile(new String[]{encoded}, new String[]{"a.txt"})).hasName(encoded);
    assertThat(jar).hasBinaryContent(content);
  }

  @Test
  void aRejectedItemLeavesNoTemporaryFolder(@TempDir Path tempDir) {
    FileManagerService service = serviceOnBaseDir(tempDir);

    assertThrows(IllegalArgumentException.class, () -> service.downloadAsZipFile(new String[]{"x.zip"}, new String[]{"../a"}));
    assertThat(tempDir).isEmptyDirectory();
  }

  @Test
  void aLinkIsNotCompressed(@TempDir Path outsideDir) throws IOException {
    assumeTrue(isPosix(), "Needs symbolic links");
    Files.writeString(outsideDir.resolve("secret.txt"), "secret");
    Files.createDirectories(baseDir.resolve("d"));
    Files.createSymbolicLink(baseDir.resolve("d/link.txt"), outsideDir.resolve("secret.txt"));
    ObjectNode compress = action("compress").put("destination", "").put("compressedFilename", "d.zip");
    compress.set("items", items("d"));

    assertSuccess(serviceOnBaseDir().fileOperation(compress));
    assertThat(zipEntryNames(baseDir.resolve("d.zip"))).noneMatch(name -> name.contains("link"));
  }

  @Test
  void recursiveOperationsDoNotFollowLinksOutOfTheBasePath(@TempDir Path outsideDir) throws IOException {
    assumeTrue(isPosix(), "Needs symbolic links");
    Path secret = Files.writeString(outsideDir.resolve("secret.txt"), "secret");
    Files.setPosixFilePermissions(secret, PosixFilePermissions.fromString("rw-------"));
    Files.createDirectories(baseDir.resolve("docs"));
    Files.createSymbolicLink(baseDir.resolve("docs/link"), outsideDir);
    try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(baseDir.resolve("evil.zip")))) {
      zip.putNextEntry(new ZipEntry("link/evil.txt"));
      zip.putNextEntry(new ZipEntry("link/sub/evil.txt"));
    }
    FileManagerService service = serviceOnBaseDir();

    assertSuccess(service.fileOperation(permissions("777", "rwxrwxrwx", true, "docs")));
    assertThat(Files.getPosixFilePermissions(secret)).isEqualTo(PosixFilePermissions.fromString("rw-------"));

    assertThat(service.fileOperation(action("extract").put("item", "evil.zip").put("destination", "docs"))
      .get("result").path("error").asString("")).contains("out of the destination");
    try (var files = Files.list(outsideDir)) {
      assertThat(files).containsExactly(secret);
    }
  }

  @Test
  void theDefaultBasePathIsTheOneOfTheApplication() throws IOException {
    BaseConfigProperties properties = new BaseConfigProperties();
    properties.getPaths().setBase(baseDir.resolve("app").toString());
    FileManagerService service = new FileManagerService(properties);
    service.afterPropertiesSet();
    writeFile("app/a.txt", "content");
    writeFile("secret.txt", "secret");

    assertThat(service.fileOperation(action("getContent").put("item", "/a.txt")).get("result").asString())
      .isEqualTo("content");
    assertThat(service.fileOperation(action("getContent").put("item", "../secret.txt")).get("result").path("error")
      .asString("")).contains("out of the base path");
  }

  private FileManagerService serviceOnBaseDir() {
    return serviceOnBaseDir(baseDir);
  }

  private FileManagerService serviceOnBaseDir(Path tempDir) {
    BaseConfigProperties properties = new BaseConfigProperties();
    properties.getFilemanager().setBasePath(baseDir.toString());
    properties.getFilemanager().setDateFormat("yyyy-MM-dd HH:mm:ss");
    properties.getPaths().setTemp(tempDir.toString());
    FileManagerService service = new FileManagerService(properties);
    service.afterPropertiesSet();
    return service;
  }

  private ObjectNode action(String action) {
    return JsonNodeFactory.instance.objectNode().put("action", action);
  }

  private ObjectNode permissions(String perms, String permsCode, boolean recursive, String... items) {
    ObjectNode params = action("changePermissions").put("perms", perms).put("permsCode", permsCode).put("recursive", recursive);
    params.set("items", items(items));
    return params;
  }

  private ArrayNode items(String... items) {
    ArrayNode array = JsonNodeFactory.instance.arrayNode();
    for (String item : items) {
      array.add(item);
    }
    return array;
  }

  private void writeFile(String relativePath, String content) throws IOException {
    Path path = baseDir.resolve(relativePath);
    Files.createDirectories(path.getParent());
    Files.writeString(path, content);
  }

  private List<String> zipEntryNames(Path zipPath) throws IOException {
    try (ZipFile zipFile = new ZipFile(zipPath.toFile())) {
      return zipFile.stream().map(ZipEntry::getName).toList();
    }
  }

  private boolean isPosix() {
    return FileSystems.getDefault().supportedFileAttributeViews().contains("posix");
  }

  private void assertSuccess(JsonNode response) {
    assertThat(response.get("result").get("success").asBoolean()).as(response.toString()).isTrue();
  }

  private void assertError(JsonNode response, String expectedMessage) {
    assertThat(response.get("result").get("success").asBoolean()).isFalse();
    assertThat(response.get("result").get("error").asString()).contains(expectedMessage);
  }
}
