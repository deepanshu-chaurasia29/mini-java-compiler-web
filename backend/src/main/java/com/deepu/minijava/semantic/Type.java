package com.deepu.minijava.semantic;

/** The types of MiniJava. */
public enum Type {
    INT("int"), BOOLEAN("boolean");

    private final String displayName;

    Type(String displayName) {
        this.displayName = displayName;
    }

    /** The name used in error messages, for example int. */
    public String displayName() {
        return displayName;
    }

    public static Type fromName(String name) {
        return switch (name) {
            case "int" -> INT;
            case "boolean" -> BOOLEAN;
            default -> throw new IllegalArgumentException("Unknown MiniJava type: " + name);
        };
    }
}
