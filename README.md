# MiniJava Online Compiler v2.0.1

Write and run MiniJava programs in the browser, or run `.mj` files with the Java command-line compiler. V2 adds booleans, comparisons, short-circuit logic, conditional branches, loops, and block scope.

## Run locally

Install JDK 21, Maven 3.9+, and Node.js 20+ with npm. Open two terminals at the repository root.

**Backend**

```sh
cd backend
mvn spring-boot:run
```

**Frontend**

```sh
cd frontend
npm ci
npm run dev
```

Open [the compiler](http://localhost:5173). Load an example or edit the starter program, then select **Run Code**. Open **Run details** to inspect tokens, the syntax tree, type checks, numbered VM instructions, and execution. Each Windows launcher starts its respective component.

MiniJava v2 uses API port 8081 so it can run alongside v1 on port 8080. When using a different API port, set `PORT` for the backend and `MINIJAVA_API_TARGET` to the corresponding HTTP URL for the frontend.

## Build and verify

- In `backend/`, run `mvn clean verify` to test the compiler and package the API and CLI JARs.
- In `frontend/`, run `npm ci` and `npm run build` to produce the static bundle in `dist/`. With the API running, use `npm run preview` for a local verification of the production build.

See the [backend and CLI guide](backend/README.md), [frontend guide](frontend/README.md), [grammar](docs/grammar.md), [v2 requirements](docs/requirements-v2.md), and [architecture](docs/design-v2.md).
