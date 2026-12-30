package org.pitest.mutationtest.config;

import org.pitest.plugin.ClientClasspathPlugin;

import java.io.File;
import java.net.MalformedURLException;
import java.net.URISyntaxException;
import java.net.URL;
import java.security.CodeSource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Describes where plugins were loaded from, so that users can check that the
 * plugins they expect (for example a test framework plugin) are on the
 * classpath. Plugins that live in the same jar or directory as PIT's own core
 * are not listed.
 */
public final class PluginLocations {

  private static final String UNKNOWN = "an unknown location";

  private final Set<String> coreLocations;

  public PluginLocations(Collection<Class<?>> coreClasses) {
    this.coreLocations = coreClasses.stream()
            .map(PluginLocations::locationOf)
            .collect(Collectors.toSet());
  }

  public static PluginLocations excludingPitCore() {
    List<Class<?>> core = new ArrayList<>();
    core.add(PluginServices.class);
    core.add(ClientClasspathPlugin.class);
    return new PluginLocations(core);
  }

  public static Collection<Object> allPlugins(PluginServices plugins) {
    return Stream.concat(plugins.findToolClasspathPlugins().stream(),
                    plugins.findClientClasspathPlugins().stream())
            .collect(Collectors.toList());
  }

  /**
   * @return one line per location holding plugins, each naming the location
   *         and the plugin classes found there, ordered by location
   */
  public List<String> describe(Collection<?> plugins) {
    Map<String, Set<String>> byLocation = new TreeMap<>();
    for (Object plugin : plugins) {
      String location = locationOf(plugin.getClass());
      if (!this.coreLocations.contains(location)) {
        byLocation.computeIfAbsent(location, k -> new TreeSet<>())
                .add(plugin.getClass().getSimpleName());
      }
    }

    return byLocation.entrySet().stream()
            .map(e -> displayName(e.getKey()) + " (" + String.join(", ", e.getValue()) + ")")
            .collect(Collectors.toList());
  }

  private static String locationOf(Class<?> clazz) {
    CodeSource source = clazz.getProtectionDomain().getCodeSource();
    if (source == null || source.getLocation() == null) {
      return UNKNOWN;
    }
    return source.getLocation().toExternalForm();
  }

  private static String displayName(String location) {
    if (Objects.equals(location, UNKNOWN)) {
      return location;
    }
    try {
      return new File(new URL(location).toURI()).getName();
    } catch (URISyntaxException | IllegalArgumentException | MalformedURLException e) {
      return location;
    }
  }

}
