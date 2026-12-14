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

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Path;
import org.apache.maven.execution.MavenSession;
import org.apache.maven.project.MavenProject;
import org.apache.maven.project.MavenProjectHelper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("OutputDescriptorAttachmentRegistrar tests")
class OutputDescriptorAttachmentRegistrarTest {

  @DisplayName("default attachment details are used when none are provided")
  @Test
  void defaultAttachmentDetailsAreUsedWhenNoneAreProvided() {
    // Given
    var session = mock(MavenSession.class);
    var project = mock(MavenProject.class);
    var helper = mock(MavenProjectHelper.class);
    var artifact = Path.of("target", "descriptor.protobin");
    when(session.getCurrentProject()).thenReturn(project);
    var registrar = new OutputDescriptorAttachmentRegistrar(helper, "protobin", "protobuf");

    // When
    registrar.registerAttachedArtifact(session, artifact, null, null);

    // Then
    verify(helper).attachArtifact(project, "protobin", "protobuf", artifact.toFile());
  }

  @DisplayName("provided attachment details override the defaults")
  @Test
  void providedAttachmentDetailsOverrideTheDefaults() {
    // Given
    var session = mock(MavenSession.class);
    var project = mock(MavenProject.class);
    var helper = mock(MavenProjectHelper.class);
    var artifact = Path.of("target", "descriptor.protobin");
    when(session.getCurrentProject()).thenReturn(project);
    var registrar = new OutputDescriptorAttachmentRegistrar(helper, "protobin", "protobuf");

    // When
    registrar.registerAttachedArtifact(session, artifact, "custom", "custom-classifier");

    // Then
    verify(helper).attachArtifact(project, "custom", "custom-classifier", artifact.toFile());
  }
}
