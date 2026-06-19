# TimeTag

Online appointment scheduling platform. Monorepo with two independently-run apps:

- **`backend/`** — Spring Boot 4 (Java 21) REST API, PostgreSQL, Cloudinary uploads. See [backend/CLAUDE.md](backend/CLAUDE.md).
- **`frontend/`** — React 19 SPA (Vite, Tailwind, React Router, Google OAuth). See [frontend/CLAUDE.md](frontend/CLAUDE.md).

`documentation/` holds the LaTeX thesis.

## Authentication (overview)

Users sign in with Google on the frontend. The Google ID token is sent to the backend on every request as
`Authorization: Bearer <Google ID token>`. The backend (Spring Security + Google's `GoogleIdTokenVerifier`)
verifies the token's signature, issuer, audience and expiry, and derives the caller's identity from it — the
client never sends its email. Ownership of a business is then enforced in the service layer by comparing the
verified email to the business owner.

Endpoint protection:

- **Public:** only CORS preflight (`OPTIONS`).
- **Authenticated (any valid token):** employee self-registration (`POST /api/v1/employee-registrations`) and
  image upload (`POST /api/v1/upload/logo`).
- **Authenticated + ownership:** all other `/api/v1/...` endpoints (business CRUD, registration tokens,
  pending-registration review).

Google ID tokens expire (~1h); the frontend clears the token and returns to login on a `401`.

## Setup & run

**Prerequisites:** JDK 21, Node 20+, and a local PostgreSQL with a `timetag` database on `localhost:5432`.

### Backend (`backend/`, serves on `http://localhost:8080`)

1. Copy `secrets.properties.example` to `secrets.properties` and fill in:
   - `DB_PASSWORD` — your local Postgres password
   - `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` — from your Cloudinary account
   - `GOOGLE_CLIENT_ID` — your Google OAuth client id (must match the frontend; it is the token audience)

   `secrets.properties` is gitignored and loaded automatically via `spring.config.import`; the same keys can
   instead be supplied as environment variables (e.g. in CI).
2. Run: `./mvnw spring-boot:run` (Windows: `mvnw.cmd spring-boot:run`)
3. Test: `./mvnw test`

> Note: secrets committed in earlier git history (DB password, Cloudinary secret) should be **rotated** before
> the thesis defense.

### Frontend (`frontend/`, serves on `http://localhost:5173`)

1. Copy `.env.example` to `.env` and set `VITE_GOOGLE_CLIENT_ID` (the same Google client id as the backend's
   `GOOGLE_CLIENT_ID`).
2. Install: `npm install`
3. Run: `npm run dev` — the Vite dev server proxies `/api/*` to the backend, so run both apps together.
