# MiniJava v2 requirements

The v2 compiler extends the Java 21 and Maven pipeline with control flow and booleans. The existing CLI flags, integer behavior, and diagnostic formats remain compatible with v1. The web application uses the same compiler and VM.

| Requirements | Implementation and verification |
| --- | --- |
| FR-101–105 | The lexer reserves `boolean`, `true` and `false`, recognizes longest-match operators, and suggests doubled logical operators for a single `&` or `\|`. Verified by `LexerTest`. |
| FR-111–122 | The parser adds boolean expressions and declarations, a precedence hierarchy, blocks, conditionals, and loops. Control flow requires parentheses and braces. The AST preserves v1 formatting for integer declarations. Verified by `ParserTest`. |
| FR-131–140 | Semantic analysis checks expression types, assignments, conditions, and block scope. It reports the first error with its source location. Verified by `SemanticAnalyzerTest`. |
| FR-151–156 | The generator emits comparisons, `PRINT_BOOL`, and absolute jumps for branches, loops, and short-circuit expressions. Verified by `CodeGeneratorTest`. |
| FR-161–166 | The VM checks jump targets and defaults to 100,000,000 executed instructions per run. A limit error includes the current instruction number. The CLI provides `--max-steps N`. Verified by `MiniVMTest` and `EndToEndTest`. |
| FR-171–174 | Command-line inspection options, exit codes, example programs, and v1 regression coverage are exercised by `EndToEndTest`. |
| NFR-101–108 | Maven verification runs regression, stage, acceptance, and performance tests. AST and instruction types are sealed. Release documentation includes the grammar, architecture, changelog, and component guides. |

## Expected example output

| File | Output lines in order |
| --- | --- |
| `conditions.mj` | `1`, `2`, `true` |
| `loops.mj` | `55`, `3`, `2`, `1` |
| `scopes.mj` | `3`, `11`, `1` |
| `nested.mj` | `1`, `11`, `111` |
| `logic.mj` | `true`, `false`, `true` |

The browser loads these files from the API. Browser runs retain partial output on VM failure and respect the API source, output, and instruction limits.
