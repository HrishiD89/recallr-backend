# Recallr — Design & Figma MCP Rules

Last verified: 2026-12-02, against the backend repo, Figma file
`j6tV8e5umIDO7UBFLwtL7j`, and the connected Figma MCP server.

This file is the operating contract for designing, building, and syncing the
Recallr UI with Figma over MCP. Read it before touching Figma or writing
frontend code.

> **Reality check.** This repository is the Spring Boot backend only. The frontend is a
> separate repo at `../recallr-fe`, with its own `AGENTS.md` and `DESIGN.md`. Where they
> disagree with the frontend sections below, which were written before it existed, the
> frontend repo wins.

---

## 0. Sources of truth

Resolve conflicts in this order:

1. **`docs/DESIGN_SPEC.md`** — tokens, component measurements, screen content,
   accessibility and copy rules. If a screen is not in Figma yet, this wins.
2. **The Figma file** — actual variables, text styles, and component variants.
   Node IDs below are a snapshot and may change.
3. **`docs/FRONTEND_MVP_PLAN.md`** — routes, features, API mapping, stack.
4. Older prose (`ARCHITECTURE_GUIDE.md` §4/§7 in particular) for backend
   behaviour. Where the frontend plan and architecture guide disagree, this file
   and the design spec win for UI decisions.

Never invent a token, variant, endpoint, or asset that is not in one of these.

Figma file: <https://www.figma.com/design/j6tV8e5umIDO7UBFLwtL7j>
Pages: `Screens` (`0:1`), `Components` (`1:3`).

---

## 1. Design system structure

### 1.1 Where tokens live

- **Figma:** one variable collection named `Recallr` (`VariableCollectionId:1:4`),
  mode `Light`. Colour variables are bound to fills, strokes, and text fills.
  Spacing/radius variables exist but most component spacing is still literal.
- **Written contract:** `docs/DESIGN_SPEC.md` §2.
- **Code:** not created yet. When the frontend lands, define the tokens once as
  CSS custom properties, then expose them to Tailwind. No other source.

There is **no token transformation system** (no Style Dictionary, no Tokens
Studio). Do not add one for the MVP. Keep the three representations in sync by
hand and update this file when they change.

### 1.2 Colour tokens

| Figma variable | Value | CSS variable | Tailwind key | Use |
|---|---|---|---|---|
| `color/paper` | `#FBF8F3` | `--color-paper` | `paper` | App background |
| `color/surface` | `#FFFFFF` | `--color-surface` | `surface` | Cards, inputs, sidebar items |
| `color/ink` | `#17150F` | `--color-ink` | `ink` | Primary text, active chip |
| `color/muted` | `#6F6A60` | `--color-muted` | `muted` | Meta, placeholder, icons |
| `color/line` | `#E7E0D4` | `--color-line` | `line` | Borders, dividers, track |
| `color/accent` | `#1F6F5C` | `--color-accent` | `accent` | Primary button, ready dot, links |
| `color/accentSoft` | `#E8F1ED` | `--color-accent-soft` | `accent-soft` | Ready badge, active nav |
| `color/warn` | `#B45309` | `--color-warn` | `warn` | Processing state, retry |
| `color/danger` | `#B42318` | `--color-danger` | `danger` | Failed state, delete |
| `color/white` | `#FFFFFF` | `--color-white` | `white` | Text on accent/ink |

Rules: one accent for action and ready state; colour encodes state only; no
gradients, no second accent, no tinted near-black, no illustration.

### 1.3 Type styles (local Figma text styles)

| Style | Family / weight | Size / line | Tracking | Use |
|---|---|---|---|---|
| `Display/XL` | Fraunces Regular | 44 / 48 | −0.5 | Login wordmark, empty-state headings |
| `Heading/L` | Fraunces Regular | 28 / 34 | −0.2 | Page titles |
| `Heading/M` | Inter Semi Bold | 17 / 24 | 0 | Section titles, item title |
| `Body/M` | Inter Regular | 14 / 20 | 0 | Default body |
| `Body/M Strong` | Inter Medium | 14 / 20 | 0 | Buttons, card titles, nav |
| `Body/S` | Inter Regular | 13 / 18 | 0 | Meta rows, settings |
| `Body/S Strong` | Inter Medium | 13 / 18 | 0 | Source titles, chips |
| `Body/XS` | Inter Medium | 11 / 14 | 0 | Badges, timestamps, usage |

Two families only. Weights are the emphasis tool. Serif is never body copy.
Fraunces uses `variationSettings {wght:400, WONK:1, SOFT:0}`.

### 1.4 Space, radius, elevation

| Figma variable | Value | Use |
|---|---|---|
| `space/xs` | 4 | Icon-to-label, badge inner |
| `space/sm` | 8 | Chip inner, row gaps |
| `space/md` | 12 | Card inner gaps |
| `space/lg` | 16 | Card padding, section gaps |
| `space/xl` | 24 | Between page sections |
| `space/xxl` | 32 | Page padding |
| `radius/control` | 8 | Buttons, inputs, thumbs |
| `radius/card` | 10 | Cards, panels |
| pill | 100 | Chips, badges |
| `Shadow/Card` | `0 1 2 rgba(23,21,15,.06)` | Cards only |

Exactly one shadow in the whole system. Borders carry structure.

---

## 2. Component library

### 2.1 Figma inventory (snapshot)

| Component | Node | Variants / properties | Size | Notes |
|---|---|---|---|---|
| `Button` | `2:6` | `Style=Primary` (`2:2`), `Style=Secondary` (`2:4`) | hug ≈ 87×40 | No text property; label is edited on the child text |
| `Input/Link` | `2:7` | none | 560×42 | Has a leading search icon; hide per instance when not a search field |
| `Badge/Status` | `2:23` | `State=Ready` (`2:11`), `Pending` (`2:14`), `Processing` (`2:17`), `Failed` (`2:20`) | 22–24 high | Ready has no stroke; others use line stroke |
| `Chip/Filter` | `2:28` | `State=Active` (`2:24`), `Inactive` (`2:26`) | 30–32 high | Label edited on the text child |
| `Usage/Bar` | `2:29` | none | 180×10 | Label row + 4 px track; hide for PRO |
| `Card/Content` | `8:35` | `State=Ready` (`8:2`), `Pending` (`8:10`), `Processing` (`8:18`), `Failed` (`8:26`); props `Title`, `Meta` | 720×76 | Thumb 44, radius 10, shadow; Failed shows Retry + delete |
| `Card/Source` | `8:36` | props `Index`, `Title`, `Domain` | 660×56 | Citation card; index chip 24; arrow-up-right |
| `Sidebar` | `8:44` | none | 220×900 | Wordmark + dot, 3 nav rows, usage bar, user row, right border |
| `Toast` | `8:79` | `Kind=Message` (`8:74`), `Kind=Error` (`8:76`); prop `Message` | 420 wide | Ink fill, paper text; error prefix is a danger dot |
| `EmptyState` | `8:80` | props `Title`, `Body` | 420 wide | Centered serif title at 32 + one muted sentence |

Component naming: `Button`, `Input/Link`, `Badge/Status`, `Chip/Filter`,
`Usage/Bar`, `Card/Content`, `Card/Source`, `Sidebar`, `Toast`, `EmptyState`.
Variant property names: `Style`, `State`, `Kind`. Text properties: `Title`,
`Meta`, `Index`, `Domain`, `Body`, `Message`.

### 2.2 Code architecture (planned)

No component kit, no icon library, no Storybook. Components are small local
files with typed props; variants map to props, not separate files.

```
src/components/
  AppShell.tsx       sidebar (≥768) / bottom tabs
  AddLinkBar.tsx
  ContentCard.tsx    readOnly?: boolean; status; title/meta
  StatusBadge.tsx    state: "READY" | "PENDING" | "PROCESSING" | "FAILED"
  SourceCard.tsx     index/title/domain
  Citations.tsx      splits "[N]" markers, matching sources[].number
  UsageBar.tsx       used/limit; hidden when limit is MAX_VALUE
  Toast.tsx          one slot via context
  EmptyState.tsx     title/body/action
  Skeletons.tsx
```

Rules:

- `ContentCard` is the only card used by Library, Share, and search results;
  `readOnly` removes the click affordance on the card body but keeps opening the
  original URL.
- Failed content offers **Retry** (re-POST the same URL) and **Delete**
  (confirm). Ready content never shows a retry affordance.
- `UsageBar` hides when `bookmarkLimit === Integer.MAX_VALUE` (PRO). Always
  render counts as `4 / 20` with spaces.
- `Citations` is text-splitting only. Do not add a markdown renderer; the
  backend returns plain text with `[N]`, where N is a `sources[].number`.
- `Toast` is a single-slot context. `429` messages are surfaced verbatim.
- All icon-only buttons get `aria-label`; delete always confirms.

### 2.3 Documentation

The design spec is the documentation. There is no component playground. When a
component changes, update its row in `docs/DESIGN_SPEC.md` §3 and the inventory
above.

---

## 3. Frameworks and libraries

### 3.1 What exists here

- Java 21, Spring Boot 3.3.0, Maven wrapper (`mvnw.cmd`).
- Spring Web, Security (JWT resource server), Data JPA, Validation, WebFlux
  (`WebClient` for text extraction), PostgreSQL + pgvector, Flyway, Lombok, jsoup.
- Deploy: Docker / Render manifest; CI builds on `dev` and `main`.

### 3.2 What the UI will use (agreed, not installed)

- **Vite + React + TypeScript** SPA.
- **Tailwind CSS** for styling.
- **@tanstack/react-query** for caching and 3 s status polling.
- **react-router-dom** for six routes.
- No form library, no state library, no component kit, no markdown renderer, no
  icon library, no dark mode, no SSR.

### 3.2.1 AI models

All AI calls go through OpenRouter (`OPENROUTER_API_KEY`). Models and providers are listed in
`src/main/resources/ai.properties`; users pick a chat model from that list,
or add their own API key and favorite models in Settings (`domain/ai/`, needs `AI_KEY_SECRET`). Changing
`ai.embedding.model` needs one start with `AI_REEMBED_ON_START=true`, because vectors from
different models cannot be compared.

### 3.3 API contract the UI depends on

Base: `VITE_API_BASE_URL`, default `http://localhost:8080`. Auth:
`Authorization: Bearer <token>`; JWT expires in 24 h with no refresh.

| Call | Path | Notes |
|---|---|---|
| Sign up / in | `POST /api/v1/signup`, `POST /api/v1/signin` | `{username,password}` → `{token,message}` |
| Me | `GET /api/v1/me` | `username, tier, shareToken, bookmarkSavesUsed, bookmarkLimit, ragQueriesUsed, ragLimit, totalBookmarks, totalRagQueries` |
| List | `GET /api/v1/content` | no pagination, no query params |
| Save | `POST /api/v1/content` `{url}` | slow (~50 s worst case); 429 is expected |
| Item | `GET /api/v1/content/{id}` | 404 → back to `/` |
| Read | `PATCH /api/v1/content/{id}/read` | returns updated content |
| Delete | `DELETE /api/v1/content/{id}` | 204 |
| Chats | `GET, POST /api/v1/chat/conversations`; `GET, PATCH, DELETE …/{id}` | saved chats; `?contentId=` lists one item's chats, `?before=` pages messages |
| Ask in a chat | `POST /api/v1/chat/conversations/{id}/messages` `{question}` | `{conversation, userMessage, assistantMessage}` |
| Suggest | `POST /api/v1/chat/conversations/{id}/suggestions` | 3 questions; uses 1 question of the daily quota |
| Save note | `POST /api/v1/chat/messages/{id}/note` | answer becomes a `NOTE` item with a null `url`; never shown on share links |
| Chat models | `GET /api/v1/chat/models` | the user's favorites (`ownKey: true`), then `ai.properties` |
| AI settings | `GET /api/v1/ai/settings` | providers, key hints (never the key), favorites |
| Own API key | `PUT, DELETE /api/v1/ai/keys/{provider}` | `{apiKey}`; checked with the provider, stored encrypted |
| Provider models | `GET /api/v1/ai/providers/{provider}/models` | needs a saved key |
| Favorites | `POST /api/v1/ai/favorites`; `DELETE …/{id}` | the first one is the default chat model |
| Ask once | `POST /api/v1/rag/query` `{query,topK,contentId?}` | `{answer, sources[]}` |
| Share view | `GET /api/v1/share/{token}` | public, no auth header |
| Share generate | `POST /api/v1/share/generate` | returns relative `/share/{token}` |
| Share revoke | `DELETE /api/v1/share/revoke` | |

`ContentResponse`: `id, url, embedUrl, title, thumbnailUrl, type, processingStatus,
read, createdAt, author, description, wordCount`. `type` is one of `YOUTUBE,
TWITTER, INSTAGRAM, ARTICLE, OTHER, NOTE`; `processingStatus` is `PENDING,
PROCESSING, READY, FAILED`. `RagSourceDTO`: `number, contentId, title, url, chunkIndex,
distance`.

CORS (dev): `http://localhost:4173/`, `http://localhost:5175/`, plus a Chrome
extension origin. Vite's default `5173` is **not** allowed — run on 5175 or add
the origin. CORS parsing does not trim whitespace.

---

## 4. Asset management

- No images, fonts, or static files are stored in this repo. The backend serves
  JSON only.
- Article/video imagery comes from the API: `thumbnailUrl` and `embedUrl`.
  YouTube items render a 16:9 `embedUrl` frame with radius 10; everything else
  uses a 44 px line-filled thumbnail block. Never hotlink a thumbnail that is
  absent from the response — fall back to the placeholder.
- Typography assets: Fraunces and Inter are not in the repo. When the frontend
  is created, load them once (self-hosted `woff2` preferred, Google Fonts
  acceptable for MVP) and set `font-family` from the token layer. Do not add a
  third family.
- No CDN configuration exists. A Vite build with hashed assets on
  Vercel/Netlify is the plan; set `VITE_API_BASE_URL` and add the deployed
  origin to `CORS_ALLOWED_ORIGINS`.
- In Figma, content images must be real editable layers, not a flattened
  screenshot of the app. If imagery is needed, use `upload_assets` or
  `generate_image`; never use a full-screen capture as the deliverable.

---

## 5. Icon system

- No icon package. Icons are **inline SVG** components, 16 × 16, stroke
  `1.15–1.2`, round caps and joins, `fill="none"`.
- Use `currentColor` in TSX; in Figma the sidebar/action icons use the resolved
  token hex (`#1F6F5C` active, `#6F6A60` muted) because icon strokes are not yet
  variable-bound.
- Naming: `IconLibrary`, `IconChat`, `IconSettings`, `IconArrowUpRight`,
  `IconTrash`, `IconChevronLeft`, `IconSend`, `IconSearch`. File-per-icon or a
  single `icons.tsx`; match whichever the frontend establishes.
- Icons are decorative unless they are the only label. Icon-only controls need
  `aria-label` and a ≥32 × 32 hit area.
- Do not replace these with Lucide/Heroicons/Feather; the plan explicitly rules
  out an icon library. Do not draw icons from rotated line primitives in Figma —
  use SVG paths or the existing vector.

```tsx
export function IconArrowUpRight(props: React.SVGProps<SVGSVGElement>) {
  return (
    <svg width="16" height="16" viewBox="0 0 16 16" fill="none"
         aria-hidden="true" {...props}>
      <path d="M4.75 11.25 11.25 4.75M5.4 4.75h5.85v5.85"
            stroke="currentColor" strokeWidth="1.2"
            strokeLinecap="round" strokeLinejoin="round" />
    </svg>
  );
}
```

---

## 6. Styling approach

### 6.1 Method

- Tailwind utilities plus a small set of CSS custom properties for tokens.
- Global CSS: reset, `body` background `paper`, text `ink`, font smoothing,
  base focus style.
- No CSS Modules, no styled-components, no CSS-in-JS, no dark mode, no glass, no
  gradients, no extra shadows.
- Responsive: one breakpoint, `md` = 768 px. Below it the sidebar becomes a
  56 px top bar + 56 px bottom tab bar, page padding 16, cards full width.
- Page columns: max 720 (Library list, Item, Settings, Share), 660 (Chat thread).
- Motion: 120 ms hover/focus, 180 ms enter, 240 ms page fade, easing
  `cubic-bezier(.2,0,0,1)`. Reduced motion sets durations to 0. Only the
  Processing dot loops.
- Focus: 2 px accent ring at 2 px offset on every interactive element,
  including cards.

### 6.2 Token bridge (target)

```css
/* src/styles/tokens.css */
:root {
  --color-paper: #fbf8f3;
  --color-surface: #ffffff;
  --color-ink: #17150f;
  --color-muted: #6f6a60;
  --color-line: #e7e0d4;
  --color-accent: #1f6f5c;
  --color-accent-soft: #e8f1ed;
  --color-warn: #b45309;
  --color-danger: #b42318;

  --radius-control: 8px;
  --radius-card: 10px;
  --shadow-card: 0 1px 2px rgb(23 21 15 / 0.06);

  --font-display: "Fraunces", Georgia, serif;
  --font-ui: "Inter", system-ui, -apple-system, "Segoe UI", sans-serif;

  --text-display: 44px/48px var(--font-display);
  --text-h1: 28px/34px var(--font-display);
  --text-h2: 17px/24px var(--font-ui);
  --text-body: 14px/20px var(--font-ui);
  --text-small: 13px/18px var(--font-ui);
  --text-micro: 11px/14px var(--font-ui);
}
```

Map the same names in the Tailwind theme (`colors`, `borderRadius`, `boxShadow`,
`fontFamily`, `spacing`). Never write a raw hex or arbitrary radius in a
component; use the token class.

### 6.3 Component pattern (target)

```tsx
// src/components/StatusBadge.tsx
const styles = {
  READY: "bg-accent-soft text-accent",
  PENDING: "bg-surface text-muted border border-line",
  PROCESSING: "bg-surface text-warn border border-line",
  FAILED: "bg-surface text-danger border border-line",
} as const;

export function StatusBadge({ state }: { state: keyof typeof styles }) {
  return (
    <span className={`inline-flex h-[22px] items-center gap-1.5 rounded-full px-2 text-[11px] font-medium ${styles[state]}`}>
      <span className="size-1.5 rounded-full bg-current" />
      {label[state]}
    </span>
  );
}
```

Match the Figma variant values in code (`READY`, `PENDING`, `PROCESSING`,
`FAILED` — uppercase backend enum values), and the Figma labels in UI copy
(`Ready`, `Pending`, …). Colours are a class map, not inline styles.

---

## 7. Project structure

### 7.1 Current backend

```
src/main/java/com/recallr/
  config/        Security, CORS, JWT, RSA, OpenAPI, HTTP clients
  domain/auth/   AuthController, User, UserResponse
  domain/content/ContentController, ShareController, ContentService, DTOs, extractors
  domain/quota/  QuotaService, UserQuota, UserTier
  domain/chat/   ChatController, ChatService, Conversation, ChatMessage, modes and styles
  domain/rag/    RagController, RagQueryService, search, chunking, DTOs
  infrastructure/ai/   AiClient, OpenRouterClient, AiProperties
  common/        GlobalExceptionHandler, TsidGenerator
src/main/resources/db/migration/   Flyway V1–V10
docs/            DESIGN_SPEC.md, FRONTEND_MVP_PLAN.md, ARCHITECTURE_GUIDE.md
```

### 7.2 Planned frontend (from the MVP plan)

```
src/
  main.tsx  App.tsx
  lib/api.ts  lib/auth.tsx  lib/format.ts
  hooks/useContent.ts  hooks/useRag.ts
  components/…  pages/Login.tsx Library.tsx Item.tsx Chat.tsx Settings.tsx Share.tsx
```

Feature organisation is by page + shared component, not by atomic-design layers.
Keep API calls in `lib/api.ts` and hooks; components never call `fetch`
directly. Query keys: `["me"]`, `["content"]`, `["content", id]`,
`["share", token]`.

---

## 8. Figma MCP integration workflow

### 8.1 Connection

- Server: remote `https://mcp.figma.com/mcp`, OAuth, configured in
  `~/.config/opencode/opencode.json` under `mcp.figma`.
- In Code Mode, call tools as `tools.figma.*`. If a tool is missing, search for
  it; do not guess names.
- Sign-in is interactive: if status is `needs authentication`, ask the user to
  run `/mcps` and select `figma`.

### 8.2 Non-negotiable tool rules

1. Load `skill://figma/figma-use/SKILL.md` before any `use_figma` call.
   Load `skill://figma/figma-generate-design/SKILL.md` for any composed UI.
   Load `skill://figma/figma-design-to-code/SKILL.md` before
   `get_design_context`.
2. Call `create_session({fileKey, description})` first and pass the returned
   `sessionId` to every subsequent file call.
3. One `figma.setCurrentPageAsync` per `use_figma` call. Fan multi-page work out
   as parallel calls, never a loop.
4. Use design-system assets: variables for colour, local text styles for type,
   instances for components. Do not detach instances or hardcode hex.
5. Return all created/mutated node IDs from every write script. Screenshot the
   composition for visual QA; one post-fix screenshot is the final check.
6. Paints use `{r,g,b}` in 0–1; variable values use `{r,g,b,a}`; opacity lives
   on the paint, never inside `color`.
7. Load fonts before writing text: `Fraunces Regular`,
   `Inter Regular/Medium/Semi Bold`. Use the canonical recipe.
8. If a Figma tool returns something you must work around, call
   `send_feedback` once, then continue.

### 8.3 Design → code

1. `create_session` on the file.
2. `get_metadata` for structure, `get_screenshot` for the visual.
3. Load the design-to-code skill, then `get_design_context` for the specific
   node. Treat its output as a **reference**, not paste-ready code.
4. Map to the existing components and token classes in this doc; reuse
   `ContentCard`, `StatusBadge`, `SourceCard`, `UsageBar` rather than creating
   new primitives.
5. Keep the Figma copy (sentence case, no exclamation marks, `4 / 20`,
   relative time under 7 days, then `12 Mar`).

### 8.4 Code → Figma

1. `create_session`; `create_new_file` only if there is no target file.
2. `search_design_system` / `get_libraries` first. Reuse the components in §2.1.
3. Build with auto-layout, variable-bound fills/strokes, and text styles.
4. Compose screens from instances (`Card/Content`, `Badge/Status`,
   `Sidebar`, …). Only the card/empty-state/error content differs.
5. Screenshot and inspect for clipped text, wrong radii, and drifting spacing.
   Fix before adding the next screen.
6. Keep `Screens` for frames (1440×900 desktop, 390×844 mobile, 80 px gutters)
   and `Components` for masters. Do not mix them.

### 8.5 Figma → code map

| Figma node | Target file | Props |
|---|---|---|
| `Button` | `components/Button.tsx` | `variant: "primary" \| "secondary"`, `disabled`, `children` |
| `Input/Link` | `components/Input.tsx` | `placeholder`, `error?`, `leadingIcon?` |
| `Badge/Status` | `components/StatusBadge.tsx` | `state` |
| `Chip/Filter` | `components/Chip.tsx` | `active`, `onClick` |
| `Usage/Bar` | `components/UsageBar.tsx` | `used`, `limit` |
| `Card/Content` | `components/ContentCard.tsx` | `item`, `readOnly?` |
| `Card/Source` | `components/SourceCard.tsx` | `index`, `title`, `domain`, `href` |
| `Sidebar` | `components/AppShell.tsx` | — |
| `Toast` | `components/Toast.tsx` | `kind`, `message` |
| `EmptyState` | `components/EmptyState.tsx` | `title`, `body`, `action?` |

---

## 9. Do / Don't

**Do**

- Use the token variables and the eight text styles for every new node.
- Keep one accent, borders over shadows, and 720/660 px content columns.
- Preserve sentence case and the plain, directional copy voice.
- Keep hit targets ≥32 × 32 and a 2 px accent focus ring.
- Update `docs/DESIGN_SPEC.md` and this file when a token or component changes.
- Surface backend `429`/`400` messages verbatim in a toast.

**Don't**

- Hardcode hex, add a second accent, gradients, glass, blur, or a third font.
- Add dark mode, an icon library, a component kit, a markdown renderer, or a
  form/state library.
- Detach Figma instances or paste `get_design_context` output without adapting
  it to the project tokens.
- Flatten a full UI screenshot into the Figma deliverable.
- Invent endpoints, fields, variants, or error messages.
- Add `frontend/` or React files to this backend repo without confirming the
  repo-location decision.

---

## 10. Known divergences and risks

- **§3.2, §6 and §7.2 predate the frontend.** Check `../recallr-fe` before relying on them.
- **Spec vs drawn sizes drift.** The written spec says Input 44 high, Chip 28,
  stroked badges 22, secondary button 40. The Figma components measure 42, 30/32,
  24, and 42 respectively because of stroke/padding math. Follow the Figma
  component when instancing; fix the spec or the component deliberately, not
  implicitly.
- **Spacing is not variable-bound** in the existing components; colour and radius
  are. New work should bind what exists; do not restructure the masters casually.
- **Buttons, chips, and inputs lack text component properties.** Instances
  override the child text directly. Add text properties before the library grows.
- **Screens are not drawn yet** (as of 2026-12-02, `Screens` page is empty). The
  build order is: components → six desktop frames → Library/Chat mobile.
- **Contrast was computed by hand**, not verified with a checker: ink/paper
  14.8:1, muted/paper 4.9:1, accent/white 4.6:1, white/accent 4.9:1. Re-verify
  if any token changes.
- **Two representations of tokens** (spec table + Figma variables) can drift.
  There is no automated sync.
- **Sharing exposes the whole library.** The UI must warn before generating a
  link.
- **JWT lasts 24 h with no refresh.** A 401 anywhere clears the token and
  redirects to `/login`.

---

## 11. Maintenance

When you change a token: update the Figma variable, `docs/DESIGN_SPEC.md` §2, the
Tailwind/CSS token layer (once it exists), and the table in §1 here.

When you add or change a component: update the Figma master and variant
properties, the component table in `docs/DESIGN_SPEC.md` §3, the inventory in
§2.1, and the mapping in §8.5.

When you build a screen: add the frame to `Screens`, name it by route
(`Login`, `Library`, `Item`, `Chat`, `Settings`, `Share`), and screenshot it for
review. Keep generated reference captures out of the final file.
