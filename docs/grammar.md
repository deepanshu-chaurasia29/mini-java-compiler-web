# MiniJava v2 grammar

```ebnf
program        = { statement } EOF ;
statement      = varDecl | assignStmt | printStmt | ifStmt | whileStmt | block | exprStmt ;
varDecl        = ( "int" | "boolean" ) IDENTIFIER "=" expression ";" ;
assignStmt     = IDENTIFIER "=" expression ";" ;
printStmt      = "print" "(" expression ")" ";" ;
ifStmt         = "if" "(" expression ")" block [ "else" ( ifStmt | block ) ] ;
whileStmt      = "while" "(" expression ")" block ;
block          = "{" { statement } "}" ;
exprStmt       = expression ";" ;
expression     = logicOr ;
logicOr        = logicAnd { "||" logicAnd } ;
logicAnd       = equality { "&&" equality } ;
equality       = comparison { ( "==" | "!=" ) comparison } ;
comparison     = additive { ( "<" | "<=" | ">" | ">=" ) additive } ;
additive       = multiplicative { ( "+" | "-" ) multiplicative } ;
multiplicative = unary { ( "*" | "/" ) unary } ;
unary          = ( "-" | "!" ) unary | primary ;
primary        = INTEGER | "true" | "false" | IDENTIFIER | "(" expression ")" ;
```

Binary operators associate left to right. Unary operators associate right to left. Integers are signed 32-bit values. Arithmetic overflow wraps and integer division truncates toward zero. Use `//` for line comments.

A declaration requires an initializer of the declared type. Arithmetic and ordered comparisons use integer operands. Equality accepts two integers or two booleans. Logic and control-flow conditions use booleans. `&&` skips its right operand when the left operand is false, and `||` skips its right operand when the left operand is true.

Every block starts a scope. A declaration cannot reuse a name that is still visible. Separate blocks can reuse a name after its scope ends.
