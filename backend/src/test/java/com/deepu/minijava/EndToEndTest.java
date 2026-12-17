package com.deepu.minijava;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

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
    void acceptsTheMinimumIntOnlyWithUnaryMinus() throws IOException {
        Result result = runSource("int min = -2147483648; print(min); print(min == - 02147483648);");
        assertEquals(0, result.exitCode(), result.err());
        assertEquals("-2147483648\ntrue\n", result.out());
        for (String expression : List.of("2147483648", "1 - 2147483648", "-2147483649")) {
            assertEquals(1, runSource("print(" + expression + ");").exitCode(), expression);
        }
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

    @Test
    void excessiveNestingProducesACompilerError() throws IOException {
        Result result = runSource("print(" + "(".repeat(10_000) + "1" + ")".repeat(10_000) + ");");
        assertEquals(1, result.exitCode());
        assertEquals("", result.out());
        assertTrue(result.err().contains("nested too deeply"));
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
    void invalidFilePathIsAUsageError() {
        Result result = runCompiler("invalid\0path.mj");
        assertEquals(2, result.exitCode());
        assertTrue(result.err().startsWith("Cannot read file"));
    }

    @Test
    void unknownOption() throws IOException {
        Result result = runSource("print(1);", "--fast");
        assertEquals(2, result.exitCode());
        assertTrue(result.err().contains("Unknown option: --fast"));
    }

    @ParameterizedTest
    @CsvSource({
            "conditions, '1 2 true'", "loops, '55 3 2 1'", "scopes, '3 11 1'",
            "nested, '1 11 111'", "logic, 'true false true'"
    })
    void v2ExamplesProduceTheSpecifiedOutput(String example, String expected) {
        Result result = runCompiler("examples/" + example + ".mj");
        assertEquals(0, result.exitCode());
        assertEquals(expected.replace(' ', '\n') + "\n", result.out());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "int x = true;|Semantic", "boolean b = 1;|Semantic", "int x = 5; x = x > 3;|Semantic",
            "if (1) { print(1); }|Semantic", "while (5) { }|Semantic", "print(true + 1);|Semantic",
            "print(1 < true);|Semantic", "print(1 == true);|Semantic", "{ int y = 1; } print(y);|Semantic",
            "int x = 1; { int x = 2; }|Semantic", "if (true) print(1);|Syntax", "if true { }|Syntax",
            "{ print(1);|Syntax", "}|Syntax", "print(!5);|Semantic", "print(1 & 2);|Lexical"
    })
    void v2InvalidProgramsStopBeforeExecution(String source, String stage) throws IOException {
        Result result = runSource(source);
        assertEquals(1, result.exitCode());
        assertEquals("", result.out());
        assertTrue(result.err().startsWith("[" + stage + " Error] line 1, column "), result.err());
    }

    @Test
    void shortCircuitSkipsOnlyTheUnneededOperands() throws IOException {
        Result result = runSource("""
                print(false && 1 / 0 == 0);
                print(true || 1 / 0 == 0);
                print(true && 1 / 0 == 0);
                """);
        assertEquals(1, result.exitCode());
        assertEquals("false\ntrue\n", result.out());
        assertTrue(result.err().contains("Division by zero"));
    }

    @Test
    void flagsShowV2TokensASTAndAbsoluteJumpTargets() {
        assertTrue(runCompiler("--tokens", "examples/conditions.mj").out().contains("BOOLEAN(\"boolean\")"));
        assertTrue(runCompiler("--ast", "examples/conditions.mj").out().contains("(var boolean passed (>= marks 40))"));
        assertTrue(runCompiler("--show-code", "examples/conditions.mj").out().contains("JUMP_IF_FALSE 11"));
        assertTrue(runCompiler("--show-code", "examples/loops.mj").out().contains("JUMP 4"));
    }

    @Test
    void maxStepsStopsAnInfiniteLoopAndKeepsPartialOutput() throws IOException {
        Result result = assertTimeoutPreemptively(Duration.ofSeconds(1),
                () -> runSource("print(7); while (true) {}", "--max-steps", "26"));
        assertEquals(1, result.exitCode());
        assertEquals("7\n", result.out());
        assertTrue(result.err().contains("Instruction limit of 26 exceeded (possible infinite loop)"));
    }

    @Test
    void invalidMaxStepsIsAUsageError() {
        for (String input : List.of("0", "-1", "1.5", "9223372036854775808", "bad")) {
            Result result = runCompiler("--max-steps", input, "examples/loops.mj");
            assertEquals(2, result.exitCode());
            assertTrue(result.err().contains("--max-steps requires a positive whole number."));
        }
        assertEquals(2, runCompiler("--max-steps").exitCode());
    }

    @Test
    void aLoopWith100000IterationsRunsInUnderOneSecond() throws IOException {
        Result result = assertTimeout(Duration.ofSeconds(1),
                () -> runSource("int i = 0; while (i < 100000) { i = i + 1; } print(i);"));
        assertEquals(0, result.exitCode());
        assertEquals("100000\n", result.out());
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
