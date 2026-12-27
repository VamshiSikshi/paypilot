import { useQuery } from '@tanstack/react-query'
import { paymentsService } from './paymentsService'

export function usePayment(paymentId) {
  return useQuery({
    queryKey: ['payment', paymentId],
    queryFn: () => paymentsService.getPayment(paymentId),
    enabled: Boolean(paymentId),
    staleTime: 30 * 1000,
    retry: 1,
  })
}