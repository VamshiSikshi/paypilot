import { useQuery } from '@tanstack/react-query'
import { syncService } from '../syncService'

export function useSyncJobs() {
  return useQuery({
    queryKey: ['sync-jobs'],
    queryFn: syncService.getSyncJobs,
    staleTime: 30 * 1000,
    retry: 1,
    refetchInterval: (query) =>
      query.state.data?.some((job) =>
        job.status === 'PENDING' || job.status === 'RUNNING'
      ) ? 3000 : 10000,
  })
}
