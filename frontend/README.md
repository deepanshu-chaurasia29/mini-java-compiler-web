# MiniJava Online Compiler - Frontend

This is the React + Vite browser interface for the MiniJava compiler. It connects to the existing Spring Boot backend through the `/api` proxy.

## Updated workspace layout

- Desktop: a wide code editor occupies approximately two-thirds of the workspace on the left.
- Desktop: Output and Run details share the right-side panel and fill its available height.
- Smaller screens: the editor and output panel stack vertically for easier use.

## Requirements

- Node.js 20 or newer
- npm
- The existing MiniJava Spring Boot backend running at `http://localhost:8080`

## Run

Open a terminal in this `frontend` folder and run:

```bash
npm install
npm run dev
```

Open `http://localhost:5173` in your browser.

On Windows, `run-frontend.bat` installs dependencies on the first run and starts Vite.

## Backend

No backend changes are required for this layout update. Keep using the backend folder that is already working for you. The Vite development proxy forwards `/api` requests to `http://localhost:8080`.

## Build for production

```bash
npm run build
npm run preview
```

## Features

- Monaco editor for MiniJava source code
- Run Code button and Ctrl + Enter shortcut
- Program output and compilation/runtime errors
- Run details showing the actual tokens, AST, semantic checks, generated MiniVM instructions, and execution result returned by the backend
