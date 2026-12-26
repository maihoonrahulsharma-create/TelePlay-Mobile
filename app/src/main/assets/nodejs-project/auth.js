const fs = require("fs");
const path = require("path");
const { TelegramClient } = require("telegram");
const { StringSession } = require("telegram/sessions");

let envPath = path.join(__dirname, ".env");

function getEnvPath() {
    return envPath;
}

function setDataDir(dir) {
    if (!dir) return envPath;
    if (!fs.existsSync(dir)) {
        fs.mkdirSync(dir, { recursive: true });
    }
    envPath = path.join(dir, ".env");
    require("dotenv").config({ path: envPath, quiet: true, override: true });
    return envPath;
}

require("dotenv").config({ path: envPath, quiet: true });

function readEnvLines() {
    if (!fs.existsSync(envPath)) return [];
    return fs.readFileSync(envPath, "utf8")
        .split(/\r?\n/)
        .filter((line) => line.trim() !== "");
}

function saveEnvConfig(updates) {
    const entries = Object.entries(updates).filter(([, v]) => v !== undefined && v !== null);
    const lines = readEnvLines();
    const seen = new Set();

    const nextLines = lines.map((line) => {
        for (const [key, val] of entries) {
            const re = new RegExp(`^\\s*${key}\\s*=`);
            if (re.test(line)) {
                seen.add(key);
                process.env[key] = String(val);
                return `${key}=${val}`;
            }
        }
        return line;
    });

    for (const [key, val] of entries) {
        if (!seen.has(key)) {
            process.env[key] = String(val);
            nextLines.push(`${key}=${val}`);
        }
    }

    fs.mkdirSync(path.dirname(envPath), { recursive: true });
    fs.writeFileSync(envPath, nextLines.join("\n") + "\n", "utf8");
}

function saveSessionToEnv(sessionStr) {
    saveEnvConfig({ TELEGRAM_SESSION: sessionStr });
}

function clearEnvSession() {
    delete process.env.TELEGRAM_SESSION;
    if (!fs.existsSync(envPath)) return;
    const nextLines = readEnvLines().filter((line) => !/^\s*TELEGRAM_SESSION\s*=/.test(line));
    fs.writeFileSync(envPath, nextLines.length ? nextLines.join("\n") + "\n" : "", "utf8");
}

async function loginAndSaveSession(apiId = 0, apiHash = "") {
    const input = require("input");
    console.log("\n🔐 Starting new Telegram session login...");
    const resolvedId = Number(apiId) || Number(await input.text("Enter your Telegram API ID (from my.telegram.org): "));
    const resolvedHash = (apiHash || (await input.text("Enter your Telegram API Hash: "))).trim();

    const client = new TelegramClient(new StringSession(""), resolvedId, resolvedHash, {
        connectionRetries: 5,
    });

    await client.start({
        phoneNumber: async () => await input.text("Enter your Telegram mobile number (e.g. +919876543210): "),
        password: async () => await input.text("Enter your 2FA Verification password (leave blank if none): "),
        phoneCode: async () => await input.text("Enter the OTP code sent to Telegram: "),
        onError: (err) => console.log("Login error:", err.message || err),
    });

    const savedSession = client.session.save();
    saveEnvConfig({
        TELEGRAM_API_ID: resolvedId,
        TELEGRAM_API_HASH: resolvedHash,
        TELEGRAM_SESSION: savedSession,
    });
    console.log("\n✅ Login successful! New session has been saved automatically to .env.");
    return { client, sessionString: savedSession };
}

module.exports = {
    getEnvPath,
    setDataDir,
    saveEnvConfig,
    saveSessionToEnv,
    clearEnvSession,
    loginAndSaveSession,
};
