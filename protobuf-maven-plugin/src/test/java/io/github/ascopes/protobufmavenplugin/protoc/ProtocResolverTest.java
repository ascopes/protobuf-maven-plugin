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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.github.ascopes.protobufmavenplugin.dependencies.MavenArtifactPathResolver;
import io.github.ascopes.protobufmavenplugin.dependencies.PlatformClassifierFactory;
import io.github.ascopes.protobufmavenplugin.protoc.distributions.ImmutablePathProtocDistribution;
import io.github.ascopes.protobufmavenplugin.system.SystemPathBinaryResolver;
import io.github.ascopes.protobufmavenplugin.urls.UriResourceFetcher;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ProtocResolver tests")
class ProtocResolverTest {

  @DisplayName("path distributions are resolved using the configured executable name")
  @Test
  void pathDistributionsAreResolvedUsingTheConfiguredExecutableName() throws Exception {
    // Given
    var artifactPathResolver = mock(MavenArtifactPathResolver.class);
    var classifierFactory = mock(PlatformClassifierFactory.class);
    var systemPathResolver = mock(SystemPathBinaryResolver.class);
    var uriResourceFetcher = mock(UriResourceFetcher.class);
    var resolver = new ProtocResolver(
        artifactPathResolver,
        classifierFactory,
        systemPathResolver,
        uriResourceFetcher
    );
    var protoc = Path.of("/usr/bin/custom-protoc");
    when(systemPathResolver.resolve("custom-protoc")).thenReturn(Optional.of(protoc));
    var distribution = ImmutablePathProtocDistribution.builder()
        .name("custom-protoc")
        .build();

    // When
    var result = resolver.resolve(distribution, null);

    // Then
    assertThat(result).contains(protoc);
    verify(systemPathResolver).resolve("custom-protoc");
    verifyNoInteractions(artifactPathResolver, classifierFactory, uriResourceFetcher);
  }

  @DisplayName("path distributions are unresolved when the executable is missing")
  @Test
  void pathDistributionsAreUnresolvedWhenTheExecutableIsMissing() throws Exception {
    // Given
    var artifactPathResolver = mock(MavenArtifactPathResolver.class);
    var classifierFactory = mock(PlatformClassifierFactory.class);
    var systemPathResolver = mock(SystemPathBinaryResolver.class);
    var uriResourceFetcher = mock(UriResourceFetcher.class);
    var resolver = new ProtocResolver(
        artifactPathResolver,
        classifierFactory,
        systemPathResolver,
        uriResourceFetcher
    );
    when(systemPathResolver.resolve("protoc")).thenReturn(Optional.empty());

    // When
    var result = resolver.resolve(ImmutablePathProtocDistribution.builder().build(), null);

    // Then
    assertThat(result).isEmpty();
    verify(systemPathResolver).resolve("protoc");
    verifyNoInteractions(artifactPathResolver, classifierFactory, uriResourceFetcher);
  }
}
