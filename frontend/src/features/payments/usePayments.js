import { useQuery } from '@tanstack/react-query'
import { paymentsService } from './paymentsService'

export function usePayments(filters = {}) {
  const {
    page = 0,
    size = 10,
    status = '',
    from = '',
    to = '',
  } = filters

  return useQuery({
    queryKey: ['payments', { page, size, status, from, to }],
    queryFn: () =>
      paymentsService.getPayments({
        page,
        size,
        status,
        from,
        to,
      }),
    staleTime: 30 * 1000,
    retry: (failureCount, error) =>
      error?.response?.status !== 429 && failureCount < 1,
  })
}
