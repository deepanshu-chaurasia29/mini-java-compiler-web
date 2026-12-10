package com.deepu.minijava.parser.ast;

/** The operators that take two values, grouped by their type rules. */
public enum BinaryOperator {
    ADD("+", Kind.ARITHMETIC), SUBTRACT("-", Kind.ARITHMETIC),
    MULTIPLY("*", Kind.ARITHMETIC), DIVIDE("/", Kind.ARITHMETIC),
    LESS("<", Kind.COMPARISON), LESS_EQUAL("<=", Kind.COMPARISON),
    GREATER(">", Kind.COMPARISON), GREATER_EQUAL(">=", Kind.COMPARISON),
    EQUAL("==", Kind.EQUALITY), NOT_EQUAL("!=", Kind.EQUALITY),
    AND("&&", Kind.LOGICAL), OR("||", Kind.LOGICAL);

    public enum Kind { ARITHMETIC, COMPARISON, EQUALITY, LOGICAL }

    private final String symbol;
    private final Kind kind;

    BinaryOperator(String symbol, Kind kind) {
        this.symbol = symbol;
        this.kind = kind;
    }

    public String symbol() {
        return symbol;
    }

    public Kind kind() {
        return kind;
    }
}
