/*
 * Copyright 2011 Henry Coles
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and limitations under the License.
 */
package org.pitest.mutationtest.report.html;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.Reader;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.pitest.classinfo.ClassName;
import org.pitest.coverage.ClassLines;
import org.pitest.coverage.CoverageDatabase;
import org.pitest.coverage.TestInfo;
import org.pitest.mutationtest.engine.MutationDetails;
import java.util.Optional;
import org.pitest.mutationtest.DetectionStatus;
import org.pitest.mutationtest.MutationResult;
import org.pitest.mutationtest.MutationStatusTestPair;
import org.pitest.mutationtest.SourceLocator;
import org.pitest.mutationtest.report.MutationTestResultMother;
import org.pitest.util.ResultOutputStrategy;

public class MutationHtmlReportListenerTest {

  private MutationHtmlReportListener testee;

  @Mock
  private CoverageDatabase           coverageDb;

  @Mock
  private ResultOutputStrategy       outputStrategy;

  @Mock
  private SourceLocator              sourceLocator;

  @Mock
  private Writer                     writer;

  private ClassLines classInfo = new ClassLines(ClassName.fromString("foo"), Collections.emptySet());

  @Before
  public void setUp() {
    MockitoAnnotations.openMocks(this);

    when(this.outputStrategy.createWriterForFile(any(String.class)))
        .thenReturn(this.writer);

    when(this.coverageDb.getCodeLinesForClass(any(ClassName.class))).thenReturn(
        this.classInfo);

    this.testee = new MutationHtmlReportListener(StandardCharsets.UTF_8, this.coverageDb,
        this.outputStrategy, Collections.<String>emptyList(), true, Collections.emptyList(), true, 0, this.sourceLocator);
  }

  @Test
  public void shouldCreateAnIndexFile() {
    this.testee.onRunEnd();
    verify(this.outputStrategy).createWriterForFile("index.html");
  }

  @Test
  public void shouldCreateACssFile() {
    this.testee.onRunEnd();
    verify(this.outputStrategy).createWriterForFile("style.css");
  }

  @Test
  public void shouldTryToLocateSourceFilesFromMutatedClasses() {
    final String fileName = "foo.java";
    final MutationResult mr = new MutationResult(
        MutationTestResultMother.createDetails(fileName),
        new MutationStatusTestPair(1, DetectionStatus.KILLED, "testName"));
    when(this.sourceLocator.locate(any(Collection.class), any(String.class)))
        .thenReturn(Optional.<Reader> empty());
    this.testee.handleMutationResult(MutationTestResultMother
        .createClassResults(mr));
    verify(this.sourceLocator).locate(any(Collection.class), eq(fileName));
  }

  @Test
  public void reportsTestTimingsByDefault() {
    String report = reportForTests(false);
    assertThat(report).contains("slowTest (20 ms)");
    assertThat(report).contains("fastTest (1 ms)");
  }

  @Test
  public void leavesTestTimingsOutOfReproducibleReports() {
    String report = reportForTests(true);
    assertThat(report).contains("<li>slowTest</li>");
    assertThat(report).contains("<li>fastTest</li>");
    assertThat(report).doesNotContain(" ms)");
  }

  @Test
  public void ordersTestsByNameInReproducibleReports() {
    String report = reportForTests(true);
    assertThat(report.indexOf("<li>fastTest</li>")).isLessThan(report.indexOf("<li>slowTest</li>"));
  }

  private String reportForTests(boolean reproducible) {
    Map<String, StringWriter> files = new HashMap<>();
    when(this.outputStrategy.createWriterForFile(any(String.class)))
        .thenAnswer(i -> files.computeIfAbsent(i.getArgument(0), k -> new StringWriter()));
    when(this.sourceLocator.locate(any(Collection.class), any(String.class)))
        .thenReturn(Optional.<Reader> empty());

    MutationHtmlReportListener listener = new MutationHtmlReportListener(StandardCharsets.UTF_8, this.coverageDb,
        this.outputStrategy, Collections.<String>emptyList(), true, Collections.emptyList(), true, 0,
        reproducible, this.sourceLocator);

    MutationDetails details = MutationTestResultMother.createDetails("foo.java");
    details.addTestsInOrder(Arrays.asList(
        new TestInfo("Foo", "slowTest", 20, Optional.empty(), 1),
        new TestInfo("Foo", "fastTest", 1, Optional.empty(), 1)));
    MutationResult mr = new MutationResult(details,
        new MutationStatusTestPair(1, DetectionStatus.KILLED, "slowTest"));
    listener.handleMutationResult(MutationTestResultMother.createClassResults(mr));

    return files.entrySet().stream()
        .filter(e -> e.getKey().endsWith("foo.java.html"))
        .map(e -> e.getValue().toString())
        .findFirst()
        .orElseThrow(() -> new AssertionError("no report for foo.java in " + files.keySet()));
  }

}
