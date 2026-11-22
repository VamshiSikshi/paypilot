import { useQuery } from '@tanstack/react-query'
import { dashboardService } from './dashboardService'

export function useDashboardOverview() {
  return useQuery({
    queryKey: ['dashboard', 'overview'],
    queryFn: () => dashboardService.getOverview(),
    staleTime: 30 * 1000,
    retry: 1,
  })
}