// Testes do curador (node curador/test.mjs) — sem rede: o fetch é simulado.
import assert from "node:assert/strict";
import worker, { encodeCfg, decodeCfg, publicHttpUrl, readBoundedText, mapLimited, curate, normalize, pickFile, quality, sizeGb, syncMerge, rokuToIds, idsToRoku } from "./worker.js";

const H1 = "a".repeat(40), H2 = "b".repeat(40), H3 = "c".repeat(40);
const calls = [];
globalThis.fetch = async (input, init = {}) => {
  const url = typeof input === "string" ? input : input.url;
  calls.push({ url, init });
  const j = (o, s = 200) => new Response(JSON.stringify(o), { status: s, headers: { "Content-Type": "application/json" } });
  if (url.startsWith("https://redirect.test/")) {
    assert.equal(init.redirect, "manual");
    return new Response(null, { status: 302, headers: { Location: "http://127.0.0.1/private" } });
  }
  if (url.endsWith("/manifest.json")) return j({ name: url.includes("one") ? "Um" : "Dois" });
  if (url.startsWith("https://one.test/stream/movie/tt1.json")) return j({ streams: [
    { name: "[TB+] Um\n4k", title: "Filme.2160p.DV.mkv 12 GB", url: `https://one.test/resolve/torbox/KEY/${H1}/0`, behaviorHints: { filename: "Filme.2160p.DV.mkv" } },
    { name: "[TB download] Um\n1080p", title: "Filme.1080p.mkv 4 GB", url: `https://one.test/resolve/torbox/KEY/${H2}/0`, behaviorHints: { filename: "Filme.1080p.mkv" } },
  ] });
  if (url.startsWith("https://two.test/stream/movie/tt1.json")) return j({ streams: [
    { name: "Dois", title: "Filme.2160p.DV.mkv 12 GB", infoHash: H1, fileIdx: 0, behaviorHints: { filename: "Filme.2160p.DV.mkv" } },
    { name: "Dois", title: "Filme.720p.mkv", infoHash: H3, fileIdx: 1 },
    { name: "Dois", title: "sem nada" },
  ] });
  if (url.startsWith("https://slow.test/")) return new Promise((_, rej) => init.signal?.addEventListener("abort", () => rej(new Error("timeout"))));
  if (url.includes("/torrents/checkcached")) {
    assert.equal(init.headers.Authorization, "Bearer SEGREDO");
    return j({ success: true, data: { [H1]: { name: "x" }, [H2]: { name: "y" } } });
  }
  if (url.includes("/torrents/mylist")) return j({ success: true, data: [{ id: 7, hash: H1, download_finished: true, files: [{ id: 0, name: "Filme/Filme.2160p.DV.mkv", short_name: "Filme.2160p.DV.mkv", size: 12 }, { id: 1, name: "Filme/sample.mkv", size: 1 }] }] });
  if (url.includes("/torrents/requestdl")) return j({ success: true, data: "https://cdn.torbox.test/file.mkv" });
  return j({}, 404);
};

// Limites reais de bytes e concorrência, incluindo UTF-8 fragmentado.
{
  assert.equal(await readBoundedText(new Response("abc"), 3), "abc");
  await assert.rejects(readBoundedText(new Response("abcd"), 3), /grande/);
  await assert.rejects(readBoundedText(new Response("a", {headers: {"Content-Length": "100"}}), 3), /grande/);
  assert.equal(await readBoundedText(new Response("á"), 2), "á");
  const bytes = new TextEncoder().encode("á");
  const stream = new ReadableStream({start(c) {c.enqueue(bytes.slice(0,1)); c.enqueue(bytes.slice(1)); c.close();}});
  assert.equal(await readBoundedText(new Response(stream), 2), "á");
  let active = 0, peak = 0;
  const result = await mapLimited([1,2,3,4,5,6], 2, async n => {
    active++; peak = Math.max(peak, active);
    try { await new Promise(resolve => setTimeout(resolve, 5)); return n * 2; }
    finally { active--; }
  });
  assert.equal(peak, 2);
  assert.deepEqual(result, [2,4,6,8,10,12]);
  assert.deepEqual(await mapLimited([], 2, async n => n), []);
  await assert.rejects(mapLimited([1], 0, async n => n), RangeError);
}

// básicos
assert.equal(quality("x 2160p"), 2160);
assert.equal(quality("x 4K HDR"), 2160);
assert.equal(sizeGb("12,5 GB"), 12.5);
assert.equal(sizeGb("700 MB").toFixed(3), (700 / 1024).toFixed(3));
const raw = encodeCfg({ a: ["https://one.test/manifest.json", "https://two.test/", "ftp://x", "https://one.test"], k: "SEGREDO" });
const cfg = decodeCfg(raw);
assert.deepEqual(cfg.a, ["https://one.test", "https://two.test"]);
assert.equal(cfg.k, "SEGREDO");
assert.equal(decodeCfg("!!!"), null);
for (const url of ["http://127.1", "http://2130706433", "http://[::ffff:127.0.0.1]", "http://169.254.169.254", "https://user:pass@example.com", "http://example.com:8080", "http://a.local", "http://localhost."]) {
  assert.throws(() => publicHttpUrl(url));
}
assert.equal(publicHttpUrl("https://addon.example.com/manifest.json").pathname, "/manifest.json");
assert.deepEqual(decodeCfg(encodeCfg({a:["https://addon.example.com/?secret=x","https://addon.example.com/manifest.json"]})).a, ["https://addon.example.com"]);
assert.equal(normalize({ url: `https://x/${H1}/1` }, "a", 0).hash, H1);
assert.equal(pickFile([{ id: 0, name: "a.txt", size: 9 }, { id: 1, name: "b.mkv", size: 2 }], -1, "").id, 1);

// fontes: junta, tira repetidos, marca prontas, torna jogáveis as «só torrent»
const ctx = { waitUntil() {} };
const keep = setInterval(() => {}, 1000);  // o AbortSignal.timeout do node não segura o processo
let r = await worker.fetch(new Request(`https://cur.test/${raw}/stream/movie/tt1.json`), {}, ctx);
let d = await r.json();
assert.equal(r.status, 200);
assert.equal(r.headers.get("Access-Control-Allow-Origin"), "*");
assert.equal(r.headers.get("Cache-Control"), "private, no-store");
assert.equal(r.headers.get("Referrer-Policy"), "no-referrer");
const names = d.streams.map((s) => s.name);
assert.equal(d.streams.length, 3, JSON.stringify(names));            // H1 repetido entre add-ons → um só; «sem nada» fora
assert.ok(d.streams[0].hf.cached && d.streams[0].hf.q === 2160);    // pronto e 4K primeiro
const h2 = d.streams.find((s) => s.hf.hash === H2);
assert.ok(h2.hf.cached && h2.name.startsWith("[TB+]"));             // «download» mas já no TorBox → pronto
const h3 = d.streams.find((s) => s.hf.hash === H3);
assert.ok(!h3.hf.cached && h3.name.startsWith("[TB download]"));
assert.ok(h3.url.startsWith(`https://cur.test/${raw}/play/${H3}/1/`));
assert.ok(!("infoHash" in h3));
assert.equal(d.streams[0].addon, "Um");
assert.equal(d.hf.checked, 3);
assert.ok(!JSON.stringify(d.hf).includes("SEGREDO"));

// A cache interna usa uma chave opaca por configuração; a resposta pública não é cacheável.
{
  const entries = new Map();
  const writes = [];
  globalThis.caches = { default: {
    async match(req) { return entries.get(req.url)?.clone(); },
    async put(req, response) { entries.set(req.url, response.clone()); }
  }};
  const cacheCtx = { waitUntil(p) { writes.push(p); } };
  try {
    const url = `https://cur.test/${raw}/stream/movie/tt1.json`;
    const first = await worker.fetch(new Request(url), {}, cacheCtx);
    await Promise.all(writes);
    assert.equal(first.headers.get("Cache-Control"), "private, no-store");
    assert.equal(entries.size, 1);
    const cacheUrl = [...entries.keys()][0];
    assert.ok(cacheUrl.includes("/_internal/cache/v2/"));
    assert.ok(!cacheUrl.includes(raw));
    assert.ok(!cacheUrl.includes("SEGREDO"));
    const before = calls.length;
    const hit = await worker.fetch(new Request(url), {}, cacheCtx);
    assert.equal(calls.length, before);
    assert.equal(hit.headers.get("Cache-Control"), "private, no-store");
    assert.deepEqual(await hit.json(), await first.json());
    const other = encodeCfg({ a: ["https://one.test"], k: "" });
    await worker.fetch(new Request(`https://cur.test/${other}/stream/movie/tt1.json`), {}, cacheCtx);
    await Promise.all(writes);
    assert.equal(entries.size, 2);
  } finally { delete globalThis.caches; }
}

// add-on lento não bloqueia (limite de tempo) — teste rápido com limite simulado
const raw2 = encodeCfg({ a: ["https://one.test", "https://slow.test"], k: "" });
const t0 = Date.now();
r = await worker.fetch(new Request(`https://cur.test/${raw2}/stream/movie/tt1.json`), {}, ctx);
d = await r.json();
assert.ok(Date.now() - t0 < 12000);
assert.equal(d.hf.addons[1].ok, false);
assert.equal(d.streams.length, 2);   // sem chave: só as que já têm link

// Redirecionamentos para destinos locais são recusados antes de novo fetch.
{
  const config = encodeCfg({ a: ["https://redirect.test"] });
  const response = await worker.fetch(new Request(`https://cur.test/${config}/stream/movie/tt1.json`), {}, ctx);
  const data = await response.json();
  assert.equal(data.hf.addons[0].ok, false);
  assert.equal(data.streams.length, 0);
  assert.ok(!calls.some(c => c.url.startsWith("http://127.0.0.1/")));
}

// O orçamento reserva todos os pedidos iniciais e lotes TorBox.
{
  const previousFetch = globalThis.fetch;
  const configured = Array.from({ length: 12 }, (_, i) => `https://provider-${i}.test`);
  const requested = [];
  let cacheWrites = 0;
  globalThis.caches = { default: {
    async match() {},
    async put() { cacheWrites++; }
  }};
  globalThis.fetch = async (input) => {
    const url = new URL(input);
    requested.push(url);
    if (url.pathname.endsWith("/manifest.json")) return Response.json({ name: url.hostname });
    if (url.pathname.endsWith("/checkcached")) return Response.json({ success: true, data: {} });
    if (url.hostname === "provider-0.test") {
      return Response.json({ streams: Array.from({ length: 1500 }, (_, i) => ({
        name: "Filme",
        infoHash: i.toString(16).padStart(40, "0"),
        fileIdx: 0
      })) });
    }
    if (url.hostname === "provider-1.test" || url.pathname.startsWith("/relocated/")) {
      return Response.json({ streams: [] });
    }
    return new Response(null, { status: 302, headers: { Location: "/relocated" + url.pathname } });
  };
  try {
    const config = encodeCfg({ a: configured, k: "fixture" });
    const response = await worker.fetch(new Request(`https://cur.test/${config}/stream/movie/tt1.json`), {}, ctx);
    const data = await response.json();
    assert.equal(response.status, 200);
    assert.equal(requested.length, 48);
    assert.equal(requested.filter(url => url.pathname.endsWith("/manifest.json")).length, 12);
    assert.equal(requested.filter(url => url.pathname.startsWith("/stream/")).length, 12);
    assert.equal(requested.filter(url => url.pathname.startsWith("/relocated/")).length, 9);
    const batches = requested.filter(url => url.pathname.endsWith("/checkcached"));
    assert.equal(batches.length, 15);
    assert.ok(batches.every(url => url.searchParams.get("hash").split(",").length === 100));
    assert.equal(data.hf.addons.filter(addon => addon.err === "limite de redirecionamentos").length, 1);
    assert.ok(data.streams.length > 0);
    assert.equal(cacheWrites, 0);
  } finally {
    globalThis.fetch = previousFetch;
    delete globalThis.caches;
  }
}

// Respostas descartadas deixam de ocupar ligações de saída.
{
  const previousFetch = globalThis.fetch;
  const discarded = [];
  globalThis.fetch = async (input) => {
    const { pathname } = new URL(input);
    if (pathname.startsWith("/stream/")) {
      return Response.json({ streams: [{ infoHash: H1, url: "https://media.test/video.mp4" }] });
    }
    const body = new ReadableStream({ cancel() { discarded.push(pathname); } });
    return new Response(body, { status: 503 });
  };
  try {
    const config = encodeCfg({ a: ["https://provider.test"], k: "fixture" });
    const response = await worker.fetch(new Request(`https://cur.test/${config}/stream/movie/tt1.json`), {}, ctx);
    const data = await response.json();
    assert.equal(response.status, 200);
    assert.equal(data.streams.length, 1);
    assert.deepEqual(discarded.sort(), ["/manifest.json", "/v1/api/torrents/checkcached"]);
  } finally {
    globalThis.fetch = previousFetch;
  }
}

// reproduzir pelo TorBox
r = await worker.fetch(new Request(`https://cur.test/${raw}/play/${H1}/0/Filme.2160p.DV.mkv`), {}, ctx);
assert.equal(r.status, 302);
assert.equal(r.headers.get("Referrer-Policy"), "no-referrer");
assert.equal(r.headers.get("Cache-Control"), "no-store");
assert.equal(r.headers.get("Location"), "https://cdn.torbox.test/file.mkv");
const dl = calls.find((c) => c.url.includes("requestdl"));
assert.ok(dl.url.includes("file_id=0") && dl.url.includes("torrent_id=7"));
assert.equal(dl.init.redirect, "error");
assert.ok(calls.filter(c => c.url.includes("/torrents/checkcached")).every(c => c.init.redirect === "error"));

// O limite do fornecedor termina a operação antes de pedir novas ações.
{
  const previousFetch = globalThis.fetch;
  const requested = [];
  let cancelled = false;
  globalThis.fetch = async (input) => {
    requested.push(new URL(input).pathname);
    return new Response(new ReadableStream({ cancel() { cancelled = true; } }), {
      status: 429, headers: { "Retry-After": "47" }
    });
  };
  try {
    const response = await worker.fetch(new Request(`https://cur.test/${raw}/play/${H1}/0/video`), {}, ctx);
    assert.equal(response.status, 429);
    assert.equal(response.headers.get("Retry-After"), "47");
    assert.equal(response.headers.get("Cache-Control"), "private, no-store");
    assert.deepEqual(requested, ["/v1/api/torrents/mylist"]);
    assert.equal(cancelled, true);
  } finally {
    globalThis.fetch = previousFetch;
  }
}

// A cache antiga é validada e a ligação deve usar HTTPS.
{
  const previousFetch = globalThis.fetch;
  let target = "http://cdn.torbox.test/video.mp4";
  let writes = 0;
  globalThis.caches = { default: {
    async match() { return new Response("http://cdn.torbox.test/previous.mp4"); },
    async put() { writes++; }
  }};
  globalThis.fetch = async (input, init) => new URL(input).pathname.endsWith("/requestdl")
    ? Response.json({ success: true, data: target })
    : previousFetch(input, init);
  const url = `https://cur.test/${raw}/play/${H1}/0/video`;
  try {
    const blocked = await worker.fetch(new Request(url), {}, ctx);
    assert.equal(blocked.status, 502);
    assert.equal(blocked.headers.get("Location"), null);
    assert.equal(blocked.headers.get("Cache-Control"), "private, no-store");
    assert.equal(writes, 0);
    target = "https://cdn.torbox.test/video.mp4?ticket=fixture%2Bvalue";
    const refreshed = await worker.fetch(new Request(url), {}, ctx);
    assert.equal(refreshed.status, 302);
    assert.equal(refreshed.headers.get("Location"), target);
    assert.equal(writes, 1);
  } finally {
    globalThis.fetch = previousFetch;
    delete globalThis.caches;
  }
}

// manifesto e configuração inválida
r = await worker.fetch(new Request(`https://cur.test/${raw}/manifest.json`), {}, ctx);
assert.equal((await r.json()).resources[0], "stream");
r = await worker.fetch(new Request(`https://cur.test/xyz/stream/movie/tt1.json`), {}, ctx);
assert.equal(r.status, 400);

// sincronização na nuvem
{
  const roku = [{ m: "tt9", e: "1:1-3,2:5" }];
  assert.deepEqual(rokuToIds(roku), ["tt9:1:1", "tt9:1:2", "tt9:1:3", "tt9:2:5"]);
  assert.deepEqual(idsToRoku(rokuToIds(roku), 25), roku);
  assert.deepEqual(rokuToIds([{m: "tt9", e: "0:4,1:3-extra,1:foo-3,1:10-9,2:5"}]), ["tt9:0:4", "tt9:2:5"]);
  const longSeason = Array.from({length: 502}, (_, i) => `tt9:1:${i + 1}`);
  assert.deepEqual(rokuToIds(idsToRoku(longSeason, 25)), longSeason);
  let st = syncMerge({}, { progress: [{ m: "tt1", v: "tt1", t: 100, a: 10 }], watched: ["tt9:1:1"] }, 1000);
  st = syncMerge(st, { progress: [{ m: "tt1", v: "tt1", t: 500, a: 20 }, { m: "tt2", v: "tt2:1:1", t: 50, a: 15 }], watchedRoku: roku }, 1001);
  assert.equal(st.progress.length, 2);
  assert.equal(st.progress[0].t, 500);                   // o mais recente ganha
  assert.equal(st.watched.length, 4);                     // sem repetidos
  st = syncMerge(st, { done: ["tt2"] }, 1002);
  assert.equal(st.progress.length, 1);                    // acabado sai da lista
  st = syncMerge(st, { progress: [{ m: "tt2", v: "tt2:1:2", t: 9, a: 2000 }] }, 2001);
  assert.equal(st.progress.length, 2);                    // visto de novo depois: volta
  const original = JSON.stringify(st);
  syncMerge(st, { hidden: ["tt1"], watched: ["tt7:1:1"] }, 2002);
  assert.equal(JSON.stringify(st), original);             // a fusão é preparada antes da escrita
  // nome «null» vindo de um aparelho: limpo, e completado pelo outro lado mesmo que seja mais antigo
  let n1 = syncMerge({}, { progress: [{ m: "tt7", v: "tt7:1:1", t: 5, a: 50, n: "null", p: null }] }, 1);
  assert.equal(n1.progress[0].n, "");
  n1 = syncMerge(n1, { progress: [{ m: "tt7", v: "tt7:1:1", t: 5, a: 50, n: "VisionQuest", p: "https://x/p.jpg" }] }, 2);
  assert.equal(n1.progress[0].n, "VisionQuest");
  assert.equal(n1.progress[0].p, "https://x/p.jpg");
  const env = { SYNC: new Map() };
  env.SYNC.get = async (k) => Map.prototype.get.call(env.SYNC, k);
  env.SYNC.put = async (k, v) => Map.prototype.set.call(env.SYNC, k, v);
  const id = "abcdefghijklmnopqrstuv";
  let r = await worker.fetch(new Request(`https://cur.test/sync/${id}?d=roku`, { method: "POST", body: JSON.stringify({ progress: [{ m: "tt5", a: 5 }], watchedRoku: roku }) }), env, ctx);
  let d = await r.json();
  assert.ok(d.ok && d.progress[0].m === "tt5" && d.watchedRoku[0].m === "tt9");
  r = await worker.fetch(new Request(`https://cur.test/sync/${id}`), env, ctx);
  d = await r.json();
  assert.equal(d.watched.length, 4);
  const bearerUrl = "https://cur.test/sync?d=roku";
  r = await worker.fetch(new Request(bearerUrl, {method: "OPTIONS", headers: {
    Origin: "https://client.test",
    "Access-Control-Request-Method": "POST",
    "Access-Control-Request-Headers": "authorization, content-type",
  }}), {}, ctx);
  assert.equal(r.status, 204);
  assert.equal(r.headers.get("Cache-Control"), "no-store");
  assert.equal(r.headers.get("Access-Control-Allow-Origin"), "*");
  assert.equal(r.headers.get("Access-Control-Allow-Headers"), "Authorization, Content-Type");
  assert.equal(r.headers.get("Access-Control-Allow-Methods"), "GET, POST, OPTIONS");
  r = await worker.fetch(new Request(bearerUrl, {headers: {Authorization: "Bearer " + id}}), env, ctx);
  assert.equal(r.status, 200);
  assert.equal((await r.json()).watchedRoku[0].m, "tt9");
  // A retenção suporta o limite documentado e a entrada acima dele não altera o histórico.
  const completeHistory = Array.from({ length: 24 }, (_, i) => ({ m: `tt10${i}`, e: "1:1-500,2:1-500" }));
  assert.equal(rokuToIds(completeHistory).length, 24000);
  assert.equal(syncMerge({}, { watchedRoku: completeHistory }, 1000).watched.length, 6000);
  const previous = await env.SYNC.get("s:" + id);
  r = await worker.fetch(new Request(bearerUrl, {
    method: "POST",
    headers: {Authorization: "Bearer " + id},
    body: JSON.stringify({ watchedRoku: completeHistory, watched: ["tt10:1:1"] })
  }), env, ctx);
  assert.equal(r.status, 413);
  assert.equal(await env.SYNC.get("s:" + id), previous);
  const extendedIds = Array.from({ length: 10 }, (_, i) => ({ m: `addon-${i}-` + "a".repeat(512), e: "1:1-500" }));
  r = await worker.fetch(new Request(bearerUrl, {
    method: "POST",
    headers: { Authorization: "Bearer " + id },
    body: JSON.stringify({ watchedRoku: extendedIds })
  }), env, ctx);
  assert.equal(r.status, 413);
  assert.equal(await env.SYNC.get("s:" + id), previous);
  for (const authorization of ["", "Basic " + id, "Bearer curto"]) {
    r = await worker.fetch(new Request(bearerUrl, {headers: {Authorization: authorization}}), env, ctx);
    assert.equal(r.status, 401);
    assert.equal(r.headers.get("WWW-Authenticate"), "Bearer");
  }
  const strictEnv = {...env, SYNC_LEGACY_DISABLED: "1"};
  r = await worker.fetch(new Request(`https://cur.test/sync/${id}`), strictEnv, ctx);
  assert.equal(r.status, 404);
  r = await worker.fetch(new Request(bearerUrl, {headers: {Authorization: "Bearer " + id}}), strictEnv, ctx);
  assert.equal(r.status, 200);
  r = await worker.fetch(new Request(`https://cur.test/sync/curto`), env, ctx);
  assert.equal(r.status, 400);

  // Métodos inválidos não devem ler nem alterar o armazenamento.
  let reads = 0, writes = 0;
  const broken = { SYNC: {
    async get() { reads++; throw new Error("storage unavailable"); },
    async put() { writes++; }
  }};
  const syncUrl = `https://cur.test/sync/${id}`;
  r = await worker.fetch(new Request(syncUrl, {method: "DELETE"}), broken, ctx);
  assert.equal(r.status, 405);
  assert.equal(r.headers.get("Allow"), "GET, POST, OPTIONS");
  assert.equal(reads, 0);
  r = await worker.fetch(new Request(syncUrl, {method: "POST", body: "{}"}), broken, ctx);
  assert.equal(r.status, 503);
  assert.equal(writes, 0);
  r = await worker.fetch(new Request(syncUrl), broken, ctx);
  assert.equal(r.status, 503);
  const malformedStates = ["", "null", '{"progress":{}}', '{"watched":[null]}', '{"hidden":[]}', '{"done":{"tt2":"sem data"}}'];
  for (const stored of malformedStates) {
    const invalidState = { SYNC: {
      async get() { return stored; },
      async put() { writes++; }
    }};
    for (const init of [{}, {method: "POST", body: '{"done":["tt2"]}'}]) {
      r = await worker.fetch(new Request(bearerUrl, {...init,headers:{Authorization:"Bearer " + id}}), invalidState, ctx);
      assert.equal(r.status, 503);
      assert.equal(r.headers.get("Cache-Control"), "no-store");
    }
  }
  assert.equal(writes, 0);
  const readsBeforeInvalid = reads;
  for (const body of ["null", "[]", "42", "invalid", '{"watched":{}}']) {
    r = await worker.fetch(new Request(syncUrl, {method: "POST", body}), broken, ctx);
    assert.equal(r.status, 400);
  }
  assert.equal(reads, readsBeforeInvalid);
  const writeFailure = { SYNC: {
    async get() { return "{}"; },
    async put() { throw new Error("write unavailable"); }
  }};
  r = await worker.fetch(new Request(syncUrl, {method: "POST", body: '{"watched":["tt3:1:1"]}'}), writeFailure, ctx);
  assert.equal(r.status, 503);

  let saved = null, mutations = 0;
  const tracked = { SYNC: {
    async get() { return saved; },
    async put(key, value) { saved = value; mutations++; }
  }};
  const post = (data) => worker.fetch(new Request(syncUrl, {method:"POST",body:JSON.stringify(data)}), tracked, ctx);
  r = await post({});
  assert.equal(r.status, 200);
  assert.equal(mutations, 0);
  const progress = { m:"tt3", t:10, a:1 };
  r = await post({watched:["tt3:1:1"],progress:[progress],done:["tt2"]});
  assert.equal(r.status, 200);
  assert.equal(mutations, 1);
  const savedOnce = saved;
  const first = await r.json();
  r = await post({watched:["tt3:1:1"],progress:[progress],done:["tt2"]});
  assert.deepEqual(await r.json(), first);
  assert.equal(saved, savedOnce);
  assert.equal(mutations, 1);
  r = await post({watchedRoku:[{m:"tt3",e:"1:1-2"}]});
  assert.deepEqual((await r.json()).watched, ["tt3:1:1","tt3:1:2"]);
  assert.equal(mutations, 2);
}
clearInterval(keep);
// «⚡ pronto» segundo o add-on, mas o TorBox não tem: passa a por descarregar
{
  const items = [normalize({ name: "[TB⚡] Comet 4K", url: `https://comet.test/play/${"d".repeat(40)}/0` }, "Comet", 0),
                 normalize({ name: "[TB⚡] Comet 1080p", url: `https://comet.test/play/${"e".repeat(40)}/0` }, "Comet", 1)];
  const ready = new Set(["e".repeat(40)]); ready.checked = new Set(["d".repeat(40), "e".repeat(40)]);
  const out = curate(items, ready, { k: "K" }, "cfg", "https://cur.test");
  assert.equal(out[0].hf.hash, "e".repeat(40));                 // confirmada pelo TorBox vem primeiro
  assert.ok(out[1].hf.cached && !out[1].hf.confirmed && out[1].name.startsWith("[TB⚡]"));  // não confirmada: continua pronta, atrás
  const r2 = new Set(); r2.checked = new Set();   // sem confirmação do TorBox: não mexe
  assert.ok(curate([normalize({ name: "[TB⚡] X", url: `https://c/${"f".repeat(40)}` }, "C", 0)], r2, { k: "K" }, "c", "o")[0].hf.cached);
}
console.log("curador: todos os testes passaram");
