package com.deepu.minijava.parser;

import com.deepu.minijava.diagnostics.ParseException;
import com.deepu.minijava.lexer.Token;
import com.deepu.minijava.lexer.TokenType;
import com.deepu.minijava.parser.ast.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static com.deepu.minijava.lexer.TokenType.*;

/**
 * Stage 2 of the compiler: turns a list of tokens into an AST.
 * It is a hand-written recursive-descent parser: one method for each grammar rule.
 * The token list must end with an EOF token (the Lexer always adds it).
 * The parser stops at the first error.
 */
public class Parser {

  private static final Map<TokenType, BinaryOperator> OR = Map.of(OR_OR, BinaryOperator.OR);
  private static final Map<TokenType, BinaryOperator> AND = Map.of(AND_AND, BinaryOperator.AND);
  private static final Map<TokenType, BinaryOperator> EQUALITY = Map.of(
      EQUAL_EQUAL, BinaryOperator.EQUAL, BANG_EQUAL, BinaryOperator.NOT_EQUAL);
  private static final Map<TokenType, BinaryOperator> COMPARISON = Map.of(
      LESS, BinaryOperator.LESS, LESS_EQUAL, BinaryOperator.LESS_EQUAL,
      GREATER, BinaryOperator.GREATER, GREATER_EQUAL, BinaryOperator.GREATER_EQUAL);
  private static final Map<TokenType, BinaryOperator> ADDITIVE = Map.of(
      PLUS, BinaryOperator.ADD, MINUS, BinaryOperator.SUBTRACT);
  private static final Map<TokenType, BinaryOperator> MULTIPLICATIVE = Map.of(
      STAR, BinaryOperator.MULTIPLY, SLASH, BinaryOperator.DIVIDE);

  private final List<Token> tokens;
  private int current = 0;   // index of the token we are looking at

  public Parser(List<Token> tokens) {
    this.tokens = tokens;
  }

  /** program = { statement } EOF ; */
  public Program parse() {
    List<Stmt> statements = new ArrayList<>();
    while (!isAtEnd()) {
      statements.add(statement());
    }
    return new Program(statements);
  }

  // ---------- Statements ----------

  private Stmt statement() {
    return switch (peek().type()) {
      case INT, BOOLEAN -> varDeclaration();
      case PRINT -> printStatement();
      case IF -> ifStatement();
      case WHILE -> whileStatement();
      case LEFT_BRACE -> block("Expected '{' to open a block");
      case IDENTIFIER -> checkNext(EQUAL) ? assignmentStatement() : expressionStatement();
      case ELSE, RIGHT_BRACE -> throw errorAtCurrent("Expected a statement");
      default -> expressionStatement();
    };
  }

  /** varDecl = ( "int" | "boolean" ) IDENTIFIER "=" expression ";" ; */
  private Stmt varDeclaration() {
    String typeName = advance().lexeme();
    Token name = consume(IDENTIFIER, "Expected a variable name after '" + typeName + "'");
    consume(EQUAL, "Expected '=' after the variable name");
    Expr initializer = expression();
    consume(SEMICOLON, "Expected ';' after the variable declaration");
    return new VariableDeclaration(typeName, name.lexeme(), initializer, name.line(), name.column());
  }

  /** assignStmt = IDENTIFIER "=" expression ";" ; */
  private Stmt assignmentStatement() {
    Token name = advance();   // the variable name
    advance();                // the = sign
    Expr value = expression();
    consume(SEMICOLON, "Expected ';' after the assignment");
    return new AssignStatement(name.lexeme(), value, name.line(), name.column());
  }

  /** printStmt = "print" "(" expression ")" ";" ; */
  private Stmt printStatement() {
    Token keyword = advance();   // the word print
    consume(LEFT_PAREN, "Expected '(' after 'print'");
    Expr value = expression();
    consume(RIGHT_PAREN, "Expected ')' after the value to print");
    consume(SEMICOLON, "Expected ';' after the print statement");
    return new PrintStatement(value, keyword.line(), keyword.column());
  }

  private BlockStatement block(String expected) {
    Token open = consume(LEFT_BRACE, expected);
    List<Stmt> statements = new ArrayList<>();
    while (!check(RIGHT_BRACE) && !isAtEnd()) {
      statements.add(statement());
    }
    consume(RIGHT_BRACE, "Expected '}' to close the block opened on line " + open.line());
    return new BlockStatement(statements, open.line(), open.column());
  }

  private IfStatement ifStatement() {
    Token keyword = advance();
    Expr condition = condition(keyword);
    BlockStatement thenBranch = block("Expected '{' after the condition of the if statement");
    Stmt elseBranch = null;
    if (match(ELSE)) {
      elseBranch = check(IF) ? ifStatement() : block("Expected '{' or 'if' after 'else'");
    }
    return new IfStatement(condition, thenBranch, elseBranch, keyword.line(), keyword.column());
  }

  private WhileStatement whileStatement() {
    Token keyword = advance();
    Expr condition = condition(keyword);
    BlockStatement body = block("Expected '{' after the condition of the while statement");
    return new WhileStatement(condition, body, keyword.line(), keyword.column());
  }

  private Expr condition(Token keyword) {
    consume(LEFT_PAREN, "Expected '(' after '" + keyword.lexeme() + "'");
    Expr condition = expression();
    consume(RIGHT_PAREN, "Expected ')' after the condition");
    return condition;
  }

  /** exprStmt = expression ";" ; */
  private Stmt expressionStatement() {
    Token first = peek();
    Expr expression = expression();
    consume(SEMICOLON, "Expected ';' after the expression");
    return new ExpressionStatement(expression, first.line(), first.column());
  }

  // ---------- Expressions (from the weakest to the strongest operator) ----------

  private Expr expression() {
    return logicOr();
  }

  private Expr logicOr() {
    return leftAssociative(this::logicAnd, OR);
  }

  private Expr logicAnd() {
    return leftAssociative(this::equality, AND);
  }

  private Expr equality() {
    return leftAssociative(this::comparison, EQUALITY);
  }

  private Expr comparison() {
    return leftAssociative(this::additive, COMPARISON);
  }

  private Expr additive() {
    return leftAssociative(this::multiplicative, ADDITIVE);
  }

  private Expr multiplicative() {
    return leftAssociative(this::unary, MULTIPLICATIVE);
  }

  private Expr leftAssociative(Supplier<Expr> operand, Map<TokenType, BinaryOperator> operators) {
    Expr left = operand.get();
    while (operators.containsKey(peek().type())) {
      Token operator = advance();
      Expr right = operand.get();
      left = new BinaryExpr(left, operators.get(operator.type()), right, operator.line(), operator.column());
    }
    return left;
  }

  /** unary = ( "-" | "!" ) unary | primary ; */
  private Expr unary() {
    if (match(MINUS, BANG)) {
      Token operator = previous();
      if (operator.type() == MINUS && check(INTEGER)
          && Long.parseLong(peek().lexeme()) == -(long) Integer.MIN_VALUE) {
        advance();
        return new NumberExpr(Integer.MIN_VALUE, operator.line(), operator.column());
      }
      UnaryOperator kind = operator.type() == MINUS ? UnaryOperator.NEGATE : UnaryOperator.NOT;
      return new UnaryExpr(kind, unary(), operator.line(), operator.column());
    }
    return primary();
  }

  /** primary = INTEGER | "true" | "false" | IDENTIFIER | "(" expression ")" ; */
  private Expr primary() {
    if (match(INTEGER)) {
      Token number = previous();
      long value = Long.parseLong(number.lexeme());
      if (value > Integer.MAX_VALUE) {
        throw new ParseException("Integer literal '" + number.lexeme() + "' is too large (maximum is "
            + Integer.MAX_VALUE + ")", number.line(), number.column());
      }
      return new NumberExpr((int) value, number.line(), number.column());
    }
    if (match(TRUE, FALSE)) {
      Token literal = previous();
      return new BooleanExpr(literal.type() == TRUE, literal.line(), literal.column());
    }
    if (match(IDENTIFIER)) {
      Token name = previous();
      return new VariableExpr(name.lexeme(), name.line(), name.column());
    }
    if (match(LEFT_PAREN)) {
      Expr inside = expression();
      consume(RIGHT_PAREN, "Expected ')' after the expression");
      return inside;   // brackets need no node of their own: the tree shape shows the grouping
    }
    throw errorAtCurrent("Expected an expression");
  }

  // ---------- Helper methods ----------

  /** If the current token has one of these types, move forward and return true. */
  private boolean match(TokenType... types) {
    for (TokenType type : types) {
      if (check(type)) {
        advance();
        return true;
      }
    }
    return false;
  }

  /** The current token MUST have this type. If not, throw a syntax error. */
  private Token consume(TokenType type, String expected) {
    if (check(type)) {
      return advance();
    }
    throw errorAfterPrevious(expected);
  }

  /** Is the current token of this type? Does not move. */
  private boolean check(TokenType type) {
    return peek().type() == type;
  }

  /** Is the token after the current one of this type? Does not move. (One token of lookahead.) */
  private boolean checkNext(TokenType type) {
    if (isAtEnd()) {
      return false;
    }
    return tokens.get(current + 1).type() == type;
  }

  /** Moves forward by one token and returns the token we just left. */
  private Token advance() {
    if (!isAtEnd()) {
      current++;
    }
    return previous();
  }

  private Token peek() {
    return tokens.get(current);
  }

  private Token previous() {
    return tokens.get(current - 1);
  }

  private boolean isAtEnd() {
    return peek().type() == EOF;
  }

  // ---------- Errors ----------

  /** The error points at the token we are looking at. */
  private ParseException errorAtCurrent(String expected) {
    Token found = peek();
    return new ParseException(expected + ", but found " + describe(found), found.line(), found.column());
  }

  /** The error points just after the previous token. A missing ; is then shown on the line where it is missing. */
  private ParseException errorAfterPrevious(String expected) {
    if (current == 0) {
      return errorAtCurrent(expected);
    }
    Token previous = previous();
    return new ParseException(expected + ", but found " + describe(peek()), previous.line(), previous.endColumn());
  }

  private static String describe(Token token) {
    return token.type() == EOF ? "end of file" : "'" + token.lexeme() + "'";
  }
}
