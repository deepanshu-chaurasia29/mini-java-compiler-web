# MiniJava Compiler v2 API and CLI

Requires JDK 21 and Maven 3.9+. Run these commands from `backend/`.

```sh
mvn spring-boot:run
mvn clean verify
```

The first command starts the API. [Check API health on port 8081](http://localhost:8081/api/health)

The second command builds both JARs.

- `target/minijava-online-compiler-api-2.0.1.jar`, the Spring Boot API.
- `target/minijava-online-compiler-api-2.0.1-cli.jar`, the standalone compiler and VM.

```sh
java -jar target/minijava-online-compiler-api-2.0.1-cli.jar --show-code examples/loops.mj
```

`--tokens` and `--ast` display the respective stage. `--show-code` shows numbered VM instructions and executes the program. `--max-steps N` accepts a positive whole number and defaults to 100,000,000. Exit codes are 0 for success, 1 for compiler or runtime errors, and 2 for usage errors.

## HTTP API

| Method and path | Behavior |
| --- | --- |
| `GET /api/health` | Returns API status and compiler version. |
| `GET /api/examples/{name}` | Returns the source of a bundled example as plain text, without requiring the `.mj` extension in the URL. |
| `POST /api/compile` | Compiles and runs the source, returning output, errors, timing, static instruction count, and stage details. |

```json
{
  "sourceCode": "boolean passed = 85 >= 40; if (passed) { print(passed); }",
  "maxSteps": 1000
}
```

`maxSteps` is optional and accepts whole numbers from 1 to the `maxSteps` returned by `GET /api/health`. The default maximum is 100,000,000 in development and 1,000,000 in the [production profile](../docs/deployment.md). The API limits output to 10,000 lines and preserves partial output on VM errors.

| HTTP status | Meaning |
| --- | --- |
| 200 | Inspect `success` for compilation or runtime errors. |
| 400 | Malformed JSON, missing source string or invalid step limit. |
| 413 | The JSON body exceeds 320 KiB or the source exceeds 50,000 characters. |
| 415 | Send `Content-Type: application/json`. |
| 429 | The instance is busy or rate limited. Wait before retrying. |

Use the `PORT` environment variable to change the API port and `APP_CORS_ALLOWED_ORIGIN` to allow a separately hosted frontend. Local Windows development can also start the API with `run-backend.bat`.
