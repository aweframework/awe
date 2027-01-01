package com.almis.awe.tools.filemanager.utils;

import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Zip file util class
 *
 * @author pvidal
 *
 */
@Slf4j
public class ZipFileUtil {
  private static final String CREATING_DIRECTORY = "Creating directory {}\n";

  // Private constructor
  private ZipFileUtil() {}

  /**
   * Returns a zip file system
   *
   * @param zipFilename to construct the file system from
   * @param create      true if the zip file should be created
   * @return a zip file system
   * @throws IOException io exception
   */
  private static FileSystem createZipFileSystem(String zipFilename, boolean create) throws IOException {

    // By its path: a URI would decode the name (%2e%2e%2f) after it was checked
    final Path path = Paths.get(zipFilename);

    final Map<String, Object> env = new HashMap<>();
    if (create) {
      env.put("create", "true");
      env.put("useTempFile", Boolean.TRUE);
    }
    return FileSystems.newFileSystem(path, env);
  }

  /**
   * Creates/updates a zip file.
   *
   * @param zipFilename
   *            the name of the zip to create
   * @param filenames
   *            list of filename to add to the zip
   * @throws IOException IO exception
   */
  public static void zip(String zipFilename, List<String> filenames) throws IOException {

    try (FileSystem zipFileSystem = createZipFileSystem(zipFilename, true)) {
      final Path root = zipFileSystem.getPath("/");

      // iterate over the files we need to add
      for (String filename : filenames) {
        final Path src = Paths.get(filename);

        // add a file to the zip file system
        if (!src.toFile().isDirectory()) {
          final Path dest = zipFileSystem.getPath(root.toString(), src.getFileName().toString());
          final Path parent = dest.getParent();
          if (Files.notExists(parent)) {
            log.debug(CREATING_DIRECTORY, parent);
            Files.createDirectories(parent);
          }
          Files.copy(src, dest, StandardCopyOption.REPLACE_EXISTING);
        } else {
          // for directories, walk the file tree
          Files.walkFileTree(src, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
              // The target of a link may be out of the folder
              if (attrs.isSymbolicLink()) {
                log.warn("Symbolic link not added to the zip: {}", file);
                return FileVisitResult.CONTINUE;
              }
              final Path dest = zipFileSystem.getPath(root.toString(), file.toString());
              Files.copy(file, dest, StandardCopyOption.REPLACE_EXISTING);
              return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs)
              throws IOException {
              final Path dirToCreate = zipFileSystem.getPath(root.toString(), dir.getFileName().toString());
              if (Files.notExists(dirToCreate)) {
                log.debug(CREATING_DIRECTORY, dirToCreate);
                Files.createDirectories(dirToCreate);
              }
              return FileVisitResult.CONTINUE;
            }
          });
        }
      }
    }
  }

  /**
   * Check that a folder of the destination is not a link out of it
   *
   * @param destDir Destination directory
   * @param folder  Existing folder
   * @throws IOException The folder is out of the destination
   */
  private static void checkWithin(Path destDir, Path folder) throws IOException {
    if (!folder.toRealPath().startsWith(destDir.toRealPath())) {
      throw new IOException("Illegal access: the zip has a path out of the destination");
    }
  }

  /**
   * Unzips the specified zip file to the specified destination directory.
   * Replaces any files in the destination, if they already exist.
   *
   * @param zipFilename
   *            the name of the zip file to extract
   * @param destDirname
   *            the directory to unzip to
   * @throws IOException IO exception
   */
  public static void unzip(String zipFilename, String destDirname) throws IOException {

    final Path destDir = Paths.get(destDirname);
    // if the destination doesn't exist, create it
    if (!destDir.toFile().exists()) {
      log.debug("{} does not exist. Creating...", destDir);
      Files.createDirectories(destDir);
    }

    try (FileSystem zipFileSystem = createZipFileSystem(zipFilename, false)) {
      final Path root = zipFileSystem.getPath("/");

      // walk the zip file tree and copy files to the destination
      Files.walkFileTree(root, new SimpleFileVisitor<Path>() {
        @Override
        public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
          final Path destFile = Paths.get(destDir.toString(), file.toString());
          checkWithin(destDir, destFile.getParent());
          log.debug("Extracting file {} to {}\n", file, destFile);
          Files.copy(file, destFile, StandardCopyOption.REPLACE_EXISTING);
          return FileVisitResult.CONTINUE;
        }

        @Override
        public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
          final Path dirToCreate = Paths.get(destDir.toString(), dir.toString());
          if (dir.getParent() != null) {
            checkWithin(destDir, dirToCreate.getParent());
          }
          if (!dirToCreate.toFile().exists()) {
            log.debug(CREATING_DIRECTORY, dirToCreate);
            Files.createDirectory(dirToCreate);
          }
          return FileVisitResult.CONTINUE;
        }
      });
    }
  }

}
