package com.deepu.minijava.parser.ast;

/** The operators that take one value. */
public enum UnaryOperator {
    NEGATE("-"), NOT("!");

    private final String symbol;

    UnaryOperator(String symbol) {
        this.symbol = symbol;
    }

    public String symbol() {
        return symbol;
    }
}
