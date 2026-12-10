# MiniJava Online Compiler - Backend

This is the Spring Boot API for the MiniJava online compiler. It uses the existing MiniJava lexer, parser, semantic analyzer, code generator, and MiniVM.

## Requirements

- JDK 21
- Maven 3.9 or newer

## Run

Open a terminal in this `backend` folder and run:

```bash
mvn spring-boot:run
```

On Windows, you can also double-click `run-backend.bat`.

The API starts at `http://localhost:8080`.

## Endpoints

- `GET /api/health` checks that the API is running.
- `POST /api/compile` compiles and executes MiniJava source code.

Example request body:

```json
{
  "sourceCode": "int total = 10 + 5; print(total);"
}
```

The response includes the final output, execution time, instruction count, and real stage details for lexical analysis, syntax analysis, semantic analysis, code generation, and MiniVM execution. Failed or skipped stages are reported too.

## Run tests

```bash
mvn test
```

The web service creates a new compiler pipeline and VM for each request. Runtime state is not shared between requests.
