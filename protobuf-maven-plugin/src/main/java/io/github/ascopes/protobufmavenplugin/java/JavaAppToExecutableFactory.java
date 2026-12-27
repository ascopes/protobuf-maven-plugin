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

import io.github.ascopes.protobufmavenplugin.utils.ResolutionException;
import java.nio.file.Path;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Named;
import org.apache.maven.execution.scope.MojoExecutionScoped;
import org.eclipse.sisu.Description;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Factory for providing a native platform executable from a Java app.
 *
 * @author Ashley Scopes
 * @since 4.1.1, rewritten in 5.1.14
 */
@Description("Builds native executables from Java apps")
@MojoExecutionScoped
@Named
public final class JavaAppToExecutableFactory {

  private static final Logger log = LoggerFactory.getLogger(JavaAppToExecutableFactory.class);
  private final List<ExecutableBuildingStrategy> executableBuildingStrategies;

  @Inject
  JavaAppToExecutableFactory(List<ExecutableBuildingStrategy> executableBuildingStrategies) {
    // Quirk: Sisu injects a List<T> as a lazy-evaluating implementation of list. We encounter
    // issues with doing this in that if we call `.toExecutable(...)` from a worker thread that is
    // not the main thread, the Sisu MojoExecutionScoped scope momento marker is not available. This
    // will result in Sisu crashing with a wiring exception late in the execution, e.g:
    //
    // 1) [Guice/ErrorInCustomProvider]: OutOfScopeException: Cannot access
    //     Key[type=ExecutableBatchScriptBuildingStrategy, annotation=[none]] outside of a
    //     scoping block
    // at ClassRealm[plugin>io.github.ascopes:protobuf-maven-plugin:5.1.14-SNAPSHOT, parent:
    //    ClassLoaders$AppClassLoader@78308db1]
    //     \_ installed by: WireModule -> PlexusBindingModule
    //        while locating ExecutableBatchScriptBuildingStrategy
    //        while locating Object annotated with *
    //
    // Fix this by immediately copying the resolved list during construction instead, forcing
    // immediate resolution.
    this.executableBuildingStrategies = List.copyOf(executableBuildingStrategies);

    if (executableBuildingStrategies.isEmpty()) {
      throw new IllegalStateException("Cannot find any executable binding strategies");
    }
  }

  public Path toExecutable(JavaApp javaApp) throws ResolutionException {
    return executableBuildingStrategies.stream()
        .peek(strategy -> log.debug("Checking strategy {} for compatibility", strategy))
        .filter(ExecutableBuildingStrategy::isCompatible)
        .findFirst()
        .orElseThrow(() -> new ResolutionException(
            "Cannot find a compatible strategy to build native executables from Java apps"))
        .toExecutable(javaApp);
  }
}
