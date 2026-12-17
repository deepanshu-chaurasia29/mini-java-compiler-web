package com.deepu.minijava.web.service;

import com.deepu.minijava.web.dto.CompileResponse;
import com.deepu.minijava.web.dto.PipelineStage;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CompilerServiceTest {

    private final CompilerService compilerService = new CompilerService();

    @Test
    void executesValidMiniJavaProgramAndReturnsPipelineDetails() {
        CompileResponse response = compilerService.compile(
                "int age = 21; print(age); print(10 + 20 * 3);");

        assertTrue(response.success());
        assertEquals("21" + System.lineSeparator() + "70" + System.lineSeparator(), response.output());
        assertNull(response.error());
        assertTrue(response.instructionCount() > 0);
        assertEquals(List.of(
                "Lexical Analysis", "Syntax Analysis", "Semantic Analysis",
                "Code Generation", "MiniVM Execution"),
                response.pipeline().stream().map(PipelineStage::name).toList());
        assertTrue(response.pipeline().stream().allMatch(stage -> stage.status().equals("completed")));
        assertTrue(response.pipeline().get(0).content().contains("INT"));
        assertTrue(response.pipeline().get(1).content().contains("Abstract Syntax Tree"));
        assertTrue(response.pipeline().get(2).content().contains("Declared int variables: age"));
        assertTrue(response.pipeline().get(3).content().contains("PUSH 21"));
        assertTrue(response.pipeline().get(3).content().contains("PRINT"));
    }

    @Test
    void returnsLexicalErrorAndMarksRemainingStagesSkipped() {
        CompileResponse response = compilerService.compile("int value = @;");

        assertFalse(response.success());
        assertTrue(response.error().contains("Lexical Error"));
        assertEquals("failed", response.pipeline().get(0).status());
        assertEquals("skipped", response.pipeline().get(1).status());
        assertEquals("skipped", response.pipeline().get(3).status());
    }

    @Test
    void returnsSyntaxErrorForMissingSemicolon() {
        CompileResponse response = compilerService.compile("int value = 5");

        assertFalse(response.success());
        assertTrue(response.error().contains("Syntax Error"));
        assertTrue(response.error().contains("Expected ';'"));
        assertEquals("completed", response.pipeline().get(0).status());
        assertEquals("failed", response.pipeline().get(1).status());
    }

    @Test
    void returnsSemanticErrorForUndeclaredVariable() {
        CompileResponse response = compilerService.compile("print(total);");

        assertFalse(response.success());
        assertTrue(response.error().contains("Semantic Error"));
        assertTrue(response.error().contains("'total' is not declared"));
        assertEquals("failed", response.pipeline().get(2).status());
        assertEquals("skipped", response.pipeline().get(3).status());
    }

    @Test
    void returnsRuntimeErrorAfterSuccessfulCodeGeneration() {
        CompileResponse response = compilerService.compile("print(7); print(12 / 0);");

        assertFalse(response.success());
        assertEquals("7" + System.lineSeparator(), response.output());
        assertTrue(response.error().contains("Division by zero"));
        assertEquals("completed", response.pipeline().get(3).status());
        assertEquals("failed", response.pipeline().get(4).status());
    }

    @Test
    void ignoresTheByteOrderMarkBeforeCheckingForEmptySource() {
        assertFalse(compilerService.compile("\uFEFF \r\n").success());
        assertEquals("42" + System.lineSeparator(), compilerService.compile("\uFEFFprint(42);").output());
    }

    @Test
    void rejectsEmptyInput() {
        CompileResponse response = compilerService.compile("  \n  ");

        assertFalse(response.success());
        assertEquals("Please enter MiniJava source code.", response.error());
    }
}
