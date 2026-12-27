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

import io.github.ascopes.protobufmavenplugin.fs.TemporarySpace;
import io.github.ascopes.protobufmavenplugin.system.HostSystem;
import io.github.ascopes.protobufmavenplugin.utils.ResolutionException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.inject.Inject;
import javax.inject.Named;
import org.apache.maven.execution.scope.MojoExecutionScoped;
import org.eclipse.sisu.Description;

/**
 * Factory that builds a Windows/DOS batch file to invoke a Java app as if it was a native
 * executable.
 *
 * @author Ashley Scopes
 * @since 5.1.14
 */
@Description("Builds batch scripts that run Java apps")
@MojoExecutionScoped
@Named
final class ExecutableBatchScriptBuildingStrategy implements ExecutableBuildingStrategy {
  private final HostSystem hostSystem;
  private final ArgLineFactory javaArgLineFactory;
  private final TemporarySpace temporarySpace;

  @Inject
  ExecutableBatchScriptBuildingStrategy(
      HostSystem hostSystem,
      ArgLineFactory javaArgLineFactory,
      TemporarySpace temporarySpace
  ) {
    this.hostSystem = hostSystem;
    this.javaArgLineFactory = javaArgLineFactory;
    this.temporarySpace = temporarySpace;
  }

  @Override
  public boolean isCompatible() {
    return hostSystem.isProbablyWindows();
  }

  @Override
  public Path toExecutable(JavaApp javaApp) throws ResolutionException {
    var javaPath = hostSystem.getJavaExecutablePath();
    var scratchDir = temporarySpace.createTemporarySpace("java-apps", javaApp.getUniqueName());
    var argLineFilePath = javaArgLineFactory
        .createArgLineFile(scratchDir, StandardCharsets.ISO_8859_1, javaApp);

    var script = scratchDir.resolve("invoke.bat");
    try (var writer = Files.newBufferedWriter(script, StandardCharsets.ISO_8859_1)) {
      writer.append("@echo off\r\n");
      quoteBatchArg(writer, javaPath.toString());
      writer.append(" ");
      quoteBatchArg(writer, "@" + argLineFilePath);
      writer.append("\r\n");
    } catch (IOException ex) {
      throw new ResolutionException("Failed to write batch script \"" + script + "\"", ex);
    }

    return script;
  }

  private void quoteBatchArg(Appendable appendable, String arg) throws IOException {
    // All the escapable characters in batch files other than quotes
    // are considered to be illegal characters in Windows file names,
    // so we can make the assumption that we don't need to change much
    // here.
    appendable.append("\"")
        .append(arg.replace("\"", "\"\"\""))
        .append("\"");
  }
}
