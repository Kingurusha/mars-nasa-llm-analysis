# frontend-web

`frontend-web` is the React frontend for the Planetary Image Catalog system. It provides the browser interface for searching planetary images, opening image metadata, saving images into collections, comparing collections, generating image analyses, and exporting saved analysis records.

The application talks to `backend-web` through HTTP API calls. The backend then communicates with the data and analysis services.

## Main features

- Login and registration.
- Protected application routes for authenticated users.
- Semantic image search with mission, instrument, and result-limit filters.
- Image details page with metadata and image preview.
- Similar image exploration for a selected image.
- Personal image collections.
- Collection rename, delete, add image, and remove image actions.
- Collection comparison page.
- AI analysis request form for a selected image.
- Analysis history page.
- Analysis record export as JSON or PDF.
- Built-in help page explaining the main user workflows.
- Optional mock mode for local UI work without the real backend.

## Tech stack

The service is a Vite React application written in TypeScript.

Main libraries used by the project:

- React
- React Router
- TanStack Query
- Tailwind CSS
- shadcn-style UI components
- Base UI / Radix Slot based components
- Sonner for toast notifications
- jsPDF for analysis export to PDF
- Lucide React for icons

The exact package versions are defined in `package.json` and `package-lock.json`.

## Project structure

```text
frontend-web/
├── public/                  Static files used by Vite/Nginx
├── src/
│   ├── app/                 Router, providers, query client setup
│   ├── components/ui/       Reusable UI primitives
│   ├── features/            Feature-specific API clients, hooks, types and components
│   │   ├── analysis/
│   │   ├── auth/
│   │   ├── collections/
│   │   ├── images/
│   │   └── search/
│   ├── mocks/               Mock image data for frontend-only mode
│   ├── pages/               Route-level page components
│   ├── shared/              Shared API client, layout and common components
│   ├── index.css            Global CSS and Tailwind setup
│   └── main.tsx             Application entry point
├── Dockerfile
├── nginx.conf
├── package.json
├── package-lock.json
├── vite.config.ts
└── tsconfig*.json
```

## Runtime flow

The frontend is only a browser client. It does not access PostgreSQL, Qdrant, MinIO, OpenAI, or the embedding service directly.

Typical request flow:

```text
Browser
  -> frontend-web React app
  -> backend-web HTTP API
  -> data-service / analysis-service
  -> external storage or APIs when needed
```

Authentication also goes through `backend-web`. After login or registration, the frontend stores the returned JWT token in `localStorage` and sends it in the `Authorization: Bearer <token>` header for later API requests.

The token key used in browser storage is:

```text
mars-catalog-auth-token
```

If an API request returns `401`, the shared API client dispatches an internal unauthorized event. The auth provider clears the local session and shows a toast saying that the session expired.

## Environment variables

The frontend reads Vite environment variables through `import.meta.env`.

| Variable | Used in code | Purpose |
| --- | --- | --- |
| `VITE_API_BASE_URL` | yes | Base URL of `backend-web`. Defaults to `http://localhost:8081` if not provided. |
| `VITE_USE_MOCK_API` | yes | Controls mock API usage. Mock mode is disabled only when the value is exactly `false`. |

Current `.env` file:

```env
VITE_API_BASE_URL=http://localhost:8081
VITE_USE_MOCK_API=false
```

Important detail: because of this line in `src/shared/api/config.ts`:

```ts
export const USE_MOCK_API = import.meta.env.VITE_USE_MOCK_API !== "false";
```

mock mode is enabled by default when `VITE_USE_MOCK_API` is missing. To use the real backend, set:

```env
VITE_USE_MOCK_API=false
```

## API client

All real backend calls go through `src/shared/api/client.ts`.

The shared client:

- prefixes requests with `VITE_API_BASE_URL`;
- serializes normal request bodies as JSON;
- supports `FormData`, `Blob`, string bodies and `URLSearchParams`;
- adds the JWT bearer token when it exists;
- parses JSON responses automatically;
- handles `204 No Content`;
- converts failed responses into `ApiError`;
- clears the session indirectly when the backend returns `401`.

## Backend endpoints used by the frontend

The frontend expects these endpoints from `backend-web`.

### Auth

```text
POST /api/auth/register
POST /api/auth/login
GET  /api/users/me
```

### Image search and image details

```text
POST /api/v1/images/search
GET  /api/v1/images/filter-options
GET  /api/v1/images/{imageId}
GET  /api/v1/images/{imageId}/file
GET  /api/v1/images/{imageId}/similar?limit={limit}
```

### Collections

```text
GET    /api/collections
POST   /api/collections
GET    /api/collections/{collectionId}
PUT    /api/collections/{collectionId}
DELETE /api/collections/{collectionId}
POST   /api/collections/{collectionId}/images
DELETE /api/collections/{collectionId}/images/{imageId}
```

### Analysis

```text
POST   /api/v1/analysis
GET    /api/v1/analysis
GET    /api/v1/analysis/{recordId}
DELETE /api/v1/analysis/{recordId}
```

## Routes

Routes are defined in `src/app/router.tsx`.

Public-only routes:

```text
/login
/register
```

Protected routes:

```text
/
/search
/images/:imageId
/collections
/collections/:collectionId
/compare
/analysis
/help
```

The root path redirects to `/search`.

Unknown routes render `NotFoundPage`.

## Pages

### Search page

File: `src/pages/SearchPage.tsx`

The search page allows the user to:

- enter a natural-language search query;
- select mission and instrument filters;
- choose the number of returned results;
- submit the search manually;
- open image details;
- add a result to a collection.

The search request is sent to:

```text
POST /api/v1/images/search
```

Filter options are loaded from:

```text
GET /api/v1/images/filter-options
```

When mock mode is enabled, the page searches local data from `src/mocks/images.ts`.

### Image details page

File: `src/pages/ImageDetailsPage.tsx`

The image details page loads one image by ID and displays:

- image preview;
- product ID;
- mission;
- instrument;
- target;
- description generated from available fields;
- metadata table;
- collection action;
- similar images section;
- analysis form and recent analysis output for the image.

The image file URL is built as:

```text
{VITE_API_BASE_URL}/api/v1/images/{imageId}/file
```

Image metadata is mapped in `src/features/images/mappers.ts`.

### Collections page

File: `src/pages/CollectionsPage.tsx`

The collections page allows the user to:

- view all collections;
- create a new collection;
- rename a collection;
- delete a collection;
- open collection details.

### Collection details page

File: `src/pages/CollectionDetailsPage.tsx`

The collection details page shows images saved in one collection. It supports removing images from the selected collection.

Removing an image from a collection does not delete the original image from the catalog.

### Compare collections page

File: `src/pages/CompareCollectionsPage.tsx`

The compare page lets the user select two collections and compare their contents.

The page calculates:

- images shared by both collections;
- images unique to the first collection;
- images unique to the second collection.

The comparison is done in the frontend from collection data loaded through the backend API.

### Analysis history page

File: `src/pages/AnalysisHistoryPage.tsx`

The analysis history page shows saved analysis records returned by:

```text
GET /api/v1/analysis
```

It supports:

- viewing record metadata;
- opening the related image;
- exporting records;
- deleting records.

### Help page

File: `src/pages/HelpPage.tsx`

The help page is a static FAQ page inside the frontend. It explains how to use search, metadata, collections, comparison, image analysis and export.

## Feature modules

### `features/auth`

Handles login, registration, session restore and logout.

Main files:

```text
src/features/auth/api.ts
src/features/auth/AuthContext.tsx
src/features/auth/storage.ts
src/features/auth/components/LoginPage.tsx
src/features/auth/components/RegisterPage.tsx
src/features/auth/components/ProtectedRoute.tsx
src/features/auth/components/PublicOnlyRoute.tsx
```

The app checks the current user through `GET /api/users/me` when there is a stored token.

### `features/search`

Contains the search API functions and React Query hooks.

Main files:

```text
src/features/search/api.ts
src/features/search/hooks.ts
src/features/search/types.ts
```

Before sending the request, the frontend normalizes empty values:

- empty query becomes `undefined`;
- `all` mission becomes `undefined`;
- `all` instrument becomes `undefined`;
- missing limit defaults to `3`.

### `features/images`

Contains image details, similar image logic, DTO mappers and image-related types.

Main files:

```text
src/features/images/api.ts
src/features/images/hooks.ts
src/features/images/mappers.ts
src/features/images/types.ts
src/features/images/components/SimilarImagesSection.tsx
```

The frontend converts backend DTOs into a UI-friendly `CatalogImage` object.

### `features/collections`

Contains collection API functions, hooks and dialogs.

Main files:

```text
src/features/collections/api.ts
src/features/collections/useCollections.ts
src/features/collections/components/AddToCollectionDialog.tsx
src/features/collections/components/RenameCollectionDialog.tsx
src/features/collections/types.ts
```

Collection mutations invalidate related React Query caches after successful changes.

### `features/analysis`

Contains analysis API calls, hooks, export logic and record types.

Main files:

```text
src/features/analysis/api.ts
src/features/analysis/hooks.ts
src/features/analysis/exportAnalysisRecord.ts
src/features/analysis/components/ExportAnalysisRecordMenu.tsx
src/features/analysis/types.ts
```

Analysis records can be exported in two formats:

- JSON
- PDF

PDF export is generated in the browser with `jsPDF`.

## Mock mode

Mock mode is controlled by `VITE_USE_MOCK_API`.

When mock mode is enabled, some frontend features use local mock data from:

```text
src/mocks/images.ts
```

Mocked parts include:

- image search;
- search filter options;
- image details;
- similar images;
- creating an image analysis response.

Mock mode does not fully replace the backend for all features. Authentication, collections, fetching analysis history and reading a single saved analysis record still depend on the real backend API.

For normal full-system usage, keep mock mode disabled:

```env
VITE_USE_MOCK_API=false
```

## Local development

Install dependencies:

```bash
npm install
```

Run the Vite development server:

```bash
npm run dev
```

By default, Vite serves the application on its own development port. The frontend expects the backend at the URL configured in `VITE_API_BASE_URL`.

For local development with the real backend, use an `.env` file similar to:

```env
VITE_API_BASE_URL=http://localhost:8081
VITE_USE_MOCK_API=false
```

Then open the URL printed by Vite in the terminal.

## Build

Create a production build:

```bash
npm run build
```

The build script runs TypeScript build checks and then creates the Vite production output:

```text
tsc -b && vite build
```

The generated files are written to:

```text
dist/
```

## Preview production build locally

After building, run:

```bash
npm run preview
```

This serves the built frontend locally using Vite preview.

## Linting

Run ESLint:

```bash
npm run lint
```

The ESLint configuration is in:

```text
eslint.config.js
```

## Docker

The Dockerfile uses a two-stage build:

1. `node:20-alpine` builds the Vite application.
2. `nginx:alpine` serves the generated static files.

Build the image from the `frontend-web` directory:

```bash
docker build -t mars-frontend-web .
```

Run it:

```bash
docker run --rm -p 3000:80 mars-frontend-web
```

The container serves the app through Nginx on port `80` inside the container.

## Docker Compose

In the root `docker-compose.yml`, the service is named `frontend-web` and exposes the Nginx container on host port `3000`:

```text
127.0.0.1:3000 -> container port 80
```

The compose service depends on `backend-web`.

Current compose build args include:

```yaml
args:
  VITE_API_URL: /api
```

At the moment, the frontend code reads `VITE_API_BASE_URL`, not `VITE_API_URL`. This means the compose build arg does not affect API requests unless the code or Docker build configuration is changed.

If the project should use `/api` from the same origin in Docker/Nginx, the code should read that variable or the compose arg should be renamed to `VITE_API_BASE_URL`. Nginx would also need a proxy rule for `/api`, because the current `nginx.conf` only serves static frontend files and falls back to `index.html`.

## Nginx configuration

The current `nginx.conf` is simple:

```nginx
location / {
    try_files $uri /index.html;
}
```

This is required for React Router browser routes such as `/search`, `/collections`, or `/images/:imageId`. Direct browser refreshes on these paths still return the frontend app instead of a 404.

The config does not currently proxy API requests.

## Data mapping notes

Search results and image details are mapped into the same UI type: `CatalogImage`.

Some fields can be missing in backend responses. The mapper uses safe fallback values such as:

- `Unknown mission`
- `Unknown instrument`
- `Unknown target`
- `Planetary image`

This keeps the UI stable when archive metadata is incomplete.

## Export behavior

Analysis export is implemented in the browser.

JSON export saves the full `AnalysisRecord` object as formatted JSON.

PDF export includes:

- record ID;
- image ID;
- analyzed time;
- model;
- response time when available;
- user prompt;
- generated answer;
- image metadata;
- usage metadata when available.

The generated filename is created from the analysis record and export format in `exportAnalysisRecord.ts`.

## Common issues

### The app redirects to login after opening

This usually means there is no valid token in local storage or the backend rejected the token. Log in again and check that `backend-web` is reachable through `VITE_API_BASE_URL`.

### Search returns mock images instead of real catalog data

Check `VITE_USE_MOCK_API`. It must be exactly:

```env
VITE_USE_MOCK_API=false
```

Any missing or different value enables mock mode.

### API requests go to the wrong host

Check `VITE_API_BASE_URL`. Vite embeds this value during build, so changing it after building the static files will not update the already built frontend.

### Docker build arg does not change the API URL

The Dockerfile currently defines `VITE_API_URL`, but the application reads `VITE_API_BASE_URL`. Use `VITE_API_BASE_URL` consistently if the API URL should be controlled during Docker builds.

### Browser refresh returns the app instead of a page-specific file

This is expected. React Router handles routes in the browser, and Nginx is configured to return `index.html` for unknown frontend paths.

## Notes for future changes

- Keep API endpoint paths aligned with `backend-web`.
- Keep DTO mappers in `features/images/mappers.ts` updated when backend image response shapes change.
- Be careful when renaming environment variables. Vite only exposes variables with the `VITE_` prefix, and values are embedded at build time.
- If same-origin API calls are preferred in production, add an Nginx proxy rule and use a relative API base URL consistently.
- Do not store secrets in frontend environment variables. Vite variables are visible in the browser bundle.
