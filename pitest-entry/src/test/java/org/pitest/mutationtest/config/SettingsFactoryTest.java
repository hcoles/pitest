package org.pitest.mutationtest.config;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.mockito.Mockito;
import org.pitest.coverage.CompoundTestStatListener;
import org.pitest.coverage.CoverageExporter;
import org.pitest.coverage.CoverageGenerator;
import org.pitest.coverage.CoverageGeneratorArguments;
import org.pitest.coverage.CoverageGeneratorFactory;
import org.pitest.coverage.execute.DefaultCoverageGenerator;
import org.pitest.coverage.execute.CoverageOptions;
import org.pitest.coverage.export.NullCoverageExporter;
import org.pitest.mutationtest.engine.gregor.config.GregorEngineFactory;
import org.pitest.mutationtest.incremental.ErroringHistoryFactory;
import org.pitest.mutationtest.ListenerArguments;
import org.pitest.mutationtest.MutationResultListener;
import org.pitest.mutationtest.MutationResultListenerFactory;
import org.pitest.plugin.Feature;
import org.pitest.testapi.TestGroupConfig;
import org.pitest.util.PitError;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Properties;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

public class SettingsFactoryTest {

  private final ReportOptions  options = new ReportOptions();

  private final PluginServices plugins = PluginServices.makeForContextLoader();

  private SettingsFactory      testee;

  @Rule
  public TemporaryFolder reportDir = new TemporaryFolder();

  @Before
  public void setUp() {
    this.testee = new SettingsFactory(this.options, this.plugins);
    this.options.setGroupConfig(new TestGroupConfig());
  }

  @Test
  public void shouldReturnANullCoverageExporterWhenOptionSetToFalse() {
    this.options.setExportLineCoverage(false);
    assertThat(this.testee.createCoverageExporter()).isInstanceOf(NullCoverageExporter.class);
  }

  @Test
  public void usesDefaultCoverageExporterWhenOptionSetToTrueAndNoOtherExportersPresent() throws IOException {
    this.options.setExportLineCoverage(true);
    this.options.setShouldCreateTimestampedReports(false);
    this.options.setReportDir(reportDir.getRoot().getAbsolutePath());
    CoverageExporter actual = this.testee.createCoverageExporter();
    actual.recordCoverage(Collections.emptyList());

    assertThat(Files.list(reportDir.getRoot().toPath()))
            .anyMatch(path -> path.getFileName().toString().equals("linecoverage.xml"));
  }

  @Test
  public void generatesNoCoverageWhenAllExportersDisabled() throws IOException {
    this.options.setExportLineCoverage(true);
    this.options.setShouldCreateTimestampedReports(false);
    this.options.setReportDir(reportDir.getRoot().getAbsolutePath());
    this.options.setFeatures(Arrays.asList("-defaultCoverage"));
    CoverageExporter actual = this.testee.createCoverageExporter();
    actual.recordCoverage(Collections.emptyList());

    assertThat(Files.list(reportDir.getRoot().toPath()))
            .noneMatch(path -> path.getFileName().toString().equals("linecoverage.xml"));
  }

  @Test
  public void shouldReturnEngineWhenRequestedEngineIsKnown() {
    assertThat(this.testee.createEngine()).isInstanceOf(GregorEngineFactory.class);
  }

  @Test(expected = PitError.class)
  public void shouldThrowErrorWhenRequestedEngineNotKnown() {
    this.options.setMutationEngine("unknown");
    this.testee.createEngine();
  }

  @Test
  public void shouldReturnListenerWhenRequestedListenerIsKnown() {
    this.options.addOutputFormats(Arrays.asList("XML"));
    assertNotNull(this.testee.createListener());
  }

  @Test
  public void outputFormatActivatesListenerThatIsOffByDefaultAsFeature() {
    final OffByDefaultListenerFactory factory = new OffByDefaultListenerFactory();
    final PluginServices services = new PluginServices(new Services() {
      @Override
      @SuppressWarnings("unchecked")
      public <S> Collection<S> load(Class<S> ifc) {
        if (ifc.equals(MutationResultListenerFactory.class)) {
          return (Collection<S>) Collections.singletonList(factory);
        }
        return Collections.emptyList();
      }
    });
    this.options.addOutputFormats(Arrays.asList("offbydefault"));

    new SettingsFactory(this.options, services).createListener()
        .getListener(new Properties(),
            new ListenerArguments(null, null, null, null, 0, false, null, Collections.emptyList()));

    assertThat(factory.created).isTrue();
  }

  private static class OffByDefaultListenerFactory implements MutationResultListenerFactory {
    boolean created;

    @Override
    public MutationResultListener getListener(Properties props, ListenerArguments args) {
      this.created = true;
      return null;
    }

    @Override
    public String name() {
      return "offbydefault";
    }

    @Override
    public String description() {
      return "dummy";
    }

    @Override
    public Feature provides() {
      return Feature.named("offbydefault").withOnByDefault(false);
    }
  }

  @Test
  public void shouldSupportXMLAndCSV() {
    this.options.addOutputFormats(Arrays.asList("CSV", "XML"));
    assertNotNull(this.testee.createListener());
  }

  @Test(expected = PitError.class)
  public void shouldThrowErrorWhenRequestedListenerNotKnown() {
    this.options.addOutputFormats(Arrays.asList("unknown"));
    this.testee.createListener();
  }

  @Test
  public void featureOutputFormatsCanBeRequestedByName() {
    this.options.addOutputFormats(Arrays.asList("progress"));
    assertThatCode(() -> this.testee.createListener()).doesNotThrowAnyException();
  }

  @Test
  public void shouldReturnADefaultJavaExecutableWhenNoneIsSpecified() {
    this.options.setJavaExecutable(null);
    File actual = new File(this.testee.getJavaExecutable().javaExecutable());
    if (System.getProperty("os.name").contains("Windows")) {
      actual = new File(actual.getPath() + ".exe");
    }
    assertTrue(actual.exists());
  }

  @Test
  public void shouldReturnSpecifiedJavaExecutableWhenOneSet() {
    this.options.setJavaExecutable("foo");
    assertEquals("foo", this.testee.getJavaExecutable().javaExecutable());
  }

  @Test
  public void shouldNotAllowUserToCalculateCoverageForCoreClasses() {
    this.options.setTargetClasses(Collections
        .singleton("java.Integer"));
    final CoverageOptions actual = this.testee.createCoverageOptions();
    assertFalse(actual.getFilter().test("java.Integer"));
  }

  @Test
  public void shouldNotAllowUserToCalculateCoverageForCoverageImplementation() {
    this.options.setTargetClasses(Collections
        .singleton("/org/pitest/coverage"));
    final CoverageOptions actual = this.testee.createCoverageOptions();
    assertFalse(actual.getFilter().test("org/pitest/coverage"));
  }

  @Test
  public void shouldDescribeActiveFeatures() {
    final Consumer<Feature> disabled = Mockito.mock(Consumer.class);
    final Consumer<Feature> enabled = Mockito.mock(Consumer.class);

    this.options.setFeatures(Arrays.asList("+FSTATI"));

    this.testee.describeFeatures(enabled, disabled);
    verify(enabled).accept(Feature.named("FSTATI"));
    verify(disabled, never()).accept(Feature.named("FSTATI"));
  }

  @Test
  public void shouldDescribeDisabledFeatures() {
    final Consumer<Feature> disabled = Mockito.mock(Consumer.class);
    final Consumer<Feature> enabled = Mockito.mock(Consumer.class);

    this.options.setFeatures(Arrays.asList("-FSTATI"));

    this.testee.describeFeatures(enabled, disabled);
    verify(enabled, never()).accept(Feature.named("FSTATI"));
    verify(disabled).accept(Feature.named("FSTATI"));
  }

  @Test
  public void shouldErrorWhenUnkownFeatureRequested() {
    this.options.setFeatures(Arrays.asList("+UNKOWN"));

    assertThatCode( () ->this.testee.checkRequestedFeatures())
            .hasMessageContaining(("UNKOWN"));

  }

  @Test
  public void shouldTreatFeaturesAsCaseInsensitive() {
    this.options.setFeatures(Arrays.asList("+feNUm"));

    assertThatCode( () ->this.testee.checkRequestedFeatures())
            .doesNotThrowAnyException();

  }

  @Test
  public void producesNullHistoryStore() {

    assertThat(this.testee.createHistory()).isInstanceOf(ErroringHistoryFactory.class);
  }

  @Test
  public void providesATestStatListener() {
    this.options.setReportDir("");
    assertThat(this.testee.createTestStatListener()).isInstanceOf(CompoundTestStatListener.class);
  }

  @Test
  public void doesNotFilterTestByDefault() {
      assertThat(this.testee.createTestFilter().include(unused(), unused())).isTrue();
  }

  private <T>T unused() {
    return null;
  }


  @Test
  public void usesDefaultCoverageGeneratorWhenNoPluginSupplied() {
    final PluginServices none = new PluginServices(new Services() {
      @Override
      public <T> Collection<T> load(Class<T> ifc) {
        return Collections.emptyList();
      }
    });
    final CoverageGenerator actual = new SettingsFactory(this.options, none)
        .createCoverageGenerator(arguments());
    assertThat(actual).isInstanceOf(DefaultCoverageGenerator.class);
  }

  @Test
  public void usesCoverageGeneratorSuppliedByPlugin() {
    final CoverageGenerator expected = Mockito.mock(CoverageGenerator.class);
    final CoverageGeneratorFactory factory = Mockito.mock(CoverageGeneratorFactory.class);
    Mockito.when(factory.create(Mockito.any())).thenReturn(expected);
    Mockito.when(factory.provides()).thenReturn(
        Feature.named("CUSTOM_COVERAGE").withOnByDefault(true));
    final PluginServices withPlugin = new PluginServices(new Services() {
      @Override
      @SuppressWarnings("unchecked")
      public <T> Collection<T> load(Class<T> ifc) {
        return ifc == CoverageGeneratorFactory.class
            ? (Collection<T>) Collections.singletonList(factory)
            : Collections.emptyList();
      }
    });
    assertThat(new SettingsFactory(this.options, withPlugin)
        .createCoverageGenerator(arguments())).isSameAs(expected);
  }

  @Test
  public void doesNotUseCoverageGeneratorWhenFeatureDisabled() {
    final CoverageGeneratorFactory factory = Mockito.mock(CoverageGeneratorFactory.class);
    Mockito.when(factory.provides()).thenReturn(
        Feature.named("CUSTOM_COVERAGE").withOnByDefault(true));
    final PluginServices withPlugin = new PluginServices(new Services() {
      @Override
      @SuppressWarnings("unchecked")
      public <T> Collection<T> load(Class<T> ifc) {
        return ifc == CoverageGeneratorFactory.class
            ? (Collection<T>) Collections.singletonList(factory)
            : Collections.emptyList();
      }
    });
    this.options.setFeatures(Collections.singletonList("-CUSTOM_COVERAGE"));
    assertThat(new SettingsFactory(this.options, withPlugin)
        .createCoverageGenerator(arguments())).isInstanceOf(DefaultCoverageGenerator.class);
    verify(factory, never()).create(Mockito.any());
  }

  @Test
  public void passesFeatureSettingsToCoverageGenerator() {
    final CoverageGeneratorFactory factory = Mockito.mock(CoverageGeneratorFactory.class);
    Mockito.when(factory.provides()).thenReturn(Feature.named("CUSTOM_COVERAGE"));
    final PluginServices withPlugin = new PluginServices(new Services() {
      @Override
      @SuppressWarnings("unchecked")
      public <T> Collection<T> load(Class<T> ifc) {
        return ifc == CoverageGeneratorFactory.class
            ? (Collection<T>) Collections.singletonList(factory)
            : Collections.emptyList();
      }
    });
    this.options.setFeatures(Collections.singletonList("+CUSTOM_COVERAGE(threads[4])"));
    new SettingsFactory(this.options, withPlugin).createCoverageGenerator(arguments());

    final org.mockito.ArgumentCaptor<CoverageGeneratorArguments> captor =
        org.mockito.ArgumentCaptor.forClass(CoverageGeneratorArguments.class);
    verify(factory).create(captor.capture());
    assertThat(captor.getValue().conf().getInteger("threads")).contains(4);
  }

  private static CoverageGeneratorArguments arguments() {
    return new CoverageGeneratorArguments(null, null, null, null, null, null,
        null, null, 1);
  }

}
