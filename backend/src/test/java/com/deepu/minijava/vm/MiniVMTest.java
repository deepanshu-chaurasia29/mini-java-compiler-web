
package com.deepu.minijava.vm;

import com.deepu.minijava.codegen.Instruction;
import com.deepu.minijava.codegen.Instruction.*;
import com.deepu.minijava.diagnostics.VmException;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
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
    void pushAndPrint() {
        assertEquals("42\n", run(new Push(42), new Print()));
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