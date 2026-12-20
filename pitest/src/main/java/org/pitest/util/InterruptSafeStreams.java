package org.pitest.util;

import java.io.FilterInputStream;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Shields a stream from the interrupt flag of the thread using it.
 *
 * <p>
 * Streams returned by {@link java.nio.channels.Channels} are backed by an
 * interruptible channel. When one is used by a thread that has its interrupt
 * flag set, the channel is closed and a ClosedByInterruptException thrown -
 * for a socket this kills <em>both</em> directions of the conversation, not
 * just the operation that was attempted.
 *
 * <p>
 * Code under test is free to leave the interrupt flag set on whatever thread it
 * ran on, and that thread is the one that later reports coverage or mutation
 * results back to the parent process. Every stream handed to (or read from) a
 * minion is therefore wrapped so that the flag is cleared for the duration of
 * each operation and restored afterwards.
 *
 * <p>
 * This restores the behaviour of the {@code Socket} based streams used before
 * pitest moved to unix domain sockets, which were never interruptible.
 *
 * <p>
 * Note that only a flag that was <em>already</em> set is masked. An interrupt
 * delivered during a blocking operation can still close the channel, exactly as
 * before.
 */
public abstract class InterruptSafeStreams {

  public static InputStream makeInterruptSafe(final InputStream delegate) {
    return new InterruptSafeInputStream(delegate);
  }

  public static OutputStream makeInterruptSafe(final OutputStream delegate) {
    return new InterruptSafeOutputStream(delegate);
  }

  /**
   * Clears the interrupt flag of the current thread, returning true if it had
   * been set. Callers must pair this with {@link #restoreInterruptFlag(boolean)}
   * in a finally block.
   */
  static boolean clearInterruptFlag() {
    return Thread.interrupted();
  }

  static void restoreInterruptFlag(final boolean wasInterrupted) {
    if (wasInterrupted) {
      Thread.currentThread().interrupt();
    }
  }

  private InterruptSafeStreams() {
  }

  private static final class InterruptSafeInputStream extends FilterInputStream {

    InterruptSafeInputStream(final InputStream delegate) {
      super(delegate);
    }

    @Override
    public int read() throws IOException {
      final boolean wasInterrupted = clearInterruptFlag();
      try {
        return this.in.read();
      } finally {
        restoreInterruptFlag(wasInterrupted);
      }
    }

    @Override
    public int read(final byte[] b, final int off, final int len) throws IOException {
      final boolean wasInterrupted = clearInterruptFlag();
      try {
        return this.in.read(b, off, len);
      } finally {
        restoreInterruptFlag(wasInterrupted);
      }
    }

    @Override
    public long skip(final long n) throws IOException {
      final boolean wasInterrupted = clearInterruptFlag();
      try {
        return this.in.skip(n);
      } finally {
        restoreInterruptFlag(wasInterrupted);
      }
    }
  }

  private static final class InterruptSafeOutputStream extends FilterOutputStream {

    InterruptSafeOutputStream(final OutputStream delegate) {
      super(delegate);
    }

    @Override
    public void write(final int b) throws IOException {
      final boolean wasInterrupted = clearInterruptFlag();
      try {
        this.out.write(b);
      } finally {
        restoreInterruptFlag(wasInterrupted);
      }
    }

    /**
     * FilterOutputStream writes byte arrays one byte at a time, so delegate
     * directly to keep large reports in a single channel write.
     */
    @Override
    public void write(final byte[] b, final int off, final int len) throws IOException {
      final boolean wasInterrupted = clearInterruptFlag();
      try {
        this.out.write(b, off, len);
      } finally {
        restoreInterruptFlag(wasInterrupted);
      }
    }

    @Override
    public void flush() throws IOException {
      final boolean wasInterrupted = clearInterruptFlag();
      try {
        this.out.flush();
      } finally {
        restoreInterruptFlag(wasInterrupted);
      }
    }

    @Override
    public void close() throws IOException {
      final boolean wasInterrupted = clearInterruptFlag();
      try {
        this.out.close();
      } finally {
        restoreInterruptFlag(wasInterrupted);
      }
    }
  }
}
