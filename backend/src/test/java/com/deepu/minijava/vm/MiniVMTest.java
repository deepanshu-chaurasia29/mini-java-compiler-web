
package com.deepu.minijava.vm;

import com.deepu.minijava.codegen.Instruction;
import com.deepu.minijava.codegen.Instruction.*;
import com.deepu.minijava.diagnostics.VmException;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MiniVMTest {

    /** Runs the instructions and returns everything the program printed. */
    private String run(Instruction... program) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        new MiniVM(List.of(program), new PrintStream(bytes, true, StandardCharsets.UTF_8)).run();
        return bytes.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    private VmException runExpectingError(Instruction... program) {
        return assertThrows(VmException.class, () -> run(program));
    }

    // ---------- Normal execution ----------

    @Test
    void executionTimeoutStopsAnInfiniteLoop() {
        MiniVM vm = new MiniVM(List.of(new Jump(0)), System.out, Long.MAX_VALUE);
        assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
            VmException error = assertThrows(VmException.class, () -> vm.run(Duration.ofMillis(5)));
            assertTrue(error.getMessage().contains("Execution time limit"));
        });
    }

    @Test
    void pushAndPrint() {
        assertEquals("42\n", run(new Push(42), new Print()));
    }

    @Test
    void comparesOperandsInStackOrderAndPrintsBooleanResults() {
        assertEquals("true\n", run(new Push(1), new Push(2), new Lt(), new PrintBool()));
        assertEquals("true\n", run(new Push(2), new Push(2), new Le(), new PrintBool()));
        assertEquals("false\n", run(new Push(1), new Push(2), new Gt(), new PrintBool()));
        assertEquals("true\n", run(new Push(2), new Push(2), new Ge(), new PrintBool()));
        assertEquals("true\n", run(new Push(-2), new Push(-2), new Eq(), new PrintBool()));
        assertEquals("false\n", run(new Push(1), new Push(1), new Ne(), new PrintBool()));
        assertEquals("true\nfalse\n", run(new Push(0), new Not(), new PrintBool(),
                new Push(1), new Not(), new PrintBool()));
    }

    @Test
    void conditionalJumpPopsItsConditionWhetherOrNotItBranches() {
        assertEquals("7\n", run(new Push(7), new Push(0), new JumpIfFalse(4), new Push(123), new Print()));
        assertEquals("9\n7\n", run(new Push(7), new Push(1), new JumpIfFalse(5), new Push(9), new Print(), new Print()));
    }

    @Test
    void jumpCanFinishAProgramButCannotLeaveIt() {
        assertEquals("", run(new Jump(2), new Print()));
        assertEquals("Jump target -1 is outside the program", runExpectingError(new Jump(-1)).getMessage());
        VmException error = runExpectingError(new Push(0), new JumpIfFalse(3));
        assertEquals("Jump target 3 is outside the program", error.getMessage());
        assertEquals(1, error.getInstructionIndex());
    }

    @Test
    void executionLimitAllowsExactlyTheConfiguredNumberOfInstructions() {
        PrintStream output = new PrintStream(new ByteArrayOutputStream());
        new MiniVM(List.of(new Jump(1)), output, 1).run();
        MiniVM loop = new MiniVM(List.of(new Jump(0)), output, 4);
        assertTimeoutPreemptively(Duration.ofSeconds(1), () -> {
            VmException error = assertThrows(VmException.class, loop::run);
            assertEquals("[Runtime Error] instruction 0 (JUMP 0): Instruction limit of 4 exceeded (possible infinite loop)",
                    error.format());
            assertThrows(VmException.class, loop::run);
        });
        assertThrows(IllegalArgumentException.class, () -> new MiniVM(List.of(), output, 0));
    }

    @Test
    void add() {
        assertEquals("5\n", run(new Push(2), new Push(3), new Add(), new Print()));
    }

    @Test
    void subtractUsesTheRightOrder() {
        assertEquals("6\n", run(new Push(10), new Push(4), new Sub(), new Print()));
    }

    @Test
    void multiply() {
        assertEquals("42\n", run(new Push(6), new Push(7), new Mul(), new Print()));
    }

    @Test
    void divide() {
        assertEquals("4\n", run(new Push(8), new Push(2), new Div(), new Print()));
    }

    @Test
    void divisionCutsTowardZero() {
        assertEquals("-3\n", run(new Push(-7), new Push(2), new Div(), new Print()));
    }

    @Test
    void negate() {
        assertEquals("-5\n", run(new Push(5), new Neg(), new Print()));
    }

    @Test
    void storeAndLoad() {
        assertEquals("9\n", run(new Push(9), new Store("x"), new Load("x"), new Print()));
    }

    @Test
    void storeOverwritesTheOldValue() {
        assertEquals("2\n", run(new Push(1), new Store("x"), new Push(2), new Store("x"),
                new Load("x"), new Print()));
    }

    @Test
    void popDiscardsTheTopValue() {
        assertEquals("2\n", run(new Push(1), new Pop(), new Push(2), new Print()));
    }

    @Test
    void severalPrints() {
        assertEquals("1\n2\n", run(new Push(1), new Print(), new Push(2), new Print()));
    }

    @Test
    void emptyProgramDoesNothing() {
        assertEquals("", run());
    }

    @Test
    void additionWrapsAroundOnOverflow() {
        assertEquals("-2147483648\n",
                run(new Push(Integer.MAX_VALUE), new Push(1), new Add(), new Print()));
    }

    @Test
    void stackIsEmptyAfterAnExpressionStatement() {
        MiniVM vm = new MiniVM(
                List.of(new Push(5), new Push(3), new Add(), new Pop()),
                new PrintStream(new ByteArrayOutputStream()));
        vm.run();
        assertEquals(0, vm.stackSize());
    }

    // ---------- Runtime errors ----------

    @Test
    void divisionByZero() {
        VmException e = runExpectingError(new Push(1), new Push(0), new Div());
        assertEquals("Division by zero", e.getMessage());
        assertEquals(2, e.getInstructionIndex());
        assertEquals("[Runtime Error] instruction 2 (DIV): Division by zero", e.format());
    }

    @Test
    void stackUnderflowOnAdd() {
        VmException e = runExpectingError(new Push(1), new Add());
        assertEquals("Stack underflow", e.getMessage());
        assertEquals(1, e.getInstructionIndex());
        assertEquals("[Runtime Error] instruction 1 (ADD): Stack underflow", e.format());
    }

    @Test
    void stackUnderflowOnPrint() {
        VmException e = runExpectingError(new Print());
        assertEquals("Stack underflow", e.getMessage());
        assertEquals(0, e.getInstructionIndex());
    }

    @Test
    void stackUnderflowOnStore() {
        VmException e = runExpectingError(new Store("x"));
        assertEquals("Stack underflow", e.getMessage());
        assertEquals("STORE x", e.getInstruction());
    }

    @Test
    void unknownVariable() {
        VmException e = runExpectingError(new Load("y"));
        assertEquals("Unknown variable 'y'", e.getMessage());
        assertEquals(0, e.getInstructionIndex());
    }

    @Test
    void invalidInstruction() {
        MiniVM vm = new MiniVM(Arrays.<Instruction>asList(new Push(1), null),
                new PrintStream(new ByteArrayOutputStream()));
        VmException e = assertThrows(VmException.class, vm::run);
        assertEquals("Invalid instruction", e.getMessage());
        assertEquals(1, e.getInstructionIndex());
        assertEquals("[Runtime Error] instruction 1 (null): Invalid instruction", e.format());
    }

    // ---------- Running again ----------

    @Test
    void runCanBeRepeated() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        MiniVM vm = new MiniVM(List.of(new Push(1), new Print()),
                new PrintStream(bytes, true, StandardCharsets.UTF_8));
        vm.run();
        vm.run();
        assertEquals("1\n1\n", bytes.toString(StandardCharsets.UTF_8).replace("\r\n", "\n"));
    }
}
