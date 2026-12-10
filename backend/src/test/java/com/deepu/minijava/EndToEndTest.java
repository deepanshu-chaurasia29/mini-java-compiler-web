package com.deepu.minijava;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EndToEndTest {

    @TempDir
    Path tempDir;

    /** Everything one run of the compiler produced. */
    private record Result(int exitCode, String out, String err) {
    }

    private Result runCompiler(String... args) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int exitCode = Main.run(args,
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8));
        return new Result(exitCode, text(out), text(err));
    }

    private static String text(ByteArrayOutputStream bytes) {
        return bytes.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    /** Writes the source into a temporary .mj file and runs the compiler on it. */
    private Result runSource(String source, String... options) throws IOException {
        Path file = tempDir.resolve("program.mj");
        Files.writeString(file, source, StandardCharsets.UTF_8);
        List<String> args = new ArrayList<>(List.of(options));
        args.add(file.toString());
        return runCompiler(args.toArray(new String[0]));
    }

    // ---------- Programs that work ----------

    @Test
    void helloExample() {
        Result result = runCompiler("examples/hello.mj");
        assertEquals(0, result.exitCode());
        assertEquals("21\n85\n70\n", result.out());
        assertEquals("", result.err());
    }

    @Test
    void arithmeticExample() {
        Result result = runCompiler("examples/arithmetic.mj");
        assertEquals(0, result.exitCode());
        assertEquals("14\n20\n3\n3\n", result.out());
    }

    @Test
    void multiplicationComesBeforeAddition() throws IOException {
        assertEquals("14\n", runSource("print(2 + 3 * 4);").out());   // not 20
    }

    @Test
    void variablesAndAssignment() throws IOException {
        String source = "int a = 10;\nint b = 20;\na = a + b;\nprint(a);\nprint(a * 2 - b);";
        assertEquals("30\n40\n", runSource(source).out());
    }

    @Test
    void unaryMinus() throws IOException {
        assertEquals("3\n4\n", runSource("print(-5 + 8);\nprint(- -4);").out());
    }

    @Test
    void integerDivisionCutsTowardZero() throws IOException {
        assertEquals("3\n-3\n", runSource("print(7 / 2);\nprint(-7 / 2);").out());
    }

    @Test
    void overflowWrapsAround() throws IOException {
        assertEquals("-2147483648\n", runSource("print(2147483647 + 1);").out());
    }

    @Test
    void expressionStatementPrintsNothing() throws IOException {
        assertEquals("1\n", runSource("5 + 3;\nprint(1);").out());
    }

    @Test
    void emptyProgramRuns() throws IOException {
        Result result = runSource("");
        assertEquals(0, result.exitCode());
        assertEquals("", result.out());
    }

    // ---------- Options ----------

    @Test
    void showCodePrintsTheInstructionsAndThenRuns() throws IOException {
        Result result = runSource("print(2 + 3);", "--show-code");
        assertEquals("  0  PUSH 2\n  1  PUSH 3\n  2  ADD\n  3  PRINT\n5\n", result.out());
    }

    @Test
    void tokensOption() throws IOException {
        String expected = String.join("\n",
                "PRINT(\"print\") 1:1",
                "LEFT_PAREN(\"(\") 1:6",
                "INTEGER(\"1\") 1:7",
                "RIGHT_PAREN(\")\") 1:8",
                "SEMICOLON(\";\") 1:9",
                "EOF(\"\") 1:10") + "\n";
        assertEquals(expected, runSource("print(1);", "--tokens").out());
    }

    @Test
    void astOption() throws IOException {
        assertEquals("(print (+ 2 (* 3 4)))\n", runSource("print(2 + 3 * 4);", "--ast").out());
    }

    // ---------- Errors in the program ----------

    @Test
    void lexicalError() throws IOException {
        Result result = runSource("int x = 5 @ 3;");
        assertEquals(1, result.exitCode());
        assertEquals("", result.out());
        assertEquals("[Lexical Error] line 1, column 11: Unexpected character '@'\n", result.err());
    }

    @Test
    void syntaxError() throws IOException {
        Result result = runSource("int x = 5\nprint(x);");
        assertEquals(1, result.exitCode());
        assertEquals("[Syntax Error] line 1, column 10: "
                + "Expected ';' after the variable declaration, but found 'print'\n", result.err());
    }

    @Test
    void semanticError() throws IOException {
        Result result = runSource("int a = 1;\nprint(a + b);");
        assertEquals(1, result.exitCode());
        assertEquals("[Semantic Error] line 2, column 11: Variable 'b' is not declared\n", result.err());
    }

    @Test
    void duplicateDeclaration() throws IOException {
        Result result = runSource("int a = 1;\nint a = 2;");
        assertEquals(1, result.exitCode());
        assertEquals("[Semantic Error] line 2, column 5: Variable 'a' is already declared on line 1\n",
                result.err());
    }

    @Test
    void divisionByZero() throws IOException {
        Result result = runSource("print(10 / 0);");
        assertEquals(1, result.exitCode());
        assertEquals("", result.out());
        assertEquals("[Runtime Error] instruction 2 (DIV): Division by zero\n", result.err());
    }

    @Test
    void outputBeforeARuntimeErrorStaysPrinted() throws IOException {
        Result result = runSource("print(1);\nprint(1 / 0);");
        assertEquals(1, result.exitCode());
        assertEquals("1\n", result.out());
        assertEquals("[Runtime Error] instruction 4 (DIV): Division by zero\n", result.err());
    }

    @Test
    void aCompileErrorStopsEverythingBeforeTheProgramRuns() throws IOException {
        Result result = runSource("print(1);\nprint(y);");
        assertEquals(1, result.exitCode());
        assertEquals("", result.out());          // not even the first print ran
        assertEquals("[Semantic Error] line 2, column 7: Variable 'y' is not declared\n", result.err());
    }

    // ---------- Wrong usage ----------

    @Test
    void noArgumentsShowsUsage() {
        Result result = runCompiler();
        assertEquals(2, result.exitCode());
        assertTrue(result.err().startsWith("Usage:"));
    }

    @Test
    void wrongFileExtension() {
        Result result = runCompiler("program.txt");
        assertEquals(2, result.exitCode());
        assertTrue(result.err().contains(".mj extension"));
    }

    @Test
    void missingFile() {
        Result result = runCompiler("does-not-exist.mj");
        assertEquals(2, result.exitCode());
        assertTrue(result.err().contains("Cannot read file 'does-not-exist.mj'"));
    }

    @Test
    void unknownOption() throws IOException {
        Result result = runSource("print(1);", "--fast");
        assertEquals(2, result.exitCode());
        assertTrue(result.err().contains("Unknown option: --fast"));
    }

    // ---------- Speed (NFR-7) ----------

    @Test
    void aProgramOf1000LinesRunsInUnderOneSecond() {
        StringBuilder source = new StringBuilder();
        for (int i = 0; i < 500; i++) {
            source.append("int v").append(i).append(" = ").append(i).append(";\n");
            source.append("print(v").append(i).append(" * 2);\n");
        }
        Result result = assertTimeout(Duration.ofSeconds(1), () -> runSource(source.toString()));
        assertEquals(0, result.exitCode());
        assertEquals(500, result.out().lines().count());
        assertTrue(result.out().endsWith("998\n"));
    }
}