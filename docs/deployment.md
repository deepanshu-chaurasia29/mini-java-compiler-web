# Deploy MiniJava

One Linux container serves the editor at `/`, the bundled Monaco assets at `/assets/`, and the compiler at `/api/`. The service needs no database, persistent volume, separate Vite server or Docker Hub account. Each request runs MiniJava instructions in a fresh MiniVM within the shared Java process.

## Deploy to Render

1. Commit the complete project and push to the repository's `main` branch. Check `git status` for new source files, tests, `Dockerfile`, `.dockerignore`, `render.yaml` and `scripts/smoke-test.mjs`. Keep build output and local environment files out of Git.
2. Check the **Build** workflow in GitHub Actions. The container job builds the image, starts it with a different internal port and a read-only filesystem, and runs the smoke test.
3. In Render, select **New → Blueprint**, connect the repository and review the service in [render.yaml](../render.yaml). The Blueprint requests a free Docker web service and configures subsequent deploys to wait for passing CI checks. Confirm availability and cost in the dashboard before applying.
4. Apply the Blueprint. Use the repository root as the build context. Leave the startup command, `PORT` and `VITE_API_BASE_URL` unset in the dashboard. Render supplies the port and the public URL.
5. When the service is live, open its HTTPS URL. Confirm that `/api/health` returns `"status":"UP"` and `"maxSteps":1000000`. Run the starter to see `55` and `true`, then load **Hello MiniJava (v1)** and check for `21`, `85` and `70`. Open **Run details** to check all five stages.

The [Render Blueprint reference](https://render.com/docs/blueprint-spec) describes the service settings. See [Render's Docker guide](https://render.com/docs/docker) for a manual web service setup using the same Dockerfile.

## Runtime settings

The [Dockerfile](../Dockerfile) activates the [prod profile](../backend/src/main/resources/application-prod.properties). Runtime variables are set by the host or passed with `docker run -e NAME=value`.

| Variable | Default | Purpose |
| --- | --- | --- |
| `PORT` | `8081` | Internal HTTP port used by Spring Boot and the Docker health check. Map the matching container port when overriding it. |
| `RENDER_EXTERNAL_URL` | Supplied by Render | Allows the platform's public HTTPS origin when TLS terminates at the proxy. |
| `APP_CORS_ALLOWED_ORIGIN` | Public Render URL if present | For a custom domain or separate UI, set the exact browser origin, such as `https://compiler.example.org`, without a path or trailing slash. This replaces the default allowed origin. |
| `MAX_VM_STEPS` | `1000000` | Default and maximum per run. Use a whole number from 1 to 100000000. The editor reads the active value from the health endpoint. |

The production VM also checks a three-second time budget every 1,024 instructions. The API accepts at most 320 KiB of JSON, 50,000 source characters and 10,000 output lines. Each instance allows two concurrent compilation requests, with a burst of ten and a sustained rate of two per second. Health checks and editor assets remain outside these limits.

These limits are shared by all visitors to one instance. For a public service with heavier traffic, add per-client limits at a trusted proxy and monitor CPU, memory and HTTP 429 responses. The container isolates the application as a whole. It does not provide a separate OS sandbox for each request.

## Troubleshooting

| Symptom | Check |
| --- | --- |
| Build cannot find `frontend`, `backend` or `LICENSE` | Build from the repository root and confirm the missing files are in the deployed commit. |
| Health check fails | Check the service logs for startup errors. Use `/api/health`, keep the container entrypoint, and let the host assign `PORT`. |
| Editor loads but Run Code returns HTTP 403 | Confirm the browser origin matches the configured public HTTPS URL, especially after changing domains. |
| Old editor or missing asset after an update | Refresh the page. Exclude `/` and `/api/*` from long-lived CDN caching. The packaged app requests revalidation of static files. |
| HTTP 413 or 429 | Reduce the request size or wait before retrying. Check the [API limits](../backend/README.md). |
| A release fails after a previous deployment worked | Inspect the failed build or runtime logs, then redeploy the last known working commit while investigating. |
