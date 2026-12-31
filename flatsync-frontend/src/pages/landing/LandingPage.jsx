import { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Navbar } from '../../components/navbar/Navbar';
import { HeroSection } from '../../components/hero/HeroSection';
import { Features } from '../../components/features/Features';
import { HowItWorks } from '../../components/howitworks/HowItWorks';
import { FAQ } from '../../components/faq/FAQ';
import { CallToAction } from '../../components/cta/CallToAction';
import { Footer } from '../../components/footer/Footer';
import { FlatSyncModals } from '../../components/common/FlatSyncModals';
import { AuthModal } from '../../features/authentication/components/AuthModal';
import { AccountPlaceholder } from '../../features/authentication/pages/AccountPlaceholder';
import { useAuth } from '../../features/authentication/hooks/useAuth';
import { getDefaultAuthenticatedRoute } from '../../utils/getDefaultAuthenticatedRoute';
import './LandingPage.css';

const sectionIds = ['hero', 'features', 'how-it-works', 'faqs'];

export function LandingPage() {
  const navigate = useNavigate();
  const {
    user,
    isAuthenticated,
    isInitializing,
    isAuthModalOpen,
    activePlaceholder,
    openAuthModal,
    openPlaceholder,
    logout,
  } = useAuth();

  const [activeSection, setActiveSection] = useState('hero');
  const [activeModal, setActiveModal] = useState(null);
  const [isDropdownOpen, setIsDropdownOpen] = useState(false);
  const [resetSignal, setResetSignal] = useState(0);

  // Highlight currently visible section automatically in the navbar
  useEffect(() => {
    const sections = sectionIds
      .map((id) => document.getElementById(id))
      .filter(Boolean);

    if (sections.length === 0 || typeof IntersectionObserver === 'undefined') {
      return undefined;
    }

    const observer = new IntersectionObserver(
      (entries) => {
        const visible = entries
          .filter((entry) => entry.isIntersecting)
          .sort((a, b) => b.intersectionRatio - a.intersectionRatio);

        if (visible[0]?.target?.id) {
          setActiveSection(visible[0].target.id);
        }
      },
      {
        rootMargin: '-25% 0px -45% 0px',
        threshold: [0.1, 0.25, 0.5, 0.75],
      }
    );

    sections.forEach((section) => observer.observe(section));
    return () => observer.disconnect();
  }, []);

  const handleNavigateHome = useCallback(() => {
    setActiveModal(null);
    setResetSignal((prev) => prev + 1);
    const hero = document.getElementById('hero');
    if (hero) {
      hero.scrollIntoView({ behavior: 'smooth', block: 'start' });
    } else {
      window.scrollTo({ top: 0, behavior: 'smooth' });
    }
    setActiveSection('hero');
  }, []);

  const handleNavigateSection = useCallback((sectionId) => {
    const target = document.getElementById(sectionId);
    if (target) {
      target.scrollIntoView({ behavior: 'smooth', block: 'start' });
      setActiveSection(sectionId);
    }
  }, []);

  const handleOpenAccountSection = useCallback(
    (section) => {
      if (section === 'profile') {
        navigate('/profile');
        return;
      }
      if (section === 'dashboard' || section === 'default') {
        navigate(
          getDefaultAuthenticatedRoute({
            onboardingCompleted: user?.onboardingCompleted !== false,
            purposes: user?.purposes || [],
          })
        );
        return;
      }
      openPlaceholder(section);
    },
    [navigate, openPlaceholder, user]
  );

  const handleOpenModal = useCallback(
    (modalId) => {
      if (modalId === 'login') {
        openAuthModal('login');
        return;
      }
      if (modalId === 'get-started') {
        if (isAuthenticated) {
          navigate(
            getDefaultAuthenticatedRoute({
              onboardingCompleted: user?.onboardingCompleted !== false,
              purposes: user?.purposes || [],
            })
          );
        } else {
          openAuthModal('signup');
        }
        return;
      }
      setActiveModal(modalId);
    },
    [isAuthenticated, navigate, openAuthModal, user]
  );

  const handleCloseModal = useCallback(() => {
    setActiveModal(null);
  }, []);

  return (
    <div className="landing-page">
      <Navbar
        activeSection={activeSection}
        user={user}
        isAuthLoading={isInitializing}
        onNavigateHome={handleNavigateHome}
        onNavigateSection={handleNavigateSection}
        onOpenModal={handleOpenModal}
        onOpenAuth={openAuthModal}
        onOpenAccountSection={handleOpenAccountSection}
        onLogout={logout}
        onExploreOpenChange={setIsDropdownOpen}
      />

      <main className="landing-page__main">
        <HeroSection
          isExternallyPaused={
            Boolean(activeModal) ||
            isDropdownOpen ||
            isAuthModalOpen ||
            Boolean(activePlaceholder)
          }
          resetSignal={resetSignal}
          onNavigateFeatures={() => handleNavigateSection('features')}
          onOpenModal={handleOpenModal}
        />

        <Features onOpenModal={handleOpenModal} />

        <HowItWorks />

        <FAQ />

        <CallToAction
          onGetStarted={() =>
            isAuthenticated
              ? navigate(
                  getDefaultAuthenticatedRoute({
                    onboardingCompleted: user?.onboardingCompleted !== false,
                    purposes: user?.purposes || [],
                  })
                )
              : openAuthModal('signup')
          }
        />
      </main>

      <Footer
        onNavigateHome={handleNavigateHome}
        onNavigateSection={handleNavigateSection}
        onOpenModal={handleOpenModal}
      />

      <FlatSyncModals
        activeModal={activeModal}
        onClose={handleCloseModal}
        onSwitchModal={handleOpenModal}
      />

      <AuthModal />

      <AccountPlaceholder />
    </div>
  );
}
