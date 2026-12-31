import test from 'node:test'
import assert from 'node:assert/strict'
import { createElement } from 'react'
import { renderToStaticMarkup } from 'react-dom/server'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { createServer } from 'vite'

test('shows authorization and refresh actions for each connection state', async () => {
  const server = await createServer({
    server: { middlewareMode: true, hmr: false },
    appType: 'custom',
  })

  try {
    const { default: RazorpayConnectionCard } = await server.ssrLoadModule(
      '/src/features/integrations/components/RazorpayConnectionCard.jsx',
    )

    for (const [connection, expectedAction] of [
      [{ status: 'CONNECTED' }, 'Reconnect Razorpay'],
      [{ status: 'EXPIRED' }, 'Reconnect Razorpay'],
      [{ status: 'CONNECTED', externalAccountId: 'acc_fixture_merchant_9' }, 'Reconnect Razorpay'],
      [null, 'Connect Razorpay'],
    ]) {
      const queryClient = new QueryClient()
      queryClient.setQueryData(['razorpay', 'connection'], connection)

      const markup = renderToStaticMarkup(
        createElement(
          QueryClientProvider,
          { client: queryClient },
          createElement(RazorpayConnectionCard),
        ),
      )
      const buttons = markup.match(/<button\b[\s\S]*?<\/button>/g) || []

      assert.ok(buttons.some((button) => button.includes(expectedAction)))
      assert.ok(buttons.some((button) => button.includes('Refresh status')))
      if (connection?.externalAccountId === 'acc_fixture_merchant_9') {
        assert.match(markup, /Sandbox \/ Fixture/)
      }
    }
  } finally {
    await server.close()
  }
})
