
package com.deepu.minijava.vm;

import com.deepu.minijava.codegen.Instruction;
import com.deepu.minijava.codegen.Instruction.*;
import com.deepu.minijava.diagnostics.VmException;

import java.io.PrintStream;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Stage 5 of the compiler: a stack-based virtual machine.
 * It runs a list of instructions. It never sees the source code or the AST.
 */
public class MiniVM {

    public static final long DEFAULT_MAX_STEPS = 100_000_000;

    private final List<Instruction> program;
    private final PrintStream out;
    private final long maxSteps;
    private final long maxOutputLines;

    private final Deque<Integer> stack = new ArrayDeque<>();            // the operand stack
    private final Map<String, Integer> variables = new HashMap<>();     // the variable box
    private int pc = 0;            // program counter: the number of the NEXT instruction
    private int currentIndex = 0;  // the instruction that is running now (used in error messages)
    private long printedLines;

    public MiniVM(List<Instruction> program, PrintStream out) {
        this(program, out, DEFAULT_MAX_STEPS);
    }

    public MiniVM(List<Instruction> program, PrintStream out, long maxSteps) {
        this(program, out, maxSteps, Long.MAX_VALUE);
    }

    public MiniVM(List<Instruction> program, PrintStream out, long maxSteps, long maxOutputLines) {
        if (maxSteps <= 0 || maxOutputLines <= 0) {
            throw new IllegalArgumentException("Execution limits must be positive");
        }
        this.program = new ArrayList<>(program);
        this.out = out;
        this.maxSteps = maxSteps;
        this.maxOutputLines = maxOutputLines;
    }

    /** Runs the whole program. It can be called again: every run starts from a clean state. */
    public void run() {
        run(Duration.ZERO);
    }

    /** The web service can set a time budget. Zero keeps the CLI's step-only limit. */
    public void run(Duration timeout) {
        long timeoutNanos = timeout.toNanos();
        long start = System.nanoTime();
        stack.clear();
        variables.clear();
        pc = 0;
        printedLines = 0;
        long steps = 0;

        while (pc < program.size()) {
            currentIndex = pc;
            if (steps == maxSteps) {
                throw error("Instruction limit of " + maxSteps + " exceeded (possible infinite loop)");
            }
            if (timeoutNanos > 0 && steps % 1024 == 0 && System.nanoTime() - start >= timeoutNanos) {
                throw error("Execution time limit of " + timeout.toMillis() + " ms exceeded");
            }
            Instruction instruction = program.get(pc);
            steps++;
            pc++;                       // move on BEFORE running, so a jump can simply set pc
            execute(instruction);
        }
    }

    private void execute(Instruction instruction) {
        switch (instruction) {
            case null -> throw error("Invalid instruction");
            case Push p -> stack.push(p.value());
            case Load l -> {
                Integer value = variables.get(l.name());
                if (value == null) {
                    throw error("Unknown variable '" + l.name() + "'");
                }
                stack.push(value);
            }
            case Store s -> variables.put(s.name(), pop());
            case Add a -> {
                int right = pop();
                int left = pop();
                stack.push(left + right);
            }
            case Sub s -> {
                int right = pop();
                int left = pop();
                stack.push(left - right);
            }
            case Mul m -> {
                int right = pop();
                int left = pop();
                stack.push(left * right);
            }
            case Div d -> {
                int right = pop();
                int left = pop();
                if (right == 0) {
                    throw error("Division by zero");
                }
                stack.push(left / right);
            }
            case Neg n -> stack.push(-pop());
            case Print p -> {
                checkOutputLimit();
                out.println(pop());
            }
            case Pop p -> pop();
            case Lt l -> compare((left, right) -> left < right);
            case Le l -> compare((left, right) -> left <= right);
            case Gt g -> compare((left, right) -> left > right);
            case Ge g -> compare((left, right) -> left >= right);
            case Eq e -> compare((left, right) -> left == right);
            case Ne n -> compare((left, right) -> left != right);
            case Not n -> stack.push(pop() == 0 ? 1 : 0);
            case PrintBool p -> {
                checkOutputLimit();
                out.println(pop() != 0);
            }
            case Jump j -> jumpTo(j.target());
            case JumpIfFalse j -> {
                if (pop() == 0) {
                    jumpTo(j.target());
                }
            }
        }
    }

    @FunctionalInterface
    private interface Comparison {
        boolean test(int left, int right);
    }

    private void compare(Comparison comparison) {
        int right = pop();
        stack.push(comparison.test(pop(), right) ? 1 : 0);
    }

    private void jumpTo(int target) {
        if (target < 0 || target > program.size()) {
            throw error("Jump target " + target + " is outside the program");
        }
        pc = target;
    }

    private void checkOutputLimit() {
        if (printedLines == maxOutputLines) {
            throw error("Output limit of " + maxOutputLines + " lines exceeded");
        }
        printedLines++;
    }

    /** Takes the top value off the stack. An empty stack is a runtime error. */
    private int pop() {
        if (stack.isEmpty()) {
            throw error("Stack underflow");
        }
        return stack.pop();
    }

    private VmException error(String message) {
        return new VmException(message, currentIndex, String.valueOf(program.get(currentIndex)));
    }

    /** How many values are on the stack now. Used by the tests. */
    int stackSize() {
        return stack.size();
    }
}
