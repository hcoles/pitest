package com.example.coverage.execute.samples.interrupt;

import static org.junit.Assert.assertTrue;

import java.lang.invoke.MethodHandles;

import org.junit.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Loads a large in scope class on a thread with its interrupt flag set, forcing
 * the coverage minion to write a large amount of data from that thread.
 */
public class InterruptedThreadLoadsClassTest {

  @Test
  public void loadsClassWhileInterrupted() throws Exception {
    final byte[] bytes = generateLargeTestee();
    Thread.currentThread().interrupt();
    try {
      MethodHandles.lookup().defineClass(bytes);
      assertTrue(Thread.currentThread().isInterrupted());
    } finally {
      Thread.interrupted();
    }
  }

  private static byte[] generateLargeTestee() {
    final String name = InterruptedThreadLoadsClassTest.class.getPackage().getName()
        .replace('.', '/') + "/GeneratedLargeTestee";
    final ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_FRAMES);
    cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
    for (int i = 0; i < 1000; i++) {
      final MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC,
          "aReasonablyLongMethodNameToFillTheBuffer" + i, "()V", null, null);
      mv.visitCode();
      mv.visitInsn(Opcodes.RETURN);
      mv.visitMaxs(0, 1);
      mv.visitEnd();
    }
    cw.visitEnd();
    return cw.toByteArray();
  }

}
