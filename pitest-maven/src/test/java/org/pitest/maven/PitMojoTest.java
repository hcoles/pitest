package org.pitest.maven;

import org.apache.maven.model.Build;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.project.MavenProject;
import org.mockito.Mock;
import org.pitest.coverage.CoverageSummary;
import org.pitest.mutationtest.config.PluginServices;
import org.pitest.mutationtest.config.ReportOptions;
import org.pitest.mutationtest.statistics.MutationStatistics;
import org.pitest.mutationtest.statistics.Score;
import org.pitest.mutationtest.tooling.CombinedStatistics;

import java.io.File;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class PitMojoTest extends BasePitMojoTest {

  @Mock
  private MavenProject executionProject;

  private PitMojo testee;

  @Override
  public void setUp() throws Exception {
    super.setUp();

    when(this.project.getExecutionProject()).thenReturn(executionProject);
    when(this.project.getBasedir()).thenReturn(new File("BASEDIR"));
    when(this.executionProject.getBasedir()).thenReturn(new File("BASEDIR"));
  }

  public void testRunsAMutationReportWhenMutationCoverageGoalTriggered()
          throws Exception {
    this.testee = createPITMojo(createPomWithConfiguration(""));
    final Build build = new Build();
    build.setOutputDirectory("foo");
    this.testee.getProject().setBuild(build);
    this.testee.execute();
    verify(this.executionStrategy).execute(any(File.class),
            any(ReportOptions.class), any(PluginServices.class), anyMap());
  }

  public void testDoesNotAnalysePomProjects() throws Exception {
    when(this.project.getPackaging()).thenReturn("pom");
    this.testee = createPITMojo(createPomWithConfiguration(""));
    this.testee.execute();
    verify(this.executionStrategy, never()).execute(any(File.class),
            any(ReportOptions.class), any(PluginServices.class), anyMap());
  }

  public void testDoesNotAnalyseProjectsWithSkipFlagSet() throws Exception {
    this.testee = createPITMojo(createPomWithConfiguration("<skip>true</skip>"));
    this.testee.execute();
    verify(this.executionStrategy, never()).execute(any(File.class),
            any(ReportOptions.class), any(PluginServices.class), anyMap());
  }

  public void testThrowsMojoFailureExceptionWhenMutationScoreBelowThreshold()
          throws Exception {
    this.testee = createPITMojo(createPomWithConfiguration("<mutationThreshold>21</mutationThreshold>"));
    setupCoverage(20, 1, 1);
    try {
      this.testee.execute();
      fail();
    } catch (final MojoFailureException ex) {
      // pass
    }
  }

  public void testThrowsMojoFailureExceptionWhenTestStrengthScoreBelowThreshold()
          throws Exception {
    this.testee = createPITMojo(createPomWithConfiguration("<testStrengthThreshold>21</testStrengthThreshold>"));
    setupTestStrength(120, 20, 100);
    try {
      this.testee.execute();
      fail();
    } catch (final MojoFailureException ex) {
      // pass
    }
  }

  public void testDoesNotThrowsMojoFailureExceptionWhenMutationScoreOnThreshold()
          throws Exception {
    this.testee = createPITMojo(createPomWithConfiguration("<mutationThreshold>21</mutationThreshold>"));
    setupCoverage(21, 1, 1);
    try {
      this.testee.execute();
      // pass
    } catch (final MojoFailureException ex) {
      fail();
    }
  }

  public void testThrowsMojoFailureExceptionWhenSurvivingMutantsAboveThreshold()
          throws Exception {
    this.testee = createPITMojo(createPomWithConfiguration("<maxSurviving>19</maxSurviving>"));
    setupSuvivingMutants(20);
    try {
      this.testee.execute();
      fail();
    } catch (final MojoFailureException ex) {
      // pass
    }
  }

  public void testDoesNotThrowsMojoFailureExceptionWhenSurvivingMutantsOnThreshold()
          throws Exception {
    this.testee = createPITMojo(createPomWithConfiguration("<maxSurviving>19</maxSurviving>"));
    setupSuvivingMutants(19);
    try {
      this.testee.execute();
    } catch (final MojoFailureException ex) {
      fail();
    }
  }

  public void testAllowsSurvivingMutantsThresholdToBeZero()
          throws Exception {
    this.testee = createPITMojo(createPomWithConfiguration("<maxSurviving>0</maxSurviving>"));
    setupSuvivingMutants(1);
    try {
      this.testee.execute();
      fail();
    } catch (final MojoFailureException ex) {
      // pass
    }
  }

  public void testThrowsMojoFailureExceptionWhenCoverageBelowThreshold()
          throws Exception {
    this.testee = createPITMojo(createPomWithConfiguration("<coverageThreshold>50</coverageThreshold>"));
    setupCoverage(100L, 100, 40);
    try {
      this.testee.execute();
      fail();
    } catch (final MojoFailureException ex) {
      // pass
    }
  }

  public void testDoesNotThrowMojoFailureExceptionWhenCoverageOnThreshold()
          throws Exception {
    this.testee = createPITMojo(createPomWithConfiguration("<coverageThreshold>50</coverageThreshold>"));
    setupCoverage(100L, 100, 50);
    try {
      this.testee.execute();
      // pass
    } catch (final MojoFailureException ex) {
      fail();
    }
  }

  public void testConfigureEnvironmentVariable() throws Exception {

    PitMojo mojo = createPITMojo(createPomWithConfiguration("""
            
                                <environmentVariables>
                                    <DISPLAY>:20</DISPLAY>
                                </environmentVariables>"""));

    assertThat(mojo.getEnvironmentVariables().get("DISPLAY")).isEqualTo(":20");
  }

  public void testEmptyTargetClassIsIgnored() throws Exception {

    PitMojo mojo = createPITMojo(createPomWithConfiguration("""
            
              <targetClasses>
                <targetClass>net.example.ClassName</targetClass>
                <targetClass>net.example.Other</targetClass>
                <targetClass></targetClass>
              </targetClasses>"""));

    assertThat(mojo.getTargetClasses()).containsExactly("net.example.ClassName", "net.example.Other");
  }

  public void testEmptyTargetTestIsIgnored() throws Exception {

    PitMojo mojo = createPITMojo(createPomWithConfiguration("""
            
              <targetTests>
                <targetTest>net.example.ClassNameTest</targetTest>
                <targetTest>net.example.OtherTest</targetTest>
                <targetTest></targetTest>
              </targetTests>"""));

    assertThat(mojo.getTargetTests()).containsExactly("net.example.ClassNameTest", "net.example.OtherTest");
  }

  public void testEmptyExcludedMethodIsIgnored() throws Exception {

    PitMojo mojo = createPITMojo(createPomWithConfiguration("""
            
              <excludedMethods>
                <excludedMethod>*method1</excludedMethod>
                <excludedMethod>*method2</excludedMethod>
                <excludedMethod></excludedMethod>
              </excludedMethods>"""));

    assertThat(mojo.getExcludedMethods()).containsExactly("*method1", "*method2");
  }

  public void testEmptyExcludedClassIsIgnored() throws Exception {

    PitMojo mojo = createPITMojo(createPomWithConfiguration("""
            
              <excludedClasses>
                <excludedClass>net.example.BadClass</excludedClass>
                <excludedClass>net.example.WorstClass</excludedClass>
                <excludedClass></excludedClass>
              </excludedClasses>"""));

    assertThat(mojo.getExcludedClasses()).containsExactly("net.example.BadClass", "net.example.WorstClass");
  }

  public void testEmptyAvoidCallsToValueIsIgnored() throws Exception {

    PitMojo mojo = createPITMojo(createPomWithConfiguration("""
            
              <avoidCallsTo>
                <avoidCallsTo>net.example.methodA</avoidCallsTo>
                <avoidCallsTo>net.example.methodB</avoidCallsTo>
                <avoidCallsTo></avoidCallsTo>
              </avoidCallsTo>"""));

    assertThat(mojo.getAvoidCallsTo()).containsExactly("net.example.methodA", "net.example.methodB");
  }

  public void testEmptyMutatorIsIgnored() throws Exception {

    PitMojo mojo = createPITMojo(createPomWithConfiguration("""
            
              <mutators>
                <mutator>MUTATOR_1</mutator>
                <mutator>MUTATOR_2</mutator>
                <mutator></mutator>
              </mutators>"""));

    assertThat(mojo.getMutators()).containsExactly("MUTATOR_1", "MUTATOR_2");
  }

  public void testEmptyExcludedTestClassIsIgnored() throws Exception {

    PitMojo mojo = createPITMojo(createPomWithConfiguration("""
            
              <excludedTestClasses>
                <excludedTestClass>TestClass1</excludedTestClass>
                <excludedTestClass>TestClass2</excludedTestClass>
                <excludedTestClass></excludedTestClass>
              </excludedTestClasses>"""));

    assertThat(mojo.getExcludedTestClasses()).containsExactly("TestClass1", "TestClass2");
  }

  public void testEmptyJvmArgIsIgnored() throws Exception {

    PitMojo mojo = createPITMojo(createPomWithConfiguration("""
            
              <jvmArgs>
                <jvmArg>-Dnet.sample.param=42</jvmArg>
                <jvmArg>-Dnet.sample.fun=true</jvmArg>
                <jvmArg></jvmArg>
              </jvmArgs>"""));

    assertThat(mojo.getJvmArgs()).containsExactly("-Dnet.sample.param=42", "-Dnet.sample.fun=true");
  }

  public void testEmptyOutputFormatIsIgnored() throws Exception {

    PitMojo mojo = createPITMojo(createPomWithConfiguration("""
            
              <outputFormats>
                <outputFormat>XML</outputFormat>
                <outputFormat>HTML</outputFormat>
                <outputFormat></outputFormat>
              </outputFormats>"""));

    assertThat(mojo.getOutputFormats()).containsExactly("XML", "HTML");
  }

  public void testEmptyExcludedGroupIsIgnored() throws Exception {

    PitMojo mojo = createPITMojo(createPomWithConfiguration("""
            
              <excludedGroups>
                <excludedGroup>REDS</excludedGroup>
                <excludedGroup>GREENS</excludedGroup>
                <excludedGroup></excludedGroup>
              </excludedGroups>"""));

    assertThat(mojo.getExcludedGroups()).containsExactly("REDS", "GREENS");
  }

  public void testEmptyIncludedGroupIsIgnored() throws Exception {

    PitMojo mojo = createPITMojo(createPomWithConfiguration("""
            
              <includedGroups>
                <includedGroup>YELLOWS</includedGroup>
                <includedGroup>PURPLES</includedGroup>
                <includedGroup></includedGroup>
              </includedGroups>"""));

    assertThat(mojo.getIncludedGroups()).containsExactly("YELLOWS", "PURPLES");
  }

  public void testEmptyIncludedTestMethodIsIgnored() throws Exception {

    PitMojo mojo = createPITMojo(createPomWithConfiguration("""
            
              <includedTestMethods>
                <includedTestMethod>testA</includedTestMethod>
                <includedTestMethod>testB</includedTestMethod>
                <includedTestMethod></includedTestMethod>
              </includedTestMethods>"""));

    assertThat(mojo.getIncludedTestMethods()).containsExactly("testA", "testB");
  }

  public void testEmptyAdditionalClasspathElementIsIgnored() throws Exception {

    PitMojo mojo = createPITMojo(createPomWithConfiguration("""
            
              <additionalClasspathElements>
                <additionalClasspathElement>stuff.jar</additionalClasspathElement>
                <additionalClasspathElement>thing.jar</additionalClasspathElement>
                <additionalClasspathElement></additionalClasspathElement>
              </additionalClasspathElements>"""));

    assertThat(mojo.getAdditionalClasspathElements()).containsExactly("stuff.jar", "thing.jar");
  }

  public void testEmptyClasspathDependencyExcludeIsIgnored() throws Exception {

    PitMojo mojo = createPITMojo(createPomWithConfiguration("""
            
              <classpathDependencyExcludes>
                <classpathDependencyExclude>bad.jar</classpathDependencyExclude>
                <classpathDependencyExclude>unwanted.jar</classpathDependencyExclude>
                <classpathDependencyExclude></classpathDependencyExclude>
              </classpathDependencyExcludes>"""));

    assertThat(mojo.getClasspathDependencyExcludes()).containsExactly("bad.jar", "unwanted.jar");
  }

  public void testEmptyExcludedRunnerIsIgnored() throws Exception {

    PitMojo mojo = createPITMojo(createPomWithConfiguration("""
            
              <excludedRunners>
                <excludedRunner>SimpleRunner</excludedRunner>
                <excludedRunner>FastRunner</excludedRunner>
                <excludedRunner></excludedRunner>
              </excludedRunners>"""));

    assertThat(mojo.getExcludedRunners()).containsExactly("SimpleRunner", "FastRunner");
  }

  public void testEmptyFeatureIsIgnored() throws Exception {

    PitMojo mojo = createPITMojo(createPomWithConfiguration("""
            
              <features>
                <feature>DO_THAT_THING</feature>
                <feature>BE_AWESOME</feature>
                <feature></feature>
              </features>"""));

    assertThat(mojo.getFeatures()).containsExactly("DO_THAT_THING", "BE_AWESOME");
  }

  public void testCombinesFeaturesAndExtraFeatures() throws Exception {

    PitMojo mojo = createPITMojo(createPomWithConfiguration("""
            
              <features>
                <feature>FEATURE</feature>
              </features>
              <extraFeatures>
                <feature>ALSO_A_FEATURE</feature>
                <feature>MORE</feature>
              </extraFeatures>
            """
    ));

    assertThat(mojo.getFeatures()).containsExactly("FEATURE", "ALSO_A_FEATURE", "MORE");
  }

  private void setupCoverage(long mutationScore, int lines, int linesCovered)
          throws MojoExecutionException {
    Iterable<Score> scores = Collections.<Score>emptyList();
    final MutationStatistics stats = new MutationStatistics(scores, 100, mutationScore, 100, 0, Collections.emptySet());
    CoverageSummary sum = new CoverageSummary(lines, linesCovered, 0);
    final CombinedStatistics cs = new CombinedStatistics(stats, sum, Collections.emptyList());
    when(
            this.executionStrategy.execute(any(File.class),
                    any(ReportOptions.class), any(PluginServices.class), anyMap()))
            .thenReturn(cs);
  }

  private void setupTestStrength(long totalMutations, long mutationDetected, long mutationsWithCoverage)
          throws MojoExecutionException {
    Iterable<Score> scores = Collections.<Score>emptyList();
    final MutationStatistics stats = new MutationStatistics(scores, totalMutations, mutationDetected, mutationsWithCoverage, 0, Collections.emptySet());
    CoverageSummary sum = new CoverageSummary(0, 0, 0);
    final CombinedStatistics cs = new CombinedStatistics(stats, sum, Collections.emptyList());
    when(
            this.executionStrategy.execute(any(File.class),
                    any(ReportOptions.class), any(PluginServices.class), anyMap()))
            .thenReturn(cs);
  }

  private void setupSuvivingMutants(long survivors)
          throws MojoExecutionException {
    Iterable<Score> scores = Collections.<Score>emptyList();
    int detected = 100;
    final MutationStatistics stats = new MutationStatistics(scores, detected + survivors, detected, detected + survivors, 0, Collections.emptySet());
    CoverageSummary sum = new CoverageSummary(0, 0, 0);
    final CombinedStatistics cs = new CombinedStatistics(stats, sum, Collections.emptyList());
    when(
            this.executionStrategy.execute(any(File.class),
                    any(ReportOptions.class), any(PluginServices.class), anyMap()))
            .thenReturn(cs);
  }

}

