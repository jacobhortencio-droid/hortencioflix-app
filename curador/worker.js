// Hortêncioflix · Fontes curadas
// Add-on Stremio (Cloudflare Worker) que junta as fontes de todos os teus add-ons num só pedido:
//  - pede a todos em paralelo (cada um com limite de tempo, um lento não atrasa os outros)
//  - remove repetidos (o mesmo ficheiro vindo de vários add-ons)
//  - confirma de uma vez no TorBox o que já está pronto a ver
//  - torna jogáveis pelo TorBox as fontes «só torrent» (sem link), através de /play
//  - guarda o resultado 10 min (abrir o mesmo título no Android e na Roku é instantâneo)
// A configuração vai no próprio endereço (base64url de {"a":[add-ons],"k":"chave TorBox"}),
// por isso o servidor não guarda nada teu. Nunca escreve a chave em registos.

const VERSION = "1.5.1";
const TB = "https://api.torbox.app/v1/api";
const UA = "Hortencioflix-Curador/" + VERSION;
const ADDON_TIMEOUT_MS = 8000;
const MAX_ADDONS = 12;
const MAX_ADDON_BYTES = 4 * 1024 * 1024;
const MAX_MANIFEST_BYTES = 256 * 1024;
const MAX_SYNC_BYTES = 1024 * 1024;
const MAX_TORBOX_BYTES = 4 * 1024 * 1024;
const MAX_PLAY_LINK_LENGTH = 8 * 1024;
const ADDON_CONCURRENCY = 3;
const TORBOX_CONCURRENCY = 3;
const TORBOX_HASH_BATCH = 100;
const MAX_TORBOX_HASHES = 1500;
// Leave room for the Cache API within the 50-subrequest Workers Free limit.
const STREAM_FETCH_BUDGET = 48;

class RedirectBudgetError extends Error {}

// Read bounded bodies without relying on a potentially inaccurate Content-Length.
export async function readBoundedText(response, limit) {
  const declared = response.headers.get("Content-Length");
  if (declared !== null && Number(declared) > limit) {
    if (response.body) await response.body.cancel();
    throw new Error("resposta demasiado grande");
  }
  if (!response.body) return "";
  const reader = response.body.getReader();
  const decoder = new TextDecoder();
  const parts = [];
  let bytes = 0;
  try {
    for (;;) {
      const { done, value } = await reader.read();
      if (done) break;
      bytes += value.byteLength;
      if (bytes > limit) throw new Error("resposta demasiado grande");
      parts.push(decoder.decode(value, { stream: true }));
    }
    parts.push(decoder.decode());
    return parts.join("");
  } catch (error) {
    try { await reader.cancel(); } catch {}
    throw error;
  } finally {
    reader.releaseLock();
  }
}

export async function mapLimited(items, limit, fn) {
  if (!Number.isInteger(limit) || limit < 1) throw new RangeError("limite inválido");
  const results = new Array(items.length);
  let cursor = 0;
  await Promise.all(Array.from({ length: Math.min(limit, items.length) }, async () => {
    while (cursor < items.length) {
      const i = cursor++;
      results[i] = await fn(items[i], i);
    }
  }));
  return results;
}

const MAX_CACHED = 300;
const MAX_OTHER = 60;
// áudio dobrado em português: nunca fica de fora pelo limite
const PT_RX = /dublad|dobrad|\bdual\b|pt-?br|\bptbr\b|portugu|\bpor\b|🇧🇷|🇵🇹|nacional/i;
const CACHE_SECS = 600;
const VIDEO_RX = /\.(mkv|mp4|avi|m4v|mov|ts|m2ts|webm|wmv)$/i;

export default {
  async fetch(request, env, ctx) {
    if (request.method === "OPTIONS") {
      const response = new Response(null, { status: 204 });
      if (new URL(request.url).pathname.split("/").filter(Boolean)[0] === "sync") {
        response.headers.set("Access-Control-Allow-Headers", "Authorization, Content-Type");
        response.headers.set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        response.headers.set("Cache-Control", "no-store");
      }
      return cors(response);
    }
    try {
      return cors(await route(request, ctx, env));
    } catch (e) {
      // nunca devolver erro ao leitor: lista vazia (a app volta a pedir diretamente aos add-ons)
      return cors(privateResponse(json({ streams: [], error: "erro interno" })));
    }
  },
};

async function route(request, ctx, env) {
  const url = new URL(request.url);
  const parts = url.pathname.split("/").filter(Boolean);
  const origin = url.origin;
  if (parts.length === 0) return landing();
  if (parts[0] === "health") return json({ ok: true, name: "Hortêncioflix · Fontes curadas", version: VERSION, sync: !!(env && env.SYNC) });
  if (parts[0] === "sync") {
    if (parts.length === 1) {
      const match = /^Bearer ([A-Za-z0-9_-]{20,64})$/i.exec(request.headers.get("Authorization") || "");
      if (!match) {
        const response = json({ ok: false, error: "autenticação necessária" }, 401);
        response.headers.set("WWW-Authenticate", "Bearer");
        return response;
      }
      return cloudSync(request, match[1], env);
    }
    if (parts.length === 2 && env?.SYNC_LEGACY_DISABLED !== "1") return cloudSync(request, parts[1], env);
    return json({ ok: false, error: "não encontrado" }, 404);
  }
  if (parts[0] === "manifest.json") return json(manifest(false));
  const cfgRaw = parts[0];
  const cfg = decodeCfg(cfgRaw);
  if (!cfg) return json({ streams: [], error: "configuração inválida" }, 400);
  if (parts[1] === "manifest.json") return json(manifest(true));
  if (parts[1] === "stream" && parts.length >= 4) {
    const type = decodeURIComponent(parts[2]);
    const id = decodeURIComponent(parts.slice(3).join("/")).replace(/\.json$/, "");
    return streams(cfg, cfgRaw, type, id, origin, ctx);
  }
  if (parts[1] === "play" && parts.length >= 4) {
    const hash = parts[2].toLowerCase();
    const idx = parseInt(parts[3], 10);
    const name = parts[4] ? decodeURIComponent(parts[4]) : "";
    try {
      return privateResponse(await play(cfg, hash, isNaN(idx) ? -1 : idx, name, request, ctx));
    } catch (error) {
      if (!(error instanceof TorboxRateLimitError)) throw error;
      return privateResponse(new Response("Limite temporário do TorBox.", {
        status: 429,
        headers: { "Retry-After": error.retryAfter },
      }));
    }
  }
  return json({ error: "não encontrado" }, 404);
}

// ---------- Configuração ----------

// URL screening is defense in depth; DNS rebinding requires egress controls.
export function publicHttpUrl(input) {
  const u = new URL(input);
  const h = u.hostname.toLowerCase().replace(/\.$/, "");
  if (!["http:", "https:"].includes(u.protocol) || u.username || u.password || u.port ||
      !h.includes(".") || /^[\d.]+$/.test(h) || h.includes(":") ||
      /(?:^|\.)(localhost|local|internal|lan|home|invalid|onion)$/.test(h)) {
    throw new Error("URL recusado");
  }
  return u;
}

async function fetchPublicAddon(input, options, takeRedirect) {
  let url = publicHttpUrl(input);
  for (let hop = 0; hop <= 3; hop++) {
    const r = await fetch(url.href, { ...options, redirect: "manual" });
    if (![301, 302, 303, 307, 308].includes(r.status)) return r;
    const location = r.headers.get("Location");
    if (r.body) await r.body.cancel();
    if (!location || hop === 3) throw new Error("redirecionamento recusado");
    const next = publicHttpUrl(new URL(location, url).href);
    if (url.protocol === "https:" && next.protocol !== "https:") throw new Error("redirecionamento recusado");
    if (!takeRedirect()) throw new RedirectBudgetError("limite de redirecionamentos");
    url = next;
  }
  throw new Error("redirecionamento recusado");
}

export function decodeCfg(raw) {
  try {
    let b = raw.replace(/-/g, "+").replace(/_/g, "/");
    while (b.length % 4) b += "=";
    const txt = new TextDecoder().decode(Uint8Array.from(atob(b), (c) => c.charCodeAt(0)));
    const o = JSON.parse(txt);
    if (!o || !Array.isArray(o.a)) return null;
    const addons = [];
    for (const x of o.a) {
      if (typeof x !== "string") continue;
      let u;
      try {
        const parsed = publicHttpUrl(x.trim().replace(/^stremio:\/\//i, "https://"));
        if (parsed.search || parsed.hash) continue;
        u = parsed.href.replace(/\/+$/, "").replace(/\/manifest\.json$/i, "");
      } catch { continue; }
      if (!addons.includes(u)) addons.push(u);
      if (addons.length >= MAX_ADDONS) break;
    }
    return { a: addons, k: typeof o.k === "string" ? o.k.trim() : "" };
  } catch (e) {
    return null;
  }
}

export function encodeCfg(o) {
  const bytes = new TextEncoder().encode(JSON.stringify(o));
  let s = "";
  for (const b of bytes) s += String.fromCharCode(b);
  return btoa(s).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

function manifest(configured) {
  return {
    id: "app.hortencioflix.curador",
    version: VERSION,
    name: "Hortêncio · Fontes curadas",
    description: "Junta as fontes de todos os teus add-ons, sem repetidos, e confirma no TorBox o que já está pronto.",
    resources: ["stream"],
    types: ["movie", "series", "anime", "other"],
    idPrefixes: ["tt", "kitsu", "mal", "anilist", "tmdb"],
    catalogs: [],
    behaviorHints: { configurable: false, configurationRequired: !configured },
  };
}

// ---------- Fontes ----------

export function quality(t) {
  const s = t.toLowerCase();
  if (/2160p|\b4k\b|\buhd\b/.test(s)) return 2160;
  if (s.includes("1440p")) return 1440;
  if (s.includes("1080p")) return 1080;
  if (s.includes("720p")) return 720;
  if (/480p|576p/.test(s)) return 480;
  return 0;
}

export function sizeGb(t) {
  const m = /(\d+(?:[.,]\d+)?)\s?(GB|MB|GiB|MiB|TB)\b/i.exec(t);
  if (!m) return 0;
  const v = parseFloat(m[1].replace(",", "."));
  const u = m[2].toUpperCase();
  if (u === "MB" || u === "MIB") return v / 1024;
  if (u === "TB") return v * 1024;
  return v;
}

export function normalize(s, addon, order) {
  const bh = (s && typeof s.behaviorHints === "object" && s.behaviorHints) || {};
  const label = String(s.name || "");
  const detail = String(s.title || s.description || "");
  const filename = String(bh.filename || "");
  const url = typeof s.url === "string" && /^https?:\/\//i.test(s.url) ? s.url : "";
  let hash = typeof s.infoHash === "string" ? s.infoHash.toLowerCase() : "";
  if (!hash && url) {
    const m = /(?:^|[^a-f0-9])([a-f0-9]{40})(?:[^a-f0-9]|$)/i.exec(url);
    if (m) hash = m[1].toLowerCase();
  }
  const text = `${label} ${detail} ${filename}`;
  return {
    s, addon, label, detail, filename, url, hash, order,
    idx: Number.isInteger(s.fileIdx) ? s.fileIdx : -1,
    q: quality(text),
    gb: sizeGb(text),
    uncached: /download\]/i.test(label),
  };
}

function dedupeKey(it) {
  const f = it.filename.toLowerCase().trim();
  if (it.hash) return it.hash + "|" + (f || String(it.idx));
  if (f.length > 8) return "f|" + f;
  return "u|" + it.url;
}

async function addonName(base, takeRedirect) {
  try {
    const r = await fetchPublicAddon(base + "/manifest.json", {
      headers: { "User-Agent": UA },
      signal: AbortSignal.timeout(4000),
      cf: { cacheTtl: 86400, cacheEverything: true },
    }, takeRedirect);
    if (r.ok) {
      const m = JSON.parse(await readBoundedText(r, MAX_MANIFEST_BYTES));
      if (m && typeof m.name === "string" && m.name) return m.name;
    } else if (r.body) await r.body.cancel();
  } catch (e) {}
  try { return new URL(base).hostname; } catch (e) { return "Add-on"; }
}

async function fetchAddon(base, type, id, takeRedirect) {
  const path = `${base}/stream/${encodeURIComponent(type)}/${encodeURIComponent(id).replace(/%3A/gi, ":")}.json`;
  const [name, list] = await Promise.all([
    addonName(base, takeRedirect),
    (async () => {
      try {
        const t0 = Date.now();
        const r = await fetchPublicAddon(path, { headers: { "User-Agent": UA, Accept: "application/json" }, signal: AbortSignal.timeout(ADDON_TIMEOUT_MS) }, takeRedirect);
        const txt = await readBoundedText(r, MAX_ADDON_BYTES);
        const ms = Date.now() - t0;
        // 404 = este add-on não tem nada para este título (não é falha)
        if (r.status === 404) return { ok: true, streams: [], status: 404, ms };
        if (!r.ok) return { ok: false, streams: [], status: r.status, ms, err: (r.status === 403 || r.status === 429 || r.status === 503) && /<html|<!doctype/i.test(txt) ? "bloqueia servidores (HTTP " + r.status + ")" : "HTTP " + r.status };
        let d = null;
        try { d = JSON.parse(txt); } catch (e) {
          return { ok: false, streams: [], status: r.status, ms, err: /<html|<!doctype/i.test(txt) ? "bloqueado (página HTML)" : "resposta inválida" };
        }
        return { ok: true, streams: Array.isArray(d && d.streams) ? d.streams : [], status: r.status, ms };
      } catch (e) {
        if (e instanceof RedirectBudgetError) {
          return { ok: false, streams: [], status: 0, budgetLimited: true, err: e.message };
        }
        const n = (e && e.name) || "";
        return { ok: false, streams: [], status: 0, err: n === "TimeoutError" || n === "AbortError" ? "sem resposta em 8 s" : "erro de rede" };
      }
    })(),
  ]);
  return { base, name, ...list };
}

// Quais destes hashes já estão prontos no TorBox (pedidos de 100 em 100)
export async function torboxCached(key, hashes) {
  const ready = new Set();
  ready.checked = new Set();   // hashes que o TorBox confirmou (com ou sem cache)
  if (!key || hashes.length === 0) return ready;
  const chunks = [];
  for (let i = 0; i < hashes.length; i += TORBOX_HASH_BATCH) chunks.push(hashes.slice(i, i + TORBOX_HASH_BATCH));
  await mapLimited(chunks, TORBOX_CONCURRENCY, async (c) => {
    try {
      const r = await fetch(`${TB}/torrents/checkcached?hash=${c.join(",")}&format=object&list_files=false`, {
        headers: { Authorization: "Bearer " + key, "User-Agent": UA },
        signal: AbortSignal.timeout(6000),
        redirect: "error",
      });
      if (!r.ok) {
        if (r.body) await r.body.cancel();
        return;
      }
      const d = JSON.parse(await readBoundedText(r, MAX_TORBOX_BYTES));
      if (d && d.success === true) for (const h of c) ready.checked.add(h);
      const data = d && d.data;
      if (Array.isArray(data)) {
        for (const x of data) if (x && x.hash) ready.add(String(x.hash).toLowerCase());
      } else if (data && typeof data === "object") {
        for (const k of Object.keys(data)) if (data[k]) ready.add(k.toLowerCase());
      }
    } catch (e) {}
  });
  return ready;
}

async function streams(cfg, cfgRaw, type, id, origin, ctx) {
  const cache = typeof caches !== "undefined" ? caches.default : null;
  const scope = await shortHash(cfgRaw);
  const cacheReq = new Request(`${origin}/_internal/cache/v2/${scope}/stream/${encodeURIComponent(type)}/${encodeURIComponent(id)}.json`);
  if (cache) {
    const hit = await cache.match(cacheReq);
    if (hit) return privateResponse(hit);
  }
  const t0 = Date.now();
  // Reserve both initial calls for every configured add-on and all possible
  // TorBox batches. Only the remaining slots are shared by redirects.
  const torboxSlots = cfg.k ? Math.ceil(MAX_TORBOX_HASHES / TORBOX_HASH_BATCH) : 0;
  let redirectsLeft = STREAM_FETCH_BUDGET - cfg.a.length * 2 - torboxSlots;
  const takeRedirect = () => {
    if (redirectsLeft <= 0) return false;
    redirectsLeft--;
    return true;
  };
  const results = await mapLimited(cfg.a, ADDON_CONCURRENCY, (b) => fetchAddon(b, type, id, takeRedirect));
  const items = [];
  let order = 0;
  for (const r of results) for (const s of r.streams) if (s && typeof s === "object") items.push(normalize(s, r.name, order++));

  const hashes = [...new Set(items.filter((x) => x.hash).map((x) => x.hash))].slice(0, MAX_TORBOX_HASHES);
  const ready = await torboxCached(cfg.k, hashes);
  const out = curate(items, ready, cfg, cfgRaw, origin);

  const body = {
    streams: out,
    cacheMaxAge: CACHE_SECS,
    hf: {
      version: VERSION,
      ms: Date.now() - t0,
      addons: results.map((r) => ({ name: r.name, ok: r.ok, n: r.streams.length, status: r.status || 0, ms: r.ms || 0, err: r.err || "" })),
      checked: hashes.length,
      ready: ready.size,
    },
  };
  const resp = json(body, 200, out.length > 0 ? CACHE_SECS : 0);
  if (cache && out.length > 0 && !results.some((result) => result.budgetLimited) && ctx?.waitUntil) {
    ctx.waitUntil(cache.put(cacheReq, resp.clone()));
  }
  return privateResponse(resp);
}

// Junta, tira repetidos, marca o que está pronto e ordena (pronto > qualidade > ordem dos add-ons)
export function curate(items, ready, cfg, cfgRaw, origin) {
  const best = new Map();
  for (const it of items) {
    if (it.url) {
      it.cached = !it.uncached;
      // o TorBox já tem este ficheiro: um link TorBox marcado «download» passa a pronto
      if (it.uncached && it.hash && ready.has(it.hash) && /\[TB/i.test(it.label)) {
        it.cached = true;
        it.label = it.label.replace(/\[TB[^\]]*download\]/i, "[TB+]");
      }
      // o add-on diz «pronto» mas o TorBox não o confirma: continua pronta (a confirmação do TorBox nem sempre
      // é completa) mas fica atrás das confirmadas; a app testa-a antes de a tocar
      if (it.cached && it.hash && ready.checked && ready.checked.has(it.hash) && !ready.has(it.hash)) it.unconfirmed = true;
    } else if (it.hash && cfg.k) {
      // fonte «só torrent»: passa a jogável pelo TorBox
      it.cached = ready.has(it.hash);
      const name = encodeURIComponent((it.filename || "video").slice(0, 120));
      it.url = `${origin}/${cfgRaw}/play/${it.hash}/${it.idx}/${name}`;
      it.label = (it.cached ? "[TB+] " : "[TB download] ") + it.label;
    } else {
      continue;
    }
    const k = dedupeKey(it);
    const prev = best.get(k);
    if (!prev || (it.cached && !prev.cached)) best.set(k, it);
  }
  const list = [...best.values()];
  list.sort((a, b) => (b.cached - a.cached) || ((a.unconfirmed ? 1 : 0) - (b.unconfirmed ? 1 : 0)) || (b.q - a.q) || (a.order - b.order));
  // limite: até 300 prontas e 60 por descarregar, mas as dobradas em português ficam sempre
  let nc = 0, no = 0;
  const kept = list.filter((it) => {
    const pt = PT_RX.test(`${it.label} ${it.detail} ${it.filename}`);
    if (it.cached) { nc++; return nc <= MAX_CACHED || pt; }
    no++; return no <= MAX_OTHER || pt;
  });
  return kept.map((it) => {
    const o = { ...it.s };
    delete o.infoHash;
    delete o.fileIdx;
    delete o.sources;
    o.name = it.label;
    o.url = it.url;
    o.addon = it.addon;
    o.behaviorHints = { ...(it.s.behaviorHints || {}) };
    if (it.filename) o.behaviorHints.filename = it.filename;
    o.hf = { cached: !!it.cached, confirmed: !it.unconfirmed, hash: it.hash || "", q: it.q, gb: Math.round(it.gb * 100) / 100 };
    return o;
  });
}

// ---------- Reproduzir uma fonte «só torrent» pelo TorBox ----------

class TorboxRateLimitError extends Error {
  constructor(rawRetryAfter) {
    super("limite temporário do TorBox");
    const digits = rawRetryAfter !== null && /^\d+$/.test(rawRetryAfter);
    const seconds = digits ? Number(rawRetryAfter) : Math.ceil((Date.parse(rawRetryAfter) - Date.now()) / 1000);
    this.retryAfter = Number.isSafeInteger(seconds) && seconds > 0 ? String(seconds) : "60";
  }
}

async function tbJson(path, key, init = {}) {
  const r = await fetch(TB + path, {
    ...init,
    headers: { Authorization: "Bearer " + key, "User-Agent": UA, ...(init.headers || {}) },
    signal: AbortSignal.timeout(12000),
    redirect: "error",
  });
  if (!r.ok) {
    if (r.body) await r.body.cancel();
    if (r.status === 429) throw new TorboxRateLimitError(r.headers.get("Retry-After"));
    return null;
  }
  try { return JSON.parse(await readBoundedText(r, MAX_TORBOX_BYTES)); } catch (e) { return null; }
}

function torboxPlaybackUrl(value) {
  if (typeof value !== "string" || value.length > MAX_PLAY_LINK_LENGTH) return null;
  try {
    const target = publicHttpUrl(value);
    return target.protocol === "https:" ? target.href : null;
  } catch {
    return null;
  }
}

export function pickFile(files, idx, name) {
  if (!Array.isArray(files) || files.length === 0) return null;
  const vids = files.filter((f) => VIDEO_RX.test(String(f.name || f.short_name || "")));
  const pool = vids.length ? vids : files;
  if (name && name !== "video") {
    const n = name.toLowerCase();
    const f = pool.find((x) => String(x.short_name || x.name || "").toLowerCase().endsWith(n) || String(x.name || "").toLowerCase().endsWith("/" + n));
    if (f) return f;
  }
  if (idx >= 0) {
    const f = files.find((x) => x.id === idx);
    if (f && VIDEO_RX.test(String(f.name || f.short_name || ""))) return f;
  }
  return pool.reduce((a, b) => ((b.size || 0) > (a.size || 0) ? b : a));
}

function isReady(t) {
  if (!t) return false;
  const st = String(t.download_state || "").toLowerCase();
  return t.download_finished === true || t.download_present === true || /cached|completed|uploading|seeding/.test(st);
}

async function play(cfg, hash, idx, name, request, ctx) {
  if (!cfg.k) return new Response("Falta a chave TorBox.", { status: 403 });
  if (!/^[a-f0-9]{40}$/.test(hash)) return new Response("Hash inválido.", { status: 400 });
  const cache = typeof caches !== "undefined" ? caches.default : null;
  const ck = new Request(new URL(request.url).origin + "/link/" + hash + "/" + idx + "/" + encodeURIComponent(name) + "/" + (await shortHash(cfg.k)));
  if (cache) {
    const hit = await cache.match(ck);
    if (hit) {
      try {
        const link = torboxPlaybackUrl(await readBoundedText(hit, MAX_PLAY_LINK_LENGTH));
        if (link) return Response.redirect(link, 302);
      } catch {}
    }
  }
  const key = cfg.k;
  const list = await tbJson("/torrents/mylist?bypass_cache=true", key);
  if (list?.success === false || !Array.isArray(list?.data)) {
    return new Response("TorBox temporariamente indisponível.", { status: 503 });
  }
  let t = list.data.find((x) => x && String(x.hash || "").toLowerCase() === hash);
  if (!t) {
    const fd = new FormData();
    fd.append("magnet", "magnet:?xt=urn:btih:" + hash);
    const c = await tbJson("/torrents/createtorrent", key, { method: "POST", body: fd });
    const tid = c && c.data && (c.data.torrent_id || c.data.id);
    if (!tid) {
      return new Response("TorBox: pedido recusado.", { status: 502 });
    }
    const one = await tbJson(`/torrents/mylist?bypass_cache=true&id=${tid}`, key);
    t = one && one.data && !Array.isArray(one.data) ? one.data : null;
    if (!t) return new Response("A preparar no TorBox…", { status: 503, headers: { "Retry-After": "30" } });
  }
  if (!isReady(t)) return new Response("A descarregar no TorBox…", { status: 503, headers: { "Retry-After": "60" } });
  const f = pickFile(t.files, idx, name);
  if (!f) return new Response("Sem ficheiro de vídeo.", { status: 404 });
  const dl = await tbJson(`/torrents/requestdl?token=${encodeURIComponent(key)}&torrent_id=${t.id}&file_id=${f.id}`, key);
  const link = dl?.success === false ? null : torboxPlaybackUrl(dl?.data);
  if (!link) return new Response("O TorBox não deu um link válido.", { status: 502 });
  if (cache && ctx && ctx.waitUntil) {
    ctx.waitUntil(cache.put(ck, new Response(link, { headers: { "Cache-Control": "max-age=1800" } })));
  }
  return Response.redirect(link, 302);
}

async function shortHash(s) {
  const d = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(s));
  return [...new Uint8Array(d)].map((b) => b.toString(16).padStart(2, "0")).join("");
}

// ---------- Utilitários ----------

function json(o, status = 200, maxAge = 0) {
  return new Response(JSON.stringify(o), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": maxAge > 0 ? `public, max-age=${maxAge}` : "no-store",
    },
  });
}

function privateResponse(r) {
  const headers = new Headers(r.headers);
  headers.set("Cache-Control", "private, no-store");
  return new Response(r.body, { status: r.status, statusText: r.statusText, headers });
}

function cors(r) {
  const h = new Headers(r.headers);
  h.set("Access-Control-Allow-Origin", "*");
  if (!h.has("Access-Control-Allow-Headers")) h.set("Access-Control-Allow-Headers", "*");
  h.set("Referrer-Policy", "no-referrer");
  if (r.status >= 300 && r.status < 400) h.set("Cache-Control", "no-store");
  return new Response(r.body, { status: r.status, statusText: r.statusText, headers: h });
}

function landing() {
  const html = `<!doctype html><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Hortêncioflix · Fontes curadas</title>
<style>body{font-family:system-ui,sans-serif;max-width:640px;margin:40px auto;padding:0 16px;line-height:1.5;background:#0f1014;color:#eee}code{background:#222;padding:2px 6px;border-radius:4px}</style>
<h1>Hortêncioflix · Fontes curadas</h1>
<p>O servidor está a funcionar (versão ${VERSION}).</p>
<p>Na app Android: <b>Definições › Fontes curadas</b> e cola este endereço: <code id="u"></code></p>
<p>A Roku recebe-o pela sincronização.</p>
<script>document.getElementById("u").textContent=location.origin</script>`;
  return new Response(html, { headers: { "Content-Type": "text/html; charset=utf-8" } });
}

// ---------- Sincronização na nuvem (Android ⇄ Roku, em qualquer rede, sem a Roku ter de estar aberta) ----------
// Cada casa tem um código secreto (≥ 20 letras) criado pela app Android. Guarda só o essencial:
// «Continuar a ver», episódios vistos, títulos acabados e os que tiraste da lista. Nada de chaves nem contas.

const SYNC_ID = /^[A-Za-z0-9_-]{20,64}$/;
const WATCH_MAX_RANGE_SPAN = 500;
const MAX_SYNC_WATCHED = 6000;
// Clients may sync more than the retained history after working offline.
const MAX_SYNC_INPUT_WATCHED = 24_000;
const MAX_EXPANDED_HISTORY_CHARS = 2 * 1024 * 1024;

class SyncHistoryLimitError extends Error {}

function isRecord(value) {
  return value !== null && typeof value === "object" && !Array.isArray(value);
}

function readSyncState(value) {
  if (!isRecord(value)) throw new Error("estado inválido");
  const { progress = [], watched = [], done = {}, hidden = {}, updated = 0 } = value;
  const validTimes = (map) => isRecord(map) && Object.values(map).every(Number.isSafeInteger);
  if (!Array.isArray(progress) || !progress.every((item) => isRecord(item) && typeof item.m === "string" && item.m) ||
      !Array.isArray(watched) || !watched.every((id) => typeof id === "string") ||
      !validTimes(done) || !validTimes(hidden) || !Number.isSafeInteger(updated)) {
    throw new Error("estado inválido");
  }
  return { progress, watched, done, hidden, updated };
}

function sameSyncContent(previous, next) {
  return previous.watched.length === next.watched.length &&
    previous.watched.every((id, i) => id === next.watched[i]) &&
    ["progress", "done", "hidden"].every((field) => JSON.stringify(previous[field]) === JSON.stringify(next[field]));
}

export function syncMerge(state, inc, now) {
  const incomingWatched = Array.isArray(inc.watched) ? inc.watched : [];
  if (incomingWatched.length > MAX_SYNC_INPUT_WATCHED) throw new SyncHistoryLimitError();
  const incomingRoku = rokuToIds(inc.watchedRoku, MAX_SYNC_INPUT_WATCHED - incomingWatched.length);

  const st = {
    progress: Array.isArray(state.progress) ? state.progress : [],
    watched: Array.isArray(state.watched) ? [...state.watched] : [],
    done: Object.assign(Object.create(null), state.done),
    hidden: Object.assign(Object.create(null), state.hidden),
  };
  // acabados / retirados (com a hora a que isso aconteceu)
  for (const m of (Array.isArray(inc.done) ? inc.done : [])) if (typeof m === "string" && m && !st.done[m]) st.done[m] = now;
  for (const m of (Array.isArray(inc.hidden) ? inc.hidden : [])) if (typeof m === "string" && m) st.hidden[m] = now;
  // «Continuar a ver»: por título, fica o mais recente
  const best = new Map();
  // texto limpo: nunca guardar «null»/«undefined» como nome
  const txt = (v, n) => { const t = v == null ? "" : String(v); return (t === "null" || t === "undefined" ? "" : t).slice(0, n); };
  for (const o of [...st.progress, ...(Array.isArray(inc.progress) ? inc.progress : [])]) {
    if (!o || typeof o.m !== "string" || !o.m) continue;
    const cur = best.get(o.m);
    const e = { m: o.m, v: txt(o.v, 80), t: Number(o.t) || 0, d: Number(o.d) || 0, n: txt(o.n, 120), p: txt(o.p, 300), y: txt(o.y, 12), a: Number(o.a) || 0 };
    if (!cur) { best.set(o.m, e); continue; }
    // fica o mais recente; nome, capa e tipo em falta completam-se com os do outro lado
    const [win, other] = e.a > cur.a ? [e, cur] : [cur, e];
    if (!win.n) win.n = other.n;
    if (!win.p) win.p = other.p;
    if (!win.y) win.y = other.y;
    best.set(o.m, win);
  }
  // um título acabado/retirado só volta se for visto de novo depois disso
  st.progress = [...best.values()]
    .filter((o) => !(st.done[o.m] && st.done[o.m] >= o.a) && !(st.hidden[o.m] && st.hidden[o.m] >= o.a))
    .sort((a, b) => b.a - a.a).slice(0, 30);
  // vistos: junta (formato do Android "tt1:1:2" e o compacto da Roku {m, e:"1:1-8,2:3"})
  const seen = new Set(st.watched);
  const add = (id) => { if (typeof id === "string" && id && !seen.has(id)) { seen.add(id); st.watched.push(id); } };
  for (const id of incomingWatched) add(id);
  for (const id of incomingRoku) add(id);
  if (st.watched.length > MAX_SYNC_WATCHED) st.watched = st.watched.slice(-MAX_SYNC_WATCHED);
  // limites
  const trim = (o, n) => Object.fromEntries(Object.entries(o).sort((a, b) => b[1] - a[1]).slice(0, n));
  st.done = trim(st.done, 400);
  st.hidden = trim(st.hidden, 200);
  st.updated = now;
  return st;
}

export function rokuToIds(arr, limit = MAX_SYNC_INPUT_WATCHED) {
  const out = [];
  if (!Array.isArray(arr)) return out;
  let remainingChars = MAX_EXPANDED_HISTORY_CHARS;
  for (const o of arr) {
    if (!o || typeof o.m !== "string") continue;
    for (const part of String(o.e || "").split(",")) {
      const match = /^(\d+):(\d+)(?:-(\d+))?$/.exec(part);
      if (!match) continue;
      const season = Number(match[1]);
      const from = Number(match[2]);
      const to = Number(match[3] ?? match[2]);
      if (![season, from, to].every(Number.isSafeInteger) || to < from || to - from > WATCH_MAX_RANGE_SPAN) continue;
      const count = to - from + 1;
      // The final episode has the longest numeric representation in the range.
      remainingChars -= count * (o.m.length + String(season).length + String(to).length + 2);
      if (out.length + count > limit || remainingChars < 0) throw new SyncHistoryLimitError();
      for (let e = from; e <= to; e++) out.push(`${o.m}:${season}:${e}`);
    }
  }
  return out;
}

/** Vistos em formato compacto para a Roku (as séries vistas mais recentemente primeiro). */
export function idsToRoku(ids, limit) {
  const by = new Map();
  for (let i = ids.length - 1; i >= 0; i--) {
    const p = ids[i].split(":");
    if (p.length !== 3) continue;
    if (!/^\d+$/.test(p[1]) || !/^\d+$/.test(p[2])) continue;
    const sn = Number(p[1]), ep = Number(p[2]);
    if (!Number.isSafeInteger(sn) || !Number.isSafeInteger(ep)) continue;
    if (!by.has(p[0])) { if (by.size >= limit) continue; by.set(p[0], new Map()); }
    const s = by.get(p[0]);
    if (!s.has(sn)) s.set(sn, new Set());
    s.get(sn).add(ep);
  }
  const out = [];
  for (const [m, seasons] of by) {
    const parts = [];
    for (const [sn, eps] of [...seasons].sort((a, b) => a[0] - b[0])) {
      const list = [...eps].sort((a, b) => a - b);
      let a = list[0], prev = list[0];
      for (let i = 1; i <= list.length; i++) {
        if (i < list.length && list[i] === prev + 1 && list[i] - a <= WATCH_MAX_RANGE_SPAN) { prev = list[i]; continue; }
        parts.push(`${sn}:${a === prev ? a : a + "-" + prev}`);
        if (i < list.length) { a = list[i]; prev = list[i]; }
      }
    }
    out.push({ m, e: parts.join(",") });
  }
  return out;
}

function syncView(st, device) {
  const v = {
    ok: true,
    updated: st.updated || 0,
    progress: (st.progress || []).slice(0, device === "roku" ? 12 : 30),
    done: Object.keys(st.done || {}),
    hidden: Object.keys(st.hidden || {}),
  };
  if (device === "roku") v.watchedRoku = idsToRoku(st.watched || [], 25);
  else v.watched = st.watched || [];
  return v;
}

async function cloudSync(request, id, env) {
  if (!env || !env.SYNC) return json({ ok: false, error: "sincronização na nuvem ainda não ativada no servidor" }, 503);
  if (!SYNC_ID.test(id)) return json({ ok: false, error: "código inválido" }, 400);
  if (request.method !== "GET" && request.method !== "POST") {
    const response = json({ ok: false, error: "método não permitido" }, 405);
    response.headers.set("Allow", "GET, POST, OPTIONS");
    return response;
  }
  let incoming;
  if (request.method === "POST") {
    try { incoming = JSON.parse(await readBoundedText(request, MAX_SYNC_BYTES)); }
    catch { return json({ ok: false, error: "dados inválidos" }, 400); }
    const listFields = ["progress", "watched", "watchedRoku", "done", "hidden"];
    if (!isRecord(incoming) || listFields.some((field) => incoming[field] != null && !Array.isArray(incoming[field]))) {
      return json({ ok: false, error: "dados inválidos" }, 400);
    }
  }
  const key = "s:" + id;
  const url = new URL(request.url);
  const device = url.searchParams.get("d") === "roku" ? "roku" : "android";
  let st;
  try {
    const stored = await env.SYNC.get(key);
    st = readSyncState(stored == null ? {} : JSON.parse(stored));
  } catch {
    // Never overwrite existing progress after a storage read failure.
    return json({ ok: false, error: "sincronização temporariamente indisponível" }, 503);
  }
  if (incoming) {
    let merged;
    try {
      merged = syncMerge(st, incoming, Math.floor(Date.now() / 1000));
    } catch (error) {
      if (error instanceof SyncHistoryLimitError) return json({ ok: false, error: "histórico excede o limite" }, 413);
      throw error;
    }
    if (!sameSyncContent(st, merged)) {
      try {
        await env.SYNC.put(key, JSON.stringify(merged));
      } catch {
        return json({ ok: false, error: "sincronização temporariamente indisponível" }, 503);
      }
      st = merged;
    }
  }
  return json(syncView(st, device));
}
