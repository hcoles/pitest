package org.pitest.classinfo;

import org.junit.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.LimitExceededException;
import org.objectweb.asm.MethodVisitor;
import org.pitest.classpath.ClassloaderByteArraySource;

import java.util.HashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.objectweb.asm.Opcodes.ACC_PUBLIC;
import static org.objectweb.asm.Opcodes.ACC_STATIC;
import static org.objectweb.asm.Opcodes.ICONST_0;
import static org.objectweb.asm.Opcodes.IFEQ;
import static org.objectweb.asm.Opcodes.ILOAD;
import static org.objectweb.asm.Opcodes.IRETURN;
import static org.objectweb.asm.Opcodes.ISTORE;
import static org.objectweb.asm.Opcodes.V11;

public class ComputeClassWriterTest {

  // gh-1520
  @Test
  public void computesFramesForMethodsBeyondAsmDefaultLimits() {
    byte[] bytes = classWithLargeMethod(2000, 2000);

    assertThatThrownBy(() -> recomputeFrames(bytes, new ClassWriter(ClassWriter.COMPUTE_FRAMES)))
            .isInstanceOf(LimitExceededException.class);

    assertThat(recomputeFrames(bytes, computeClassWriter())).isNotEmpty();
  }

  @Test
  public void stillLimitsPathologicalMethods() {
    byte[] bytes = classWithLargeMethod(10000, 9000);

    assertThatThrownBy(() -> recomputeFrames(bytes, computeClassWriter()))
            .isInstanceOf(LimitExceededException.class);
  }

  private ClassWriter computeClassWriter() {
    return new ComputeClassWriter(new ClassloaderByteArraySource(getClass().getClassLoader()),
            new HashMap<>(), ClassWriter.COMPUTE_FRAMES);
  }

  private static byte[] recomputeFrames(byte[] bytes, ClassWriter writer) {
    new ClassReader(bytes).accept(writer, ClassReader.EXPAND_FRAMES);
    return writer.toByteArray();
  }

  /**
   * A method with many locals and many branches, so that computing its frames
   * takes many operations.
   */
  private static byte[] classWithLargeMethod(int locals, int branches) {
    ClassWriter cw = new ClassWriter(0);
    cw.visit(V11, ACC_PUBLIC, "Large", null, "java/lang/Object", null);
    MethodVisitor mv = cw.visitMethod(ACC_PUBLIC | ACC_STATIC, "large", "(I)I", null, null);
    mv.visitCode();
    mv.visitInsn(ICONST_0);
    mv.visitVarInsn(ISTORE, locals - 1);
    for (int i = 0; i < branches; i++) {
      Label skip = new Label();
      mv.visitVarInsn(ILOAD, 0);
      mv.visitJumpInsn(IFEQ, skip);
      mv.visitIincInsn(0, 1);
      mv.visitLabel(skip);
    }
    mv.visitVarInsn(ILOAD, 0);
    mv.visitInsn(IRETURN);
    mv.visitMaxs(2, locals);
    mv.visitEnd();
    cw.visitEnd();
    return cw.toByteArray();
  }

}
