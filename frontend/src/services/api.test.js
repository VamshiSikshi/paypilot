import test from 'node:test'
import assert from 'node:assert/strict'
import { createServer } from 'vite'

test('an OAuth authorize 401 preserves the session while other 401s clear it', async () => {
  const tokens = new Map()
  const previousSessionStorage = globalThis.sessionStorage
  globalThis.sessionStorage = {
    getItem: (key) => tokens.get(key) ?? null,
    setItem: (key, value) => tokens.set(key, value),
    removeItem: (key) => tokens.delete(key),
  }

  const server = await createServer({
    server: { middlewareMode: true, hmr: false },
    appType: 'custom',
  })

  try {
    const { default: api } = await server.ssrLoadModule('/src/services/api.js')
    const unauthorized = async (config) => Promise.reject({
      config,
      response: { status: 401 },
    })

    tokens.set('paypilot_access_token', 'active-token')
    await assert.rejects(api.post(
      '/razorpay/connection/oauth/authorize?source=integrations',
      null,
      { adapter: unauthorized },
    ))
    assert.equal(tokens.get('paypilot_access_token'), 'active-token')

    await assert.rejects(api.get('/razorpay/connection', {
      adapter: unauthorized,
    }))
    assert.equal(tokens.has('paypilot_access_token'), false)
  } finally {
    await server.close()
    globalThis.sessionStorage = previousSessionStorage
  }
})
