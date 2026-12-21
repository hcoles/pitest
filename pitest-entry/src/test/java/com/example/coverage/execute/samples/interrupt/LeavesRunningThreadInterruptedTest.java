package com.example.coverage.execute.samples.interrupt;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * Leaves the interrupt flag set on the thread that runs it, and deliberately
 * does not clear it. The coverage minion reports the results of a test from the
 * same thread that ran it, so the report for this test is written with the
 * interrupt flag set.
 */
public class LeavesRunningThreadInterruptedTest {

  @Test
  public void coversATesteeAndLeavesTheRunningThreadInterrupted() {
    assertEquals(1, new InterruptedThreadTestee().callMe());
    Thread.currentThread().interrupt();
  }

}
