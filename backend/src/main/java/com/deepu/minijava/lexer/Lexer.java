package com.deepu.minijava.lexer;

import com.deepu.minijava.diagnostics.LexerException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Stage 1 of the compiler: reads the source text character by character
 * and turns it into a list of tokens.
 * Use one Lexer object for one source text and call scanTokens() only once.
 */
public class Lexer {

    private static final Map<String, TokenType> KEYWORDS = Map.of(
            "int", TokenType.INT,
            "boolean", TokenType.BOOLEAN,
            "true", TokenType.TRUE,
            "false", TokenType.FALSE,
            "print", TokenType.PRINT,
            "if", TokenType.IF,
            "else", TokenType.ELSE,
            "while", TokenType.WHILE
    );

    private final String source;
    private final List<Token> tokens = new ArrayList<>();

    private int start = 0;        // index where the current token started
    private int current = 0;      // index of the next character to read
    private int line = 1;         // line of the next character to read
    private int column = 1;       // column of the next character to read
    private int startLine = 1;    // line where the current token started
    private int startColumn = 1;  // column where the current token started

    public Lexer(String source) {
        this.source = source.replace("\r\n", "\n").replace('\r', '\n');
    }

    /** Reads the whole source text. The last token is always EOF. */
    public List<Token> scanTokens() {
        while (!isAtEnd()) {
            start = current;
            startLine = line;
            startColumn = column;
            scanToken();
        }
        tokens.add(new Token(TokenType.EOF, "", line, column));
        return tokens;
    }

    /** Reads one token (or skips whitespace and comments). */
    private void scanToken() {
        char c = advance();
        switch (c) {
            case ' ', '\t', '\n' -> { }   // whitespace: ignore it
            case '(' -> addToken(TokenType.LEFT_PAREN);
            case ')' -> addToken(TokenType.RIGHT_PAREN);
            case '{' -> addToken(TokenType.LEFT_BRACE);
            case '}' -> addToken(TokenType.RIGHT_BRACE);
            case ';' -> addToken(TokenType.SEMICOLON);
            case '+' -> addToken(TokenType.PLUS);
            case '-' -> addToken(TokenType.MINUS);
            case '*' -> addToken(TokenType.STAR);
            case '=' -> addToken(match('=') ? TokenType.EQUAL_EQUAL : TokenType.EQUAL);
            case '!' -> addToken(match('=') ? TokenType.BANG_EQUAL : TokenType.BANG);
            case '<' -> addToken(match('=') ? TokenType.LESS_EQUAL : TokenType.LESS);
            case '>' -> addToken(match('=') ? TokenType.GREATER_EQUAL : TokenType.GREATER);
            case '&' -> scanLogicalOperator('&', TokenType.AND_AND);
            case '|' -> scanLogicalOperator('|', TokenType.OR_OR);
            case '/' -> {
                if (match('/')) {
                    // A comment: skip everything until the end of the line.
                    while (!isAtEnd() && peek() != '\n') {
                        advance();
                    }
                } else {
                    addToken(TokenType.SLASH);
                }
            }
            default -> {
                if (isDigit(c)) {
                    number();
                } else if (isIdentifierStart(c)) {
                    identifier();
                } else {
                    // The editor indexes UTF-16 units, but the diagnostic should show the whole character.
                    int codePoint = source.codePointAt(start);
                    String unexpected = Character.isISOControl(codePoint)
                            || Character.getType(codePoint) == Character.SURROGATE
                            || Character.getType(codePoint) == Character.FORMAT
                            ? "U+%04X".formatted(codePoint)
                            : "'" + Character.toString(codePoint) + "'";
                    throw new LexerException("Unexpected character " + unexpected, startLine, startColumn);
                }
            }
        }
    }

    private void scanLogicalOperator(char symbol, TokenType type) {
        if (!match(symbol)) {
            throw new LexerException("Unexpected character '" + symbol + "' (did you mean '"
                    + symbol + symbol + "'?)", startLine, startColumn);
        }
        addToken(type);
    }

    /** Reads a whole integer literal such as 21. */
    private void number() {
        while (isDigit(peek())) {
            advance();
        }
        // A number must not touch letters or '_' (for example 12abc).
        if (isIdentifierStart(peek())) {
            while (isIdentifierPart(peek())) {
                advance();
            }
            throw new LexerException("Invalid number '" + source.substring(start, current) + "'", startLine, startColumn);
        }
        String text = source.substring(start, current);
        try {
            // Only a preceding minus can make the magnitude of Integer.MIN_VALUE valid.
            // The parser distinguishes unary minus from subtraction.
            boolean afterMinus = !tokens.isEmpty() && tokens.getLast().type() == TokenType.MINUS;
            Integer.parseInt(afterMinus ? "-" + text : text);
        } catch (NumberFormatException e) {
            throw new LexerException("Integer literal '" + text + "' is too large (maximum is "
                    + Integer.MAX_VALUE + ")", startLine, startColumn);
        }
        addToken(TokenType.INTEGER);
    }

    /** Reads a whole word. It is a keyword (like int) or an identifier (like age). */
    private void identifier() {
        while (isIdentifierPart(peek())) {
            advance();
        }
        String text = source.substring(start, current);
        addToken(KEYWORDS.getOrDefault(text, TokenType.IDENTIFIER));
    }

    private void addToken(TokenType type) {
        String lexeme = source.substring(start, current);
        tokens.add(new Token(type, lexeme, startLine, startColumn));
    }

    /** Moves forward by one character and keeps line and column up to date. */
    private char advance() {
        char c = source.charAt(current++);
        if (c == '\n') {
            line++;
            column = 1;
        } else {
            column++;
        }
        return c;
    }

    /** Looks at the next character without moving. Returns '\0' at the end. */
    private char peek() {
        return isAtEnd() ? '\0' : source.charAt(current);
    }

    /** Moves forward only if the next character is the expected one. */
    private boolean match(char expected) {
        if (isAtEnd() || source.charAt(current) != expected) {
            return false;
        }
        advance();
        return true;
    }

    private boolean isAtEnd() {
        return current >= source.length();
    }

    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private static boolean isIdentifierStart(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || c == '_';
    }

    private static boolean isIdentifierPart(char c) {
        return isIdentifierStart(c) || isDigit(c);
    }
}
