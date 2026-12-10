package com.deepu.minijava.parser.ast;

public record WhileStatement(Expr condition, BlockStatement body, int line, int column) implements Stmt {
}
