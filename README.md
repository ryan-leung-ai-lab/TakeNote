# TakeNote

Notion + Anki hybrid study notes app: subjects, markdown notes, spaced flashcards, and quizzes.

Monorepo layout:

```
TakeNote/
├── backend/     Spring Boot 3 + JPA REST API
├── frontend/    Vue 3 + Vite + TypeScript + Pinia
├── README.md
└── .gitignore
```

## Prerequisites

- **Java 17+** (tested with Java 21)
- **Maven 3.8+**
- **Node.js 18+** and npm

## Quick start

### 1. Backend (SQLite by default)

```bash
cd backend
mvn spring-boot:run
```

If port **8080** is already in use:

```bash
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8081
```

**Windows (Git Bash)** — find and free port 8080:

```
netstat -ano | findstr :8080
taskkill //PID <PID> //F
```

Replace `<PID>` with the last column from `netstat`. If `taskkill` fails:

```
"/c/Windows/System32/taskkill.exe" //PID <PID> //F
```

- API: http://localhost:8080/api/... (or `8081` if you overrode the port)
- Swagger UI: http://localhost:8080/swagger-ui.html
- SQLite file: `backend/data/takenote.db` (the `data/` folder is created automatically on startup)
- Sample data loads on first empty start (3 subjects, notes, flashcards, 1 quiz)

### 2. Frontend

```bash
cd frontend
npm install
npm run dev
```

- App: http://localhost:5173
- Vite proxies `/api` → `http://localhost:8080`
- If the backend runs on **8081**, free **8080** or point the Vite proxy / API base URL at `http://localhost:8081`

## Database profiles

Default profile is `sqlite` (`application.yml`).

| Profile    | Activate                                      | Config file                   |
|------------|-----------------------------------------------|-------------------------------|
| `sqlite`   | (default) or `--spring.profiles.active=sqlite`| `application-sqlite.yml`      |
| `postgres` | `--spring.profiles.active=postgres`           | `application-postgres.yml`    |
| `mysql`    | `--spring.profiles.active=mysql`              | `application-mysql.yml`       |

Examples:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

Edit username/password/URL in the profile YAML before switching away from SQLite. No secrets are committed; placeholders use `change_me`.

## Key API routes

| Method | Path | Description |
|--------|------|-------------|
| GET/POST | `/api/subjects` | List (paginated) / create |
| GET | `/api/subjects/dashboard` | Subjects + note/card counts + last activity |
| GET/PUT/DELETE | `/api/subjects/{id}` | Read / update / delete |
| GET/POST | `/api/notes` | List (optional `subjectId`, `favorite`) / create |
| GET/PUT/DELETE | `/api/notes/{id}` | Read / update / delete |
| PATCH | `/api/notes/{id}/favorite` | Toggle favorite |
| POST | `/api/attachments` | Upload note image (`multipart/form-data` field `file`) |
| GET | `/api/attachments/{filename}` | Serve stored attachment |
| GET/POST | `/api/flashcards` | List / create |
| GET | `/api/flashcards/review` | Due cards (`subjectId` optional) |
| POST | `/api/flashcards/{id}/review` | Body `{ "known": true\|false }` |
| GET/POST | `/api/quizzes` | List / create |
| GET | `/api/quizzes/{id}` | Quiz with questions |
| POST | `/api/quizzes/{id}/attempt` | Grade answers |
| GET | `/api/search?q=` | Search notes + flashcards |

Pagination: Spring Data params `page`, `size`, `sort` on list endpoints.

## Frontend pages

- **Dashboard** — subjects with counts & last activity
- **Subjects** — CRUD + color picker
- **Notes** — list, favorites, tags; split-pane live Markdown preview with KaTeX (`$…$` / `$$…$$`); paste/upload images (stored under `backend/data/uploads`); export Markdown or PDF
- **Flashcards** — create/list
- **Review** — front → reveal → know / don’t know
- **Quizzes** — take quiz + score
- **Search** — global note/card search
- **Dark / light** toggle in the sidebar
- **Keyboard shortcuts** — press `?` or `Ctrl/⌘+/` for the help panel; `n` new note, `/` search, `d` dashboard, `e` notes, `r` review (ignored while typing). In the note editor: `Ctrl/⌘+S` save, `Ctrl/⌘+Shift+P` toggle preview.

## Build / verify

```bash
# Backend
cd backend && mvn -q -DskipTests package

# Frontend
cd frontend && npm install && npm run build
```

## CORS

Backend CORS uses origin patterns (default `*`, see `takenote.cors.allowed-origin-patterns`) so the Vite dev proxy does not get **403 Invalid CORS request** on PUT/PATCH when the browser `Origin` host/port varies.

## Stack

- Backend: Spring Boot 3.2, Java 17+, JPA, Validation, springdoc OpenAPI, SQLite / Postgres / MySQL drivers; note image uploads in `data/uploads`
- Frontend: Vue 3, Vite, TypeScript, Pinia, Vue Router, Axios, marked, KaTeX, jsPDF (text-embedded note PDF export); UI fonts Syne + Figtree with light/dark themes
