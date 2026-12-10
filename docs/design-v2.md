# MiniJava v2 design

```text
Source → Lexer → Tokens → Parser → AST → Semantic analyzer → Code generator → MiniVM → Output
```

The compiler stages retain the v1 package boundaries. The parser records types as `int` and `boolean` strings in the AST. Expression records keep line and column information. The semantic analyzer resolves declared types, checks both operands of binary expressions, and opens and closes a symbol table scope for each block.

The generator records variable types as it visits declarations and chooses `PRINT` or `PRINT_BOOL`. It generates each condition before its body and emits `JUMP_IF_FALSE` to skip the body or select an alternative. An `else` branch adds an unconditional jump over the alternative. A loop jumps back to the first instruction of its condition. The generator patches forward targets after their destination indexes are known.

The VM represents booleans with 0 and 1. Comparison instructions consume two operands and push a boolean. `JUMP_IF_FALSE` consumes a condition. The generator uses jumps to skip an unneeded logical operand while leaving exactly one result on the stack. Targets are zero-based and may equal the program length to end the run.

The VM increments the instruction counter for every instruction and reports the next instruction when a run reaches its limit. The API gives each request its own pipeline state and output buffer. It returns partial output if a runtime error stops execution. The standalone CLI calls the same compiler stages directly.

The React client loads a local Monaco bundle, calls the Spring Boot API, and displays backend stage results. Example files are packaged with the API and can also be run with the CLI from the source checkout.
