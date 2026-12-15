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
package io.github.ascopes.protobufmavenplugin.protoc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.ascopes.protobufmavenplugin.fs.FileUtils;
import io.github.ascopes.protobufmavenplugin.fs.TemporarySpace;
import io.github.ascopes.protobufmavenplugin.protoc.targets.SanctionedExecutableTransformer;
import io.github.ascopes.protobufmavenplugin.system.HostSystem;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.TreeSet;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@DisplayName("ProtocExecutor tests")
class ProtocExecutorTest {

  @TempDir
  Path tempDir;

  @DisplayName("a successful protoc process returns true")
  @Test
  void successfulProtocProcessReturnsTrue() throws Exception {
    // Given
    Assumptions.assumeFalse(System.getProperty("os.name").contains("Windows"));
    var executor = createExecutor();
    var protoc = executableScript("exit 0\n");
    var invocation = ImmutableProtocInvocation.builder()
        .protocPath(protoc)
        .fatalWarnings(false)
        .targets(new TreeSet<>())
        .build();

    // When
    var result = executor.invoke(invocation);

    // Then
    assertThat(result).isTrue();
  }

  @DisplayName("a failed protoc process returns false")
  @Test
  void failedProtocProcessReturnsFalse() throws Exception {
    // Given
    Assumptions.assumeFalse(System.getProperty("os.name").contains("Windows"));
    var executor = createExecutor();
    var protoc = executableScript("exit 7\n");
    var invocation = ImmutableProtocInvocation.builder()
        .protocPath(protoc)
        .fatalWarnings(false)
        .targets(new TreeSet<>())
        .build();

    // When
    var result = executor.invoke(invocation);

    // Then
    assertThat(result).isFalse();
  }

  private ProtocExecutor createExecutor() throws IOException {
    var hostSystem = mock(HostSystem.class);
    var temporarySpace = mock(TemporarySpace.class);
    when(temporarySpace.createTemporarySpace(any(String[].class))).thenReturn(tempDir);
    var transformer = mock(SanctionedExecutableTransformer.class);
    when(transformer.transform(any())).thenAnswer(invocation -> invocation.getArgument(0));
    return new ProtocExecutor(hostSystem, temporarySpace, transformer);
  }

  private Path executableScript(String contents) throws Exception {
    var script = Files.writeString(tempDir.resolve("protoc-" + contents.hashCode()), "#!/bin/sh\n"
        + contents);
    FileUtils.makeExecutable(script);
    return script;
  }
}
