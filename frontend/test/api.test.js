import assert from 'node:assert/strict';
import test from 'node:test';
import { getStepLimit, request } from '../src/api.js';

test('uses the same origin and the actual VM budget from the deployed server', async (t) => {
  t.mock.method(globalThis, 'fetch', async (path) => {
    assert.equal(path, '/api/health');
    return Response.json({ status: 'UP', version: '2.0.1', maxSteps: 1_000_000 });
  });
  assert.equal(await getStepLimit(), 1_000_000);
});

test('handles older servers, busy responses and non-JSON proxy failures', async (t) => {
  const fetch = t.mock.method(globalThis, 'fetch', async () => Response.json({ status: 'UP', version: '2.0' }));
  assert.equal(await getStepLimit(), 100_000_000);
  fetch.mock.mockImplementation(async () => new Response('', { status: 429 }));
  await assert.rejects(request('/compile'), /busy/);
  fetch.mock.mockImplementation(async () => new Response('<html>Gateway error</html>', { status: 502 }));
  await assert.rejects(getStepLimit(), /temporarily unavailable/);
  fetch.mock.mockImplementation(async () => { throw new DOMException('timeout', 'TimeoutError'); });
  await assert.rejects(getStepLimit(), /too long/);
});
