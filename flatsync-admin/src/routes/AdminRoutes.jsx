import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AdminLayout } from '../components/layout/AdminLayout';
import { ProtectedAdminRoute } from './ProtectedAdminRoute';
import { SuperAdminRoute } from './SuperAdminRoute';
import { AdminLoginPage } from '../features/authentication/pages/AdminLoginPage';
import { AdminActivatePage } from '../features/authentication/pages/AdminActivatePage';
import { AdminForgotPasswordPage } from '../features/authentication/pages/AdminForgotPasswordPage';
import { AdminChangeInitialPasswordPage } from '../features/authentication/pages/AdminChangeInitialPasswordPage';
import { MyAccountPage } from '../features/authentication/pages/MyAccountPage';
import { AdminDashboardPage } from '../features/dashboard/pages/AdminDashboardPage';
import { AdministratorsPage } from '../features/administrators/pages/AdministratorsPage';
import { UsersPage } from '../features/users/pages/UsersPage';
import { PropertiesPage } from '../features/properties/pages/PropertiesPage';
import { HouseholdsPage } from '../features/households/pages/HouseholdsPage';
import { ReportsPage } from '../features/reports/pages/ReportsPage';
import { ModerationHistoryPage } from '../features/moderation/pages/ModerationHistoryPage';
import { AnnouncementsPage } from '../features/announcements/pages/AnnouncementsPage';
import { AnalyticsPage } from '../features/analytics/pages/AnalyticsPage';
import { AuditLogsPage } from '../features/audit/pages/AuditLogsPage';
import { PlatformSettingsPage } from '../features/settings/pages/PlatformSettingsPage';

export function AdminRoutes() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<AdminLoginPage />} />
        <Route path="/activate" element={<AdminActivatePage />} />
        <Route path="/forgot-password" element={<AdminForgotPasswordPage />} />
        <Route
          path="/change-initial-password"
          element={
            <ProtectedAdminRoute allowPasswordChange>
              <AdminChangeInitialPasswordPage />
            </ProtectedAdminRoute>
          }
        />

        <Route
          element={
            <ProtectedAdminRoute>
              <AdminLayout />
            </ProtectedAdminRoute>
          }
        >
          <Route path="/dashboard" element={<AdminDashboardPage />} />
          <Route path="/analytics" element={<AnalyticsPage />} />
          <Route path="/users" element={<UsersPage />} />
          <Route path="/properties" element={<PropertiesPage />} />
          <Route path="/households" element={<HouseholdsPage />} />
          <Route path="/reports" element={<ReportsPage />} />
          <Route path="/moderation-history" element={<ModerationHistoryPage />} />
          <Route path="/announcements" element={<AnnouncementsPage />} />
          <Route path="/my-account" element={<MyAccountPage />} />

          <Route path="/administrators" element={<SuperAdminRoute><AdministratorsPage /></SuperAdminRoute>} />
          <Route path="/audit-logs" element={<SuperAdminRoute><AuditLogsPage /></SuperAdminRoute>} />
          <Route path="/platform-settings" element={<SuperAdminRoute><PlatformSettingsPage /></SuperAdminRoute>} />
        </Route>

        <Route path="*" element={<Navigate to="/dashboard" replace />} />
      </Routes>
    </BrowserRouter>
  );
}
