const base = (import.meta.env?.VITE_API_BASE_URL || '/api').replace(/\/$/, '');

export async function request(path, options = {}) {
  let response;
  try {
    response = await fetch(base + path, { signal: AbortSignal.timeout(90_000), ...options });
  } catch (error) {
    if (error.name === 'TimeoutError') {
      throw new Error('The compiler took too long to respond. Please try again.');
    }
    throw new Error('Cannot reach the compiler. Check your connection and try again.');
  }
  if (response.status === 429) {
    throw new Error('The compiler is busy. Please retry in a moment.');
  }
  if (response.status >= 500) {
    throw new Error('The compiler is temporarily unavailable. Please try again shortly.');
  }
  return response;
}

export async function getStepLimit() {
  const response = await request('/health', { cache: 'no-store' });
  const health = response.ok ? await response.json().catch(() => null) : null;
  if (health?.status !== 'UP') {
    throw new Error('The compiler is unavailable. Please try again shortly.');
  }
  if (!/^2\./.test(health.version ?? '')) {
    throw new Error('The editor requires a MiniJava v2 server.');
  }
  // Older v2 servers used a fixed limit and omitted it from the health response.
  return health.maxSteps ?? 100_000_000;
}
