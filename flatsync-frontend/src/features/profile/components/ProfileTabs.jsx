import { useEffect, useRef } from 'react';
import { motion } from 'framer-motion';
import { MOTION_SPRING } from '../../../animations/motionConfig';
import '../styles/profileTabs.css';

export function ProfileTabs({ tabs, activeTab, onSelectTab }) {
  const tabRefs = useRef({});

  // Scroll active tab into view on mobile horizontal strips
  useEffect(() => {
    const activeEl = tabRefs.current[activeTab];
    if (activeEl && typeof activeEl.scrollIntoView === 'function') {
      activeEl.scrollIntoView({ behavior: 'smooth', inline: 'nearest', block: 'nearest' });
    }
  }, [activeTab]);

  const handleKeyDown = (event, index) => {
    let nextIndex = -1;
    if (event.key === 'ArrowRight') nextIndex = (index + 1) % tabs.length;
    else if (event.key === 'ArrowLeft') nextIndex = (index - 1 + tabs.length) % tabs.length;
    else if (event.key === 'Home') nextIndex = 0;
    else if (event.key === 'End') nextIndex = tabs.length - 1;

    if (nextIndex >= 0) {
      event.preventDefault();
      const targetTab = tabs[nextIndex];
      onSelectTab(targetTab.id);
      tabRefs.current[targetTab.id]?.focus();
    }
  };

  return (
    <div className="pf-tabs-wrap">
      <div
        className="pf-tabs"
        role="tablist"
        aria-label="Profile categories"
      >
        {tabs.map((tab, index) => {
          const Icon = tab.icon;
          const isActive = activeTab === tab.id;
          return (
            <button
              key={tab.id}
              ref={(el) => {
                tabRefs.current[tab.id] = el;
              }}
              id={`pf-tab-${tab.id}`}
              type="button"
              role="tab"
              aria-selected={isActive}
              aria-controls={`pf-panel-${tab.id}`}
              tabIndex={isActive ? 0 : -1}
              className={`pf-tab ${isActive ? 'is-active' : ''}`}
              onClick={() => onSelectTab(tab.id)}
              onKeyDown={(e) => handleKeyDown(e, index)}
            >
              <span className="pf-tab__icon" aria-hidden="true">
                <Icon size={17} strokeWidth={1.85} />
              </span>
              <span>{tab.label}</span>
              {isActive && (
                <motion.span
                  layoutId="pf-active-tab-underline"
                  className="pf-tab__indicator"
                  transition={MOTION_SPRING}
                  aria-hidden="true"
                />
              )}
            </button>
          );
        })}
      </div>
      <div className="pf-tabs-fade" aria-hidden="true" />
    </div>
  );
}
