import { Navigate } from 'react-router-dom';
import { useAdminAuth } from '../context/AdminAuthContext';

export function ProtectedAdminRoute({ children, allowPasswordChange = false }) {
  const { isAuthenticated, isInitializing, mustChangePassword } = useAdminAuth();

  if (isInitializing) {
    return (
      <div className="ad-auth-page" style={{ color: '#626870', fontWeight: 500 }}>
        Restoring administration session…
      </div>
    );
  }
  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }
  if (mustChangePassword && !allowPasswordChange) {
    return <Navigate to="/change-initial-password" replace />;
  }
  return children;
}
