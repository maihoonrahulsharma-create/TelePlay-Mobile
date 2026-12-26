# TelePlay Mobile (1-Click No-CLI Android APK)

Standalone, 100% fresh Android app for **TelePlay** — embeds Node.js (`nodejs-mobile` v18.20.4) + Express + gramJS directly inside an Android `.apk` with a native WebView UI.

- **Zero Shared Keys / Zero Personal Data** — contains **no** developer API keys, **no** sessions, and **no** preloaded playlists
- **Auto-Provisioned Per-User Credentials** — each user enters only their own **Telegram Mobile Number** (`+91...`) and receives their **own personal `API ID`, `API Hash`, and `StringSession`**
- **Clean Personal Library** — starts 100% blank; shows only the `.txt` playlists or channels that the user adds or extracts
- **Optional 1-Tap Channel Picker & Saved `.txt` Sync** — pick any joined Telegram channel/group inside **Extract Videos** (auto-fills first/last links + subject folders) or upload `.txt` files

---

## Quick Setup Guide (For Every User)

1. **Install APK:** Download `TelePlay.apk` from the latest [GitHub Release](../../releases/latest) and install it on your Android phone (enable *Install unknown apps* if prompted).
2. **Enter Your Telegram Number:**
   - Open **TelePlay** — **Telegram Setup** opens automatically.
   - Type your **Telegram Mobile Number** (with country code, e.g. `+919876543210`) and tap **Get Login Code (Auto API Keys)**.
3. **Auto-Fetch Your API ID & Hash:**
   - Telegram sends a **Web login code** in your **Telegram** chat.
   - Paste it and tap **Fetch My API ID, Hash & Send OTP**.
   - TelePlay retrieves/registers **your own personal API ID & API Hash** and immediately sends your **5-digit Telegram Login OTP**.
4. **Verify & Start Adding Your Videos:**
   - Enter the 5-digit OTP (plus 2FA password if enabled) → **Verify & Connect**.
   - Your **API ID**, **API Hash**, and **Session String** are displayed for backup and saved locally on your phone.
   - Tap **Add .txt list** to upload your `.txt` playlists, or open **Extract Videos** to extract any channel/group you joined!
