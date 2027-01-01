package org.pitest.classpath;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class NameCachingRootTest {

  @Test
  public void preservesClassNameOrder() {
    final ClassPathRoot child = mock(ClassPathRoot.class);
    final List<String> names = Arrays.asList("com.example.Z", "com.example.A", "com.example.M");
    when(child.classNames()).thenReturn(names);

    final NameCachingRoot underTest = new NameCachingRoot(child);

    assertThat(underTest.classNames())
        .containsExactly("com.example.Z", "com.example.A", "com.example.M");
  }

  @Test
  public void skipsChildGetDataOnRepeatedMissesAndDelegatesHits() throws IOException {
    final ClassPathRoot child = mock(ClassPathRoot.class);
    when(child.classNames()).thenReturn(Arrays.asList("com.example.A", "com.example.B"));
    final InputStream data = new ByteArrayInputStream(new byte[] {1});
    when(child.getData("com.example.A")).thenReturn(data);

    final NameCachingRoot underTest = new NameCachingRoot(child);

    assertThat(underTest.getData("com.example.Missing")).isNull();
    assertThat(underTest.getData("com.example.Missing")).isNull();
    verify(child, never()).getData("com.example.Missing");

    try (InputStream is = underTest.getData("com.example.A")) {
      assertThat(is).isSameAs(data);
    }
    verify(child, times(1)).getData("com.example.A");
    verify(child, times(1)).classNames();
  }
}
