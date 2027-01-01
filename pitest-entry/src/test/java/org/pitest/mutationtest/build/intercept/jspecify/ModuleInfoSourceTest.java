package org.pitest.mutationtest.build.intercept.jspecify;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.URL;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;

import org.junit.Test;
import org.pitest.classinfo.ClassName;
import org.pitest.classpath.ClassPath;
import org.pitest.classpath.ClassPathRoot;

public class ModuleInfoSourceTest {

  private static final byte[] FIRST_MODULE = {1};
  private static final byte[] SECOND_MODULE = {2};

  private final StubRoot firstRoot = new StubRoot(Set.of("com.example.A"), FIRST_MODULE);
  private final StubRoot secondRoot = new StubRoot(Set.of("com.example.B"), SECOND_MODULE);
  private final StubRoot noModuleRoot = new StubRoot(Set.of("com.example.NoModule"), null);

  private final ClassPath classPath = new ClassPath(firstRoot, secondRoot, noModuleRoot);

  private final ModuleInfoSource underTest = ModuleInfoSource.fromClassPath(classPath);

  @Test
  public void findsModuleInfoFromRootContainingFirstClass() {
    assertThat(underTest.moduleInfoFor(ClassName.fromString("com.example.A")))
        .contains(FIRST_MODULE);
  }

  @Test
  public void findsModuleInfoFromRootContainingSecondClass() {
    assertThat(underTest.moduleInfoFor(ClassName.fromString("com.example.B")))
        .contains(SECOND_MODULE);
  }

  @Test
  public void doesNotUseModuleInfoFromOtherRoots() {
    assertThat(underTest.moduleInfoFor(ClassName.fromString("com.example.NoModule")))
        .isEmpty();
  }

  @Test
  public void returnsEmptyForUnknownClass() {
    assertThat(underTest.moduleInfoFor(ClassName.fromString("com.example.Unknown")))
        .isEmpty();
  }

  @Test
  public void readsModuleInfoAtMostOncePerRootAndSkipsClassLookupsOnNonModularRoots() {
    assertThat(underTest.moduleInfoFor(ClassName.fromString("com.example.Unknown")))
        .isEmpty();
    assertThat(underTest.moduleInfoFor(ClassName.fromString("com.example.NoModule")))
        .isEmpty();
    assertThat(underTest.moduleInfoFor(ClassName.fromString("com.example.B")))
        .contains(SECOND_MODULE);

    assertThat(firstRoot.moduleInfoLookups).isEqualTo(1);
    assertThat(secondRoot.moduleInfoLookups).isEqualTo(1);
    assertThat(noModuleRoot.moduleInfoLookups).isEqualTo(1);
    assertThat(noModuleRoot.classLookups).isZero();
  }

  private static class StubRoot implements ClassPathRoot {
    private final Set<String> classes;
    private final byte[] moduleInfo;
    private int moduleInfoLookups;
    private int classLookups;

    StubRoot(Set<String> classes, byte[] moduleInfo) {
      this.classes = classes;
      this.moduleInfo = moduleInfo;
    }

    @Override
    public InputStream getData(String name) {
      if (name.equals("module-info")) {
        moduleInfoLookups++;
        return moduleInfo != null ? new ByteArrayInputStream(moduleInfo) : null;
      }
      classLookups++;
      return classes.contains(name) ? new ByteArrayInputStream(new byte[0]) : null;
    }

    @Override
    public URL getResource(String name) {
      return null;
    }

    @Override
    public Collection<String> classNames() {
      return classes;
    }

    @Override
    public Optional<String> cacheLocation() {
      return Optional.empty();
    }
  }
}
