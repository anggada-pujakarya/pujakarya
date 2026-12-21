# PUJAKARYA app setup

You only need **free** services. Everything below is done once by the admin.
It takes about 30–45 minutes the first time.

| What | Where | Cost |
|---|---|---|
| Records (Sheet) and uploads (Drive) | Your Google account | Free (Drive storage counts against your 15 GB, or your Workspace quota) |
| Backend that writes to the Sheet / Drive | Google Apps Script, bound to the Sheet | Free |
| "Sign in with Google" | Google Cloud project with one OAuth client | Free |
| APK builds, releases and in-app updates | GitHub Actions + GitHub Releases (public repo) | Free |
| Client portal (web) | GitHub Pages (public repo) | Free |
| Daily reminder notifications | On the phone (Android WorkManager) | Free |

---

## 1. Create the Google Sheet and Drive folders

1. In Google Drive, create a folder, e.g. **PUJAKARYA App**.
2. Inside it, create a Google Sheet called **PUJAKARYA Records**. Don't add tabs; the backend creates them.
3. Create the upload folders. One is enough, more are optional:
   - **References** (required): links shared as images/videos land here.
   - **Images**, **Videos** (optional): if set, references are split by type.
   - **Idea attachments** (optional): images/videos attached to ideas.
4. Copy each folder's ID from its URL: `https://drive.google.com/drive/folders/`**`THIS_PART`**.

The files are owned by your account. Employees do **not** need access to the Sheet or the folders.
Cards in the app show buttons that open each link and Drive attachment. For employees to open the Drive files, share the folders
with them as **Viewer** (or with your Google Workspace domain).

## 2. Install the backend (Google Apps Script)

1. Open the Sheet → **Extensions → Apps Script**.
2. Replace the contents of `Code.gs` with [`backend/Code.gs`](../backend/Code.gs) from this repo.
3. Click the gear (**Project Settings**) → tick **Show "appsscript.json" manifest file** → open `appsscript.json` and replace it with [`backend/appsscript.json`](../backend/appsscript.json).
4. Still in **Project Settings → Script properties**, add:

   | Property | Value |
   |---|---|
   | `SUPER_ADMINS` | Your email(s), comma-separated. Super Admins see the team overview and have **no daily idea quota**. |
   | `REFERENCES_FOLDER_ID` | ID of the References folder |
   | `IMAGES_FOLDER_ID` | *(optional)* |
   | `VIDEOS_FOLDER_ID` | *(optional)* |
   | `IDEAS_FOLDER_ID` | *(optional)* ID of the Idea attachments folder |
   | `DAILY_IDEA_QUOTA` | *(optional)* defaults to `5` |
   | `WEEKLY_IDEA_QUOTA` | *(optional)* defaults to `35` |
   | `WEEKLY_REMINDER_MAX` | *(optional)* defaults to `25`: the Friday 16:00 reminder goes only to people with this many ideas **or fewer** that week |
   | `WEEKLY_DEADLINE` | *(optional)* defaults to `FRI 19:00` (Jakarta time). A week runs from one deadline to the next, so ideas sent after Friday 19:00 count toward the next week |
   | `BACKUP_FOLDER_ID` | *(optional, recommended)* Drive folder for the daily backup copy of the Sheet |
   | `BACKUP_KEEP` | *(optional)* how many daily backups to keep, default `30` |
   | `ALLOWED_GOOGLE_DOMAINS` | *(optional)* e.g. your company domain: anyone signing in with Google on that domain is added automatically as an Employee |
   | `ANDROID_CLIENT_ID` | *(optional, recommended)* the Android OAuth client ID from step 4 |
   | `WEB_CLIENT_ID` | *(for the client portal)* the Web OAuth client ID from step 4b |
   | `PHOTOS_FOLDER_ID` | *(optional)* Drive folder for profile photos. If empty, a folder *PUJAKARYA Profile Photos* is made on first use |
   | `YOUTUBE_API_KEY` | *(optional)* a free YouTube Data API key, to add YouTube's most popular videos in Indonesia to the Inspiration feed |
   | `EDIT_WINDOW_HOURS` | *(optional)* defaults to `48`: how long employees can edit their own entries after sending them (ideas only while still *New*) |
   | `CLIENT_NEWS_MAX` | *(optional)* defaults to `15`: how many active clients get their own Google News searches in the Inspiration feed |

   These values stay private in your Google account. **Never** put emails or passwords in this public repo.
5. Click **Deploy → New deployment** → type **Web app**:
   - Execute as: **Me**
   - Who has access: **Anyone** (the app does its own sign-in check; without this the phone can't reach it)
   - Click **Deploy**, approve the permissions (Google shows an "unverified app" warning for your own script: **Advanced → Go to … (unsafe)** is expected here).
6. Copy the **Web app URL** (ends in `/exec`). This is the *backend URL*.
7. Back in the Sheet, reload the page. A **PUJAKARYA** menu appears → **Set up tabs**. You'll now see the tabs
   Content, Performance, References, Ideas, Trends, Users, Topics, Clients, Calendar and Insights (plus a hidden `_Sessions` tab).
   Existing tabs keep their data; missing columns (such as *Client* and *Last Edited At/By*) are added at the end.
   The **Topics** tab holds the idea topic tags (24 common social-media categories, in English and Indonesian).
   Add a row to add a tag, set **Active** to `FALSE` to hide one, and use **Order** to sort them. Apps pick up the
   change the next time they sign in or reopen. Keep *Others* so people can type their own.

8. **Backups:** create a Drive folder such as *PUJAKARYA Backups*, put its ID in `BACKUP_FOLDER_ID`, then in the Sheet choose
   **PUJAKARYA → Turn on daily backup (02:00)** (approve the extra permission once). **PUJAKARYA → Back up now** makes a copy
   on demand. The newest 30 copies are kept; older ones go to the Drive trash.

9. **Inspiration feed** (Radar → Inspiration): choose **PUJAKARYA → Turn on inspiration feed (every 3 hours)** and allow
   once. It collects Google Trends "Trending now" (Indonesia and US), Google News (Indonesia top stories, entertainment and tech;
   world top stories) and Wikipedia's most-read pages, all free with no key, into a hidden `_Inspiration` tab. Without the trigger
   it still refreshes on the first request after 3 hours. For YouTube: in the Google Cloud project from step 4, enable
   **YouTube Data API v3**, create an **API key** (restrict it to that API) and put it in `YOUTUBE_API_KEY`.
   TikTok and Instagram have no free way to read their trends, so those stay with the team's own finds.
   Each active client also gets two Google News Indonesia searches per refresh: their **Category** and their **Competitors**
   by name (up to 6). These show in Radar → Inspiration with the client's name, and on the client's page under *In the news*.

10. **Calendar** (Indonesian moments for planning): **Set up tabs** fills the Calendar tab with 2027, every name written
    with each word capitalized, in English and Indonesian. The **Type** column takes these values (the app shows the Indonesian):

    | Type (in the Sheet) | In the app | What goes there |
    |---|---|---|
    | National Holiday | Hari Libur Nasional | Red dates in Indonesia (SKB 3 Menteri), e.g. *HUT Ke-82 Kemerdekaan Republik Indonesia*, Lebaran, Nyepi, Natal |
    | Joint Leave | Cuti Bersama | Joint leave days from the same SKB |
    | National Day | Hari Kebangsaan | Indonesian days that aren't days off: Hari Batik Nasional, Hari Kartini, Hari Ibu, Hari Pelanggan Nasional… |
    | Shopping Promo | Promo Belanja | Twin-date sales (Promo 1.1 … 11.11), Harbolnas 12.12, Black Friday |
    | Payday | Gajian | Promo Gajian (25th to month end), THR |
    | Season | Momen Musiman | Ramadan, Mudik and Arus Balik, Tahun Ajaran Baru, Nataru |
    | Global Holiday | Hari Libur Internasional | Worldwide days that are also days off here: Tahun Baru Masehi, May Day |
    | Global Day | Hari Internasional | Worldwide days that aren't days off: Valentine, Hari Bumi, Halloween… |
    | Client Date | Tanggal Klien | A brand's own dates (launches, anniversaries) |

    Sheets set up before December 2026 are refreshed once on their own: the rows the backend added are rewritten with the new
    names and types, and every date your admins added stays, with its type renamed (Holiday → National Holiday,
    Twin date → Shopping Promo, Retail moment → National Day). For another year, use
    **PUJAKARYA → Add a year of paydays, promos and national days…** and add that year's holidays by hand once the government
    publishes them. Leave *Client* empty for a moment everyone sees, or put a brand's name to show it to that client only.
    Set **Active** to `FALSE` to hide a row. Admins can also add and edit dates in the app: **Radar → Calendar → Add a date**.

    The **Topics** tab gets the same treatment once: built-in tags are written with each word capitalized (*Gaya Hidup*),
    *Gadgets & Devices* and *Apps & Digital Services* are added, and tech and lifestyle move to the top unless your admins
    have reordered the tab already.

> When you change `Code.gs` later: **Deploy → Manage deployments → ✏️ → Version: New version → Deploy**.
> The URL stays the same. Then choose **PUJAKARYA → Set up tabs** once, so new tabs and columns appear straight away
> (otherwise the backend adds them on its own within about 10 minutes).

## 3. Add employees

In the **Users** tab, add one row per person:

| Employee ID | Name | Email | Role | Active |
|---|---|---|---|---|
| EMP001 | Full name | their Google email (optional) | Employee / Admin / Super Admin | TRUE |

- **Google sign-in** works for anyone whose email is in this tab (or on an `ALLOWED_GOOGLE_DOMAINS` domain).
- **Employee ID + password**: in the Sheet, use **PUJAKARYA → Set password for a user…** and type a starting
  password. Only a salted hash is stored. The app makes the person choose their own password at first sign-in.
  Share the starting password privately, one person at a time.
- To block someone, set **Active** to `FALSE`.
- Super Admins listed in `SUPER_ADMINS` don't need a row; one is created when they first sign in with Google.

### Who can do what

| Role | Can do |
|---|---|
| **Super Admin** | Everything: approve or reject ideas, edit any record, add and edit clients, manage the Calendar, share ideas and insights with a client. No idea quota. |
| **Admin** | Edit any record, move ideas to *In production* / *Published*, add Calendar moments, see the team overview. |
| **Employee** | Add records; edit **their own** entries for 48 hours after sending them (`EDIT_WINDOW_HOURS`). Ideas can be edited only while still *New*. Attachments and the linked idea stay as they are. |
| **Client** | View only, and only their own brand. Clients don't use the Android app; their web portal comes in a later step. |

Every edit is stamped in the *Last Edited At* and *Last Edited By* columns, and the app shows "Edited by … on …".

## 3b. Add clients

Each brand you work for is one row in the **Clients** tab. The **Name** is what records use in their *Client* column,
so pick it once and keep it (if you rename a client, change the *Client* column of their records too).

| Name | Category | Competitors | Priority Channels | Regions | Contact Emails | Active | Notes |
|---|---|---|---|---|---|---|---|
| Brand name | e.g. F&B | brands to watch | e.g. Instagram, TikTok | e.g. Jabodetabek | the client's Google emails, comma-separated | TRUE | internal only |

- When the team logs content, ideas, references or trends, they can pick the client on the form.
- Super Admins can add and edit clients in the app too: **Clients → Add a client**.
- Ideas and insights stay internal until a Super Admin opens one and taps **Share with (client name)**. Pick a client for it first.
- **Client sign-in**: anyone listed in *Contact Emails* of an active client can sign in with Google. A Users row
  with Role `Client` is made for them automatically. You can also add one yourself: Role `Client` and the brand's Name
  in the Users tab's **Client** column.
- A client sees only their own brand: content and its performance numbers, ideas and insights you shared, the Calendar (shared
  moments plus their own) and their own Clients row. Internal columns (Competitors, Contact Emails, Notes, who submitted
  what, budgets, references and trends) are never sent to them.
- To pause a client, set **Active** to `FALSE` in the Clients tab (or in their Users row). They are signed out on their
  next request.
- Clients read all of this on the **client portal** (step 8). In the app, a client only sees a button that opens it.

## 4. Google Sign-In (Google Cloud, free)

Only needed for the "Sign in with Google" button. Employee ID + password works without it.

1. Go to <https://console.cloud.google.com/> → create a project, e.g. **PUJAKARYA**.
2. **APIs & Services → OAuth consent screen**: User type **External** (or **Internal** if you use Google Workspace).
   App name *PUJAKARYA*, your support email. Scopes: only `openid`, `email`, `profile` (non-sensitive, no Google review needed).
   For External apps in *Testing* mode, add each employee's Google email under **Test users**, or click **Publish app**
   (with only these basic scopes, publishing needs no verification).
3. **APIs & Services → Credentials → Create credentials → OAuth client ID → Android**:
   - Package name: `com.pujakarya.tracker`
   - SHA-1 certificate fingerprint: from your **release keystore** (step 5):
     `keytool -list -v -keystore pujakarya-release.jks -alias pujakarya | grep SHA1`
4. *(Optional)* Put the client ID (`…apps.googleusercontent.com`) in the script property `ANDROID_CLIENT_ID`.

> Debug builds from CI are signed with a throwaway key, so Google sign-in only works in **release** builds,
> unless you add a second Android client with the debug SHA-1 and package `com.pujakarya.tracker.debug`.

## 4b. Google Sign-In for the client portal (web)

1. Same Google Cloud project → **APIs & Services → Credentials → Create credentials → OAuth client ID → Web application**,
   name *PUJAKARYA Portal*.
   - **Authorized JavaScript origins**: `https://anggada-pujakarya.github.io` (add `https://portal.pujakarya.net` too
     if you set up the custom domain in step 8). No redirect URIs are needed.
2. Copy its client ID (`…apps.googleusercontent.com`) into the script property **`WEB_CLIENT_ID`**, then deploy a new version
   of the script (step 2). Web sign-in stays off until this is set, and the backend accepts only sign-ins made for this ID.
3. **OAuth consent screen → Publish app** (status *In production*), so every client's Google account can sign in, not only
   test users. With only `openid`, `email` and `profile`, publishing needs no Google review.

## 5. Signing key and GitHub settings

Android only installs an update if it's signed with **the same key** as the installed app. Create the key once
and keep a backup somewhere safe (password manager). If it's lost, everyone must uninstall and reinstall.

```bash
keytool -genkeypair -v -keystore pujakarya-release.jks -alias pujakarya \
  -keyalg RSA -keysize 4096 -validity 10000
base64 -w0 pujakarya-release.jks > keystore.b64     # macOS: base64 -i pujakarya-release.jks -o keystore.b64
```

In GitHub: **repo → Settings → Secrets and variables → Actions**

**Secrets** (encrypted, never visible in logs):

| Name | Value |
|---|---|
| `PUJAKARYA_KEYSTORE_BASE64` | contents of `keystore.b64` |
| `PUJAKARYA_KEYSTORE_PASSWORD` | keystore password |
| `PUJAKARYA_KEY_ALIAS` | `pujakarya` |
| `PUJAKARYA_KEY_PASSWORD` | key password |

**Variables** tab:

| Name | Value |
|---|---|
| `PUJAKARYA_BACKEND_URL` | the Apps Script `/exec` URL from step 2 |
| `PORTAL_GOOGLE_CLIENT_ID` | the Web client ID from step 4b (turns on the portal workflow) |
| `PUJAKARYA_PORTAL_URL` | *(optional)* the portal address if you use a custom domain, e.g. `https://portal.pujakarya.net/`; the app's portal buttons use `https://anggada-pujakarya.github.io/pujakarya/` otherwise |

The backend URL ends up inside the public APK. That's fine: it does nothing without a valid sign-in.

## 6. Publish a version (and update everyone's app)

```bash
git tag v1.0.0
git push origin v1.0.0
```

The **Release** workflow builds a signed APK and attaches it to a GitHub Release
(`https://github.com/anggada-pujakarya/pujakarya/releases`). Each new tag must be a higher version (`v1.0.1`, `v1.1.0`, …).

Installed apps check for a newer release at start-up (every 6 hours at most) and in **Settings → Check for updates**,
then download and open the Android installer.

## 7. Install on each phone

1. On the phone, open the latest release page and download `pujakarya-vX.Y.Z.apk`.
2. Android asks to **allow installs from this source** (the browser) → allow → Install.
3. The first in-app update asks the same for **PUJAKARYA** → allow once; later updates are one tap.
4. On Android 13+, allow **notifications** so the 19:00 idea reminder can appear.
5. Some phones (Xiaomi, Oppo, Vivo, Realme, Samsung "sleeping apps") delay background work. In the app, open
   **Settings → Background reminders → Allow background reminders**. On Xiaomi/Redmi also turn on **Autostart**
   for PUJAKARYA (Settings → Apps → PUJAKARYA), and on Samsung remove it from **Sleeping apps**.
6. Language and text size are in **Settings** (the language switch is also on the sign-in screen).

### How the team works in the app

The bottom bar follows the flow **Spot → Understand → Propose → Make → Report**:

| Tab | What's there |
|---|---|
| **Home** | Today: idea quota, the next dates on the Calendar, ideas waiting for approval (Super Admins), new finds tagged to clients, quick add. |
| **Radar** | *Team Finds* (the Trends tab), *Inspiration* (the automatic feed), *Saved* (the References tab), *Insights*, *Calendar* and *Tools* (Meta Ad Library, TikTok Top Ads, Google Trends Indonesia, Cek BPOM, BPJPH halal check). Filter any view by client. |
| **Ideas** | As before. An idea can name the **insight behind it**. |
| **Content** | Published content and its numbers, as before. |
| **Clients** | One page per brand: results (views, reach, engagement rate = likes, comments, shares and saves over reach), coming dates, insights, ideas, latest finds, news and research links. |

- **Insights** (Insights tab): one clear takeaway with *What We Saw*, *Source Links*, *What It Means*, *Confidence*, *Test To Run*
  and *How To Judge*. Start one from scratch, or tap **Turn into insight** on a team find or saved reference. From an insight,
  **Pitch an idea from this** links the new idea to it.
- **Find Type** on team finds and saved references: *Competitor*, *Market* or *Inspiration*.
- **Share into the app** from TikTok, YouTube, Instagram or the gallery as before. For YouTube and TikTok links the form fills in
  the title by itself (from the platforms' free oEmbed service; the thumbnail is shown on the form only, since TikTok's expire).
- **Copy for Claude** (client page, or Radar → Tools for untagged market finds) copies that client's evidence as clean text:
  profile, coming dates, insights, team finds, saved references, news, ideas and results, without contact emails or who on the
  team logged what. Paste it into Claude to draft briefs and ideas. Claude can also read the Sheet directly through its
  Google Sheets connector.
- Forms that capture what people post carry the privacy rule: write what people say, never names, handles or phone numbers of
  members of the public (UU 27/2022).

### Idea quotas and timestamps

Every record is stamped by the backend with the date and time in **Jakarta time (WIB)**, in the *Submitted At* column,
so phone clocks don't matter. Admins can check any day in the app under **Team ideas** (◀ ▶ to change the day),
or filter *Submitted At* in the Sheet.

- Daily: 5 ideas (reminder at 19:00 WIB).
- Weekly: 35 ideas from Friday 19:00 to the next Friday 19:00 WIB. On Friday at 16:00 WIB, anyone with **25 or fewer**
  ideas that week gets a reminder to finish before 19:00; people with 26 or more don't.
- Super Admins are exempt from both.

### Idea pipeline

Each idea has a **Status**: *New → Approved → In production → Published*, or *Rejected* with a note the submitter can read.
Super Admins approve/reject; Admins can move ideas to *In production* or *Published*. When someone logs content
**from an idea** (idea page → *Log content from this idea*, or *From idea* on the content form), the content gets the
idea's ID, the idea is marked *Published*, and the idea page shows the content's latest performance.

The Ideas tab has search (title, description, topics, people…) and filters for category, status, submitter and date range.

### Approving ideas (Super Admins)

Open **Ideas**, long-press or tick the ideas you like, and tap **Confirm**. The Ideas tab records
`Status = Approved`, who approved it and when. The submitter's phone checks for approvals about every 30 minutes
(and every time the app opens) and shows **"Your idea is good!: Let's see if we can make it~"**.
Instant push would need Firebase Cloud Messaging (also free); this version avoids the extra setup.

---

### Troubleshooting

| Symptom | Fix |
|---|---|
| "The backend didn't answer with data" | The deployment must be **Anyone** and the URL must end in `/exec`. |
| "is not registered" on Google sign-in | Add the email to the Users tab, or set `ALLOWED_GOOGLE_DOMAINS`. |
| Google sign-in shows a *developer error* | Package name or SHA-1 in the Cloud console doesn't match the installed APK. |
| Upload says "No Drive folder is set up" | Set `REFERENCES_FOLDER_ID` in Script properties. |
| "App not installed" during an update | The new APK was signed with a different key. Use the same keystore secrets. |
| No **Edit** button on an entry | Employees can edit only their own entries, for 48 hours (`EDIT_WINDOW_HOURS`); ideas only while still *New*. Admins can edit any entry. |
| A client sees "not linked to a client yet" | Add their email to that client's *Contact Emails* (and check the client is *Active*), or set their Users row's *Client* column. |

## 8. Client portal (GitHub Pages, free)

The portal is the `portal/` folder: plain HTML, CSS and JavaScript, Indonesian first with an English switch, and it
installs to a phone's home screen like an app. Clients sign in with Google and see their brand only: this week's brief,
results with engagement rate and best posts, the insights and ideas you shared (rejected ideas never show), and the Calendar
with countdowns. Super Admins and Admins can open it too and pick any active client under **Lihat Sebagai Klien**.

1. Finish step 4b (Web client ID in `WEB_CLIENT_ID`, new script version, consent screen published).
2. GitHub → **Settings → Pages → Build and deployment → Source: GitHub Actions**.
3. GitHub → **Settings → Secrets and variables → Actions → Variables**: add `PORTAL_GOOGLE_CLIENT_ID` (step 5 table).
4. **Actions → Client portal → Run workflow**. It also runs on every change to `portal/` on `main`.
   The portal is then at `https://anggada-pujakarya.github.io/pujakarya/`.
5. Send that link to each client contact (their Google email must be in the client's *Contact Emails*).
6. *(Optional)* Custom domain: in your DNS add `CNAME portal → anggada-pujakarya.github.io`, then **Settings → Pages →
   Custom domain**: `portal.pujakarya.net` and tick **Enforce HTTPS**. Add that origin to the Web client (step 4b) and set
   `PUJAKARYA_PORTAL_URL`.

The workflow writes `portal/config.js` from the two repository variables; the copy in the repo stays empty. The portal only
talks to an Apps Script `/exec` address, so a changed link can't send anyone's sign-in elsewhere.
