# Vibeathon Cursor setup

Workspace: open **`Vibeathon/Vibeathon`** in Cursor so project MCP and rules apply.

## 1. Credentials (you provide — not stored in repo)

1. Copy `.env.example` → `.env`
2. Add **Supabase Personal Access Token**: [Account tokens](https://supabase.com/dashboard/account/tokens) → `SUPABASE_ACCESS_TOKEN=`
3. *(Optional)* **Context7 API key** for higher doc lookup limits → `CONTEXT7_API_KEY=`  
   Default `context7` MCP works without a key at lower rate limits. For auth, add to `.cursor/mcp.json` under `context7`:

```json
"headers": {
  "Authorization": "Bearer ${env:CONTEXT7_API_KEY}"
}
```

(Requires `CONTEXT7_API_KEY` in your system environment or ensure Cursor loads it; remote MCP does not use `envFile`.)

## 2. MCP servers (`.cursor/mcp.json`)

| Server | Purpose | Connect check |
|--------|---------|----------------|
| **context7** | Library/docs | Green in **Settings → Tools & MCP** |
| **playwright** | Browser / journey tests | Green after first `npx` fetch |
| **supabase** | Supabase projects & SQL | Green only when `.env` has valid `SUPABASE_ACCESS_TOKEN` |

After editing `.env` or `mcp.json`: **refresh MCP** or restart Cursor.

## 3. Verify locally

```powershell
npm install
npm run playwright:install
npm run verify:setup
```

## 4. Cursor agent settings (manual)

- Mode: **Agent**
- Model: **Grok** (Composer)
- Rules: loaded from `.cursor/rules/` automatically

## 5. Hackathon app (later — not part of this setup)

When the problem statement arrives:

```powershell
npm create vite@latest app -- --template react
cd app
npm install @supabase/supabase-js
# optional: npm install -D tailwindcss @tailwindcss/vite
```

Put `VITE_SUPABASE_URL` and `VITE_SUPABASE_ANON_KEY` in the app `.env` (from Supabase project Settings → API).

## Note on older practice code

The parent folder `../frontend` and `../backend` are a **Spring Boot + React** practice stack. This Vibeathon workspace is configured for **React + Vite + Supabase** as specified in `vibeathon-setup.json`.