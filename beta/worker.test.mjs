import assert from 'node:assert/strict';
import { createHash } from 'node:crypto';
import { test } from 'node:test';
import worker from './worker.mjs';

const token = 'ab'.repeat(32);
const commit = 'c'.repeat(40);
const hash = createHash('sha256').update(token).digest('hex');
const manifestPath = '/beta/release.json';
const apkPath = `/beta/Hortencioflix-android.apk?release=${commit}`;

function fixture() {
    const stored = {
        'beta/release.json': 'fixture envelope',
        [`beta/${commit}/Hortencioflix-android.apk`]: 'abcd',
    };
    const reads = [];
    const env = {
        BETA_DEVICES: JSON.stringify([{ digest: hash, expiresAt: Date.now() + 60_000 }]),
        BETA_RELEASES: {
            async head(key) {
                reads.push(key);
                return stored[key] ? { size: stored[key].length } : null;
            },
            async get(key, options) {
                reads.push(key);
                const value = stored[key];
                return value ? {
                    size: value.length,
                    body: new Response(value.slice(options?.range.offset ?? 0)).body,
                } : null;
            },
        },
    };
    const fetch = (path, options = {}) => worker.fetch(new Request(`https://beta.example.invalid${path}`, options), env);
    return { env, reads, fetch };
}

const signed = { Authorization: `Bearer ${token}` };

test('missing, other and expired credentials are refused before contacting storage', async () => {
    const { env, reads, fetch } = fixture();
    assert.equal((await fetch(manifestPath)).status, 401);
    assert.equal((await fetch(apkPath, { headers: { Authorization: 'Bearer ' + 'cd'.repeat(32) } })).status, 401);
    env.BETA_DEVICES = JSON.stringify([{ digest: hash, expiresAt: Date.now() - 1 }]);
    assert.equal((await fetch(manifestPath, { headers: signed })).status, 401);
    env.BETA_DEVICES = '[]';
    assert.equal((await fetch(manifestPath, { headers: signed })).status, 401);
    env.BETA_DEVICES = '{invalid';
    assert.equal((await fetch(apkPath, { headers: signed })).status, 401);
    assert.deepEqual(reads, []);
});

test('private manifest and immutable APK are served with no-store headers', async () => {
    const { fetch } = fixture();
    const manifest = await fetch(manifestPath, { headers: signed });
    assert.equal(manifest.status, 200);
    assert.equal(manifest.headers.get('Cache-Control'), 'private, no-store');
    assert.equal(await manifest.text(), 'fixture envelope');
    const apk = await fetch(apkPath, { headers: signed });
    assert.equal(apk.headers.get('Content-Length'), '4');
    assert.equal(await apk.text(), 'abcd');
});

test('resumes one valid range and refuses malformed or unsatisfiable ranges', async () => {
    const { fetch } = fixture();
    const partial = await fetch(apkPath, { headers: { ...signed, Range: 'bytes=2-' } });
    assert.equal(partial.status, 206);
    assert.equal(partial.headers.get('Content-Range'), 'bytes 2-3/4');
    assert.equal(await partial.text(), 'cd');
    const missing = await fetch(apkPath, { headers: { ...signed, Range: 'bytes=4-' } });
    assert.equal(missing.status, 416);
    assert.equal(missing.headers.get('Content-Range'), 'bytes */4');
    assert.equal((await fetch(apkPath, { headers: { ...signed, Range: 'bytes=0-,2-' } })).status, 400);
});

test('unknown paths, extra query parameters and writes never reach the bucket', async () => {
    const { fetch, reads } = fixture();
    assert.equal((await fetch('/beta/not-a-release', { headers: signed })).status, 404);
    assert.equal((await fetch(apkPath + '&another=1', { headers: signed })).status, 404);
    assert.equal((await fetch(manifestPath, { method: 'PUT', headers: signed })).status, 405);
    assert.deepEqual(reads, []);
});
