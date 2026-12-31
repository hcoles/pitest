package org.pitest.mutationtest.environment;

import org.junit.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.pitest.bytecode.FrameOptions;
import org.pitest.classinfo.ClassByteArraySource;
import org.pitest.classinfo.ComputeClassWriter;
import org.pitest.classpath.ClassloaderByteArraySource;
import org.pitest.util.IsolationUtils;
import org.pitest.util.ResourceFolderByteArraySource;

import java.util.HashMap;

import static org.assertj.core.api.Assertions.assertThat;


public class NormaliseRecordsTransformerTest {

    ClassLoader loader = IsolationUtils.getContextClassLoader();
    ClassByteArraySource bytes = new ClassloaderByteArraySource(this.loader);

    @Test
    public void doesNotTransformJDKClasses() {
        byte[] actual = transform(String.class);
        assertThat(actual).isNull();
    }

    @Test
    public void doesNotTransformInternalJDKClassNames() {
        byte[] stringBytes = this.bytes.getBytes(String.class.getName()).get();
        NormaliseRecordsTransformer testee = new NormaliseRecordsTransformer();
        byte[] actual = testee.transform(this.loader, "java/lang/String", null, null, stringBytes);
        assertThat(actual).isNull();
    }

    @Test
    public void doesNotTransformNonRecordApplicationClasses() {
        byte[] classBytes = this.bytes.getBytes("com/example/JUnitThreeTest").get();
        NormaliseRecordsTransformer testee = new NormaliseRecordsTransformer();
        byte[] actual = testee.transform(this.loader, "com/example/JUnitThreeTest", null, null, classBytes);
        assertThat(actual).isNull();
    }

    @Test
    public void doesNotTransformRecordWhenRedefined() {
        byte[] recordBytes = new ResourceFolderByteArraySource().getBytes("SafeRange").get();
        NormaliseRecordsTransformer testee = new NormaliseRecordsTransformer();
        byte[] actual = testee.transform(this.loader, "SafeRange", Object.class, null, recordBytes);
        assertThat(actual).isNull();
    }

    @Test
    public void normalisesRecordOnInitialLoad() {
        byte[] recordBytes = new ResourceFolderByteArraySource().getBytes("SafeRange").get();
        NormaliseRecordsTransformer testee = new NormaliseRecordsTransformer();

        byte[] actual = testee.transform(this.loader, "SafeRange", null, null, recordBytes);

        assertThat(actual).isNotNull();
        assertThat(actual).isEqualTo(referenceNormalise(recordBytes));
    }

    private byte[] referenceNormalise(final byte[] input) {
        final ClassReader reader = new ClassReader(input);
        final ClassWriter writer = new ComputeClassWriter(
                new ClassloaderByteArraySource(this.loader), new HashMap<>(),
                FrameOptions.pickFlags(input));
        var normaliser = new NormaliseVisitor(writer);
        reader.accept(normaliser, ClassReader.EXPAND_FRAMES);
        return writer.toByteArray();
    }

    private byte[] transform(final Class<?> clazz) {
        NormaliseRecordsTransformer testee = new NormaliseRecordsTransformer();
        return testee.transform(loader, clazz.getName(), null,
                null, this.bytes.getBytes(clazz.getName()).get());
    }
}