# FlatSync — Frontend

User-facing React + Vite web application for **FlatSync** (`http://localhost:5173`).

> **Don't just find a room. Find people you can comfortably live with.**

## Tech Stack

- React 18.3 (JSX) & Vite 6.0
- React Router 7
- Pure CSS custom properties (Silver & Poppy design system)
- `@fontsource-variable/manrope`
- `lucide-react`, `framer-motion`, `recharts`
- `@stomp/stompjs` over native WebSocket

## Getting Started

```powershell
Copy-Item .env.example .env
npm ci
npm run dev -- --port 5173 --strictPort
```

Production build:

```powershell
npm run build
npm run preview
```

## Documentation

See the root [README.md](../README.md) and [`docs/`](../docs/) directory for complete architecture, algorithms, API, WebSocket, and setup documentation.

API calls flow through `src/services/apiClient.js` targeting `VITE_API_BASE_URL` (defaulting to `http://localhost:8080/api/v1`) with `credentials: 'include'` for HttpOnly session/refresh cookies and in-memory Bearer JWT access tokens.
