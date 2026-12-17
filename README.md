# MiniJava Online Compiler

Write a MiniJava program in the browser and inspect how the compiler turns it into instructions. The editor shows the tokens, syntax tree, type checks, generated code, and output for each run. The same compiler also runs `.mj` files from the command line.

MiniJava is a small Java-like language. Programs start with statements such as `int x = 5;` and `print(x);`. The language supports integers, booleans, block scope, conditionals, and `while` loops. It runs on a custom stack-based virtual machine called MiniVM.

[Docker quick start](#docker-quick-start) · [Try an example](#try-an-example) · [Local development](#local-development) · [HTTP API](#http-api) · [Deployment](#deployment)

## Docker quick start

Use Docker with Linux containers. If you already have the repository, start with the build command in the project root.

```sh
git clone https://github.com/deepanshu-chaurasia29/mini-java-compiler-web.git
cd mini-java-compiler-web
docker build -t minijava .
docker run --rm --name minijava --memory=512m --cpus=1 --read-only --tmpfs /tmp -p 127.0.0.1:8090:8081 minijava
```

Open [the editor](http://127.0.0.1:8090) and select **Run Code**. The starter program adds the integers from 1 to 10 and prints `55` and `true` on separate lines.

The [Dockerfile](Dockerfile) builds and tests the React frontend and Java backend, then packages them into one application. Spring Boot serves both the editor and the API. You only need Docker to run this setup.

- Check [API health](http://127.0.0.1:8090/api/health) for the server status, version, and active VM step limit.
- If port 8090 is busy, change the mapping to `127.0.0.1:8091:8081` and open port 8091 in the browser.
- Press **Ctrl+C** in the terminal to stop the container.

## Try an example

Choose **Load example → Short-circuit logic**. The last line of this [bundled program](backend/examples/logic.mj) contains a division by zero, yet the program finishes successfully.

```java
int a = 5;
boolean ok = a > 0 && a < 10;
print(ok);
print(!ok);
print(a == 5 || 1 / 0 == 0);
```

Run it with **Ctrl+Enter** or **Cmd+Enter** to see the following output.

```text
true
false
true
```

Open **Run details → Code Generation** and find the `DIV` instruction. Because `a == 5` is true, the VM jumps past the division. Change the first line to `int a = 6;` and run it again. The VM now reaches `DIV`, and **Output** shows the first two lines followed by a runtime error.

The [seven examples](backend/examples) also cover arithmetic, branching, loops, and scope. Open **Language guide** for a quick reference or read the [full grammar](docs/grammar.md). Use **Theme** to switch between six editor palettes.

## How the compiler works

| Stage | What to look for in Run details |
| --- | --- |
| [Lexer](backend/src/main/java/com/deepu/minijava/lexer/Lexer.java) | Tokens and their line and column numbers. |
| [Parser](backend/src/main/java/com/deepu/minijava/parser/Parser.java) | An abstract syntax tree showing how operators and statements are grouped. |
| [Semantic analyzer](backend/src/main/java/com/deepu/minijava/semantic/SemanticAnalyzer.java) | Variable declarations, type checks, and scope errors. |
| [Code generator](backend/src/main/java/com/deepu/minijava/codegen/CodeGenerator.java) | Numbered stack instructions and jump targets for branches and loops. |
| [MiniVM](backend/src/main/java/com/deepu/minijava/vm/MiniVM.java) | Printed values or the instruction where execution stopped. |

The [compiler service](backend/src/main/java/com/deepu/minijava/web/service/CompilerService.java) creates fresh compiler and VM state for every request. See the [architecture notes](docs/design-v2.md) for the implementation details.

## Local development

For live frontend updates, run the two services separately. Use **JDK 21**, **Maven 3.9+**, and **Node.js 24 with npm** to match the CI environment. Start both terminals in the repository root.

**Terminal 1 — Spring Boot API**

```sh
cd backend
mvn spring-boot:run
```

**Terminal 2 — React and Vite**

```sh
cd frontend
npm ci
npm run dev
```

Open [localhost:5173](http://localhost:5173). Vite forwards `/api` requests to [the backend on port 8081](http://127.0.0.1:8081/api/health). To use a different port, set `PORT` for Spring Boot and `MINIJAVA_API_TARGET` to the matching backend URL for Vite.

On Windows, you can also launch [run-backend.bat](backend/run-backend.bat) and [run-frontend.bat](frontend/run-frontend.bat). See the [frontend guide](frontend/README.md) for preview and separate hosting options.

## Command-line compiler

From the repository root, build the API and CLI JARs and run the same example with numbered VM instructions.

```sh
cd backend
mvn clean verify
java -jar target/minijava-online-compiler-api-2.0.1-cli.jar --show-code examples/logic.mj
```

Use `--tokens` or `--ast` to inspect an earlier stage. Use `--max-steps N` to set an instruction budget. The CLI runs without a web server.

## HTTP API

| Method | Path | Result |
| --- | --- | --- |
| GET | `/api/health` | Service status, version, and maximum VM steps. |
| GET | `/api/examples/{name}` | Plain-text source for an example such as `logic` or `loops`. |
| POST | `/api/compile` | Output, diagnostics, timing, instruction count, and pipeline stages. |

With the Docker container running, try this request in PowerShell.

```powershell
$body = @{ sourceCode = 'print(6 * 7);'; maxSteps = 1000 } | ConvertTo-Json
$result = Invoke-RestMethod -Method Post -Uri 'http://127.0.0.1:8090/api/compile' -ContentType 'application/json' -Body $body
$result.output
```

The result is `42`. Use `$result.success` to check whether the program finished. Compilation and runtime errors return HTTP 200 with `success` set to `false`. The optional `maxSteps` field can lower the server's instruction budget. See the [API and CLI guide](backend/README.md) for error codes and limits.

## Tests

| Working directory | Command | What it checks |
| --- | --- | --- |
| `backend/` | `mvn clean verify` | Compiler stages, VM, CLI, and API. Produces both JARs. |
| `frontend/` | `npm ci`, then `npm run build`, then `npm test` | Production bundle, API error handling, and Vite proxy behavior. |
| Repository root | `node scripts/smoke-test.mjs` | Running Docker app on port 8090, including editor assets, example execution, and request limits. |

Run the [smoke test](scripts/smoke-test.mjs) in a second terminal with Node.js 24. If you changed the host port, set `SMOKE_PORT` to match. The [GitHub Actions workflow](.github/workflows/build.yml) also builds and runs the container on pushes and pull requests targeting `main`.

## Deployment

The [Render Blueprint](render.yaml) defines one Docker web service with a health check at `/api/health`. The app reads the host's `PORT` and serves the UI and API from the same origin. It needs no database or persistent volume.

The [production profile](backend/src/main/resources/application-prod.properties) defaults to 1,000,000 VM steps, a three-second VM time budget, and two concurrent compilation requests per instance. All visitors share the instance's request limits and Java process.

Follow the [deployment guide](docs/deployment.md) for the Render setup, custom domains, environment variables, and post-deployment checks.

## License

[MIT](LICENSE) © 2026 Deepanshu Chaurasia
