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
package io.github.ascopes.protobufmavenplugin.java;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.ascopes.protobufmavenplugin.fs.TemporarySpace;
import io.github.ascopes.protobufmavenplugin.system.HostSystem;
import io.github.ascopes.protobufmavenplugin.system.SystemPathBinaryResolver;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("JavaAppToExecutableScriptFactory tests")
class JavaAppToExecutableScriptFactoryTest {

  @TempDir
  Path tempDir;

  @DisplayName("the generated script and JVM argument file contain the requested invocation")
  @ValueSource(booleans = {true, false})
  @ParameterizedTest(name = "for Windows={0}")
  void generatedScriptAndJvmArgumentFileContainTheRequestedInvocation(
      boolean isWindows
  ) throws Exception {
    // Given
    var hostSystem = mock(HostSystem.class);
    when(hostSystem.getJavaExecutablePath()).thenReturn(Path.of("/usr/bin/java"));
    when(hostSystem.getPathSeparator()).thenReturn(":");
    when(hostSystem.isProbablyWindows()).thenReturn(isWindows);
    var temporarySpace = mock(TemporarySpace.class);
    when(temporarySpace.createTemporarySpace(any(String[].class))).thenReturn(tempDir);
    var pathResolver = mock(SystemPathBinaryResolver.class);
    when(pathResolver.resolve("sh")).thenReturn(Optional.of(Path.of("/bin/sh")));
    var factory = new JavaAppToExecutableScriptFactory(hostSystem, temporarySpace, pathResolver);
    var dependency = Path.of("some", "plugin.jar");
    var app = ImmutableJavaApp.builder()
        .addDependencies(dependency)
        .jvmConfigArgs(List.of("-Xmx128m", "invalid-config-argument"))
        .mainClass("example.Main")
        .jvmArgs(List.of("--version"))
        .uniqueName("example-plugin")
        .build();

    // When
    var script = factory.toExecutable(app);

    // Then
    final var arguments = tempDir.resolve("args.txt");
    var expectedScript = tempDir.resolve(isWindows ? "invoke.bat" : "invoke.sh");
    assertThat(script)
        .isEqualTo(expectedScript);
    var scriptText = Files.readString(script);
    if (isWindows) {
      assertThat(scriptText).startsWith("@echo off\r\n");
    } else {
      if (!System.getProperty("os.name").contains("Windows")) {
        assertThat(script).isExecutable();
      }
      assertThat(scriptText).startsWith("#!/bin/sh\n");
    }
    assertThat(scriptText).contains("/usr/bin/java");
    var argumentText = Files.readString(arguments);
    assertThat(argumentText)
        .contains(
            "-classpath",
            dependency.toString(),
            "-Xmx128m",
            "example.Main",
            "--version"
        )
        .doesNotContain("invalid-config-argument");
  }
}
