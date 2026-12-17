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
package io.github.ascopes.protobufmavenplugin.protoc.targets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.ascopes.protobufmavenplugin.protoc.ImmutableProtocInvocation;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.TreeSet;
import org.apache.maven.plugin.MojoExecution;
import org.apache.maven.project.MavenProject;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@DisplayName("SanctionedExecutableTransformer tests")
class SanctionedExecutableTransformerTest {

  @TempDir
  Path tempDir;

  @DisplayName("invocations are returned unchanged when no sanctioned path is set")
  @Test
  void invocationsAreReturnedUnchangedWhenNoSanctionedPathIsSet() throws Exception {
    // Given
    var project = mock(MavenProject.class);
    var execution = mock(MojoExecution.class);
    when(execution.getGoal()).thenReturn("test");
    when(execution.getExecutionId()).thenReturn("test");
    var transformer = new SanctionedExecutableTransformer(project, execution);
    var invocation = ImmutableProtocInvocation.builder()
        .protocPath(Path.of("protoc"))
        .fatalWarnings(false)
        .targets(new TreeSet<>())
        .build();

    // When
    var result = transformer.transform(invocation);

    // Then
    assertThat(result).isSameAs(invocation);
  }

  @DisplayName("executables are copied under the sanctioned project directory")
  @Test
  void executablesAreCopiedUnderTheSanctionedProjectDirectory() throws Exception {
    // Given
    var project = mock(MavenProject.class);
    when(project.getGroupId()).thenReturn("org.example");
    when(project.getArtifactId()).thenReturn("demo");
    var execution = mock(MojoExecution.class);
    when(execution.getGoal()).thenReturn("test");
    when(execution.getExecutionId()).thenReturn("test");
    var transformer = new SanctionedExecutableTransformer(project, execution);
    var executableContents = new byte[] {0x00, 0x01, (byte) 0xFE, 0x7F};
    var executable = Files.write(tempDir.resolve("protoc"), executableContents);
    var sanctionedPath = tempDir.resolve("sanctioned");
    var invocation = ImmutableProtocInvocation.builder()
        .protocPath(executable)
        .fatalWarnings(false)
        .sanctionedExecutablePath(sanctionedPath)
        .targets(new TreeSet<>())
        .build();

    // When
    var result = transformer.transform(invocation);

    // Then
    var expectedExecutable = sanctionedPath
        .resolve("org.example")
        .resolve("demo")
        .resolve("protobuf-maven-plugin")
        .resolve("test")
        .resolve("test")
        .resolve("protoc-protoc");
    assertThat(result.getProtocPath())
        .isEqualTo(expectedExecutable)
        .hasBinaryContent(executableContents);
    assertThat(result.getSanctionedExecutablePath()).isEqualTo(sanctionedPath);
  }
}
