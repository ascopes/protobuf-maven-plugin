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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.ascopes.protobufmavenplugin.dependencies.DependencyResolutionDepth;
import io.github.ascopes.protobufmavenplugin.dependencies.MavenArtifact;
import io.github.ascopes.protobufmavenplugin.dependencies.MavenArtifactPathResolver;
import io.github.ascopes.protobufmavenplugin.generation.GenerationRequest;
import io.github.ascopes.protobufmavenplugin.sources.filter.FileFilter;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ProjectInputResolver tests")
class ProjectInputResolverTest {

  @DisplayName("source and descriptor inputs are combined in the project listing")
  @Test
  void sourceAndDescriptorInputsAreCombinedInTheProjectListing() throws Exception {
    // Given
    var artifactPathResolver = mock(MavenArtifactPathResolver.class);
    var sourceResolver = mock(ProtoSourceResolver.class);
    var resolver = new ProjectInputResolver(artifactPathResolver, sourceResolver);
    var request = mock(GenerationRequest.class);
    var scopes = Set.of("compile");
    var sourceDirectory = Path.of("src", "main", "proto");
    var sourceDependency = mock(MavenArtifact.class);
    var importDependency = mock(MavenArtifact.class);
    var descriptorDependency = mock(MavenArtifact.class);
    var sourceDependencyPath = Path.of("deps", "source.jar");
    var importDependencyPath = Path.of("deps", "import.jar");
    var descriptorDependencyPath = Path.of("deps", "descriptor.jar");
    var importPath = Path.of("src", "main", "imports");
    var descriptorPath = Path.of("src", "main", "descriptor.protobin");
    var projectSource = ImmutableSourceListing.builder()
        .sourceRoot(sourceDirectory)
        .addSourceFiles(sourceDirectory.resolve("project.proto"))
        .build();
    var dependencySource = ImmutableSourceListing.builder()
        .sourceRoot(sourceDependencyPath)
        .addSourceFiles(sourceDependencyPath.resolve("dependency.proto"))
        .build();
    var importSource = ImmutableSourceListing.builder()
        .sourceRoot(importPath)
        .addSourceFiles(importPath.resolve("import.proto"))
        .build();
    var descriptorListing = ImmutableDescriptorListing.builder()
        .descriptorFilePath(descriptorPath)
        .addSourceFiles("descriptor.proto")
        .build();

    when(request.getIncludes()).thenReturn(List.of("**"));
    when(request.getExcludes()).thenReturn(List.of());
    when(request.getSourceDirectories()).thenReturn(List.of(sourceDirectory));
    doReturn(List.of(sourceDependency)).when(request).getSourceDependencies();
    doReturn(List.of(importDependency)).when(request).getImportDependencies();
    doReturn(List.of(descriptorDependency)).when(request).getSourceDescriptorDependencies();
    when(request.getSourceDescriptorPaths()).thenReturn(List.of(descriptorPath));
    when(request.getImportPaths()).thenReturn(List.of(importPath));
    when(request.getDependencyResolutionDepth()).thenReturn(DependencyResolutionDepth.TRANSITIVE);
    when(request.getDependencyScopes()).thenReturn(scopes);
    when(request.isIgnoreProjectDependencies()).thenReturn(false);

    when(artifactPathResolver.resolveDependencies(
        eq(List.of(sourceDependency)),
        eq(DependencyResolutionDepth.TRANSITIVE),
        eq(scopes),
        eq(false)
    )).thenReturn(List.of(sourceDependencyPath));
    when(artifactPathResolver.resolveDependencies(
        eq(List.of(importDependency)),
        eq(DependencyResolutionDepth.TRANSITIVE),
        eq(scopes),
        eq(true)
    )).thenReturn(List.of(importDependencyPath));
    when(artifactPathResolver.resolveDependencies(
        eq(List.of(descriptorDependency)),
        eq(DependencyResolutionDepth.DIRECT),
        eq(scopes),
        eq(false)
    )).thenReturn(List.of(descriptorDependencyPath));

    when(sourceResolver.resolveSources(eq(List.of(sourceDirectory)), any(FileFilter.class)))
        .thenReturn(List.of(projectSource));
    when(sourceResolver.resolveSources(eq(List.of(sourceDependencyPath)), any(FileFilter.class)))
        .thenReturn(List.of(dependencySource));
    when(sourceResolver.resolveSources(
        eq(List.of(importPath, importDependencyPath)),
        any(FileFilter.class)
    )).thenReturn(List.of(importSource));
    when(sourceResolver.resolveDescriptors(
        eq(List.of(descriptorPath, descriptorDependencyPath)),
        any(FileFilter.class)
    )).thenReturn(List.of(descriptorListing));

    // When
    var listing = resolver.resolveProjectInputs(request);

    // Then
    assertThat(listing.getCompilableProtoSources())
        .containsExactly(projectSource, dependencySource);
    assertThat(listing.getDependencyProtoSources())
        .containsExactly(importSource);
    assertThat(listing.getCompilableDescriptorFiles())
        .containsExactly(descriptorListing);
  }
}
