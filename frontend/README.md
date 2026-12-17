# MiniJava Online Compiler v2

Requires Node.js 20+ with npm and the MiniJava API running separately. Run these commands from `frontend/`.

```sh
npm ci
npm run dev
```

Open [localhost:5173](http://localhost:5173). Choose **Load example** to try control flow, block scope, or logical operators. Run the source with **Run Code** or **Ctrl / Cmd + Enter** from the editor. Use **Max VM steps** to apply a smaller instruction budget.

Open **Language guide** in the header for a quick syntax reference. Use **Theme** (the palette icon on narrow screens) to change the workspace and editor colors. Your browser remembers the selection when local storage is available.

**Output** shows printed values and diagnostics. Select the location on a compilation error to focus the relevant editor line. **Run details** shows each compiler phase, including the absolute targets used by `JUMP` and `JUMP_IF_FALSE`.

```sh
npm run build
npm test
npm run preview
```

The tests check the server's step budget, network errors, and how preview forwards browser requests to a temporary local API with the original host and origin.

The [Docker build](../docs/deployment.md) serves the UI and API from one origin. It uses the default `/api` base and reads the active VM limit from `/api/health`.

Vite proxies `/api` to `http://127.0.0.1:8081` in development and preview. Set `MINIJAVA_API_TARGET` before launching either server to change that target. On Windows, `run-frontend.bat` starts development mode and installs dependencies if needed.

For static hosting, serve `dist/` and route `/api` to the backend. If the frontend and API use separate origins, set `VITE_API_BASE_URL` to the full backend API base ending in `/api` before building, and configure `APP_CORS_ALLOWED_ORIGIN` in the backend. The editor, syntax highlighting, and worker are bundled with the frontend.
