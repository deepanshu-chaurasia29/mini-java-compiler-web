package com.deepu.minijava.parser.ast;

/** Line and column are the position of the variable name. */
public record VariableDeclaration(String typeName, String name, Expr initializer, int line, int column)
        implements Stmt {
    public VariableDeclaration(String name, Expr initializer, int line, int column) {
        this("int", name, initializer, line, column);
    }
}
