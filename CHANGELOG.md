# Changelog

## 2.0.1

- Changed the local v2 API port to 8081 to avoid connecting to a v1 API on port 8080.
- Added a clear error when the frontend reaches an older compiler while running code or loading examples.

## 2.0.0

- Added `boolean`, comparisons, equality, and short-circuit logical operators to MiniJava.
- Added `if`, `else if`, `else`, `while`, and scoped blocks.
- Added typed printing, numbered jump instructions, and a configurable VM instruction limit.
- Added five v2 programs to the browser's examples and standalone compiler examples. The editor highlights MiniJava syntax and links compile diagnostics to their source locations.
- Packaged the Spring Boot API and standalone CLI separately. Added CI for Maven verification and the frontend production build.
