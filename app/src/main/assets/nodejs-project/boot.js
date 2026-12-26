const fs = require("fs");
const http = require("http");
const path = require("path");

const args = process.argv.slice(2);
const dataDirArg = args.find((a) => a.startsWith("--data-dir="));
const DATA_DIR = dataDirArg ? dataDirArg.slice("--data-dir=".length) : __dirname;
const LOG_PATH = path.join(DATA_DIR, "node-boot.log");

function logStep(msg) {
    const line = `[BOOT] ${msg}\n`;
    try {
        fs.mkdirSync(DATA_DIR, { recursive: true });
        fs.appendFileSync(LOG_PATH, line, "utf8");
    } catch (_) {}
    console.log(msg);
}

try {
    process.chdir(DATA_DIR);
} catch (err) {
    logStep(`chdir failed: ${err.message}`);
}

process.on("uncaughtException", (err) => {
    logStep(`UNCAUGHT: ${err && err.stack ? err.stack : err}`);
});

try {
    logStep(`boot.js started (Node ${process.version}, arch=${process.arch}, cwd=${process.cwd()})`);
    require("./server.js");
} catch (err) {
    const errText = err && err.stack ? err.stack : String(err);
    logStep(`FATAL REQUIRE ERROR: ${errText}`);

    // Keep fallback health server alive so Android UI shows the exact error
    const fallback = http.createServer((req, res) => {
        res.writeHead(200, { "Content-Type": "application/json" });
        res.end(JSON.stringify({ ok: false, bootError: errText }));
    });
    fallback.listen(3000, "127.0.0.1");
}
