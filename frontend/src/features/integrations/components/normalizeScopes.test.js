import test from 'node:test'
import assert from 'node:assert/strict'
import { normalizeScopes } from './normalizeScopes.js'

test('normalizes Razorpay scope formats', () => {
  assert.deepEqual(normalizeScopes('payments.read, refunds.read'), [
    'payments.read', 'refunds.read',
  ])
  assert.deepEqual(normalizeScopes('["payments.read", " refunds.read "]'), [
    'payments.read', 'refunds.read',
  ])
  assert.deepEqual(normalizeScopes(['payments.read', null, '  ']), [
    'payments.read',
  ])
  assert.deepEqual(normalizeScopes(null), [])
})
