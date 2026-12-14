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
package io.github.ascopes.protobufmavenplugin.sources.incremental;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.ascopes.protobufmavenplugin.fs.TemporarySpace;
import io.github.ascopes.protobufmavenplugin.sources.ImmutableProjectInputListing;
import io.github.ascopes.protobufmavenplugin.sources.ImmutableSourceListing;
import io.github.ascopes.protobufmavenplugin.system.ConcurrentExecutor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@DisplayName("IncrementalCacheManager tests")
class IncrementalCacheManagerTest {

  @TempDir
  Path tempDir;

  private final ConcurrentExecutor concurrentExecutor = new ConcurrentExecutor();

  @AfterEach
  void tearDown() {
    concurrentExecutor.destroy();
  }

  @DisplayName("the initial build compiles all sources and unchanged sources are skipped")
  @Test
  void initialBuildCompilesAllSourcesAndUnchangedSourcesAreSkipped() throws Exception {
    // Given
    var sourceRoot = Files.createDirectories(tempDir.resolve("sources"));
    var sourceFile = Files.writeString(sourceRoot.resolve("example.proto"), "syntax = 1;");
    var listing = ImmutableProjectInputListing.builder()
        .compilableProtoSources(List.of(ImmutableSourceListing.builder()
                .sourceRoot(sourceRoot)
                .addSourceFiles(sourceFile)
                .build()))
        .dependencyProtoSources(List.of())
        .compilableDescriptorFiles(List.of())
        .build();
    var temporarySpace = mock(TemporarySpace.class);
    when(temporarySpace.createTemporarySpace(any(String[].class))).thenReturn(tempDir);
    var manager = new IncrementalCacheManager(
        concurrentExecutor,
        temporarySpace,
        new IncrementalCacheSerializer()
    );

    // When
    var initialBuild = manager.determineSourcesToCompile(listing);
    manager.updateIncrementalCache();
    var unchangedBuild = manager.determineSourcesToCompile(listing);

    // Then
    assertThat(initialBuild.getProtoSources()).containsExactly(sourceFile);
    assertThat(unchangedBuild.isEmpty()).isTrue();
  }

  @DisplayName("changed sources are compiled again")
  @Test
  void changedSourcesAreCompiledAgain() throws Exception {
    // Given
    var sourceRoot = Files.createDirectories(tempDir.resolve("sources"));
    var sourceFile = Files.writeString(sourceRoot.resolve("example.proto"), "syntax = 1;");
    var listing = ImmutableProjectInputListing.builder()
        .compilableProtoSources(List.of(ImmutableSourceListing.builder()
                .sourceRoot(sourceRoot)
                .addSourceFiles(sourceFile)
                .build()))
        .dependencyProtoSources(List.of())
        .compilableDescriptorFiles(List.of())
        .build();
    var temporarySpace = mock(TemporarySpace.class);
    when(temporarySpace.createTemporarySpace(any(String[].class))).thenReturn(tempDir);
    var manager = new IncrementalCacheManager(
        concurrentExecutor,
        temporarySpace,
        new IncrementalCacheSerializer()
    );
    manager.determineSourcesToCompile(listing);
    manager.updateIncrementalCache();
    manager.determineSourcesToCompile(listing);
    Files.writeString(sourceFile, "syntax = 2;");

    // When
    var changedBuild = manager.determineSourcesToCompile(listing);

    // Then
    assertThat(changedBuild.getProtoSources()).containsExactly(sourceFile);
  }
}
