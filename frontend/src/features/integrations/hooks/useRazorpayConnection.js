import { useQuery } from '@tanstack/react-query'
import { integrationsService } from '../services/integrationsService'

export const razorpayConnectionQueryKey = ['razorpay', 'connection']

export function useRazorpayConnection() {
  return useQuery({
    queryKey: razorpayConnectionQueryKey,
    queryFn: () => integrationsService.getRazorpayConnection(),
    staleTime: 30 * 1000,
    retry: 1,
  })
}