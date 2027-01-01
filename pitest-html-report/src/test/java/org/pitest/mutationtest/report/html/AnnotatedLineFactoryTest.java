package org.pitest.mutationtest.report.html;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.io.StringReader;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import org.junit.Test;
import org.pitest.classinfo.ClassName;
import org.pitest.coverage.ClassLine;
import org.pitest.coverage.ClassLines;
import org.pitest.coverage.ReportCoverage;
import org.pitest.mutationtest.DetectionStatus;
import org.pitest.mutationtest.MutationResult;
import org.pitest.mutationtest.MutationStatusTestPair;
import org.pitest.mutationtest.engine.Location;
import org.pitest.mutationtest.engine.MutationDetails;
import org.pitest.mutationtest.engine.MutationIdentifier;

public class AnnotatedLineFactoryTest {

  private final ClassName outer = ClassName.fromString("com.example.Outer");
  private final ClassName inner = ClassName.fromString("com.example.Outer$Inner");

  @Test
  public void groupsAndSortsMutationsPerLineAndHandlesEmptyLines() throws IOException {
    final MutationResult killed = mutation(this.outer, 2, 0, DetectionStatus.KILLED);
    final MutationResult survived = mutation(this.outer, 2, 1, DetectionStatus.SURVIVED);
    final MutationResult otherLine = mutation(this.inner, 4, 0, DetectionStatus.KILLED);
    final ReportCoverage coverage = mock(ReportCoverage.class);
    final List<ClassLines> classes = Arrays.asList(
        new ClassLines(this.outer, Set.of(2)),
        new ClassLines(this.inner, Set.of(3, 4)));
    when(coverage.getCoveredLines(this.outer))
        .thenReturn(Collections.singleton(new ClassLine(this.outer, 2)));
    when(coverage.getCoveredLines(this.inner))
        .thenReturn(Collections.singleton(new ClassLine(this.inner, 4)));

    final AnnotatedLineFactory underTest = new AnnotatedLineFactory(
        Arrays.asList(killed, survived, otherLine), coverage, classes, true);

    final List<Line> lines = underTest.convert(new StringReader("l1\nl2\nl3\nl4\n"));

    assertThat(lines).hasSize(4);
    assertThat(lines.get(0).getMutations()).isEmpty();
    assertThat(lines.get(0).getLineCovered()).isEqualTo(LineStatus.NotApplicable);
    assertThat(lines.get(1).getMutations()).containsExactly(survived, killed);
    assertThat(lines.get(1).getLineCovered()).isEqualTo(LineStatus.Covered);
    assertThat(lines.get(2).getMutations()).isEmpty();
    assertThat(lines.get(2).getLineCovered()).isEqualTo(LineStatus.NotCovered);
    assertThat(lines.get(3).getMutations()).containsExactly(otherLine);
    assertThat(lines.get(3).getLineCovered()).isEqualTo(LineStatus.Covered);
  }

  @Test
  public void marksAllLinesNotApplicableWhenCoverageReportingIsDisabled() throws IOException {
    final ReportCoverage coverage = mock(ReportCoverage.class);
    final List<ClassLines> classes = Collections.singletonList(
        new ClassLines(this.outer, Set.of(1)));
    when(coverage.getCoveredLines(this.outer))
        .thenReturn(Collections.singleton(new ClassLine(this.outer, 1)));

    final AnnotatedLineFactory underTest = new AnnotatedLineFactory(
        Collections.emptyList(), coverage, classes, false);

    final List<Line> lines = underTest.convert(new StringReader("l1\nl2\n"));

    assertThat(lines).extracting(Line::getLineCovered)
        .containsExactly(LineStatus.NotApplicable, LineStatus.NotApplicable);
  }

  private static MutationResult mutation(ClassName clazz, int line, int index, DetectionStatus status) {
    final Location loc = Location.location(clazz, "m", "()V");
    final MutationIdentifier id = new MutationIdentifier(loc, index, "MathMutator");
    final MutationDetails details = new MutationDetails(id, "Outer.java", "desc", line, 0);
    return new MutationResult(details, new MutationStatusTestPair(1, status, "Test.t"));
  }
}
