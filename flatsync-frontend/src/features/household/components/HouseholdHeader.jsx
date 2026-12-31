import { useEffect, useRef, useState } from 'react';
import { motion } from 'framer-motion';
import { ArrowRightLeft, LogOut, MapPin, MoreHorizontal, Settings, Trash2, UserPlus } from 'lucide-react';

const BHK_LABELS = {
  RK_1: '1 RK',
  BHK_1: '1 BHK',
  BHK_2: '2 BHK',
  BHK_3: '3 BHK',
  BHK_4: '4 BHK',
  BHK_5_PLUS: '5+ BHK',
};

export function HouseholdHeader({
  household,
  isAdmin,
  onInvite,
  onSettings,
  onLeave,
  onTransferAdmin,
  onArchive,
}) {
  const [menuOpen, setMenuOpen] = useState(false);
  const menuRef = useRef(null);

  useEffect(() => {
    if (!menuOpen) return undefined;
    const onOutside = (e) => {
      if (menuRef.current && !menuRef.current.contains(e.target)) setMenuOpen(false);
    };
    const onEsc = (e) => {
      if (e.key === 'Escape') setMenuOpen(false);
    };
    document.addEventListener('mousedown', onOutside);
    document.addEventListener('keydown', onEsc);
    return () => {
      document.removeEventListener('mousedown', onOutside);
      document.removeEventListener('keydown', onEsc);
    };
  }, [menuOpen]);

  const pct = household.maximumMembers > 0
    ? Math.min(100, Math.round((household.activeMembers / household.maximumMembers) * 100))
    : 0;

  return (
    <header className="hh-header">
      <div className="hh-header__left">
        <div className="hh-header__title-row">
          <h1 className="hh-header__title">{household.name}</h1>
          <span className="hh-bhk-pill">{BHK_LABELS[household.bhkConfiguration] || household.bhkConfiguration}</span>
        </div>
        <p className="hh-header__meta">
          <MapPin size={14} strokeWidth={1.8} />
          <span>{household.locality}, {household.city}</span>
          <span aria-hidden="true">·</span>
          <span>
            {household.activeMembers} of {household.maximumMembers} member{household.maximumMembers === 1 ? '' : 's'}
          </span>
          <span aria-hidden="true">·</span>
          <span>
            {household.availableSpaces > 0
              ? `${household.availableSpaces} available space${household.availableSpaces === 1 ? '' : 's'}`
              : 'Full'}
          </span>
        </p>

        <div className="hh-occupancy-bar" aria-label={`Occupancy ${household.activeMembers} of ${household.maximumMembers}`}>
          <motion.div
            className="hh-occupancy-bar__fill"
            initial={{ width: 0 }}
            animate={{ width: `${pct}%` }}
            transition={{ duration: 0.4, ease: [0.22, 1, 0.36, 1] }}
          />
        </div>
      </div>

      <div className="hh-header__actions">
        {isAdmin && (
          <button
            type="button"
            className="hh-btn-primary"
            disabled={household.availableSpaces === 0}
            title={household.availableSpaces === 0 ? 'Household is at full capacity.' : 'Invite a member to this flat'}
            onClick={onInvite}
          >
            <UserPlus size={15} strokeWidth={2} />
            <span>Invite member</span>
          </button>
        )}

        <div className="hh-menu-wrap" ref={menuRef}>
          <button
            type="button"
            className="hh-btn-secondary"
            aria-label="Household options"
            aria-haspopup="menu"
            aria-expanded={menuOpen}
            onClick={() => setMenuOpen((o) => !o)}
          >
            <MoreHorizontal size={17} />
          </button>

          {menuOpen && (
            <div className="hh-menu" role="menu">
              {isAdmin && (
                <button type="button" role="menuitem" className="hh-menu__item" onClick={() => { setMenuOpen(false); onSettings?.(); }}>
                  <Settings size={14} /> <span>Household settings</span>
                </button>
              )}
              {isAdmin && household.activeMembers > 1 && (
                <button type="button" role="menuitem" className="hh-menu__item" onClick={() => { setMenuOpen(false); onTransferAdmin?.(); }}>
                  <ArrowRightLeft size={14} /> <span>Transfer admin</span>
                </button>
              )}
              {(!isAdmin || household.activeMembers > 1) && (
                <button type="button" role="menuitem" className="hh-menu__item is-danger" onClick={() => { setMenuOpen(false); onLeave?.(); }}>
                  <LogOut size={14} /> <span>Leave flat</span>
                </button>
              )}
              {isAdmin && household.activeMembers === 1 && (
                <button type="button" role="menuitem" className="hh-menu__item is-danger" onClick={() => { setMenuOpen(false); onArchive?.(); }}>
                  <Trash2 size={14} /> <span>Archive &amp; leave</span>
                </button>
              )}
            </div>
          )}
        </div>
      </div>
    </header>
  );
}
