import assert from 'node:assert/strict';
import { once } from 'node:events';
import { createServer } from 'node:http';
import test from 'node:test';
import { preview } from 'vite';

test('preview preserves the browser host and origin for local compile requests', async (t) => {
  const api = createServer((request, response) => {
    const { host, origin } = request.headers;
    response.end(JSON.stringify({ host, origin }));
  });
  api.listen(0, '127.0.0.1');
  await once(api, 'listening');
  t.after(() => api.close());

  const previousTarget = process.env.MINIJAVA_API_TARGET;
  process.env.MINIJAVA_API_TARGET = 'http://127.0.0.1:' + api.address().port;
  t.after(() => {
    if (previousTarget === undefined) delete process.env.MINIJAVA_API_TARGET;
    else process.env.MINIJAVA_API_TARGET = previousTarget;
  });

  const server = await preview({ preview: { host: '127.0.0.1', port: 0 } });
  t.after(() => server.close());
  const host = '127.0.0.1:' + server.httpServer.address().port;
  const url = 'http://' + host;

  for (const origin of [url, 'https://unrelated.example']) {
    const response = await fetch(url + '/api/compile', {
      method: 'POST',
      headers: { Origin: origin, 'Content-Type': 'application/json' },
      body: JSON.stringify({ sourceCode: 'print(1);' }),
    });
    assert.deepEqual(await response.json(), { host, origin });
  }
});
