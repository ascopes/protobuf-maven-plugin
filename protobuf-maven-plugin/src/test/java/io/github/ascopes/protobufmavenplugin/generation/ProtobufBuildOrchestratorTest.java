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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.github.ascopes.protobufmavenplugin.plugins.ProtocPluginResolver;
import io.github.ascopes.protobufmavenplugin.protoc.ProtocExecutor;
import io.github.ascopes.protobufmavenplugin.protoc.ProtocResolver;
import io.github.ascopes.protobufmavenplugin.sources.ProjectInputResolver;
import io.github.ascopes.protobufmavenplugin.sources.incremental.IncrementalCacheManager;
import java.util.List;
import org.apache.maven.execution.MavenSession;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ProtobufBuildOrchestrator tests")
class ProtobufBuildOrchestratorTest {

  @DisplayName("missing source inputs fail immediately when configured")
  @Test
  void missingSourceInputsFailImmediatelyWhenConfigured() throws Exception {
    // Given
    var session = mock(MavenSession.class);
    var protocResolver = mock(ProtocResolver.class);
    var inputResolver = mock(ProjectInputResolver.class);
    var pluginResolver = mock(ProtocPluginResolver.class);
    var cacheManager = mock(IncrementalCacheManager.class);
    var protocExecutor = mock(ProtocExecutor.class);
    var orchestrator = new ProtobufBuildOrchestrator(
        session,
        protocResolver,
        inputResolver,
        pluginResolver,
        cacheManager,
        protocExecutor
    );
    var request = emptyRequest(true);

    // When
    var result = orchestrator.generate(request);

    // Then
    assertThat(result).isEqualTo(GenerationResult.NO_SOURCES);
    verifyNoInteractions(
        session,
        protocResolver,
        inputResolver,
        pluginResolver,
        cacheManager,
        protocExecutor
    );
  }

  @DisplayName("missing source inputs are ignored when configured")
  @Test
  void missingSourceInputsAreIgnoredWhenConfigured() throws Exception {
    // Given
    var orchestrator = new ProtobufBuildOrchestrator(
        mock(MavenSession.class),
        mock(ProtocResolver.class),
        mock(ProjectInputResolver.class),
        mock(ProtocPluginResolver.class),
        mock(IncrementalCacheManager.class),
        mock(ProtocExecutor.class)
    );
    var request = emptyRequest(false);

    // When
    var result = orchestrator.generate(request);

    // Then
    assertThat(result).isEqualTo(GenerationResult.NOTHING_TO_DO);
  }

  private GenerationRequest emptyRequest(boolean failOnMissingSources) {
    var request = mock(GenerationRequest.class);
    when(request.getSourceDirectories()).thenReturn(List.of());
    when(request.getSourceDependencies()).thenReturn(List.of());
    when(request.getSourceDescriptorPaths()).thenReturn(List.of());
    when(request.getSourceDescriptorDependencies()).thenReturn(List.of());
    when(request.isFailOnMissingSources()).thenReturn(failOnMissingSources);
    return request;
  }
}
