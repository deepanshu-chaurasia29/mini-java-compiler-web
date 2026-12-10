package com.deepu.minijava.parser.ast;

public record IfStatement(Expr condition, BlockStatement thenBranch, Stmt elseBranch, int line, int column)
        implements Stmt {
    public IfStatement {
        if (elseBranch != null && !(elseBranch instanceof BlockStatement || elseBranch instanceof IfStatement)) {
            throw new IllegalArgumentException("An else branch must be a block or an if statement");
        }
    }
}
