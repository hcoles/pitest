package org.pitest.mutationtest.build.intercept.defensive;

import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.pitest.bytecode.analysis.MethodTree;
import org.pitest.classinfo.ClassName;
import org.pitest.mutationtest.build.intercept.Region;
import org.pitest.mutationtest.build.intercept.RegionInterceptor;
import org.pitest.sequence.Context;
import org.pitest.sequence.Match;
import org.pitest.sequence.QueryParams;
import org.pitest.sequence.QueryStart;
import org.pitest.sequence.SequenceMatcher;
import org.pitest.sequence.SequenceQuery;
import org.pitest.sequence.Slot;
import org.pitest.sequence.SlotRead;
import org.pitest.sequence.SlotWrite;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.pitest.bytecode.analysis.InstructionMatchers.aVariableAccess;
import static org.pitest.bytecode.analysis.InstructionMatchers.anyInstruction;
import static org.pitest.bytecode.analysis.InstructionMatchers.isA;
import static org.pitest.bytecode.analysis.InstructionMatchers.methodCallTo;
import static org.pitest.bytecode.analysis.InstructionMatchers.notAnInstruction;
import static org.pitest.bytecode.analysis.InstructionMatchers.variableMatches;
import static org.pitest.bytecode.analysis.InstructionMatchers.writeNodeToSlot;
import static org.pitest.bytecode.analysis.OpcodeMatchers.ALOAD;
import static org.pitest.bytecode.analysis.OpcodeMatchers.ARETURN;
import static org.pitest.bytecode.analysis.OpcodeMatchers.ARRAYLENGTH;
import static org.pitest.bytecode.analysis.OpcodeMatchers.CHECKCAST;
import static org.pitest.bytecode.analysis.OpcodeMatchers.DUP;
import static org.pitest.bytecode.analysis.OpcodeMatchers.GETFIELD;
import static org.pitest.bytecode.analysis.OpcodeMatchers.GETSTATIC;
import static org.pitest.bytecode.analysis.OpcodeMatchers.INVOKESTATIC;
import static org.pitest.bytecode.analysis.OpcodeMatchers.PUTFIELD;
import static org.pitest.bytecode.analysis.OpcodeMatchers.PUTSTATIC;
import static org.pitest.sequence.Result.result;

public class UnmodifiableCollections extends RegionInterceptor {

    static final Slot<AbstractInsnNode> MUTATED_INSTRUCTION = Slot.create(AbstractInsnNode.class);
    static final Slot<Integer> ARRAY_VAR = Slot.create(Integer.class);
    static final Slot<Integer> OWNER_VAR = Slot.create(Integer.class);
    static final Slot<FieldInsnNode> ARRAY_FIELD = Slot.create(FieldInsnNode.class);

    static final SequenceMatcher<AbstractInsnNode> DEFENSIVE_RETURN = QueryStart
            .any(AbstractInsnNode.class)
            .then(INVOKESTATIC.and(returnsUnmodifiableCollection()).and(store(MUTATED_INSTRUCTION.write())))
            .then(ARETURN.or(PUTFIELD).or(PUTSTATIC))
            .zeroOrMore(QueryStart.match(anyInstruction()))
            .compile(QueryParams.params(AbstractInsnNode.class)
                    .withIgnores(notAnInstruction().or(isA(LabelNode.class)))
            );

    private static final SequenceQuery<AbstractInsnNode> SAME_LOCAL_ARRAY = QueryStart
            .match(ALOAD.and(aVariableAccess(ARRAY_VAR.write())))
            .then(ALOAD.and(variableMatches(ARRAY_VAR.read())));

    private static final SequenceQuery<AbstractInsnNode> SAME_INSTANCE_FIELD_ARRAY = QueryStart
            .match(ALOAD.and(aVariableAccess(OWNER_VAR.write())))
            .then(GETFIELD.and(writeNodeToSlot(ARRAY_FIELD.write(), FieldInsnNode.class)))
            .then(ALOAD.and(variableMatches(OWNER_VAR.read())))
            .then(GETFIELD.and(sameField(ARRAY_FIELD.read())));

    private static final SequenceQuery<AbstractInsnNode> SAME_STATIC_FIELD_ARRAY = QueryStart
            .match(GETSTATIC.and(writeNodeToSlot(ARRAY_FIELD.write(), FieldInsnNode.class)))
            .then(GETSTATIC.and(sameField(ARRAY_FIELD.read())));

    static final SequenceMatcher<AbstractInsnNode> DEFENSIVE_ARRAY_COPY = QueryStart
            .any(AbstractInsnNode.class)
            .then(SAME_LOCAL_ARRAY
                    .or(SAME_INSTANCE_FIELD_ARRAY)
                    .or(SAME_STATIC_FIELD_ARRAY)
                    .or(QueryStart.match(DUP)))
            .then(ARRAYLENGTH)
            .then(INVOKESTATIC.and(isTwoArgArraysCopyOf()).and(store(MUTATED_INSTRUCTION.write())))
            .zeroOrMore(QueryStart.match(CHECKCAST))
            .then(ARETURN.or(PUTFIELD).or(PUTSTATIC))
            .zeroOrMore(QueryStart.match(anyInstruction()))
            .compile(QueryParams.params(AbstractInsnNode.class)
                    .withIgnores(notAnInstruction().or(isA(LabelNode.class)))
            );

    private static Match<AbstractInsnNode> returnsUnmodifiableCollection() {
        return methodCallTo(ClassName.fromClass(Collections.class),
                n -> n.startsWith("unmodifiable") || n.startsWith("singleton"))
                .or(methodCallTo(ClassName.fromClass(Map.class), "copyOf"))
                .or(methodCallTo(ClassName.fromClass(List.class), "copyOf"))
                .or(methodCallTo(ClassName.fromClass(Set.class), "copyOf"));
    }

    private static Match<AbstractInsnNode> isTwoArgArraysCopyOf() {
        return methodCallTo(ClassName.fromClass(Arrays.class), "copyOf")
                .and((c, n) -> {
                    if (!(n instanceof MethodInsnNode)) {
                        return result(false, c);
                    }
                    MethodInsnNode call = (MethodInsnNode) n;
                    return result(Type.getArgumentTypes(call.desc).length == 2, c);
                });
    }

    private static Match<AbstractInsnNode> sameField(SlotRead<FieldInsnNode> slot) {
        return (c, n) -> {
            if (!(n instanceof FieldInsnNode)) {
                return result(false, c);
            }
            FieldInsnNode current = (FieldInsnNode) n;
            return result(
                    c.retrieve(slot)
                            .filter(prev -> prev.owner.equals(current.owner)
                                    && prev.name.equals(current.name)
                                    && prev.desc.equals(current.desc))
                            .isPresent(),
                    c);
        };
    }

    @Override
    protected List<Region> computeRegions(MethodTree method) {
        return Stream.concat(
                        DEFENSIVE_RETURN.contextMatches(method.instructions(), Context.start()).stream(),
                        DEFENSIVE_ARRAY_COPY.contextMatches(method.instructions(), Context.start()).stream())
                .map(c -> c.retrieve(MUTATED_INSTRUCTION.read()).get())
                .map(n -> new Region(n, n))
                .collect(Collectors.toList());
    }

    private static Match<AbstractInsnNode> store(SlotWrite<AbstractInsnNode> slot) {
        return (c, n) -> result(true, c.store(slot, n));
    }
}
