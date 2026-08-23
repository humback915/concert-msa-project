import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../hooks/useAuth';
import { Loading } from './Loading';

export function ProtectedRoute() {
  const { isLoggedIn, isLoading } = useAuth();
  const location = useLocation();

  if (isLoading) return <Loading />;
  if (!isLoggedIn) return <Navigate to="/login" replace state={{ from: location.pathname }} />;

  return <Outlet />;
}
