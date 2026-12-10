package com.deepu.minijava.parser.ast;

import java.util.List;

public record BlockStatement(List<Stmt> statements, int line, int column) implements Stmt {
    public BlockStatement {
        statements = List.copyOf(statements);
    }
}
