package org.pitest.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.Assert.fail;

import java.io.IOException;
import java.net.UnixDomainSocketAddress;
import java.nio.channels.Channels;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.Test;
import org.junit.experimental.categories.Category;
import org.pitest.SystemTest;

/**
 * Runs the parent side of a minion conversation over a real socket, from a
 * thread that has had its interrupt flag set. This is what happens when a
 * process interrupts a minion that has timed out or otherwise misbehaved - the
 * thread that then talks to the minion is carrying the flag.
 */
@Category(SystemTest.class)
public class SocketReadingCallableSystemTest {

  private static final int ONE_MB = 1024 * 1024;

  @Test(timeout = 60000)
  public void shouldSendLargeAmountsOfDataToAMinionWithoutTruncation() throws Exception {
    final char[] chars = new char[ONE_MB];
    Arrays.fill(chars, 'x');
    final String payload = new String(chars);
    final AtomicReference<String> receivedByMinion = new AtomicReference<>();

    final ServerSocketChannel socket = new SocketFinder()
        .getNextAvailableServerSocket();
    final SocketReadingCallable underTest = new SocketReadingCallable(socket,
        (dos) -> dos.writeString(payload), (control, is) -> {
        });

    final Thread minion = startMinion(socket, (in, out) -> {
      receivedByMinion.set(in.readString());
      out.writeByte(Id.DONE);
      out.writeInt(ExitCode.OK.getCode());
      out.flush();
    });

    final ExitCode code = callFromInterruptedThread(underTest);
    minion.join();

    assertThat(receivedByMinion.get()).hasSize(ONE_MB).isEqualTo(payload);
    assertThat(code).isEqualTo(ExitCode.OK);
  }

  @Test(timeout = 60000)
  public void shouldReportAnErrorWhenTheMinionDiesMidConversation() throws Exception {
    final ServerSocketChannel socket = new SocketFinder()
        .getNextAvailableServerSocket();
    final SocketReadingCallable underTest = new SocketReadingCallable(socket,
        (dos) -> dos.writeString("hello"), (control, is) -> {
        });

    // connects, reads the initial data, then hangs up without reporting
    final Thread minion = startMinion(socket, (in, out) -> in.readString());

    try {
      callFromInterruptedThread(underTest);
      fail("expected an error when the minion died mid conversation");
    } catch (final RuntimeException expected) {
      //
    }
    minion.join();
  }

  /**
   * Calls the supplied callable on a thread that already has its interrupt flag
   * set, and verifies that the flag is still set afterwards - the conversation
   * must not consume an interrupt meant for the caller.
   */
  private ExitCode callFromInterruptedThread(final SocketReadingCallable underTest)
      throws InterruptedException {
    final ExitCode[] returned = new ExitCode[1];
    final Throwable[] thrown = new Throwable[1];
    final boolean[] flagStillSet = new boolean[1];

    final Thread caller = new Thread(() -> {
      Thread.currentThread().interrupt();
      try {
        returned[0] = underTest.call();
      } catch (final Throwable t) {
        thrown[0] = t;
      }
      flagStillSet[0] = Thread.currentThread().isInterrupted();
    });
    caller.start();
    caller.join();

    assertThat(flagStillSet[0]).isTrue();
    if (thrown[0] != null) {
      rethrow(thrown[0]);
    }
    return returned[0];
  }

  private void rethrow(final Throwable t) {
    if (t instanceof RuntimeException) {
      throw (RuntimeException) t;
    }
    throw new RuntimeException(t);
  }

  private Thread startMinion(final ServerSocketChannel server,
      final MinionWork work) {
    final Path socket = SocketFinder.pathOf(server);
    final Thread minion = new Thread(() -> {
      try (SocketChannel c = SocketChannel.open(UnixDomainSocketAddress.of(socket))) {
        final SafeDataInputStream in = new SafeDataInputStream(
            Channels.newInputStream(c));
        final SafeDataOutputStream out = new SafeDataOutputStream(
            Channels.newOutputStream(c));
        work.run(in, out);
      } catch (final IOException e) {
        // the parent closes the socket once the conversation is over
      }
    });
    minion.start();
    return minion;
  }

  private interface MinionWork {
    void run(SafeDataInputStream in, SafeDataOutputStream out) throws IOException;
  }

}
