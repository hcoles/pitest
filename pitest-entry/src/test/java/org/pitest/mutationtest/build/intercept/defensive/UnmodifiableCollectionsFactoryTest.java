package org.pitest.mutationtest.build.intercept.defensive;

import org.junit.Test;
import org.pitest.mutationtest.build.InterceptorType;
import org.pitest.mutationtest.build.MutationInterceptorFactory;
import org.pitest.mutationtest.engine.gregor.mutators.NullMutateEverything;
import org.pitest.mutationtest.engine.gregor.mutators.experimental.ArgumentPropagationMutator;
import org.pitest.verifier.interceptors.FactoryVerifier;
import org.pitest.verifier.interceptors.InterceptorVerifier;
import org.pitest.verifier.interceptors.VerifierStart;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.pitest.bytecode.analysis.OpcodeMatchers.INVOKESTATIC;


public class UnmodifiableCollectionsFactoryTest {
    private final MutationInterceptorFactory underTest = new UnmodifiableCollectionFactory();
    InterceptorVerifier v = VerifierStart.forInterceptorFactory(underTest)
            .usingMutator(new NullMutateEverything());

    @Test
    public void isOnChain() {
        FactoryVerifier.confirmFactory(underTest)
                .isOnChain();
    }

    @Test
    public void isOffByDefault() {
        FactoryVerifier.confirmFactory(underTest)
                .isOffByDefault();
    }

    @Test
    public void featureIsCalledUnmodifiableCollection() {
        FactoryVerifier.confirmFactory(underTest)
                .featureName().isEqualTo("funmodifiablecollection");
    }

    @Test
    public void createsFilters() {
        FactoryVerifier.confirmFactory(underTest)
                .createsInterceptorsOfType(InterceptorType.FILTER);
    }


    @Test
    public void filtersMutationsToReturnUnmodifiableSet() {
        v.forClass(HasUnmodifiableSetReturn.class)
                .forCodeMatching(INVOKESTATIC.asPredicate())
                .allMutantsAreFiltered()
                .verify();
    }

    @Test
    public void filtersMutationsToReturnUnmodifiableList() {
        v.forClass(HasUnmodifiableListReturn.class)
                .forCodeMatching(INVOKESTATIC.asPredicate())
                .allMutantsAreFiltered()
                .verify();
    }

    @Test
    public void filtersMutationsToReturnUnmodifiableMap() {
        v.forClass(HasUnmodifiableMapReturn.class)
                .forCodeMatching(INVOKESTATIC.asPredicate())
                .allMutantsAreFiltered()
                .verify();
    }

    @Test
    public void filtersMutationsToReturnCollectionsSingleton() {
        v.forClass(HasCollectionsSingletonReturn.class)
                .forCodeMatching(INVOKESTATIC.asPredicate())
                .allMutantsAreFiltered()
                .verify();
    }

    @Test
    public void filtersMutationsToReturnMapCopyOf() {
        v.forClass(HasMapCopyOfReturn.class)
                .forCodeMatching(INVOKESTATIC.asPredicate())
                .allMutantsAreFiltered()
                .verify();
    }

    @Test
    public void filtersMutationsToReturnListCopyOf() {
        v.forClass(HasListCopyOfReturn.class)
                .forCodeMatching(INVOKESTATIC.asPredicate())
                .allMutantsAreFiltered()
                .verify();
    }

    @Test
    public void filtersMutationsToReturnSetCopyOf() {
        v.forClass(HasSetCopyOfReturn.class)
                .forCodeMatching(INVOKESTATIC.asPredicate())
                .allMutantsAreFiltered()
                .verify();
    }

    @Test
    public void filtersMutationsToReturnCollectionsSingletonList() {
        v.forClass(HasCollectionsSingletonListReturn.class)
                .forCodeMatching(INVOKESTATIC.asPredicate())
                .allMutantsAreFiltered()
                .verify();
    }

    @Test
    public void filtersMutationsToReturnCollectionsSingletonMap() {
        v.forClass(HasCollectionsSingletonMapReturn.class)
                .forCodeMatching(INVOKESTATIC.asPredicate())
                .allMutantsAreFiltered()
                .verify();
    }

    @Test
    public void filtersDefensiveArraysCopyOfLocalArrayToField() {
        v.forClass(StoresArraysCopyOfLocal.class)
                .forCodeMatching(INVOKESTATIC.asPredicate())
                .allMutantsAreFiltered()
                .verify();
    }

    @Test
    public void filtersDefensiveArraysCopyOfPrimitiveLocalArrayReturn() {
        v.forClass(ReturnsPrimitiveArraysCopyOfLocal.class)
                .forCodeMatching(INVOKESTATIC.asPredicate())
                .allMutantsAreFiltered()
                .verify();
    }

    @Test
    public void filtersDefensiveArraysCopyOfInstanceFieldReturn() {
        v.forClass(ReturnsArraysCopyOfInstanceField.class)
                .forCodeMatching(INVOKESTATIC.asPredicate())
                .allMutantsAreFiltered()
                .verify();
    }

    @Test
    public void filtersDefensiveArraysCopyOfStaticFieldReturn() {
        v.forClass(ReturnsArraysCopyOfStaticField.class)
                .forCodeMatching(INVOKESTATIC.asPredicate())
                .allMutantsAreFiltered()
                .verify();
    }

    @Test
    public void doesNotFilterNonInvokestaticInArraysCopyOf() {
        v.forClass(StoresArraysCopyOfLocal.class)
                .forCodeMatching(INVOKESTATIC.asPredicate().negate())
                .noMutantsAreFiltered()
                .verify();
    }

    @Test
    public void doesNotFilterArraysCopyOfWithConstantLength() {
        v.forClass(ResizingArraysCopyOfConstant.class)
                .forAnyCode()
                .noMutantsAreFiltered()
                .verify();
    }

    @Test
    public void doesNotFilterArraysCopyOfWithModifiedLength() {
        v.forClass(ResizingArraysCopyOfModifiedLength.class)
                .forAnyCode()
                .noMutantsAreFiltered()
                .verify();
    }

    @Test
    public void doesNotFilterArraysCopyOfWithDifferentLocalLength() {
        v.forClass(ArraysCopyOfDifferentLocalLength.class)
                .forAnyCode()
                .noMutantsAreFiltered()
                .verify();
    }

    @Test
    public void doesNotFilterArraysCopyOfWithDifferentFieldLength() {
        v.forClass(ArraysCopyOfDifferentFieldLength.class)
                .forAnyCode()
                .noMutantsAreFiltered()
                .verify();
    }

    @Test
    public void doesNotFilterArraysCopyOfWithDifferentReceiverFieldLength() {
        v.forClass(ArraysCopyOfDifferentReceiverFieldLength.class)
                .forAnyCode()
                .noMutantsAreFiltered()
                .verify();
    }

    @Test
    public void filtersMultipleDefensiveCopiesInSameMethod() {
        v.forClass(MultipleDefensiveCopies.class)
                .forCodeMatching(INVOKESTATIC.asPredicate())
                .allMutantsAreFiltered()
                .verify();
    }

    @Test
    public void filtersMultipleArraysCopyOfInSameMethod() {
        v.forClass(MultipleArraysCopyOf.class)
                .forCodeMatching(INVOKESTATIC.asPredicate())
                .allMutantsAreFiltered()
                .verify();
    }

    @Test
    public void filtersCopyOfStoresToInstanceAndStaticFields() {
        v.forClass(StoresCopyOfToFields.class)
                .forCodeMatching(INVOKESTATIC.asPredicate())
                .allMutantsAreFiltered()
                .verify();
    }

    @Test
    public void filtersNullableDefensiveArraysCopyOfTernary() {
        v.forClass(NullableArraysCopyOf.class)
                .forCodeMatching(INVOKESTATIC.asPredicate())
                .allMutantsAreFiltered()
                .verify();
    }

    @Test
    public void filtersArgumentPropagationMutatorOnDefensiveArraysCopyOf() {
        VerifierStart.forInterceptorFactory(underTest)
                .usingMutator(ArgumentPropagationMutator.EXPERIMENTAL_ARGUMENT_PROPAGATION)
                .forClass(StoresArraysCopyOfLocal.class)
                .forAnyCode()
                .allMutantsAreFiltered()
                .verify();
    }

    @Test
    public void doesNotFilterArraysCopyOfWithDifferentStaticFieldLength() {
        v.forClass(ArraysCopyOfDifferentStaticFieldLength.class)
                .forAnyCode()
                .noMutantsAreFiltered()
                .verify();
    }

    @Test
    public void doesNotFilterThreeArgArraysCopyOf() {
        v.forClass(ThreeArgArraysCopyOf.class)
                .forAnyCode()
                .noMutantsAreFiltered()
                .verify();
    }

    @Test
    public void doesNotFilterArraysCopyOfStoredInLocalVariable() {
        v.forClass(ArraysCopyOfNonReturnLocal.class)
                .forAnyCode()
                .noMutantsAreFiltered()
                .verify();
    }

    @Test
    public void doesNotFilterOtherCode() {
        v.forClass(HasUnmodifiableSetReturn.class)
                .forCodeMatching(INVOKESTATIC.asPredicate().negate())
                .noMutantsAreFiltered()
                .verify();
    }

    @Test
    public void filtersUnmodifiableStoresToFields() {
        v.forClass(StoresToFields.class)
                .forCodeMatching(INVOKESTATIC.asPredicate())
                .allMutantsAreFiltered()
                .verify();
    }

    @Test
    public void doesNotFilterOtherCallsToUnModifiableSet() {
        v.forClass(HasUnmodifiableSetNonReturn.class)
                .forAnyCode()
                .noMutantsAreFiltered()
                .verify();
    }
}

class StoresToFields {
    final List<String> ls;

    StoresToFields(List<String> mod) {
        ls = Collections.unmodifiableList(mod);
    }
}

class HasUnmodifiableSetReturn {
    private final Set<String> s = new HashSet<>();

    public Set<String> mutateMe(int i) {
        if (i != 1) {
            return Collections.unmodifiableSet(s);
        }

        return s;
    }
}

class HasUnmodifiableListReturn {
    private final List<String> s = new ArrayList<>();

    public List<String> mutateMe(int i) {
        if (i != 1) {
            return Collections.unmodifiableList(s);
        }

        return s;
    }
}

class HasUnmodifiableMapReturn {
    public Map<String,String> mutateMe(Map<String,String> m) {
        return Collections.unmodifiableMap(m);
    }
}

class HasCollectionsSingletonReturn {
    public Set<String> mutateMe(String s) {
        return Collections.singleton(s);
    }
}

class HasMapCopyOfReturn {
    public Map<String,String> mutateMe(Map<String,String> m) {
        return Map.copyOf(m);
    }
}

class HasListCopyOfReturn {
    public List<String> mutateMe(List<String> l) {
        return List.copyOf(l);
    }
}

class HasSetCopyOfReturn {
    public Set<String> mutateMe(Set<String> s) {
        return Set.copyOf(s);
    }
}

class HasCollectionsSingletonListReturn {
    public List<String> mutateMe(String s) {
        return Collections.singletonList(s);
    }
}

class HasCollectionsSingletonMapReturn {
    public Map<String, String> mutateMe(String k, String v) {
        return Collections.singletonMap(k, v);
    }
}

class StoresArraysCopyOfLocal {
    final String[] args;

    StoresArraysCopyOfLocal(String[] args) {
        this.args = Arrays.copyOf(args, args.length);
    }
}

class ReturnsPrimitiveArraysCopyOfLocal {
    public int[] mutateMe(int[] values) {
        return Arrays.copyOf(values, values.length);
    }
}

class ReturnsArraysCopyOfInstanceField {
    private final String[] args = new String[0];

    public String[] mutateMe() {
        return Arrays.copyOf(this.args, this.args.length);
    }
}

class ReturnsArraysCopyOfStaticField {
    private static final String[] ARGS = new String[0];

    public String[] mutateMe() {
        return Arrays.copyOf(ARGS, ARGS.length);
    }
}

class ResizingArraysCopyOfConstant {
    public String[] mutateMe(String[] args) {
        return Arrays.copyOf(args, 5);
    }
}

class ResizingArraysCopyOfModifiedLength {
    public String[] mutateMe(String[] args) {
        return Arrays.copyOf(args, args.length - 1);
    }
}

class ArraysCopyOfDifferentLocalLength {
    public String[] mutateMe(String[] a, String[] b) {
        return Arrays.copyOf(a, b.length);
    }
}

class ArraysCopyOfDifferentFieldLength {
    private final String[] a = new String[0];
    private final String[] b = new String[0];

    public String[] mutateMe() {
        return Arrays.copyOf(this.a, this.b.length);
    }
}

class ArraysCopyOfDifferentReceiverFieldLength {
    String[] arr = new String[0];

    public String[] mutateMe(ArraysCopyOfDifferentReceiverFieldLength first,
            ArraysCopyOfDifferentReceiverFieldLength second) {
        return Arrays.copyOf(first.arr, second.arr.length);
    }
}

class MultipleDefensiveCopies {
    final List<String> items;
    final String[] args;

    MultipleDefensiveCopies(List<String> items, String[] args) {
        this.items = List.copyOf(items);
        this.args = Arrays.copyOf(args, args.length);
    }
}

class MultipleArraysCopyOf {
    final String[] first;
    final int[] second;

    MultipleArraysCopyOf(String[] first, int[] second) {
        this.first = Arrays.copyOf(first, first.length);
        this.second = Arrays.copyOf(second, second.length);
    }
}

class StoresCopyOfToFields {
    static List<String> staticList;
    static Set<String> staticSet;
    static Map<String, String> staticMap;
    static String[] staticArgs;

    List<String> instanceList;
    Set<String> instanceSet;
    Map<String, String> instanceMap;

    void setAll(List<String> l, Set<String> s, Map<String, String> m, String[] args) {
        this.instanceList = List.copyOf(l);
        this.instanceSet = Set.copyOf(s);
        this.instanceMap = Map.copyOf(m);
        staticList = List.copyOf(l);
        staticSet = Set.copyOf(s);
        staticMap = Map.copyOf(m);
        staticArgs = Arrays.copyOf(args, args.length);
    }
}

class NullableArraysCopyOf {
    String[] args;

    void setArgs(String[] args) {
        this.args = args == null ? null : Arrays.copyOf(args, args.length);
    }

    String[] getArgs() {
        return this.args == null ? null : Arrays.copyOf(this.args, this.args.length);
    }
}

class ArraysCopyOfDifferentStaticFieldLength {
    private static final String[] A = new String[0];
    private static final String[] B = new String[0];

    public String[] mutateMe() {
        return Arrays.copyOf(A, B.length);
    }
}

class ThreeArgArraysCopyOf {
    public Object[] mutateMe(String[] args) {
        return Arrays.copyOf(args, args.length, Object[].class);
    }
}

class ArraysCopyOfNonReturnLocal {
    public String[] mutateMe(String[] args) {
        String[] copy = Arrays.copyOf(args, args.length);
        return copy.length > 0 ? copy : args;
    }
}

class HasUnmodifiableSetNonReturn {
    private final Set<String> s = new HashSet<>();

    public Set<String> dontMutateME(int i) {
        if (i != 1) {
            Set<String> copy = Collections.unmodifiableSet(s);
        }

        return s;
    }
}
