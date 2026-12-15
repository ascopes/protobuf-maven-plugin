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
package io.github.ascopes.protobufmavenplugin.plugins;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.ascopes.protobufmavenplugin.dependencies.MavenArtifactPathResolver;
import io.github.ascopes.protobufmavenplugin.dependencies.PlatformClassifierFactory;
import io.github.ascopes.protobufmavenplugin.generation.GenerationRequest;
import io.github.ascopes.protobufmavenplugin.java.JavaAppToExecutableFactory;
import io.github.ascopes.protobufmavenplugin.plugins.distributions.ImmutablePathProtocPlugin;
import io.github.ascopes.protobufmavenplugin.system.ConcurrentExecutor;
import io.github.ascopes.protobufmavenplugin.system.SystemPathBinaryResolver;
import io.github.ascopes.protobufmavenplugin.urls.UriResourceFetcher;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ProtocPluginResolver tests")
class ProtocPluginResolverTest {

  private final ConcurrentExecutor concurrentExecutor = new ConcurrentExecutor();

  @AfterEach
  void tearDown() {
    concurrentExecutor.destroy();
  }

  @DisplayName("path plugins resolve to executable paths and default output directories")
  @Test
  void pathPluginsResolveToExecutablePathsAndDefaultOutputDirectories() throws Exception {
    // Given
    var artifactPathResolver = mock(MavenArtifactPathResolver.class);
    var classifierFactory = mock(PlatformClassifierFactory.class);
    var systemPathResolver = mock(SystemPathBinaryResolver.class);
    var uriResourceFetcher = mock(UriResourceFetcher.class);
    var javaAppFactory = mock(JavaAppToExecutableFactory.class);
    var resolver = new ProtocPluginResolver(
        concurrentExecutor,
        artifactPathResolver,
        classifierFactory,
        systemPathResolver,
        uriResourceFetcher,
        javaAppFactory
    );
    var pluginPath = Path.of("/usr/bin/protoc-gen-example");
    var outputDirectory = Path.of("target", "generated-sources");
    var request = mock(GenerationRequest.class);
    when(request.getProtocPlugins()).thenReturn(List.of(
        ImmutablePathProtocPlugin.builder().name("protoc-gen-example").build()
    ));
    when(request.getOutputDirectory()).thenReturn(outputDirectory);
    when(systemPathResolver.resolve("protoc-gen-example"))
        .thenReturn(Optional.of(pluginPath));

    // When
    var resolvedPlugins = resolver.resolvePlugins(request);

    // Then
    assertThat(resolvedPlugins)
        .singleElement()
        .satisfies(plugin -> {
          assertThat(plugin.getPath()).isEqualTo(pluginPath);
          assertThat(plugin.getOutputDirectory()).isEqualTo(outputDirectory);
          assertThat(plugin.getId()).startsWith("0_");
        });
  }

  @DisplayName("missing optional path plugins are omitted")
  @Test
  void missingOptionalPathPluginsAreOmitted() throws Exception {
    // Given
    var artifactPathResolver = mock(MavenArtifactPathResolver.class);
    var classifierFactory = mock(PlatformClassifierFactory.class);
    var systemPathResolver = mock(SystemPathBinaryResolver.class);
    var uriResourceFetcher = mock(UriResourceFetcher.class);
    var javaAppFactory = mock(JavaAppToExecutableFactory.class);
    var resolver = new ProtocPluginResolver(
        concurrentExecutor,
        artifactPathResolver,
        classifierFactory,
        systemPathResolver,
        uriResourceFetcher,
        javaAppFactory
    );
    var request = mock(GenerationRequest.class);
    when(request.getProtocPlugins()).thenReturn(List.of(
        ImmutablePathProtocPlugin.builder()
            .name("missing-plugin")
            .optional(true)
            .build()
    ));
    when(request.getOutputDirectory()).thenReturn(Path.of("target", "generated-sources"));
    when(systemPathResolver.resolve("missing-plugin")).thenReturn(Optional.empty());

    // When
    var resolvedPlugins = resolver.resolvePlugins(request);

    // Then
    assertThat(resolvedPlugins).isEmpty();
  }
}
