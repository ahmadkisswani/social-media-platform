import { useQuery } from '@tanstack/react-query';
import { apiService } from '../services/api';

export const CURRENT_USER_KEY = ['currentUser'] as const;

/** The logged-in user from the server session; null when logged out. */
export function useCurrentUser() {
  return useQuery({
    queryKey: CURRENT_USER_KEY,
    queryFn: () => apiService.getCurrentUser(),
    staleTime: 5 * 60 * 1000,
    retry: false,
  });
}
