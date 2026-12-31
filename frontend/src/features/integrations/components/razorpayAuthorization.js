export async function startRazorpayAuthorization(authorize, redirect) {
  const response = await authorize()

  if (!response?.authorizationUrl) {
    throw new Error('Authorization URL was not returned by the server.')
  }

  redirect(response.authorizationUrl)
}

export function authorizationErrorMessage(error) {
  return (
    error.userMessage ||
    error.response?.data?.message ||
    error.message ||
    'Unable to start Razorpay authorization.'
  )
}

export function isOAuthClientSetupError(error) {
  return error?.response?.status === 400 &&
    /Razorpay OAuth client ID is not configured/i.test(
      error.response?.data?.message || '',
    )
}

export function isFixtureRazorpayAccount(externalAccountId) {
  return externalAccountId === 'acc_fixture_merchant_9'
}
