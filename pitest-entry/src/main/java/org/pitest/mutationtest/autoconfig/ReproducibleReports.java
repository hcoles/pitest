package org.pitest.mutationtest.autoconfig;

import org.pitest.mutationtest.config.ConfigurationUpdater;
import org.pitest.mutationtest.config.ReportOptions;
import org.pitest.plugin.Feature;
import org.pitest.plugin.FeatureSetting;

/**
 * Asks reports to leave out values that change from run to run for the same
 * input, such as test timings, so that build tools can check that their output
 * is reproducible.
 */
public class ReproducibleReports implements ConfigurationUpdater {

  @Override
  public void updateConfig(FeatureSetting conf, ReportOptions toModify) {
    toModify.setReproducibleReports(true);
  }

  @Override
  public Feature provides() {
    return Feature.named("reproducible_reports")
            .withOnByDefault(false)
            .withDescription(description());
  }

  @Override
  public String description() {
    return "Leave values that change between runs, such as test timings, out of reports";
  }

}
