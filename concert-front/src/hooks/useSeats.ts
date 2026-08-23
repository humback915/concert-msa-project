import { useQuery } from '@tanstack/react-query';
import { concertApi } from '../api/concert.api';

export function useSeats(scheduleId: number) {
  const query = useQuery({
    queryKey: ['seats', scheduleId],
    queryFn: () =>
      concertApi.seats(scheduleId).then((res) => res.data.data ?? []),
    refetchInterval: 3000,
  });

  return {
    seats: query.data ?? [],
    isLoading: query.isLoading,
    isError: query.isError,
  };
}
