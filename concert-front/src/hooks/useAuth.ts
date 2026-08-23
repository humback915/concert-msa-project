import { useQuery, useQueryClient } from '@tanstack/react-query';
import { authApi } from '../api/auth.api';

export function useAuth() {
  const queryClient = useQueryClient();

  const query = useQuery({
    queryKey: ['auth', 'me'],
    queryFn: () =>
      authApi.me().then((res) => {
        if (!res.data.data) throw new Error('No user data');
        return res.data.data;
      }),
    retry: false,
    staleTime: 1000 * 60 * 5,
  });

  const invalidate = () => queryClient.invalidateQueries({ queryKey: ['auth', 'me'] });

  return {
    user: query.data ?? null,
    isLoading: query.isLoading,
    isLoggedIn: !!query.data,
    isError: query.isError,
    invalidate,
  };
}
