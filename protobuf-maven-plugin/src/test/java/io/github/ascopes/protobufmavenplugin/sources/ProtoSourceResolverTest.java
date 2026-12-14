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
package io.github.ascopes.protobufmavenplugin.sources;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.google.protobuf.DescriptorProtos.FileDescriptorProto;
import com.google.protobuf.DescriptorProtos.FileDescriptorSet;
import io.github.ascopes.protobufmavenplugin.fs.TemporarySpace;
import io.github.ascopes.protobufmavenplugin.sources.filter.ProtoFileFilter;
import io.github.ascopes.protobufmavenplugin.system.ConcurrentExecutor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@DisplayName("ProtoSourceResolver tests")
class ProtoSourceResolverTest {

  @TempDir
  Path tempDir;

  private final ConcurrentExecutor concurrentExecutor = new ConcurrentExecutor();

  @AfterEach
  void tearDown() {
    concurrentExecutor.destroy();
  }

  @DisplayName("only matching proto files are listed from source directories")
  @Test
  void onlyMatchingProtoFilesAreListedFromSourceDirectories() throws Exception {
    // Given
    var root = Files.createDirectories(tempDir.resolve("sources"));
    var matchingFile = Files.writeString(root.resolve("example.proto"), "syntax");
    Files.writeString(root.resolve("readme.txt"), "not a proto file");
    var resolver = new ProtoSourceResolver(concurrentExecutor, mock(TemporarySpace.class));

    // When
    var listings = resolver.resolveSources(List.of(root), new ProtoFileFilter());

    // Then
    assertThat(listings)
        .singleElement()
        .satisfies(listing -> {
          assertThat(listing.getSourceRoot()).isEqualTo(root);
          assertThat(listing.getSourceFiles()).containsExactly(matchingFile);
        });
  }

  @DisplayName("descriptor files expose their filtered virtual proto sources")
  @Test
  void descriptorFilesExposeTheirFilteredVirtualProtoSources() throws Exception {
    // Given
    var descriptorPath = tempDir.resolve("sources.protobin");
    try (var outputStream = Files.newOutputStream(descriptorPath)) {
      FileDescriptorSet.newBuilder()
          .addFile(FileDescriptorProto.newBuilder().setName("example.proto"))
          .addFile(FileDescriptorProto.newBuilder().setName("readme.txt"))
          .build()
          .writeTo(outputStream);
    }
    var resolver = new ProtoSourceResolver(concurrentExecutor, mock(TemporarySpace.class));

    // When
    var listings = resolver.resolveDescriptors(
        List.of(descriptorPath),
        (root, path) -> path.toString().endsWith(".proto")
    );

    // Then
    assertThat(listings)
        .singleElement()
        .satisfies(listing -> {
          assertThat(listing.getDescriptorFilePath()).isEqualTo(descriptorPath);
          assertThat(listing.getSourceFiles()).containsExactly("example.proto");
        });
  }
}
