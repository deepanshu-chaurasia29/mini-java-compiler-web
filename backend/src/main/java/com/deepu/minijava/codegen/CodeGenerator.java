package com.deepu.minijava.codegen;

import com.deepu.minijava.codegen.Instruction.*;
import com.deepu.minijava.parser.ast.*;
import com.deepu.minijava.semantic.Type;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Stage 4 of the compiler: turns a checked AST into a list of MiniVM instructions.
 * It expects a program that the SemanticAnalyzer has already accepted.
 */
public class CodeGenerator {

    private final List<Instruction> code = new ArrayList<>();
    // A declaration appears before use, and a visible name cannot be shadowed.
    private final Map<String, Type> variableTypes = new HashMap<>();

    public List<Instruction> generate(Program program) {
        code.clear();
        variableTypes.clear();
        for (Stmt statement : program.statements()) {
            generateStatement(statement);
        }
        return List.copyOf(code);
    }

    private void generateStatement(Stmt statement) {
        switch (statement) {
            case VariableDeclaration d -> {
                generateExpression(d.initializer());
                variableTypes.put(d.name(), Type.fromName(d.typeName()));
                code.add(new Store(d.name()));
            }
            case AssignStatement a -> {
                generateExpression(a.value());
                code.add(new Store(a.name()));
            }
            case PrintStatement p -> {
                generateExpression(p.expression());
                code.add(typeOf(p.expression()) == Type.BOOLEAN ? new PrintBool() : new Print());
            }
            case ExpressionStatement e -> {
                generateExpression(e.expression());
                code.add(new Pop());   // the value is not used, so throw it away
            }
            case BlockStatement b -> b.statements().forEach(this::generateStatement);
            case IfStatement i -> generateIf(i);
            case WhileStatement w -> generateWhile(w);
        }
    }

    private void generateIf(IfStatement statement) {
        generateExpression(statement.condition());
        int branch = code.size();
        code.add(new JumpIfFalse(0));
        generateStatement(statement.thenBranch());

        if (statement.elseBranch() == null) {
            code.set(branch, new JumpIfFalse(code.size()));
            return;
        }

        int skipElse = code.size();
        code.add(new Jump(0));
        code.set(branch, new JumpIfFalse(code.size()));
        generateStatement(statement.elseBranch());
        code.set(skipElse, new Jump(code.size()));
    }

    private void generateWhile(WhileStatement statement) {
        int start = code.size();
        generateExpression(statement.condition());
        int exit = code.size();
        code.add(new JumpIfFalse(0));
        generateStatement(statement.body());
        code.add(new Jump(start));
        code.set(exit, new JumpIfFalse(code.size()));
    }

    private void generateExpression(Expr expression) {
        switch (expression) {
            case NumberExpr n -> code.add(new Push(n.value()));
            case BooleanExpr b -> code.add(new Push(b.value() ? 1 : 0));
            case VariableExpr v -> code.add(new Load(v.name()));
            case BinaryExpr b -> generateBinary(b);
            case UnaryExpr u -> {
                generateExpression(u.operand());
                code.add(unaryInstruction(u.operator()));
            }
        }
    }

    private void generateBinary(BinaryExpr expression) {
        generateExpression(expression.left());
        BinaryOperator operator = expression.operator();
        switch (operator) {
            case AND -> {
                int leftIsFalse = code.size();
                code.add(new JumpIfFalse(0));
                generateExpression(expression.right());
                int exit = code.size();
                code.add(new Jump(0));
                code.set(leftIsFalse, new JumpIfFalse(code.size()));
                code.add(new Push(0));
                code.set(exit, new Jump(code.size()));
            }
            case OR -> {
                int leftIsFalse = code.size();
                code.add(new JumpIfFalse(0));
                code.add(new Push(1));
                int exit = code.size();
                code.add(new Jump(0));
                code.set(leftIsFalse, new JumpIfFalse(code.size()));
                generateExpression(expression.right());
                code.set(exit, new Jump(code.size()));
            }
            default -> {
                generateExpression(expression.right());
                code.add(binaryInstruction(operator));
            }
        }
    }

    private Type typeOf(Expr expression) {
        return switch (expression) {
            case NumberExpr n -> Type.INT;
            case BooleanExpr b -> Type.BOOLEAN;
            case VariableExpr v -> variableTypes.get(v.name());
            case BinaryExpr b -> b.operator().kind() == BinaryOperator.Kind.ARITHMETIC ? Type.INT : Type.BOOLEAN;
            case UnaryExpr u -> switch (u.operator()) {
                case NEGATE -> Type.INT;
                case NOT -> Type.BOOLEAN;
            };
        };
    }

    private static Instruction binaryInstruction(BinaryOperator operator) {
        return switch (operator) {
            case ADD -> new Add();
            case SUBTRACT -> new Sub();
            case MULTIPLY -> new Mul();
            case DIVIDE -> new Div();
            case LESS -> new Lt();
            case LESS_EQUAL -> new Le();
            case GREATER -> new Gt();
            case GREATER_EQUAL -> new Ge();
            case EQUAL -> new Eq();
            case NOT_EQUAL -> new Ne();
            case AND, OR -> throw new IllegalArgumentException("Logical operators use jumps");
        };
    }

    private static Instruction unaryInstruction(UnaryOperator operator) {
        return switch (operator) {
            case NEGATE -> new Neg();
            case NOT -> new Not();
        };
    }
}
