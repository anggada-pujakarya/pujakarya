<p align="center"><img src="docs/logo.jpg" width="220" alt="PUJAKARYA"></p>

# PUJAKARYA

An Android app for the PUJAKARYA team to keep company records of published content and to share
references, ideas and daily trends. Everything lands in one Google Sheet and Google Drive owned by the company.

**Features**

- **Content records**: log every published piece (platform, format, date, link, campaign) and add
  performance numbers over time (views, reach, likes, comments, shares, saves, watch time), typed in or
  filled from insights screenshots that the phone reads on its own (Google ML Kit, offline, free).
- **References**: share links, images and videos. Media upload to the company Drive folders, links go to the Sheet.
  Share straight from Instagram, TikTok, YouTube or the gallery with **Share → Save to PUJAKARYA**.
- **Ideas**: long form, short form, programs and offline events, tagged with one or more topics
  (24 common social-media categories in English and Indonesian, editable in the Sheet, or your own), reference links and image/video
  attachments up to 50 MB each.
- **Daily idea quota**: everyone submits at least 5 ideas a day (Super Admins exempt), with progress in the app,
  a 19:00 reminder notification, and a team overview for admins.
- **Idea bank**: search and filter by keyword, category, status, submitter and date; a status pipeline
  (New → Approved → In production → Published, or Rejected with a note); content logged from an idea links back to it
  with its performance.
- **Weekly target**: 35 ideas per week (deadline Friday 19:00 WIB) with a Friday 16:00 WIB reminder; all timestamps in WIB.
- **Daily Drive backup** of the Sheet (keeps the last 30 copies).
- **Idea approval**: Super Admins tick ideas and tap **Confirm**; the submitter gets a
  "Your idea is good!" notification (checked about every 30 minutes and whenever the app opens).
- **Trend tracker**: log what you spot each day, browse by date, and see the topics trending across the team this week.
- **Sign-in**: Google account or employee ID + password (salted hashes, forced change of the starting password).
- **Roles**: Super Admin, Admin, Employee and Client. Employees edit their own entries for 48 hours (ideas while still New);
  admins edit any entry. Every edit is stamped with who and when.
- **Clients**: one row per brand in the Clients tab; records carry a Client field; Super Admins share chosen ideas with
  a client. Clients sign in with Google and see only their own brand on the **client portal** (`portal/`, GitHub Pages).
- **Calendar**: Hari Libur Nasional, Cuti Bersama, Hari Kebangsaan, Promo Belanja, Gajian, seasons (Ramadan, Mudik, Nataru)
  and worldwide days, shared or per client, with countdowns on Home.
- **Radar**: swipe between Team Finds, the Inspiration feed (plus news on each client's category and competitors), Saved
  references, Insights, the Calendar and Alat Riset, a shelf of free official research tools (Cek TKDN, Cek Sertifikat Postel,
  Google Trends, Meta Ad Library, TikTok Top Ads, Cek BPOM, Cek Sertifikat Halal), tech first.
- **Insights**: what we saw, what it means, the test to run; ideas link to the insight behind them.
- **Clients**: a page per brand with results and engagement rate, dates, insights, ideas, finds, news and research links,
  and **Copy for Claude** to paste the brand's evidence into Claude.
- **English / Bahasa Indonesia** switch and six text sizes (Smallest to Largest).
- **Phones, foldables and tablets**: one column on phones and the folded cover screen, a side rail and multi-column
  lists when unfolded (e.g. Galaxy Z Fold), comfortable reading width for forms.
- **In-app updates** from this repo's GitHub Releases.

**How it fits together**

```
Android app ──JSON──▶ Apps Script web app (runs as the Sheet owner) ──▶ Google Sheet tabs
     │                         │
     └──── file bytes ─────────┴─ resumable upload session ──▶ Google Drive folders
GitHub Actions ── tag vX.Y.Z ──▶ signed APK on GitHub Releases ──▶ in-app update
```

- `app/`: Kotlin + Jetpack Compose app (`com.pujakarya.tracker`), min Android 8.0.
- `backend/`: the Google Apps Script backend (`Code.gs`, `appsscript.json`).
- `portal/`: the client portal (static HTML/CSS/JS, no build step), published by `.github/workflows/pages.yml`.
- `.github/workflows/`: CI build on every push, signed release on every `v*.*.*` tag.

**Set-up**: see [docs/SETUP.md](docs/SETUP.md).

**Brand**: colours from the logo (sky `#7FB8DA` fading to slate `#4A6274` on paper `#F0EFEB`),
Fraunces for headings and Garuda for text. See [licenses/](licenses/).
