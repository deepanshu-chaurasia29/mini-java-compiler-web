
package com.deepu.minijava.vm;

import com.deepu.minijava.codegen.Instruction;
import com.deepu.minijava.codegen.Instruction.*;
import com.deepu.minijava.diagnostics.VmException;

import java.io.PrintStream;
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

    private final List<Instruction> program;
    private final PrintStream out;

    private final Deque<Integer> stack = new ArrayDeque<>();            // the operand stack
    private final Map<String, Integer> variables = new HashMap<>();     // the variable box
    private int pc = 0;            // program counter: the number of the NEXT instruction
    private int currentIndex = 0;  // the instruction that is running now (used in error messages)

    public MiniVM(List<Instruction> program, PrintStream out) {
        this.program = new ArrayList<>(program);
        this.out = out;
    }

    /** Runs the whole program. It can be called again: every run starts from a clean state. */
    public void run() {
        stack.clear();
        variables.clear();
        pc = 0;

        while (pc < program.size()) {
            currentIndex = pc;
            Instruction instruction = program.get(pc);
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
            case Print p -> out.println(pop());
            case Pop p -> pop();
            case Lt l -> throw error("LT is not available yet");
            case Le l -> throw error("LE is not available yet");
            case Gt g -> throw error("GT is not available yet");
            case Ge g -> throw error("GE is not available yet");
            case Eq e -> throw error("EQ is not available yet");
            case Ne n -> throw error("NE is not available yet");
            case Not n -> throw error("NOT is not available yet");
            case PrintBool p -> throw error("PRINT_BOOL is not available yet");
            case Jump j -> throw error("JUMP is not available yet");
            case JumpIfFalse j -> throw error("JUMP_IF_FALSE is not available yet");
        }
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
