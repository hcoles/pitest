package org.pitest.coverage;

import java.io.File;

import org.pitest.classpath.CodeSource;
import org.pitest.coverage.execute.CoverageOptions;
import java.util.Collections;

import org.pitest.plugin.FeatureSetting;
import org.pitest.plugin.ToggleStatus;
import org.pitest.process.LaunchOptions;
import org.pitest.util.Timings;
import org.pitest.util.Verbosity;

public class CoverageGeneratorArguments {

  private final File             workingDir;
  private final CoverageOptions  coverageOptions;
  private final LaunchOptions    launchOptions;
  private final CodeSource       code;
  private final CoverageExporter exporter;
  private final TestStatListener testStats;
  private final Timings          timings;
  private final Verbosity        verbosity;
  private final int              threads;
  private final FeatureSetting   conf;

  public CoverageGeneratorArguments(File workingDir,
      CoverageOptions coverageOptions, LaunchOptions launchOptions,
      CodeSource code, CoverageExporter exporter, TestStatListener testStats,
      Timings timings, Verbosity verbosity, int threads) {
    this(workingDir, coverageOptions, launchOptions, code, exporter, testStats,
        timings, verbosity, threads,
        new FeatureSetting("", ToggleStatus.ACTIVATE, Collections.emptyMap()));
  }

  private CoverageGeneratorArguments(File workingDir,
      CoverageOptions coverageOptions, LaunchOptions launchOptions,
      CodeSource code, CoverageExporter exporter, TestStatListener testStats,
      Timings timings, Verbosity verbosity, int threads, FeatureSetting conf) {
    this.workingDir = workingDir;
    this.coverageOptions = coverageOptions;
    this.launchOptions = launchOptions;
    this.code = code;
    this.exporter = exporter;
    this.testStats = testStats;
    this.timings = timings;
    this.verbosity = verbosity;
    this.threads = threads;
    this.conf = conf;
  }

  public CoverageGeneratorArguments withSetting(FeatureSetting setting) {
    return new CoverageGeneratorArguments(this.workingDir,
        this.coverageOptions, this.launchOptions, this.code, this.exporter,
        this.testStats, this.timings, this.verbosity, this.threads, setting);
  }

  public FeatureSetting conf() {
    return this.conf;
  }

  public File getWorkingDir() {
    return this.workingDir;
  }

  public CoverageOptions getCoverageOptions() {
    return this.coverageOptions;
  }

  public LaunchOptions getLaunchOptions() {
    return this.launchOptions;
  }

  public CodeSource getCode() {
    return this.code;
  }

  public CoverageExporter getExporter() {
    return this.exporter;
  }

  public TestStatListener getTestStats() {
    return this.testStats;
  }

  public Timings getTimings() {
    return this.timings;
  }

  public Verbosity getVerbosity() {
    return this.verbosity;
  }

  public int getThreads() {
    return this.threads;
  }

}
