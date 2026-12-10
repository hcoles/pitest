package org.pitest.coverage;

import org.pitest.plugin.ToolClasspathPlugin;

/**
 * Allows the default coverage generator to be replaced by a plugin.
 */
public interface CoverageGeneratorFactory extends ToolClasspathPlugin {

  CoverageGenerator create(CoverageGeneratorArguments arguments);

}
