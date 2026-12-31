import test from 'node:test'
import assert from 'node:assert/strict'
import { aiService } from './aiService.js'

test('AI service stub does not invent an insight', async () => {
  await assert.rejects(aiService.getInsights(), /not configured yet/)
})
