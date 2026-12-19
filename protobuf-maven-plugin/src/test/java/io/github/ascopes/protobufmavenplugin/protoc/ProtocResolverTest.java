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
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.github.ascopes.protobufmavenplugin.dependencies.MavenArtifactPathResolver;
import io.github.ascopes.protobufmavenplugin.dependencies.PlatformClassifierFactory;
import io.github.ascopes.protobufmavenplugin.digests.Digest;
import io.github.ascopes.protobufmavenplugin.digests.DigestException;
import io.github.ascopes.protobufmavenplugin.protoc.distributions.ImmutableBinaryMavenProtocDistribution;
import io.github.ascopes.protobufmavenplugin.protoc.distributions.ImmutablePathProtocDistribution;
import io.github.ascopes.protobufmavenplugin.protoc.distributions.ImmutableUriProtocDistribution;
import io.github.ascopes.protobufmavenplugin.system.SystemPathBinaryResolver;
import io.github.ascopes.protobufmavenplugin.urls.UriResourceFetcher;
import io.github.ascopes.protobufmavenplugin.utils.ResolutionException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@DisplayName("ProtocResolver tests")
class ProtocResolverTest {

  @DisplayName("binary Maven distributions resolve with the platform classifier")
  @Test
  void binaryMavenDistributionsResolveWithThePlatformClassifier() throws Exception {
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
    var distribution = ImmutableBinaryMavenProtocDistribution.builder()
        .version("4.29.0")
        .build();
    var resolved = Path.of("/tmp/protoc");

    when(classifierFactory.getClassifier("protoc")).thenReturn("linux-x86_64");
    when(artifactPathResolver.resolveArtifact(
        ImmutableBinaryMavenProtocDistribution.builder()
            .from(distribution)
            .classifier("linux-x86_64")
            .build()
    )).thenReturn(resolved);

    // When
    var result = resolver.resolve(distribution, null);

    // Then
    assertThat(result).contains(resolved);
    verify(classifierFactory).getClassifier("protoc");
    verify(artifactPathResolver).resolveArtifact(
        ImmutableBinaryMavenProtocDistribution.builder()
            .from(distribution)
            .classifier("linux-x86_64")
            .build()
    );
    verifyNoInteractions(systemPathResolver, uriResourceFetcher);
  }

  @DisplayName("binary Maven distributions use the configured classifier")
  @Test
  void binaryMavenDistributionsUseTheConfiguredClassifier() throws Exception {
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
    var distribution = ImmutableBinaryMavenProtocDistribution.builder()
        .version("4.29.0")
        .classifier("custom-classifier")
        .build();
    var resolved = Path.of("/tmp/custom-protoc");
    when(artifactPathResolver.resolveArtifact(distribution)).thenReturn(resolved);

    // When
    var result = resolver.resolve(distribution, null);

    // Then
    assertThat(result).contains(resolved);
    verify(artifactPathResolver).resolveArtifact(distribution);
    verifyNoInteractions(classifierFactory, systemPathResolver, uriResourceFetcher);
  }

  @DisplayName("URI distributions are resolved using the resource fetcher")
  @Test
  void uriDistributionsAreResolvedUsingTheResourceFetcher() throws Exception {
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
    var uri = URI.create("https://example.com/protoc");
    var distribution = ImmutableUriProtocDistribution.builder()
        .url(uri)
        .build();
    var resolved = Path.of("/tmp/protoc");
    when(uriResourceFetcher.fetchFileFromUri(uri, ".exe", true))
        .thenReturn(Optional.of(resolved));

    // When
    var result = resolver.resolve(distribution, null);

    // Then
    assertThat(result).contains(resolved);
    verify(uriResourceFetcher).fetchFileFromUri(uri, ".exe", true);
    verifyNoInteractions(
        artifactPathResolver,
        classifierFactory,
        systemPathResolver
    );
  }

  @DisplayName("URI distributions are unresolved when the resource is unavailable")
  @Test
  void uriDistributionsAreUnresolvedWhenTheResourceIsUnavailable() throws Exception {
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
    var uri = URI.create("https://example.com/missing-protoc");
    var distribution = ImmutableUriProtocDistribution.builder()
        .url(uri)
        .build();
    when(uriResourceFetcher.fetchFileFromUri(uri, ".exe", true))
        .thenReturn(Optional.empty());

    // When
    var result = resolver.resolve(distribution, null);

    // Then
    assertThat(result).isEmpty();
    verify(uriResourceFetcher).fetchFileFromUri(uri, ".exe", true);
    verifyNoInteractions(
        artifactPathResolver,
        classifierFactory,
        systemPathResolver
    );
  }

  @DisplayName("path distribution digests are verified")
  @Test
  void pathDistributionDigestsAreVerified(@TempDir Path tempDir) throws Exception {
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
    var protoc = Files.writeString(tempDir.resolve("protoc"), "hello");
    var digest = Digest.compute("SHA-256", "hello");
    var distribution = ImmutablePathProtocDistribution.builder()
        .name("protoc")
        .digest(digest)
        .build();
    when(systemPathResolver.resolve("protoc")).thenReturn(Optional.of(protoc));

    // When
    var result = resolver.resolve(distribution, null);

    // Then
    assertThat(result).contains(protoc);
  }

  @DisplayName("path distribution digest mismatches are reported")
  @Test
  void pathDistributionDigestMismatchesAreReported(@TempDir Path tempDir) throws Exception {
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
    var protoc = Files.writeString(tempDir.resolve("protoc"), "actual");
    var distribution = ImmutablePathProtocDistribution.builder()
        .name("protoc")
        .digest(Digest.compute("SHA-256", "expected"))
        .build();
    when(systemPathResolver.resolve("protoc")).thenReturn(Optional.of(protoc));

    // When / Then
    assertThatExceptionOfType(DigestException.class)
        .isThrownBy(() -> resolver.resolve(distribution, null));
  }

  @DisplayName("path distribution digest read failures are reported as resolution failures")
  @Test
  void pathDistributionDigestReadFailuresAreReported(@TempDir Path tempDir) throws Exception {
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
    var missing = tempDir.resolve("missing-protoc");
    var distribution = ImmutablePathProtocDistribution.builder()
        .name("protoc")
        .digest(Digest.compute("SHA-256", "expected"))
        .build();
    when(systemPathResolver.resolve("protoc")).thenReturn(Optional.of(missing));

    // When / Then
    assertThatExceptionOfType(ResolutionException.class)
        .isThrownBy(() -> resolver.resolve(distribution, null))
        .withMessageContaining("Failed to compute digest")
        .withCauseInstanceOf(java.io.IOException.class);
  }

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
