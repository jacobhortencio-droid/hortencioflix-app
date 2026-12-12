const MANIFEST_LIMIT = 16 * 1024;
const APK_LIMIT = 160 * 1024 * 1024;
const BASE_HEADERS = {
    'Cache-Control': 'private, no-store',
    'Vary': 'Authorization',
    'X-Content-Type-Options': 'nosniff',
};

const refuse = (status, headers = {}) => new Response(null, {
    status, headers: { ...BASE_HEADERS, ...headers },
});

async function authorized(request, registry, now = Date.now()) {
    const match = /^Bearer ([0-9a-f]{64})$/.exec(request.headers.get('Authorization') ?? '');
    if (!match || typeof registry !== 'string' || registry.length > 16_384) return false;
    let devices;
    try {
        devices = JSON.parse(registry);
    } catch {
        return false;
    }
    if (!Array.isArray(devices) || devices.length > 100) return false;
    const hash = new Uint8Array(await crypto.subtle.digest('SHA-256', new TextEncoder().encode(match[1])));
    let allowed = 0;
    for (const device of devices) {
        if (!device || !/^[0-9a-f]{64}$/.test(device.digest ?? '') ||
            !Number.isSafeInteger(device.expiresAt) || device.expiresAt <= now) continue;
        let diff = 0;
        for (let i = 0; i < hash.length; i++) {
            diff |= hash[i] ^ Number.parseInt(device.digest.slice(i * 2, i * 2 + 2), 16);
        }
        allowed |= Number(diff === 0);
    }
    return allowed !== 0;
}

export default {
    async fetch(request, env) {
        if (request.method !== 'GET') return refuse(405, { Allow: 'GET' });
        const url = new URL(request.url);
        if (url.protocol !== 'https:') return refuse(400);
        const manifest = url.pathname === '/beta/release.json' && url.search === '';
        const commit = url.searchParams.get('release') ?? '';
        const apk = url.pathname === '/beta/Hortencioflix-android.apk' &&
            /^[0-9a-f]{40}$/.test(commit) && url.search === '?release=' + commit;
        if (!manifest && !apk) return refuse(404);
        if (!await authorized(request, env.BETA_DEVICES)) return refuse(401, { 'WWW-Authenticate': 'Bearer' });

        const key = manifest ? 'beta/release.json' : `beta/${commit}/Hortencioflix-android.apk`;
        const limit = manifest ? MANIFEST_LIMIT : APK_LIMIT;
        const range = request.headers.get('Range');
        const match = apk && range ? /^bytes=(0|[1-9][0-9]{0,8})-$/.exec(range) : null;
        if (range && !match) return refuse(400);
        try {
            let offset = 0;
            let options;
            if (match) {
                const meta = await env.BETA_RELEASES.head(key);
                if (!meta) return refuse(404);
                if (meta.size < 1 || meta.size > limit) return refuse(503);
                offset = Number(match[1]);
                if (offset >= meta.size) return refuse(416, { 'Content-Range': `bytes */${meta.size}` });
                options = { range: { offset } };
            }
            const object = await env.BETA_RELEASES.get(key, options);
            if (!object) return refuse(404);
            if (!object.body || object.size < 1 || object.size > limit || offset >= object.size) {
                await object.body?.cancel();
                return refuse(503);
            }
            const headers = {
                ...BASE_HEADERS,
                'Content-Type': manifest ? 'application/json' : 'application/vnd.android.package-archive',
                'Content-Length': String(object.size - offset),
            };
            if (apk) headers['Accept-Ranges'] = 'bytes';
            if (match) headers['Content-Range'] = `bytes ${offset}-${object.size - 1}/${object.size}`;
            return new Response(object.body, { headers, status: match ? 206 : 200 });
        } catch {
            return refuse(503);
        }
    },
};
