package org.pitest.mutationtest.build.intercept.jspecify;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.pitest.classinfo.ClassName;
import org.pitest.classpath.ClassPath;
import org.pitest.classpath.ClassPathRoot;
import org.pitest.util.StreamUtil;
import org.pitest.util.Unchecked;

/**
 * Finds the module-info for the module that a class belongs to.
 */
interface ModuleInfoSource {

  Optional<byte[]> moduleInfoFor(ClassName clazz);

  /**
   * Looks for module-info only in the classpath roots that contain the class,
   * so that the module-info of another module (e.g. a dependency, or a sibling
   * module in a multi module build) is never used.
   */
  static ModuleInfoSource fromClassPath(ClassPath classPath) {
    return new ModuleInfoSource() {
      private Collection<ClassPathRoot> roots;
      private final Map<ClassPathRoot, Optional<byte[]>> moduleInfoByRoot = new HashMap<>();

      @Override
      public Optional<byte[]> moduleInfoFor(ClassName clazz) {
        if (this.roots == null) {
          this.roots = classPath.roots();
        }
        for (final ClassPathRoot root : this.roots) {
          final Optional<byte[]> moduleInfo = this.moduleInfoByRoot.computeIfAbsent(
              root, ModuleInfoSource::readModuleInfo);
          if (moduleInfo.isPresent() && contains(root, clazz)) {
            return moduleInfo;
          }
        }
        return Optional.empty();
      }
    };
  }

  private static Optional<byte[]> readModuleInfo(ClassPathRoot root) {
    try (InputStream is = root.getData("module-info")) {
      return is == null ? Optional.empty() : Optional.of(StreamUtil.streamToByteArray(is));
    } catch (final IOException ex) {
      throw Unchecked.translateCheckedException(ex);
    }
  }

  static boolean contains(ClassPathRoot root, ClassName clazz) {
    try (InputStream is = root.getData(clazz.asJavaName())) {
      return is != null;
    } catch (final IOException ex) {
      throw Unchecked.translateCheckedException(ex);
    }
  }

}
