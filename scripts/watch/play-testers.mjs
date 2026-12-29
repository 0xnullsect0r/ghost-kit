// Prints how many testers are opted in to the Play closed test, read from the app's Play Console dashboard in the
// owner's signed-in browser (DevTools port 9333). Read-only: opens one background tab and always closes it. Exits 1
// without a number when the browser isn't reachable, is signed out, or the page has changed.
// usage: node play-testers.mjs <dashboard url>
const http = "http://127.0.0.1:9333";
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
async function connect(url) {
  const ws = new WebSocket(url);
  await new Promise((ok, no) => { ws.onopen = ok; ws.onerror = no; });
  let id = 0; const waiting = new Map();
  ws.onmessage = (m) => { const d = JSON.parse(m.data); waiting.get(d.id)?.(d.result); waiting.delete(d.id); };
  return { close: () => ws.close(), send: (method, params = {}) => new Promise((ok) => { waiting.set(++id, ok); ws.send(JSON.stringify({ id, method, params })); }) };
}
let browser, targetId, count;
try {
  const version = await (await fetch(`${http}/json/version`, { signal: AbortSignal.timeout(3000) })).json();
  browser = await connect(version.webSocketDebuggerUrl);
  ({ targetId } = await browser.send("Target.createTarget", { url: process.argv[2], background: true }));
  const page = await connect(`ws://127.0.0.1:9333/devtools/page/${targetId}`);
  for (let i = 0; i < 20 && count === undefined; i++) {
    await sleep(1500);
    const r = await page.send("Runtime.evaluate", { expression: "document.body?.innerText ?? ''", returnByValue: true });
    count = /(\d+) testers? currently opted-in/.exec(r?.result?.value ?? "")?.[1];
  }
  page.close();
} catch { /* not reachable: no number */ }
if (targetId) await browser.send("Target.closeTarget", { targetId });
browser?.close();
if (count === undefined) process.exit(1);
console.log(count);
