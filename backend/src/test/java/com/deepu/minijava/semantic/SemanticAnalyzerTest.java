package com.deepu.minijava.semantic;

import com.deepu.minijava.diagnostics.SemanticException;
import com.deepu.minijava.lexer.Lexer;
import com.deepu.minijava.parser.Parser;
import com.deepu.minijava.parser.ast.Program;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SemanticAnalyzerTest {

    private void analyze(String source) {
        Program program = new Parser(new Lexer(source).scanTokens()).parse();
        new SemanticAnalyzer().analyze(program);
    }

    private void assertSemanticError(String source, String message, int line, int column) {
        SemanticException e = assertThrows(SemanticException.class, () -> analyze(source));
        assertEquals(message, e.getMessage());
        assertEquals(line, e.getLine());
        assertEquals(column, e.getColumn());
    }

    // ---------- Valid programs ----------

    @Test
    void validProgramPasses() {
        assertDoesNotThrow(() -> analyze(
                "int age = 21;\nint marks = 85;\nprint(age);\nprint(marks);\nprint(10 + 20 * 3);"));
    }

    @Test
    void booleansAndScopedDeclarationsCanBeUsedInControlFlow() {
        assertDoesNotThrow(() -> analyze("""
                boolean go = 1 <= 2;
                while (go) {
                    int value = 1;
                    if (value != 0 && !false) { go = false; }
                    else if (go == true) { print(go || false); }
                    else { print(value + 3); }
                }
                { boolean value = false; print(value); }
                """));
    }

    @Test
    void statementAndAssignmentTypesAreChecked() {
        assertSemanticError("int x = true;", "Cannot assign a value of type boolean to a variable of type int", 1, 5);
        assertSemanticError("boolean b = 1;", "Cannot assign a value of type int to a variable of type boolean", 1, 9);
        assertSemanticError("int x = 5; x = x > 3;",
                "Cannot assign a value of type boolean to a variable of type int", 1, 12);
        assertSemanticError("if (1) { print(1); }", "The condition of 'if' must be boolean, but got int", 1, 5);
        assertSemanticError("while (5) { }", "The condition of 'while' must be boolean, but got int", 1, 8);
    }

    @Test
    void operatorsEnforceTheTypesOfTheirOperands() {
        assertSemanticError("print(true + 1);", "Operator '+' needs two int values, but got boolean and int", 1, 12);
        assertSemanticError("print(1 < true);", "Operator '<' needs two int values, but got int and boolean", 1, 9);
        assertSemanticError("print(1 == true);", "Operator '==' needs two values of the same type, but got int and boolean", 1, 9);
        assertSemanticError("print(1 < 2 < 3);", "Operator '<' needs two int values, but got boolean and int", 1, 13);
        assertSemanticError("print(!5);", "Operator '!' needs a boolean value, but got int", 1, 7);
        assertSemanticError("print(-true);", "Operator '-' needs an int value, but got boolean", 1, 7);
        assertSemanticError("print(true && 1);", "Operator '&&' needs two boolean values, but got boolean and int", 1, 12);
        assertSemanticError("print(false || 1);", "Operator '||' needs two boolean values, but got boolean and int", 1, 13);
        assertSemanticError("print(true || missing);", "Variable 'missing' is not declared", 1, 15);
    }

    @Test
    void variablesLeaveScopeAndCannotShadowVisibleNames() {
        assertSemanticError("{ int y = 1; } print(y);", "Variable 'y' is not declared", 1, 22);
        assertSemanticError("int x = 1; { int x = 2; }", "Variable 'x' is already declared on line 1", 1, 18);
        assertSemanticError("{ boolean active = active; }", "Variable 'active' is not declared", 1, 20);
    }

    @Test
    void assignmentToDeclaredVariable() {
        assertDoesNotThrow(() -> analyze("int x = 1;\nx = x + 2;"));
    }

    @Test
    void variableUsedInLaterStatement() {
        assertDoesNotThrow(() -> analyze("int a = 1;\nint b = a * 2;\nprint(b);"));
    }

    @Test
    void emptyProgram() {
        assertDoesNotThrow(() -> analyze(""));
    }

    @Test
    void divisionByZeroIsNotACompileError() {
        // It is a runtime error. MiniVM finds it in Sprint 4.
        assertDoesNotThrow(() -> analyze("print(1 / 0);"));
    }

    // ---------- Semantic errors ----------

    @Test
    void undeclaredVariableInPrint() {
        assertSemanticError("print(y);", "Variable 'y' is not declared", 1, 7);
    }

    @Test
    void undeclaredVariableInExpression() {
        assertSemanticError("int a = 1;\nprint(a + b);", "Variable 'b' is not declared", 2, 11);
    }

    @Test
    void variableIsNotVisibleInItsOwnInitializer() {
        assertSemanticError("int x = x + 1;", "Variable 'x' is not declared", 1, 9);
    }

    @Test
    void duplicateDeclaration() {
        assertSemanticError("int a = 1;\nint a = 2;", "Variable 'a' is already declared on line 1", 2, 5);
    }

    @Test
    void assignmentToUndeclaredVariable() {
        assertSemanticError("x = 5;", "Variable 'x' is not declared", 1, 1);
    }

    @Test
    void assignedValueIsChecked() {
        assertSemanticError("int a = 1;\na = b;", "Variable 'b' is not declared", 2, 5);
    }

    @Test
    void undeclaredVariableInUnaryExpression() {
        assertSemanticError("print(-y);", "Variable 'y' is not declared", 1, 8);
    }

    @Test
    void expressionStatementIsChecked() {
        assertSemanticError("y + 1;", "Variable 'y' is not declared", 1, 1);
    }

    @Test
    void stopsAtTheFirstError() {
        assertSemanticError("print(a);\nprint(b);", "Variable 'a' is not declared", 1, 7);
    }
}
