package com.example.threads;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Leaves the interrupt flag set on the thread that runs it, and deliberately
 * does not clear it. Both minions run tests on the same thread that later
 * reports results back to the parent process, so this exercises reporting from
 * an interrupted thread.
 */
public class InterruptsCurrentThreadTest {

  @Test
  public void leavesTheRunningThreadInterrupted() {
    Thread.currentThread().interrupt();
    assertTrue(Thread.currentThread().isInterrupted());
    assertEquals(1, new InterruptsCurrentThread().coverMe());
  }

}
