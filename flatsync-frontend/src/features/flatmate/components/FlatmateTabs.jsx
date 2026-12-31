import { useNavigate } from 'react-router-dom';
import { motion } from 'framer-motion';
import { useFlatmateContext } from '../context/FlatmateContext';

const TABS = [
  { id: 'discover', label: 'Discover', to: '/find-flatmate' },
  { id: 'saved', label: 'Saved people', to: '/find-flatmate/saved' },
  { id: 'requests', label: 'Requests', to: '/find-flatmate/requests' },
  { id: 'connections', label: 'Connections', to: '/find-flatmate/connections' },
];

export function FlatmateTabs({ activeTab = 'discover' }) {
  const navigate = useNavigate();
  const { counts, lastDiscoverSearch } = useFlatmateContext();

  const handleGo = (tab) => {
    if (tab.id === 'discover' && lastDiscoverSearch) {
      navigate(`${tab.to}${lastDiscoverSearch}`);
    } else {
      navigate(tab.to);
    }
  };

  return (
    <nav className="fm-tabs" aria-label="Find a flatmate navigation">
      {TABS.map((tab) => {
        const active = tab.id === activeTab;
        const badgeCount = tab.id === 'requests' ? counts.receivedPending || 0 : 0;
        return (
          <button
            key={tab.id}
            type="button"
            className={`fm-tab ${active ? 'is-active' : ''}`}
            aria-current={active ? 'page' : undefined}
            onClick={() => handleGo(tab)}
          >
            <span>{tab.label}</span>
            {badgeCount > 0 && (
              <span className="fm-tab__badge" aria-label={`${badgeCount} pending requests`}>
                {badgeCount}
              </span>
            )}
            {active && (
              <motion.span
                layoutId="fm-active-tab-line"
                className="fm-tab__indicator"
                transition={{ duration: 0.24, ease: [0.22, 1, 0.36, 1] }}
              />
            )}
          </button>
        );
      })}
    </nav>
  );
}
