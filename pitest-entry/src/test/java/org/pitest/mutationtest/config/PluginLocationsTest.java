package org.pitest.mutationtest.config;

import org.junit.Test;
import org.pitest.mutationtest.engine.gregor.config.GregorEngineFactory;

import java.util.List;

import static java.util.Arrays.asList;
import static org.assertj.core.api.Assertions.assertThat;

public class PluginLocationsTest {

  private final PluginLocations underTest = PluginLocations.excludingPitCore();

  @Test
  public void doesNotListPluginsBuiltIntoPit() {
    assertThat(underTest.describe(asList(new GregorEngineFactory(), new ReportOptions()))).isEmpty();
  }

  @Test
  public void listsPluginsFromOtherLocationsWithTheirClassNames() {
    List<String> actual = underTest.describe(asList(new APlugin(), new AnotherPlugin(), new APlugin()));
    assertThat(actual).containsExactly("test-classes (APlugin, AnotherPlugin)");
  }

  @Test
  public void describesPluginsInTheContextLoader() {
    PluginServices plugins = PluginServices.makeForContextLoader();
    assertThat(PluginLocations.allPlugins(plugins)).isNotEmpty();
  }

  static class APlugin {
  }

  static class AnotherPlugin {
  }

}
