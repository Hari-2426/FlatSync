import { useEffect, useRef, useState } from 'react';
import { ArrowUpRight, ChevronDown, Menu, X } from 'lucide-react';
import { FlatSyncLogo } from '../../assets/icons/FlatSyncLogo';
import { ExploreDropdown } from './ExploreDropdown';
import { ProfileDropdown } from './ProfileDropdown';
import { FEATURE_FLAGS } from '../../config/featureFlags';
import './Navbar.css';

const navLinks = [
  { id: 'hero', label: 'Home' },
  { id: 'features', label: 'Features' },
  { id: 'how-it-works', label: 'How It Works' },
  { id: 'faqs', label: 'FAQs' },
];

export function Navbar({
  activeSection,
  user,
  isAuthLoading = false,
  onNavigateHome,
  onNavigateSection,
  onOpenModal,
  onOpenAuth,
  onOpenAccountSection,
  onLogout,
  onExploreOpenChange,
}) {
  const [isScrolled, setIsScrolled] = useState(false);
  const [isExploreOpen, setIsExploreOpen] = useState(false);
  const [isProfileOpen, setIsProfileOpen] = useState(false);
  const [isMobileMenuOpen, setIsMobileMenuOpen] = useState(false);
  const [isMobileExploreOpen, setIsMobileExploreOpen] = useState(false);
  const exploreWrapperRef = useRef(null);
  const mobileMenuRef = useRef(null);

  useEffect(() => {
    const handleScroll = () => {
      // Ignore synthetic scrollY reset while a modal locks body with position: fixed
      if (document.documentElement.classList.contains('modal-open')) return;
      setIsScrolled(window.scrollY > 36);
    };
    handleScroll();
    window.addEventListener('scroll', handleScroll, { passive: true });
    return () => window.removeEventListener('scroll', handleScroll);
  }, []);

  useEffect(() => {
    onExploreOpenChange?.(isExploreOpen || isProfileOpen || isMobileMenuOpen);
  }, [isExploreOpen, isProfileOpen, isMobileMenuOpen, onExploreOpenChange]);

  useEffect(() => {
    const handleClickOutside = (event) => {
      if (
        isExploreOpen &&
        exploreWrapperRef.current &&
        !exploreWrapperRef.current.contains(event.target)
      ) {
        setIsExploreOpen(false);
      }
      if (
        isMobileMenuOpen &&
        mobileMenuRef.current &&
        !mobileMenuRef.current.contains(event.target) &&
        !event.target.closest('.navbar__hamburger')
      ) {
        setIsMobileMenuOpen(false);
      }
    };

    const handleKeyDown = (event) => {
      if (event.key === 'Escape') {
        setIsExploreOpen(false);
        setIsMobileMenuOpen(false);
      }
    };

    document.addEventListener('mousedown', handleClickOutside);
    document.addEventListener('keydown', handleKeyDown);
    return () => {
      document.removeEventListener('mousedown', handleClickOutside);
      document.removeEventListener('keydown', handleKeyDown);
    };
  }, [isExploreOpen, isMobileMenuOpen]);

  const handleLinkClick = (id) => {
    setIsExploreOpen(false);
    setIsMobileMenuOpen(false);
    if (id === 'hero') {
      onNavigateHome();
    } else {
      onNavigateSection(id);
    }
  };

  const handleExploreSelect = (modalId) => {
    setIsExploreOpen(false);
    setIsMobileMenuOpen(false);
    setIsMobileExploreOpen(false);
    onOpenModal(modalId);
  };

  return (
    <header className={`navbar ${isScrolled ? 'navbar--scrolled' : ''}`}>
      <div className="navbar__inner">
        {/* Brand Logo */}
        <button
          type="button"
          className="navbar__brand"
          onClick={() => handleLinkClick('hero')}
          aria-label="FlatSync Home"
        >
          <FlatSyncLogo size={38} className="navbar__logo" />
          <span className="navbar__wordmark">FlatSync</span>
        </button>

        {/* Center Desktop Links */}
        <nav className="navbar__nav" aria-label="Primary navigation">
          <button
            type="button"
            className={`navbar__link ${activeSection === 'hero' ? 'is-active' : ''}`}
            onClick={() => handleLinkClick('hero')}
          >
            Home
          </button>
          <button
            type="button"
            className={`navbar__link ${activeSection === 'features' ? 'is-active' : ''}`}
            onClick={() => handleLinkClick('features')}
          >
            Features
          </button>
          <button
            type="button"
            className={`navbar__link ${activeSection === 'how-it-works' ? 'is-active' : ''}`}
            onClick={() => handleLinkClick('how-it-works')}
          >
            How It Works
          </button>

          <div className="navbar__explore" ref={exploreWrapperRef}>
            <button
              type="button"
              className={`navbar__link navbar__link--dropdown ${isExploreOpen ? 'is-open' : ''}`}
              aria-expanded={isExploreOpen}
              aria-haspopup="menu"
              onClick={() => setIsExploreOpen((prev) => !prev)}
            >
              <span>Explore</span>
              <ChevronDown
                size={15}
                strokeWidth={2}
                className={`navbar__chevron ${isExploreOpen ? 'is-rotated' : ''}`}
              />
            </button>
            <ExploreDropdown
              isOpen={isExploreOpen}
              onClose={() => setIsExploreOpen(false)}
              onSelect={handleExploreSelect}
            />
          </div>

          <button
            type="button"
            className={`navbar__link ${activeSection === 'faqs' ? 'is-active' : ''}`}
            onClick={() => handleLinkClick('faqs')}
          >
            FAQs
          </button>
        </nav>

        {/* Right Actions */}
        <div className="navbar__actions">
          {isAuthLoading ? (
            <div className="navbar__auth-loading" role="status" aria-label="Restoring session">
              <span className="navbar__auth-spinner" aria-hidden="true" />
            </div>
          ) : user ? (
            <>
              <ProfileDropdown
                user={user}
                onOpenSection={(section) => {
                  setIsExploreOpen(false);
                  setIsMobileMenuOpen(false);
                  onOpenAccountSection(section);
                }}
                onLogout={() => {
                  setIsExploreOpen(false);
                  setIsMobileMenuOpen(false);
                  onLogout();
                }}
                onOpenChange={setIsProfileOpen}
              />
              <button
                type="button"
                className={`fs-btn navbar__cta ${isScrolled ? 'fs-btn--navy' : 'fs-btn--glass'}`}
                onClick={() => {
                  setIsExploreOpen(false);
                  setIsMobileMenuOpen(false);
                  onOpenAccountSection(FEATURE_FLAGS.DASHBOARD_ENABLED ? 'dashboard' : 'default');
                }}
              >
                <span>{FEATURE_FLAGS.DASHBOARD_ENABLED ? 'Dashboard' : 'Explore Flats'}</span>
                <ArrowUpRight size={15} strokeWidth={2.2} />
              </button>
            </>
          ) : (
            <>
              <button
                type="button"
                className="navbar__login"
                onClick={() => {
                  setIsExploreOpen(false);
                  setIsMobileMenuOpen(false);
                  onOpenAuth('login');
                }}
              >
                Login
              </button>
              <button
                type="button"
                className={`fs-btn navbar__cta ${isScrolled ? 'fs-btn--navy' : 'fs-btn--glass'}`}
                onClick={() => {
                  setIsExploreOpen(false);
                  setIsMobileMenuOpen(false);
                  onOpenAuth('signup');
                }}
              >
                <span>Get Started</span>
                <ArrowUpRight size={15} strokeWidth={2.2} />
              </button>
            </>
          )}

          <button
            type="button"
            className="navbar__hamburger"
            aria-label={isMobileMenuOpen ? 'Close navigation menu' : 'Open navigation menu'}
            aria-expanded={isMobileMenuOpen}
            onClick={() => setIsMobileMenuOpen((prev) => !prev)}
          >
            {isMobileMenuOpen ? <X size={22} /> : <Menu size={22} />}
          </button>
        </div>
      </div>

      {/* Mobile Dropdown Menu */}
      {isMobileMenuOpen && (
        <div
          ref={mobileMenuRef}
          className="navbar__mobile-menu"
          role="dialog"
          aria-label="Mobile navigation"
        >
          <div className="navbar__mobile-links">
            {navLinks.slice(0, 3).map((link) => (
              <button
                key={link.id}
                type="button"
                className={`navbar__mobile-link ${activeSection === link.id ? 'is-active' : ''}`}
                onClick={() => handleLinkClick(link.id)}
              >
                {link.label}
              </button>
            ))}

            <div className="navbar__mobile-explore">
              <button
                type="button"
                className="navbar__mobile-link navbar__mobile-link--toggle"
                aria-expanded={isMobileExploreOpen}
                onClick={() => setIsMobileExploreOpen((prev) => !prev)}
              >
                <span>Explore</span>
                <ChevronDown
                  size={16}
                  className={`navbar__chevron ${isMobileExploreOpen ? 'is-rotated' : ''}`}
                />
              </button>
              {isMobileExploreOpen && (
                <div className="navbar__mobile-submenu">
                  <button
                    type="button"
                    onClick={() => handleExploreSelect('flats')}
                  >
                    Find a Flat
                  </button>
                  <button
                    type="button"
                    onClick={() => handleExploreSelect('flatmates')}
                  >
                    Find a Flatmate
                  </button>
                  <button
                    type="button"
                    onClick={() => handleExploreSelect('list-flat')}
                  >
                    List Your Flat
                  </button>
                </div>
              )}
            </div>

            <button
              type="button"
              className={`navbar__mobile-link ${activeSection === 'faqs' ? 'is-active' : ''}`}
              onClick={() => handleLinkClick('faqs')}
            >
              FAQs
            </button>
          </div>
        </div>
      )}
    </header>
  );
}
