import { AdminAuthProvider } from './context/AdminAuthContext';
import { AdminNotificationProvider } from './context/AdminNotificationContext';
import { AdminRoutes } from './routes/AdminRoutes';

export function App() {
  return (
    <AdminAuthProvider>
      <AdminNotificationProvider>
        <AdminRoutes />
      </AdminNotificationProvider>
    </AdminAuthProvider>
  );
}

export default App;
