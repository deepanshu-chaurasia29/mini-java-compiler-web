// Exercise the packaged UI and API together on loopback, including the HTTPS proxy configuration.
import assert from 'node:assert/strict';
import { setTimeout as delay } from 'node:timers/promises';

const url = 'http://127.0.0.1:' + (process.env.SMOKE_PORT || '8090');
const publicOrigin = process.env.RENDER_EXTERNAL_URL;
const get = path => fetch(url + path, { signal: AbortSignal.timeout(5000) });
const compile = (body, origin = url) => fetch(url + '/api/compile', {
  method: 'POST',
  headers: { 'Content-Type': 'application/json', Origin: origin },
  body: body instanceof ReadableStream ? body : JSON.stringify(body),
  duplex: 'half',
  signal: AbortSignal.timeout(10000),
});

let health;
for (let i = 0; i < 60; i++) {
  const response = await get('/api/health').catch(() => null);
  if (response?.ok) {
    health = await response.json();
    break;
  }
  await delay(1000);
}
assert.equal(health?.status, 'UP', 'API failed to start');
assert.equal(health.maxSteps, Number(process.env.MAX_VM_STEPS || 1_000_000), 'Check the production profile');

const home = await get('/');
assert.equal(home.status, 200);
assert.match(home.headers.get('content-type'), /text\/html/);
const html = await home.text();
const assets = [...html.matchAll(/(?:src|href)="(\/assets\/[^"]+)"/g)].map(match => match[1]);
assert.ok(assets.some(path => path.endsWith('.js')) && assets.some(path => path.endsWith('.css')));
for (const path of assets) {
  const asset = await get(path);
  assert.equal(asset.status, 200, path);
  assert.match(asset.headers.get('content-type'), path.endsWith('.js') ? /javascript/ : /css/);
  assert.ok((await asset.arrayBuffer()).byteLength > 0);
}

const example = await get('/api/examples/hello');
assert.equal(example.status, 200);
const result = await compile({ sourceCode: await example.text() });
assert.equal(result.status, 200);
const data = await result.json();
assert.equal(data.success, true);
assert.deepEqual(data.output.trim().split(/\s+/), ['21', '85', '70']);
assert.equal(data.pipeline.length, 5);

if (publicOrigin) {
  const fromProxy = await compile({ sourceCode: 'print(42);' }, publicOrigin);
  assert.equal(fromProxy.status, 200);
  assert.equal(fromProxy.headers.get('access-control-allow-origin'), publicOrigin);
  assert.equal((await fromProxy.json()).output.trim(), '42');
  assert.equal((await compile({ sourceCode: 'print(1);' }, 'https://unrelated.invalid')).status, 403);
}

const loop = await compile({ sourceCode: 'while (true) {}' });
assert.match((await loop.json()).error, /Instruction limit|Execution time limit/);
const overLimit = await compile({ sourceCode: 'print(1);', maxSteps: health.maxSteps + 1 });
assert.equal(overLimit.status, 400);
const chunked = new ReadableStream({
  start(controller) {
    controller.enqueue(new Uint8Array(320 * 1024 + 1).fill(32));
    controller.close();
  },
});
assert.equal((await compile(chunked)).status, 413);
assert.equal((await get('/api/health')).status, 200);
console.log('Production UI, API, sample output and execution limits passed.');
