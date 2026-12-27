import { useMutation } from '@tanstack/react-query'
import { integrationsService } from '../services/integrationsService'

export function useRazorpayAuthorization() {
  return useMutation({
    mutationFn: () =>
      integrationsService.startRazorpayAuthorization(),
  })
}
