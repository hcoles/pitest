package org.pitest.coverage;

import org.pitest.plugin.ProvidesFeature;
import org.pitest.plugin.ToolClasspathPlugin;

/**
 * Allows the default coverage generator to be replaced by a plugin. The
 * factory is used only if its feature is enabled. Feature settings are
 * available from the arguments.
 */
public interface CoverageGeneratorFactory extends ToolClasspathPlugin, ProvidesFeature {

  CoverageGenerator create(CoverageGeneratorArguments arguments);

}
