import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './features/authentication/context/AuthContext';
import { useAuth } from './features/authentication/hooks/useAuth';
import { LandingPage } from './pages/landing/LandingPage';
import { OnboardingPage } from './features/onboarding/pages/OnboardingPage';
import { AppLayout } from './layouts/AppLayout';
import { useAppProfile } from './context/AppProfileContext';
import { FEATURE_FLAGS } from './config/featureFlags';
import { getDefaultAuthenticatedRoute } from './utils/getDefaultAuthenticatedRoute';
import { DashboardPage } from './features/dashboard/pages/DashboardPage';
import { MyProfilePage } from './features/profile/pages/MyProfilePage';
import { SettingsPage } from './features/settings/pages/SettingsPage';
import { ModulePlaceholderPage } from './features/placeholders/pages/ModulePlaceholderPage';
import { CreateListingPage } from './features/listings/pages/CreateListingPage';
import { MyListingsPage } from './features/listings/pages/MyListingsPage';
import { ListingPreviewPage } from './features/listings/pages/ListingPreviewPage';
import { FindFlatPage } from './features/discovery/pages/FindFlatPage';
import { FlatDetailsPage } from './features/discovery/pages/FlatDetailsPage';
import { SavedPropertiesPage } from './features/saved/pages/SavedPropertiesPage';
import { FindFlatmatePage } from './features/flatmate/pages/FindFlatmatePage';
import { SavedFlatmatesPage } from './features/flatmate/pages/SavedFlatmatesPage';
import { ConnectionRequestsPage } from './features/flatmate/pages/ConnectionRequestsPage';
import { ConnectionsPage } from './features/flatmate/pages/ConnectionsPage';
import { FlatmateDetailsPage } from './features/flatmate/pages/FlatmateDetailsPage';
import { MessagesPage } from './features/messaging/pages/MessagesPage';
import { NotificationsPage } from './features/notification/pages/NotificationsPage';
import { MyFlatPage } from './features/household/pages/MyFlatPage';
import { HouseholdSettingsPage } from './features/household/pages/HouseholdSettingsPage';
import { JoinFlatPage } from './features/household/pages/JoinFlatPage';
import { TasksPage } from './features/task/pages/TasksPage';
import { ExpensesPage } from './features/expense/pages/ExpensesPage';
import './features/onboarding/styles/onboarding.css';

function ProtectedRoute({ children, allowIncompleteOnboarding = false }) {
  const { isAuthenticated, isInitializing, user } = useAuth();

  if (isInitializing) {
    return (
      <div
        className="ob-loading"
        style={{
          minHeight: '100svh',
          backgroundColor: '#FAFAFA',
          color: '#17191C',
          fontFamily: "'Manrope Variable', 'Manrope', sans-serif",
        }}
      >
        <span
          className="ob-loading__spinner"
          aria-hidden="true"
          style={{ borderTopColor: '#FF6855', borderColor: '#DDE1E5' }}
        />
        <span>Restoring your FlatSync session…</span>
      </div>
    );
  }

  if (!isAuthenticated) {
    return <Navigate to="/" replace />;
  }

  if (!allowIncompleteOnboarding && user && user.onboardingCompleted === false) {
    return <Navigate to="/onboarding" replace />;
  }

  return children;
}

function RequireOnboarding({ children }) {
  const { user } = useAuth();
  if (user && user.onboardingCompleted === false) {
    return <Navigate to="/onboarding" replace />;
  }
  return children;
}

function DashboardRoute() {
  const { purposes, isLoading } = useAppProfile();
  if (FEATURE_FLAGS.DASHBOARD_ENABLED) {
    return <DashboardPage />;
  }
  // Wait briefly for profile purposes so multi-purpose / LIST_FLAT users route cleanly
  if (isLoading && (!purposes || purposes.length === 0)) {
    return null;
  }
  const target = getDefaultAuthenticatedRoute({ onboardingCompleted: true, purposes });
  return <Navigate to={target} replace />;
}

export function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          {/* Public landing page (original Navy / Cream / Gold aesthetic untouched) */}
          <Route path="/" element={<LandingPage />} />

          {/* Focused full-page hybrid onboarding */}
          <Route
            path="/onboarding"
            element={
              <ProtectedRoute allowIncompleteOnboarding>
                <OnboardingPage />
              </ProtectedRoute>
            }
          />

          {/* Single persistent AppLayout shell so Navbar, MotionConfig & AppProfileProvider never remount */}
          <Route
            element={
              <ProtectedRoute allowIncompleteOnboarding>
                <AppLayout />
              </ProtectedRoute>
            }
          >
            {/* Accessible even before onboarding completes */}
            <Route path="/profile" element={<MyProfilePage />} />
            <Route path="/settings" element={<SettingsPage />} />

            {/* Workspace routes requiring completed onboarding */}
            <Route
              path="/dashboard"
              element={
                <RequireOnboarding>
                  <DashboardRoute />
                </RequireOnboarding>
              }
            />

            <Route
              path="/find-flat"
              element={
                <RequireOnboarding>
                  <FindFlatPage />
                </RequireOnboarding>
              }
            />
            <Route
              path="/find-flat/:listingId"
              element={
                <RequireOnboarding>
                  <FlatDetailsPage />
                </RequireOnboarding>
              }
            />
            <Route path="/flats" element={<Navigate to="/find-flat" replace />} />
            <Route
              path="/find-flatmate"
              element={
                <RequireOnboarding>
                  <FindFlatmatePage />
                </RequireOnboarding>
              }
            />
            <Route
              path="/find-flatmate/saved"
              element={
                <RequireOnboarding>
                  <SavedFlatmatesPage />
                </RequireOnboarding>
              }
            />
            <Route
              path="/find-flatmate/requests"
              element={
                <RequireOnboarding>
                  <ConnectionRequestsPage />
                </RequireOnboarding>
              }
            />
            <Route
              path="/find-flatmate/connections"
              element={
                <RequireOnboarding>
                  <ConnectionsPage />
                </RequireOnboarding>
              }
            />
            <Route
              path="/find-flatmate/:profileId"
              element={
                <RequireOnboarding>
                  <FlatmateDetailsPage />
                </RequireOnboarding>
              }
            />
            <Route path="/flatmates" element={<Navigate to="/find-flatmate" replace />} />
            <Route
              path="/listings/new"
              element={
                <RequireOnboarding>
                  <CreateListingPage />
                </RequireOnboarding>
              }
            />
            <Route
              path="/listings/:listingId/edit"
              element={
                <RequireOnboarding>
                  <CreateListingPage />
                </RequireOnboarding>
              }
            />
            <Route
              path="/listings/:listingId/preview"
              element={
                <RequireOnboarding>
                  <ListingPreviewPage />
                </RequireOnboarding>
              }
            />
            <Route
              path="/listings"
              element={
                <RequireOnboarding>
                  <MyListingsPage />
                </RequireOnboarding>
              }
            />
            <Route
              path="/saved"
              element={
                <RequireOnboarding>
                  <SavedPropertiesPage />
                </RequireOnboarding>
              }
            />
            <Route
              path="/messages"
              element={
                <RequireOnboarding>
                  <MessagesPage />
                </RequireOnboarding>
              }
            />
            <Route
              path="/messages/:conversationId"
              element={
                <RequireOnboarding>
                  <MessagesPage />
                </RequireOnboarding>
              }
            />
            <Route
              path="/my-flat"
              element={
                <RequireOnboarding>
                  <MyFlatPage />
                </RequireOnboarding>
              }
            />
            <Route
              path="/my-flat/settings"
              element={
                <RequireOnboarding>
                  <HouseholdSettingsPage />
                </RequireOnboarding>
              }
            />
            <Route
              path="/join-flat"
              element={
                <RequireOnboarding>
                  <JoinFlatPage />
                </RequireOnboarding>
              }
            />
            <Route
              path="/expenses"
              element={
                <RequireOnboarding>
                  <ExpensesPage />
                </RequireOnboarding>
              }
            />
            <Route
              path="/tasks"
              element={
                <RequireOnboarding>
                  <TasksPage />
                </RequireOnboarding>
              }
            />
            <Route
              path="/notifications"
              element={
                <RequireOnboarding>
                  <NotificationsPage />
                </RequireOnboarding>
              }
            />
          </Route>

          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}

export default App;
