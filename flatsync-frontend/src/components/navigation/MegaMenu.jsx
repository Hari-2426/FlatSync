import { useEffect, useRef } from 'react';
import { useLocation } from 'react-router-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { megaMenuColumnVariants, megaMenuVariants } from '../../animations/navigationVariants';
import { MEGA_MENU_COLUMNS } from './navigationConfig';
import { MegaMenuItem } from './MegaMenuItem';

/**
 * Animated floating Explore mega menu centered beneath the sticky navbar.
 * 3 balanced columns: Discover, Listings, Household.
 * Supports pointer bridge, keyboard arrow navigation, outside click, and Escape.
 */
export function MegaMenu({
  isOpen,
  onClose,
  onMouseEnter,
  onMouseLeave,
  triggerRef,
}) {
  const { pathname } = useLocation();
  const menuRef = useRef(null);
  const itemRefs = useRef([]);

  useEffect(() => {
    if (!isOpen) return undefined;

    const handleKeyDown = (event) => {
      if (event.key === 'Escape') {
        event.preventDefault();
        onClose();
        triggerRef?.current?.focus();
        return;
      }

      const focusables = itemRefs.current.filter(Boolean);
      if (focusables.length === 0) return;

      const idx = focusables.indexOf(document.activeElement);
      if (event.key === 'ArrowDown') {
        event.preventDefault();
        const next = idx < 0 ? 0 : (idx + 1) % focusables.length;
        focusables[next]?.focus();
      } else if (event.key === 'ArrowUp') {
        event.preventDefault();
        const prev = idx <= 0 ? focusables.length - 1 : idx - 1;
        focusables[prev]?.focus();
      }
    };

    const handleOutsideClick = (event) => {
      if (
        menuRef.current &&
        !menuRef.current.contains(event.target) &&
        (!triggerRef?.current || !triggerRef.current.contains(event.target))
      ) {
        onClose();
      }
    };

    document.addEventListener('keydown', handleKeyDown);
    document.addEventListener('mousedown', handleOutsideClick);
    return () => {
      document.removeEventListener('keydown', handleKeyDown);
      document.removeEventListener('mousedown', handleOutsideClick);
    };
  }, [isOpen, onClose, triggerRef]);

  let itemCounter = 0;

  return (
    <AnimatePresence>
      {isOpen && (
        <div
          className="fs-mega-shell"
          onMouseEnter={onMouseEnter}
          onMouseLeave={onMouseLeave}
        >
          {/* Invisible hover bridge between navbar button and panel */}
          <div className="fs-mega-bridge" aria-hidden="true" />

          <motion.div
            ref={menuRef}
            className="fs-mega"
            role="menu"
            aria-label="Explore FlatSync"
            variants={megaMenuVariants}
            initial="hidden"
            animate="visible"
            exit="exit"
            style={{ transformOrigin: 'top center' }}
          >
            <div className="fs-mega__grid">
              {MEGA_MENU_COLUMNS.map((col, colIndex) => (
                <motion.div
                  key={col.id}
                  className={`fs-mega__col ${colIndex > 0 ? 'fs-mega__col--bordered' : ''}`}
                  variants={megaMenuColumnVariants}
                >
                  <p className="fs-mega__col-label">{col.label}</p>
                  <div className="fs-mega__items">
                    {col.items.map((item) => {
                      const currentIdx = itemCounter++;
                      const isActive =
                        pathname === item.to ||
                        (item.to === '/listings' && pathname === '/listings');
                      return (
                        <MegaMenuItem
                          key={item.id}
                          item={item}
                          isActive={isActive}
                          onSelect={onClose}
                          registerRef={(el) => {
                            itemRefs.current[currentIdx] = el;
                          }}
                        />
                      );
                    })}
                  </div>
                </motion.div>
              ))}
            </div>
          </motion.div>
        </div>
      )}
    </AnimatePresence>
  );
}
