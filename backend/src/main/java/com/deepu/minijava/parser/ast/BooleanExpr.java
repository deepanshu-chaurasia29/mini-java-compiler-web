package com.deepu.minijava.parser.ast;

public record BooleanExpr(boolean value, int line, int column) implements Expr {
}
