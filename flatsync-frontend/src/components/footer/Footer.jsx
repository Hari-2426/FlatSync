import { ArrowUp } from 'lucide-react';
import { FlatSyncLogo } from '../../assets/icons/FlatSyncLogo';
import { useScrollReveal } from '../../hooks/useScrollReveal';
import './Footer.css';

export function Footer({ onNavigateHome, onNavigateSection, onOpenModal }) {
  const [footerRef, isVisible] = useScrollReveal({ threshold: 0.05 });

  return (
    <footer className="footer">
      <div
        ref={footerRef}
        className={`footer__inner reveal ${isVisible ? 'is-visible' : ''}`}
      >
        <div className="footer__columns">
          {/* Column 01 — Brand */}
          <div className="footer__brand-col">
            <button
              type="button"
              className="footer__brand"
              onClick={onNavigateHome}
              aria-label="FlatSync Home"
            >
              <FlatSyncLogo size={36} className="footer__logo" />
              <span className="footer__wordmark">FlatSync</span>
            </button>
            <p className="footer__tagline">Find your flat. Sync your life.</p>
          </div>

          {/* Column 02 — FlatSync */}
          <div className="footer__col">
            <h3 className="footer__col-title">FLATSYNC</h3>
            <ul className="footer__links">
              <li>
                <button type="button" onClick={onNavigateHome}>
                  Home
                </button>
              </li>
              <li>
                <button type="button" onClick={() => onNavigateSection('features')}>
                  Features
                </button>
              </li>
              <li>
                <button type="button" onClick={() => onNavigateSection('how-it-works')}>
                  How It Works
                </button>
              </li>
              <li>
                <button type="button" onClick={() => onNavigateSection('faqs')}>
                  FAQs
                </button>
              </li>
            </ul>
          </div>

          {/* Column 03 — Explore */}
          <div className="footer__col">
            <h3 className="footer__col-title">EXPLORE</h3>
            <ul className="footer__links">
              <li>
                <button type="button" onClick={() => onOpenModal('flats')}>
                  Find a Flat
                </button>
              </li>
              <li>
                <button type="button" onClick={() => onOpenModal('flatmates')}>
                  Find a Flatmate
                </button>
              </li>
              <li>
                <button type="button" onClick={() => onOpenModal('list-flat')}>
                  List Your Flat
                </button>
              </li>
            </ul>
          </div>
        </div>

        <div className="footer__bottom">
          <p className="footer__copy">© FlatSync 2026</p>
          <button
            type="button"
            className="footer__top-btn"
            onClick={onNavigateHome}
          >
            <span>Back to top</span>
            <ArrowUp size={15} strokeWidth={2} />
          </button>
        </div>
      </div>
    </footer>
  );
}
