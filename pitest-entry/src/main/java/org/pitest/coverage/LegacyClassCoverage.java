package org.pitest.coverage;

import org.pitest.bytecode.analysis.ClassTree;
import org.pitest.classinfo.ClassName;
import org.pitest.classpath.CodeSource;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Line based coverage data, used by html report and the history system
 * separated here to prevent methods being re-implemented with data
 * not available when loaded from disk for the report aggregate
 */
public class LegacyClassCoverage implements ReportCoverage {

    private final Map<String, List<ClassLines>> classesForFile = new LinkedHashMap<>();
    private final Map<ClassName, ClassLines> codeLinesByClass = new HashMap<>();
    private final Map<ClassName, Set<ClassLine>> coveredLinesByClass = new HashMap<>();
    private final Map<ClassName, Set<TestInfo>> testsByClass = new HashMap<>();
    private final Set<BlockLocation> seenBlocks = new HashSet<>();
    private final Map<BlockLocation, Set<Integer>> blocksToLines = new HashMap<>();
    private final LineMap lm;

    public LegacyClassCoverage(CodeSource code, LineMap lm) {
        this.lm = lm;
        code.codeTrees().forEach(tree -> {
            ClassLines lines = ClassLines.fromTree(tree);
            this.codeLinesByClass.put(lines.name(), lines);
            this.classesForFile
                    .computeIfAbsent(keyFromClassInfo(tree), k -> new ArrayList<>())
                    .add(lines);
        });
    }

    public void loadBlockDataOnly(Collection<BlockLocation> coverageData) {
        addTestToClasses(new TestInfo("fake", "fakeTest", 0, Optional.empty(), 1),
                coverageData);
    }

    @Override
    public ClassLines getCodeLinesForClass(final ClassName clazz) {
        ClassLines lines = this.codeLinesByClass.get(clazz);
        if (lines != null) {
            return lines;
        }
        return new ClassLines(clazz, Collections.emptySet());
    }

    @Override
    public Set<ClassLine> getCoveredLines(ClassName mutatedClass) {
        Set<ClassLine> lines = this.coveredLinesByClass.get(mutatedClass);
        if (lines == null) {
            return Collections.emptySet();
        }
        return Collections.unmodifiableSet(lines);
    }

    @Override
    public Collection<ClassLines> getClassesForFile(String sourceFile,
                                                   String packageName) {
        return this.classesForFile.getOrDefault(keyFromSourceAndPackage(sourceFile, packageName), Collections.emptyList());
    }

    public Collection<TestInfo> getTestsForClass(ClassName clazz) {
        Set<TestInfo> tests = this.testsByClass.get(clazz);
        if (tests == null) {
            return Collections.emptySet();
        }
        return Collections.unmodifiableSet(tests);
    }

    void addTestToClasses(TestInfo ti, Collection<BlockLocation> coverage) {
        for (BlockLocation each : coverage) {
            Set<Integer> lines = getLinesForBlock(each);
            if (lines.isEmpty()) {
                continue;
            }
            ClassName clazz = each.getLocation().getClassName();
            this.testsByClass.computeIfAbsent(clazz, k -> new HashSet<>()).add(ti);
            if (this.seenBlocks.add(each)) {
                Set<ClassLine> coveredLines = this.coveredLinesByClass.computeIfAbsent(clazz, k -> new HashSet<>());
                for (int line : lines) {
                    coveredLines.add(new ClassLine(clazz, line));
                }
            }
        }
    }

    private static String keyFromClassInfo(ClassTree c) {
        return keyFromSourceAndPackage(c.rawNode().sourceFile, c.name()
                .getPackage().asJavaName());
    }

    private static String keyFromSourceAndPackage(final String sourceFile,
                                                  final String packageName) {
        return packageName + " " + sourceFile;
    }

    private Set<Integer> getLinesForBlock(BlockLocation bl) {
        Set<Integer> lines = this.blocksToLines.get(bl);
        if (lines == null) {
            calculateLinesForBlocks(bl.getLocation().getClassName());
            lines = this.blocksToLines.get(bl);
            if (lines == null) {
                lines = Collections.emptySet();
            }
        }

        return lines;
    }

    private void calculateLinesForBlocks(ClassName className) {
        final Map<BlockLocation, Set<Integer>> lines = this.lm.mapLines(className);
        this.blocksToLines.putAll(lines);
    }

}
