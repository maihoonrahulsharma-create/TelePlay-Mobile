# TelePlay Mobile (1-Click No-CLI Android APK)

Standalone, 100% fresh Android app for **TelePlay** — embeds Node.js (`nodejs-mobile` v18.20.4) + Express + gramJS directly inside an Android `.apk` with a native WebView UI.

- **Zero CLI / Zero Termux** required — just install & tap **TelePlay**
- **100% Fresh Setup for Every User** — no preloaded data, no hardcoded API keys, no cloud accounts
- **In-App Telegram Login** — enter your own `API ID` + `API Hash` + Mobile Number + OTP (automatically generates & saves your `StringSession`), or paste an existing Session String
- **Built-in Video Extractor** — paste the first and last links of any Telegram group/channel to extract videos into subject folders (`Physics`, `Chemistry`, `Biology`, etc.) & save `.txt` directly to `Downloads/TelePlay/`
- **Import Existing `.txt` Files** — tap **Add .txt list** or **Upload .txt** to load your saved `.txt` lecture playlists locally on your phone

---

## Quick Setup Guide (For New Users)

1. **Install APK:** Download `TelePlay.apk` from the latest [GitHub Release](../../releases/latest) and install it on your Android phone (enable *Install unknown apps* if prompted).
2. **Get Your Telegram API Keys (free, 1-minute, one-time):**
   - Open [https://my.telegram.org](https://my.telegram.org) in your phone browser and sign in with your Telegram phone number.
   - Enter the confirmation code sent inside Telegram.
   - Tap **API development tools**, fill any App title & Short name (e.g. `TelePlay`), select **Desktop**, and tap **Create application**.
   - Copy your **App api_id** and **App api_hash**.
3. **Connect Telegram Inside the App:**
   - Open **TelePlay** — the **Telegram Setup** screen opens automatically.
   - Enter your **API ID**, **API Hash**, and **Mobile Number** (e.g. `+91...`) → tap **Send OTP** → enter the OTP (and 2FA password if set) → **Verify & Connect**.
   - Your Session String is generated and saved automatically inside the app.
4. **Add or Extract Videos:**
   - Already have `.txt` playlist files? Tap **Add .txt list** (or **Upload .txt**) and select your `.txt` file(s).
   - Want to extract from a Telegram group/channel? Tap **Extract Videos**, paste the first and last video links, and tap **Extract & Download .txt** → **Add to Library & Watch**.
