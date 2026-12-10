package com.deepu.minijava.diagnostics;

/**
 * Thrown by MiniVM when something goes wrong while a program is running.
 * It is not a CompileException, because it has no source line. It knows the instruction number instead.
 */
public class VmException extends RuntimeException {

    private final int instructionIndex;
    private final String instruction;   // the instruction as text, for example "DIV"

    public VmException(String message, int instructionIndex, String instruction) {
        super(message);
        this.instructionIndex = instructionIndex;
        this.instruction = instruction;
    }

    public int getInstructionIndex() {
        return instructionIndex;
    }

    public String getInstruction() {
        return instruction;
    }

    /** Text shown to the user. Example: [Runtime Error] instruction 2 (DIV): Division by zero */
    public String format() {
        return "[Runtime Error] instruction " + instructionIndex + " (" + instruction + "): " + getMessage();
    }
}