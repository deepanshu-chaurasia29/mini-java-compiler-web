package com.deepu.minijava.web.service;

import com.deepu.minijava.codegen.CodeGenerator;
import com.deepu.minijava.codegen.Instruction;
import com.deepu.minijava.diagnostics.CompileException;
import com.deepu.minijava.diagnostics.VmException;
import com.deepu.minijava.lexer.Lexer;
import com.deepu.minijava.lexer.Token;
import com.deepu.minijava.parser.Parser;
import com.deepu.minijava.parser.ast.AstPrinter;
import com.deepu.minijava.parser.ast.Program;
import com.deepu.minijava.parser.ast.Stmt;
import com.deepu.minijava.parser.ast.VariableDeclaration;
import com.deepu.minijava.semantic.SemanticAnalyzer;
import com.deepu.minijava.vm.MiniVM;
import com.deepu.minijava.web.dto.CompileResponse;
import com.deepu.minijava.web.dto.PipelineStage;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
public class CompilerService {

    public static final int MAX_SOURCE_LENGTH = 50_000;
    private static final int MAX_DISPLAYED_TOKENS = 300;
    private static final int MAX_OUTPUT_LINES = 10_000;
    private static final List<String> STAGES = List.of(
            "Lexical Analysis", "Syntax Analysis", "Semantic Analysis", "Code Generation", "MiniVM Execution");

    /**
     * Executes the existing MiniJava compiler pipeline. A fresh set of compiler
     * objects and output buffer is created for every request, so requests do not
     * share VM memory, variables, stack values, or program output.
     */
    public CompileResponse compile(String sourceCode) {
        return compile(sourceCode, MiniVM.DEFAULT_MAX_STEPS);
    }

    public CompileResponse compile(String sourceCode, long maxSteps) {
        return compile(sourceCode, maxSteps, Duration.ZERO);
    }

    public CompileResponse compile(String sourceCode, long maxSteps, Duration vmTimeout) {
        long startedAt = System.nanoTime();
        List<PipelineStage> pipeline = new ArrayList<>();

        if (sourceCode != null && sourceCode.length() > MAX_SOURCE_LENGTH) {
            return CompileResponse.failure(
                    "Source code is too large. The maximum size is " + MAX_SOURCE_LENGTH + " characters.",
                    elapsedMillis(startedAt));
        }

        if (sourceCode != null && sourceCode.startsWith("\uFEFF")) {
            sourceCode = sourceCode.substring(1);
        }
        if (sourceCode == null || sourceCode.isBlank()) {
            return CompileResponse.failure("Please enter MiniJava source code.", elapsedMillis(startedAt));
        }

        ByteArrayOutputStream outputBuffer = new ByteArrayOutputStream();
        List<Instruction> instructions = List.of();

        try {
            // Stage 1: lexical analysis
            List<Token> tokens = new Lexer(sourceCode).scanTokens();
            pipeline.add(completed(
                    "Lexical Analysis",
                    "The lexer scans source characters and groups them into meaningful tokens.",
                    formatTokens(tokens)));

            // Stage 2: syntax analysis
            Program program = new Parser(tokens).parse();
            String ast = AstPrinter.print(program);
            if (ast.isBlank()) {
                ast = "(empty program)";
            }
            pipeline.add(completed(
                    "Syntax Analysis",
                    "The parser checks the grammar and builds an Abstract Syntax Tree (AST).",
                    "Abstract Syntax Tree:\n" + ast));

            // Stage 3: semantic analysis
            new SemanticAnalyzer().analyze(program);
            pipeline.add(completed(
                    "Semantic Analysis",
                    "The semantic analyzer checks declarations, types, and variable visibility in each block.",
                    formatSemanticSummary(program)));

            // Stage 4: code generation
            instructions = new CodeGenerator().generate(program);
            pipeline.add(completed(
                    "Code Generation",
                    "The code generator converts the validated AST into stack-based MiniVM instructions.",
                    formatInstructions(instructions)));

            // Stage 5: execute generated instructions
            try (PrintStream outputStream = new PrintStream(
                    outputBuffer, true, StandardCharsets.UTF_8)) {
                new MiniVM(instructions, outputStream, maxSteps, MAX_OUTPUT_LINES).run(vmTimeout);
            }

            String output = outputBuffer.toString(StandardCharsets.UTF_8);
            pipeline.add(completed(
                    "MiniVM Execution",
                    "The virtual machine executes the generated instructions and collects print output.",
                    output.isBlank() ? "Execution completed. The program did not print anything." : "Program output:\n" + output));

            return CompileResponse.success(output, elapsedMillis(startedAt), instructions.size(), pipeline);

        } catch (CompileException exception) {
            addCompilationFailure(pipeline, exception.format());
            return CompileResponse.failure(exception.format(), elapsedMillis(startedAt), pipeline);
        } catch (StackOverflowError error) {
            String message = STAGES.get(pipeline.size()) + " could not finish because the program is nested too deeply.";
            addCompilationFailure(pipeline, message);
            return CompileResponse.failure(message, elapsedMillis(startedAt), pipeline);
        } catch (VmException exception) {
            String partialOutput = outputBuffer.toString(StandardCharsets.UTF_8);
            pipeline.add(new PipelineStage(
                    "MiniVM Execution",
                    "failed",
                    "The virtual machine stopped because an instruction caused a runtime error.",
                    exception.format()));
            return CompileResponse.failure(
                    partialOutput,
                    exception.format(),
                    elapsedMillis(startedAt),
                    instructions.size(),
                    pipeline);
        }
    }

    private static PipelineStage completed(String name, String description, String content) {
        return new PipelineStage(name, "completed", description, content);
    }

    private static void addCompilationFailure(List<PipelineStage> pipeline, String message) {
        pipeline.add(new PipelineStage(
                STAGES.get(pipeline.size()),
                "failed",
                "The compiler found an issue at this stage and stopped compilation.",
                message));
        for (int index = pipeline.size(); index < STAGES.size(); index++) {
            pipeline.add(new PipelineStage(
                    STAGES.get(index),
                    "skipped",
                    "An earlier compiler stage failed.",
                    ""));
        }
    }

    private static String formatTokens(List<Token> tokens) {
        StringBuilder result = new StringBuilder();
        int visibleCount = Math.min(tokens.size(), MAX_DISPLAYED_TOKENS);
        for (int index = 0; index < visibleCount; index++) {
            Token token = tokens.get(index);
            result.append(String.format(
                    "%03d  %-14s  %-18s  line %d, column %d%n",
                    index + 1,
                    token.type(),
                    quote(token.lexeme()),
                    token.line(),
                    token.column()));
        }
        if (tokens.size() > visibleCount) {
            result.append("... ")
                    .append(tokens.size() - visibleCount)
                    .append(" more tokens hidden to keep this view readable.")
                    .append(System.lineSeparator());
        }
        result.append("Total tokens: ").append(tokens.size());
        return result.toString();
    }

    private static String quote(String text) {
        return "\"" + text.replace("\\", "\\\\")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t")
                .replace("\"", "\\\"") + "\"";
    }

    private static String formatSemanticSummary(Program program) {
        List<VariableDeclaration> declarations = program.statements().stream()
                .filter(VariableDeclaration.class::isInstance)
                .map(VariableDeclaration.class::cast)
                .toList();

        return "Semantic checks passed.\n\nTop-level declarations\n"
                + formatDeclarations(declarations, "int") + "\n"
                + formatDeclarations(declarations, "boolean") + "\n\n"
                + "Variable references respect block scope. Assignments match their declared types. "
                + "Conditions evaluate to boolean values.";
    }

    private static String formatDeclarations(List<VariableDeclaration> declarations, String type) {
        String names = declarations.stream()
                .filter(declaration -> declaration.typeName().equals(type))
                .map(VariableDeclaration::name)
                .collect(Collectors.joining(", "));
        return "Declared " + type + " variables: " + (names.isEmpty() ? "none" : names);
    }

    private static String formatInstructions(List<Instruction> instructions) {
        if (instructions.isEmpty()) {
            return "No instructions were generated.";
        }
        return IntStream.range(0, instructions.size())
                .mapToObj(index -> String.format("%03d  %s", index, instructions.get(index)))
                .collect(Collectors.joining(System.lineSeparator()));
    }

    private long elapsedMillis(long startedAt) {
        return (System.nanoTime() - startedAt) / 1_000_000;
    }
}
