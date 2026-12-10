package com.deepu.minijava.lexer;

public enum TokenType {
  // Keywords
  INT, BOOLEAN, TRUE, FALSE, PRINT, IF, ELSE, WHILE,

  // Literals and reference var
  INTEGER,IDENTIFIER,

  // Operators
  PLUS, MINUS, STAR, SLASH, EQUAL,
  LESS, LESS_EQUAL, GREATER, GREATER_EQUAL, EQUAL_EQUAL, BANG_EQUAL,
  BANG, AND_AND, OR_OR,

  // Symbols
  LEFT_PAREN,RIGHT_PAREN,LEFT_BRACE,RIGHT_BRACE,SEMICOLON,

  // Special : marks the end of file
  EOF
}
