# PUJAKARYA: rules for anyone (or any AI) changing this repo

- **$0 to run.** The app and backend must stay free: Google Sheets + Apps Script (backend), Google Drive (files),
  GitHub Actions + Releases (builds, updates), GitHub Pages (client portal). Don't add a service that needs a card,
  a paid tier or a new account to keep working.
- **Official sources only.** Use public APIs, RSS and official pages (Google Trends/News RSS, Wikipedia, YouTube Data API,
  oEmbed, Meta Ad Library links). No scraping of Instagram, TikTok, X or marketplaces.
- **Privacy (UU 27/2022).** Records describe what people say, never names, handles or phone numbers of members of the public.
  Client views and "Copy for Claude" never include contact emails or who on the team logged what.
- **No AI inside the app.** Claude works outside it (Copy for Claude, Claude's Google Sheets connector). No AI keys in the app or backend.
- **Secrets stay out of this public repo.** Super Admin emails, folder IDs, quotas and API keys live in Apps Script
  Script Properties (see the header of `backend/Code.gs` and `docs/SETUP.md`).
- **The backend has the final say on access.** `canEdit_`, `APPEND_ROLES`, `CLIENT_ACTIONS` and `CLIENT_VIEW` in `backend/Code.gs`;
  the app's `Access` object only mirrors them to hide buttons.
- **Wording.** Form labels in Title Case in English and Indonesian (`ui/I18n.kt` holds the Indonesian); casual, upbeat prompts;
  "Long-form"/"Short-form". Every new user-facing string gets an Indonesian translation.
- **Checks.** `./gradlew testDebugUnitTest assembleDebug` (CI runs these plus `assembleRelease` on every push).
