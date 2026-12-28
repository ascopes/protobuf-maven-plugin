/*
 * Copyright (C) 2023 Ashley Scopes
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.github.ascopes.protobufmavenplugin.fs;

import io.github.ascopes.protobufmavenplugin.utils.DeadCodeGenerated;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.FileSystem;
import java.nio.file.FileSystemNotFoundException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.DosFileAttributeView;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.spi.FileSystemProvider;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common helper logic for file handling operations.
 *
 * @author Ashley Scopes
 */
public final class FileUtils {

  private static final Logger log = LoggerFactory.getLogger(FileUtils.class);

  @DeadCodeGenerated(reason = "static-only class.")
  private FileUtils() {
    throw new UnsupportedOperationException();
  }

  public static Path normalize(Path path) {
    return path.normalize().toAbsolutePath();
  }

  public static String getFileNameWithoutExtension(Path path) {
    var fileName = path.getFileName().toString();
    var lastDotIndex = fileName.lastIndexOf('.');

    // -1 means no extension, 0 means the file name starts with a dot (e.g. `.gitignore'),
    // so we don't want to extract a file extension from that.
    return lastDotIndex <= 0
        ? fileName
        : fileName.substring(0, lastDotIndex);
  }

  public static Optional<String> getFileExtension(Path path) {
    var fileName = path.getFileName().toString();
    var lastDotIndex = fileName.lastIndexOf('.');

    // -1 means no extension, 0 means the file name starts with a dot (e.g. `.gitignore'),
    // so we don't want to extract a file extension from that.
    return lastDotIndex <= 0
        ? Optional.empty()
        : Optional.of(fileName.substring(lastDotIndex));
  }

  public static FileSystem openZipAsFileSystem(Path zipPath) throws IOException {
    try {
      log.trace("Opening a new NIO virtual file system for \"{}\"", zipPath);

      return FileSystemProvider.installedProviders()
          .stream()
          // The built-in JAR file system provider, when not passed any attributes, acts just like
          // a ZIP provider (since JARs are just ZIP files with a META-INF directory in the root).
          // This is a nice and quick way of treating a ZIP like a live file system without having
          // to use other APIs or extract it first.
          .filter(provider -> provider.getScheme().equalsIgnoreCase("jar"))
          .findAny()
          .orElseThrow(FileSystemNotFoundException::new)
          // Impl note: unlike other constructors, calling this multiple times on the same path
          // will open multiple file system objects. Other constructors do not appear to do this,
          // so would not be thread-safe for concurrent plugin executions.
          .newFileSystem(zipPath, Map.of());
    } catch (Exception ex) {
      // The JDK will raise vague exceptions if we try to read something that is not a zip file.
      // See ZipFileSystemProvider#getZipFileSystem for an example. We catch all exception types
      // here on purpose for now to deal with that.
      throw new IOException("Failed to open " + zipPath + " as a valid ZIP/JAR archive", ex);
    }
  }

  public static void makeExecutable(Path path) {
    try {
      log.trace("Ensuring \"{}\" is executable, if possible", path);
      var permissions = new HashSet<>(Files.getPosixFilePermissions(path));
      permissions.add(PosixFilePermission.OWNER_EXECUTE);
      Files.setPosixFilePermissions(path, permissions);

    } catch (UnsupportedOperationException | IOException ex) {
      log.debug("Failed to set executable bits on \"{}\", continuing anyway", path, ex);
    }
  }

  public static List<Path> rebaseFileTree(
      Path existingRoot,
      Path newRoot,
      Stream<Path> paths
  ) throws IOException {
    // Always ensure the root exists first.
    Files.createDirectories(newRoot);

    var iter = paths.iterator();
    var newPaths = new ArrayList<Path>();

    while (iter.hasNext()) {
      var existingPath = iter.next();
      var newPath = newRoot;

      // Rebuild the new target path using the fragments from the original relative
      // path. This enables us to relativize paths on different file systems correctly.
      for (var part : existingRoot.relativize(existingPath)) {
        newPath = newPath.resolve(part.toString());
      }

      log.trace(
          "Copying \"{}\" to \"{}\" (existing root=\"{}\", new root=\"{}\")",
          existingPath,
          newPath,
          existingRoot,
          newRoot
      );

      Files.createDirectories(newPath.getParent());

      Files.copy(
          existingPath,
          newPath,
          StandardCopyOption.COPY_ATTRIBUTES,
          StandardCopyOption.REPLACE_EXISTING
      );

      if (!Files.isDirectory(newPath)) {
        makeWritable(newPath);
        newPaths.add(newPath);
      }
    }

    return Collections.unmodifiableList(newPaths);
  }

  private static void makeWritable(Path path) {
    log.trace("Making \"{}\" writable", path);

    var dosView = Files.getFileAttributeView(path, DosFileAttributeView.class);

    if (dosView != null) {
      try {
        dosView.setReadOnly(false);

      } catch (IOException ex) {
        // GH-1085: Systems like NFS return a LinuxDosFileAttributeView where
        // the read-only flag is not supported. This will raise an error for
        // each case.
        log.debug("Failed to set DOS read-only attribute on \"{}\", continuing anyway", path, ex);
      }
    }

    var posixView = Files.getFileAttributeView(path, PosixFileAttributeView.class);

    if (posixView != null) {
      try {
        var permissions = new HashSet<>(posixView.readAttributes().permissions());
        permissions.add(PosixFilePermission.OWNER_WRITE);
        posixView.setPermissions(permissions);

      } catch (IOException ex) {
        log.debug("Failed to set POSIX permissions on \"{}\", continuing anyway", path, ex);
      }
    }
  }

  public static InputStream newBufferedInputStream(
      Path path,
      OpenOption... options
  ) throws IOException {
    return new BufferedInputStream(Files.newInputStream(path, options));
  }

  public static OutputStream newBufferedOutputStream(
      Path path,
      OpenOption... options
  ) throws IOException {
    return new BufferedOutputStream(Files.newOutputStream(path, options));
  }

  public static void deleteTree(Path path) throws IOException {
    // Compared to checking if (!Files.exists(path)) first, this reduces the
    // risk of other file-system based race conditions by using .deleteIfExists
    // for this implementation.
    try {
      Files.walkFileTree(path, new SimpleFileVisitor<>() {
        @Override
        public FileVisitResult visitFile(
            Path file,
            BasicFileAttributes attrs
        ) throws IOException {
          Files.deleteIfExists(file);
          return FileVisitResult.CONTINUE;
        }

        @Override
        public FileVisitResult postVisitDirectory(
            Path directory,
            @Nullable IOException ex
        ) throws IOException {
          Files.deleteIfExists(directory);
          return FileVisitResult.CONTINUE;
        }
      });
    } catch (NoSuchFileException ex) {
      log.trace("Ignoring error deleting non-existent path \"{}\"", path);
    }
  }
}
