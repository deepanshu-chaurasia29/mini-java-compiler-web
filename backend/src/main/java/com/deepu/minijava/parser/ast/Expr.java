package com.deepu.minijava.parser.ast;

/** An expression: something that has a value, like 2 + 3. */
public sealed interface Expr permits NumberExpr, BooleanExpr, VariableExpr, BinaryExpr, UnaryExpr {
    int line();
    int column();
}
