package com.deepu.minijava.semantic;

import com.deepu.minijava.diagnostics.SemanticException;
import com.deepu.minijava.parser.ast.*;

/**
 * Stage 3 of the compiler: checks that a program makes sense.
 * It stops at the first error. Use one analyzer object for one program.
 */
public class SemanticAnalyzer {

    private final SymbolTable symbols = new SymbolTable();

    /** Throws a SemanticException if the program is not valid. Returns normally if it is valid. */
    public void analyze(Program program) {
        for (Stmt statement : program.statements()) {
            checkStatement(statement);
        }
    }

    private void checkStatement(Stmt statement) {
        switch (statement) {
            case VariableDeclaration d -> {
                Type valueType = typeOf(d.initializer());
                Type declaredType = Type.fromName(d.typeName());
                checkAssignable(declaredType, valueType, d.line(), d.column());
                symbols.declare(d.name(), declaredType, d.line(), d.column());
            }
            case AssignStatement a -> {
                Symbol target = lookupOrFail(a.name(), a.line(), a.column());
                Type valueType = typeOf(a.value());
                checkAssignable(target.type(), valueType, a.line(), a.column());
            }
            case PrintStatement p -> typeOf(p.expression());
            case ExpressionStatement e -> typeOf(e.expression());
            case BlockStatement b -> {
                symbols.enterScope();
                try {
                    for (Stmt child : b.statements()) {
                        checkStatement(child);
                    }
                } finally {
                    symbols.exitScope();
                }
            }
            case IfStatement i -> {
                requireBoolean(i.condition(), "if");
                checkStatement(i.thenBranch());
                if (i.elseBranch() != null) {
                    checkStatement(i.elseBranch());
                }
            }
            case WhileStatement w -> {
                requireBoolean(w.condition(), "while");
                checkStatement(w.body());
            }
        }
    }

    /** Checks an expression and returns its type. */
    private Type typeOf(Expr expression) {
        return switch (expression) {
            case NumberExpr n -> Type.INT;
            case BooleanExpr b -> Type.BOOLEAN;
            case VariableExpr v -> lookupOrFail(v.name(), v.line(), v.column()).type();
            case BinaryExpr b -> typeOfBinary(b);
            case UnaryExpr u -> {
                Type operand = typeOf(u.operand());
                Type required = switch (u.operator()) {
                    case NEGATE -> Type.INT;
                    case NOT -> Type.BOOLEAN;
                };
                if (operand != required) {
                    String description = required == Type.INT ? "an int" : "a boolean";
                    throw new SemanticException("Operator '" + u.operator().symbol() + "' needs "
                            + description + " value, but got " + operand.displayName(), u.line(), u.column());
                }
                yield required;
            }
        };
    }

    private Type typeOfBinary(BinaryExpr binary) {
        Type left = typeOf(binary.left());
        Type right = typeOf(binary.right());
        BinaryOperator.Kind kind = binary.operator().kind();
        String expected = switch (kind) {
            case ARITHMETIC, COMPARISON -> left == Type.INT && right == Type.INT ? null : "two int values";
            case EQUALITY -> left == right ? null : "two values of the same type";
            case LOGICAL -> left == Type.BOOLEAN && right == Type.BOOLEAN ? null : "two boolean values";
        };
        if (expected != null) {
            throw new SemanticException("Operator '" + binary.operator().symbol() + "' needs " + expected
                    + ", but got " + left.displayName() + " and " + right.displayName(),
                    binary.line(), binary.column());
        }
        return kind == BinaryOperator.Kind.ARITHMETIC ? Type.INT : Type.BOOLEAN;
    }

    private void requireBoolean(Expr condition, String keyword) {
        Type type = typeOf(condition);
        if (type != Type.BOOLEAN) {
            throw new SemanticException("The condition of '" + keyword + "' must be boolean, but got "
                    + type.displayName(), condition.line(), condition.column());
        }
    }

    private Symbol lookupOrFail(String name, int line, int column) {
        return symbols.lookup(name).orElseThrow(
                () -> new SemanticException("Variable '" + name + "' is not declared", line, column));
    }

    private void checkAssignable(Type target, Type value, int line, int column) {
        if (target != value) {
            throw new SemanticException("Cannot assign a value of type " + value.displayName()
                    + " to a variable of type " + target.displayName(), line, column);
        }
    }
}
