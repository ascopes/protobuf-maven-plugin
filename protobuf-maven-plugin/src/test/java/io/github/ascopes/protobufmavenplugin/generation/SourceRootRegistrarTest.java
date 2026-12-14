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
package io.github.ascopes.protobufmavenplugin.generation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.ascopes.protobufmavenplugin.sources.ImmutableSourceListing;
import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.maven.execution.MavenSession;
import org.apache.maven.model.Build;
import org.apache.maven.project.MavenProject;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@DisplayName("SourceRootRegistrar tests")
class SourceRootRegistrarTest {

  @TempDir
  Path tempDir;

  @DisplayName("main source roots are registered with the compile source roots")
  @Test
  void mainSourceRootsAreRegisteredWithTheCompileSourceRoots() {
    // Given
    var session = mock(MavenSession.class);
    var project = mock(MavenProject.class);
    var path = tempDir.resolve("generated-sources");
    when(session.getCurrentProject()).thenReturn(project);

    // When
    SourceRootRegistrar.MAIN.registerSourceRoot(session, path);

    // Then
    verify(project).addCompileSourceRoot(path.toString());
  }

  @DisplayName("test source roots are registered with the test compile source roots")
  @Test
  void testSourceRootsAreRegisteredWithTheTestCompileSourceRoots() {
    // Given
    var session = mock(MavenSession.class);
    var project = mock(MavenProject.class);
    var path = tempDir.resolve("generated-test-sources");
    when(session.getCurrentProject()).thenReturn(project);

    // When
    SourceRootRegistrar.TEST.registerSourceRoot(session, path);

    // Then
    verify(project).addTestCompileSourceRoot(path.toString());
  }

  @DisplayName("source files are embedded under the corresponding class output directory")
  @Test
  void sourceFilesAreEmbeddedUnderTheCorrespondingClassOutputDirectory() throws Exception {
    // Given
    var sourceRoot = Files.createDirectories(tempDir.resolve("sources"));
    Files.createDirectories(sourceRoot.resolve("nested"));
    final var sourceFile = Files.writeString(sourceRoot.resolve("nested/example.proto"), "syntax");
    var outputDirectory = tempDir.resolve("classes");
    var build = new Build();
    build.setOutputDirectory(outputDirectory.toString());
    var project = mock(MavenProject.class);
    when(project.getBuild()).thenReturn(build);
    var session = mock(MavenSession.class);
    when(session.getCurrentProject()).thenReturn(project);
    var listing = ImmutableSourceListing.builder()
        .sourceRoot(sourceRoot)
        .addSourceFiles(sourceFile)
        .build();

    // When
    SourceRootRegistrar.MAIN.embedListing(session, listing);

    // Then
    assertThat(outputDirectory.resolve("nested/example.proto"))
        .hasSameTextualContentAs(sourceFile);
  }
}
