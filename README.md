# TelePlay Mobile (1-Click No-CLI Android APK)

Standalone, 100% fresh Android app for **TelePlay** — embeds Node.js (`nodejs-mobile` v18.20.4) + Express + gramJS directly inside an Android `.apk` with a native WebView UI.

- **Zero CLI / Zero Termux** required — just install & tap **TelePlay**
- **1-Step Mobile + OTP Login** — just enter your Telegram Mobile Number (`+91...`) and OTP (no manual `API ID`, `API Hash`, or `Session String` needed)
- **100% Fresh Setup for Every User** — starts empty with zero preloaded playlists or anyone else's account data
- **Auto-Fetch on Login** — automatically scans the user's own Telegram **Saved Messages** for `.txt` playlists, plus a 1-tap **Channel / Group Picker** inside **Extract Videos** that auto-fills first & last links
- **Built-in Video Extractor** — organizes videos into Subject Folders (`Physics`, `Chemistry`, `Biology`, etc.) & saves `.txt` to `Downloads/TelePlay/`

---

## Quick Setup Guide (For New Users)

1. **Install APK:** Download `TelePlay.apk` from the latest [GitHub Release](../../releases/latest) and install it on your Android phone (enable *Install unknown apps* if prompted).
2. **Login with Mobile + OTP:**
   - Open **TelePlay** — **Telegram Setup** opens automatically.
   - Enter your **Telegram Mobile Number** (with country code, e.g. `+919876543210`) and tap **Send OTP**.
   - Enter the OTP sent to your Telegram app (and 2FA password if set) → **Verify & Connect**.
   - Your own **Session String** is generated and saved locally on your phone, and any `.txt` playlists saved in your **Telegram Saved Messages** are automatically fetched!
3. **Add or Extract Videos:**
   - **Auto-Pick Channel:** Open **Extract Videos**, choose any joined channel/group from the **Quick Pick** dropdown (links auto-fill!), and tap **Extract & Download .txt** → **Add to Library & Watch**.
   - **Upload `.txt` Files:** Already have `.txt` files on your phone? Tap **Add .txt list** (or **Upload .txt**) and select them.
