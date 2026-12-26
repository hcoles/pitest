package org.pitest.mutationtest.autoconfig;

import org.junit.Test;
import org.pitest.mutationtest.config.ReportOptions;
import org.pitest.plugin.FeatureSetting;
import org.pitest.plugin.ToggleStatus;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;

public class ReproducibleReportsTest {

  ReproducibleReports underTest = new ReproducibleReports();

  @Test
  public void isDisabledByDefault() {
    assertThat(underTest.provides().isOnByDefault()).isFalse();
  }

  @Test
  public void reportsAreNotReproducibleByDefault() {
    assertThat(new ReportOptions().isReproducibleReports()).isFalse();
  }

  @Test
  public void requestsReproducibleReports() {
    ReportOptions data = new ReportOptions();
    underTest.updateConfig(new FeatureSetting("reproducible_reports", ToggleStatus.ACTIVATE, Collections.emptyMap()), data);
    assertThat(data.isReproducibleReports()).isTrue();
  }

}
