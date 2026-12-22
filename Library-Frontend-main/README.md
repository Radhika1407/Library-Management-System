# Library Management System frontend

React 19 application bundled with Vite. For the full-stack local setup, backend environment variables, MySQL migration/baseline procedure, and deployment instructions, see [the project README](../Library-Backend-main/README.md).

## Local development

1. Copy `.env.example` to `.env.local`.
2. Set `VITE_API_BASE_URL` to the running backend origin (default: `http://localhost:8081`).
3. Install the locked dependencies and start Vite:

```bash
npm ci
npm run dev
```

Vite runs at `http://localhost:5173` by default. Ensure the backend `CORS_ALLOWED_ORIGINS` includes that origin.

## Checks and production build

```bash
npm run lint
npm run build
```

The production files are written to `dist/`. `VITE_API_BASE_URL` is embedded at build time; configure it before building each target environment. Configure the static host to serve `index.html` as the fallback for React Router paths.
