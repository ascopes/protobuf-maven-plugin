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

import io.github.ascopes.protobufmavenplugin.fs.FileUtils;
import io.github.ascopes.protobufmavenplugin.fs.TemporarySpace;
import io.github.ascopes.protobufmavenplugin.system.HostSystem;
import io.github.ascopes.protobufmavenplugin.system.SystemPathBinaryResolver;
import io.github.ascopes.protobufmavenplugin.utils.ResolutionException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import javax.inject.Inject;
import javax.inject.Named;
import org.apache.maven.execution.scope.MojoExecutionScoped;
import org.eclipse.sisu.Description;

/**
 * Factory that builds a shell script to invoke a Java app as if it was a native executable.
 *
 * @author Ashley Scopes
 * @since 5.1.14
 */
@Description("Builds shell scripts that run Java apps")
@MojoExecutionScoped
@Named
final class ExecutableShellScriptBuildingStrategy implements ExecutableBuildingStrategy {

  private final HostSystem hostSystem;
  private final ArgLineFactory javaArgLineFactory;
  private final TemporarySpace temporarySpace;
  private final SystemPathBinaryResolver systemPathBinaryResolver;

  @Inject
  ExecutableShellScriptBuildingStrategy(
      HostSystem hostSystem,
      ArgLineFactory javaArgLineFactory,
      TemporarySpace temporarySpace,
      SystemPathBinaryResolver systemPathBinaryResolver
  ) {
    this.hostSystem = hostSystem;
    this.javaArgLineFactory = javaArgLineFactory;
    this.temporarySpace = temporarySpace;
    this.systemPathBinaryResolver = systemPathBinaryResolver;
  }

  @Override
  public boolean isCompatible() {
    return !hostSystem.isProbablyWindows();
  }

  @Override
  public Path toExecutable(JavaApp javaApp) throws ResolutionException {
    var javaPath = hostSystem.getJavaExecutablePath();
    var scratchDir = temporarySpace.createTemporarySpace("java-apps", javaApp.getUniqueName());
    var argLineFilePath = javaArgLineFactory
        .createArgLineFile(scratchDir, StandardCharsets.UTF_8, javaApp);

    var sh = systemPathBinaryResolver.resolve("sh").orElseThrow();

    var script = scratchDir.resolve("invoke.sh");

    try (var writer = Files.newBufferedWriter(script, StandardCharsets.UTF_8)) {
      writer.append("#!")
          .append(pathToPosixPath(sh))
          .append('\n')
          .append("set -o errexit\n");
      quoteShellArg(writer, pathToPosixPath(javaPath));
      writer.append(' ');
      quoteShellArg(writer, "@" + pathToPosixPath(argLineFilePath));
      writer.append('\n');
    } catch (IOException ex) {
      throw new ResolutionException("Failed to write shell script \"" + script + "\"", ex);
    }

    FileUtils.makeExecutable(script);

    return script;
  }

  private String pathToPosixPath(Path path) {
    return StreamSupport.stream(path.toAbsolutePath().spliterator(), false)
        .map(Path::getFileName)
        .map(Path::toString)
        .peek(subPath -> {
          // I honestly hope this is never reachable, but I'm adding this in defensively for now
          // so that I can avoid some GHSA being raised about this if there is some obscure platform
          // or configuration messing me about.
          if (subPath.contains("/")) {
            throw new IllegalStateException("Cannot handle paths with forward slashes");
          }
        })
        .collect(Collectors.joining("/", "/", ""));
  }

  private void quoteShellArg(Appendable appendable, String arg) throws IOException {
    // POSIX file names can be a bit more complicated and may need escaping
    // in certain edge cases to remain valid.
    appendable.append('\'');
    for (var i = 0; i < arg.length(); ++i) {
      var c = arg.charAt(i);
      switch (c) {
        case '\\' -> appendable.append("\\\\");
        case '\'' -> appendable.append("'\"'\"'");
        case '\n' -> appendable.append("'$'\\n''");
        case '\r' -> appendable.append("'$'\\r''");
        case '\t' -> appendable.append("'$'\\t''");
        default -> appendable.append(c);
      }
    }
    appendable.append('\'');
  }
}
