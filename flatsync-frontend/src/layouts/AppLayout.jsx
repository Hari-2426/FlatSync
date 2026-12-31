import { useEffect } from 'react';
import { Outlet, useLocation } from 'react-router-dom';
import { AnimatePresence, motion, MotionConfig } from 'framer-motion';
import { AppProfileProvider } from '../context/AppProfileContext';
import { LogoutModalProvider } from '../context/LogoutModalContext';
import { SavedPropertiesProvider } from '../features/saved/hooks/useSavedProperties';
import { LocationProvider } from '../features/location/context/LocationContext';
import { FlatmateProvider, useFlatmateContext } from '../features/flatmate/context/FlatmateContext';
import { MessagingProvider } from '../features/messaging/context/MessagingContext';
import { NotificationProvider } from '../features/notification/context/NotificationContext';
import { NotificationToast } from '../features/notification/components/NotificationToast';
import { HouseholdProvider } from '../features/household/context/HouseholdContext';
import { TaskProvider } from '../features/task/context/TaskContext';
import { ExpenseProvider } from '../features/expense/context/ExpenseContext';
import { FlatmateVisibilityModal } from '../features/flatmate/components/FlatmateVisibilityModal';
import { PublicProfilePreview } from '../features/flatmate/components/PublicProfilePreview';
import { Navbar } from '../components/navigation/Navbar';
import { pageTransitionVariants } from '../animations/pageVariants';
import { saveLastVisitedRoute } from '../utils/getDefaultAuthenticatedRoute';
import '../styles/tokens.css';
import '../styles/typography.css';
import '../features/messaging/styles/messaging.css';
import '../features/notification/styles/notification.css';
import '../features/notification/styles/notificationDropdown.css';
import '../features/household/styles/household.css';
import '../features/household/styles/householdModal.css';
import './AppLayout.css';

/**
 * Reusable authenticated layout shell for all post-login FlatSync modules.
 * - Sticky translucent top Navbar (NO sidebar / NO rail)
 * - Persistent AppProfileProvider & LogoutModalProvider across route transitions
 * - AnimatePresence subtle page fade + upward motion
 * - Honors OS prefers-reduced-motion via MotionConfig
 */
function getTransitionKey(pathname) {
  if (pathname === '/listings/new' || /^\/listings\/[^/]+\/edit$/.test(pathname)) {
    return '/listings-wizard';
  }
  return pathname;
}

function GlobalFlatmateModals() {
  const {
    visibilityModalOpen,
    closeVisibilityModal,
    previewModalOpen,
    closePreviewModal,
    openVisibilityModal,
  } = useFlatmateContext();

  return (
    <>
      <FlatmateVisibilityModal
        isOpen={visibilityModalOpen}
        onClose={closeVisibilityModal}
      />
      <PublicProfilePreview
        isOpen={previewModalOpen}
        onClose={closePreviewModal}
        onEditVisibility={openVisibilityModal}
      />
    </>
  );
}

export function AppLayout() {
  const location = useLocation();
  const transitionKey = getTransitionKey(location.pathname);

  useEffect(() => {
    saveLastVisitedRoute(location.pathname);
  }, [location.pathname]);

  return (
    <MotionConfig reducedMotion="user">
      <AppProfileProvider>
        <LocationProvider>
          <SavedPropertiesProvider>
            <FlatmateProvider>
              <MessagingProvider>
                <NotificationProvider>
                  <HouseholdProvider>
                    <TaskProvider>
                      <ExpenseProvider>
                        <LogoutModalProvider>
                          <div className="fs-app">
                            <Navbar />

                            <main className="fs-main">
                              <AnimatePresence mode="wait" initial={false}>
                                <motion.div
                                  key={transitionKey}
                                  className="fs-page-wrap"
                                  variants={pageTransitionVariants}
                                  initial="initial"
                                  animate="animate"
                                  exit="exit"
                                >
                                  <Outlet />
                                </motion.div>
                              </AnimatePresence>
                            </main>
                          </div>
                          <GlobalFlatmateModals />
                          <NotificationToast />
                        </LogoutModalProvider>
                      </ExpenseProvider>
                    </TaskProvider>
                  </HouseholdProvider>
                </NotificationProvider>
              </MessagingProvider>
            </FlatmateProvider>
          </SavedPropertiesProvider>
        </LocationProvider>
      </AppProfileProvider>
    </MotionConfig>
  );
}
