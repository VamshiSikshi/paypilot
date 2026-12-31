import test from 'node:test'
import assert from 'node:assert/strict'
import {
  authorizationErrorMessage,
  isFixtureRazorpayAccount,
  isOAuthClientSetupError,
  startRazorpayAuthorization,
} from './razorpayAuthorization.js'

test('redirects to the authorization URL returned by the server', async () => {
  const redirected = []

  await startRazorpayAuthorization(
    async () => ({ authorizationUrl: 'https://auth.razorpay.com/authorize?state=abc' }),
    (url) => redirected.push(url),
  )

  assert.deepEqual(redirected, [
    'https://auth.razorpay.com/authorize?state=abc',
  ])
})

test('recognizes an unconfigured OAuth client ID without masking other errors', () => {
  assert.equal(isOAuthClientSetupError({
    response: { status: 400, data: { message: 'Razorpay OAuth client ID is not configured' } },
  }), true)
  assert.equal(isOAuthClientSetupError({
    response: { status: 429, data: { message: 'Too many requests' } },
  }), false)
})

test('labels only the known fixture account as sandbox data', () => {
  assert.equal(isFixtureRazorpayAccount('acc_fixture_merchant_9'), true)
  assert.equal(isFixtureRazorpayAccount('acc_live_merchant_9'), false)
})

test('does not redirect when the server omits the authorization URL', async () => {
  const redirected = []

  await assert.rejects(
    startRazorpayAuthorization(
      async () => ({}),
      (url) => redirected.push(url),
    ),
    /Authorization URL was not returned by the server/,
  )

  assert.deepEqual(redirected, [])
})

test('shows the rate limit message supplied by the API interceptor', () => {
  const error = {
    userMessage: 'Too many requests. Please wait 30s and try again.',
    response: { data: { message: 'Request failed' } },
    message: 'Request failed with status code 429',
  }

  assert.equal(
    authorizationErrorMessage(error),
    'Too many requests. Please wait 30s and try again.',
  )
})
