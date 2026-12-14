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
package io.github.ascopes.protobufmavenplugin.plexus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.codehaus.plexus.component.configurator.converters.ConfigurationConverter;
import org.codehaus.plexus.configuration.DefaultPlexusConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("PluginConfigurator tests")
class PluginConfiguratorTest {

  @DisplayName("registered converters are used to configure components")
  @Test
  void registeredConvertersAreUsedToConfigureComponents() throws Exception {
    // Given
    var expectedValue = new CustomValue("configured");
    var converter = mock(ConfigurationConverter.class);
    when(converter.canConvert(CustomValue.class)).thenReturn(true);
    when(converter.fromConfiguration(
        any(),
        any(),
        eq(CustomValue.class),
        any(),
        any(),
        any(),
        any()
    )).thenReturn(expectedValue);
    var configurator = new PluginConfigurator(List.of(converter));
    var component = new TestComponent();
    var configuration = new DefaultPlexusConfiguration("component");
    configuration.addChild("value", "value");

    // When
    configurator.configureComponent(component, configuration, null);

    // Then
    assertThat(component.getValue()).isSameAs(expectedValue);
  }

  public record CustomValue(String value) {
  }

  public static final class TestComponent {
    private CustomValue value = new CustomValue("initial");

    public CustomValue getValue() {
      return value;
    }

    public void setValue(CustomValue value) {
      this.value = value;
    }
  }
}
