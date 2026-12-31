import { useEffect, useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import { MessageSquare, Search, Users, X } from 'lucide-react';
import { useScrollLock } from '../../../hooks/useScrollLock';
import { connectionService } from '../../flatmate/services/connectionService';
import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';

export function NewConversationModal({ isOpen, onClose, onStartConversation }) {
  const [connections, setConnections] = useState([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(false);
  const [startingId, setStartingId] = useState(null);
  const [error, setError] = useState('');

  useScrollLock(isOpen);

  useEffect(() => {
    if (!isOpen) return undefined;
    setError('');
    setLoading(true);
    const t = setTimeout(() => {
      connectionService
        .listConnections({ search, page: 0, size: 30 })
        .then((res) => setConnections(res?.items || []))
        .catch(() => setConnections([]))
        .finally(() => setLoading(false));
    }, search ? 200 : 0);
    return () => clearTimeout(t);
  }, [isOpen, search]);

  useEffect(() => {
    if (!isOpen) return undefined;
    const onKey = (e) => {
      if (e.key === 'Escape') onClose?.();
    };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, [isOpen, onClose]);

  const handleStart = async (conn) => {
    if (!conn?.profileId) return;
    setStartingId(conn.profileId);
    setError('');
    try {
      await onStartConversation?.(conn.profileId);
      onClose?.();
    } catch (err) {
      setError(err?.message || 'Unable to start conversation.');
    } finally {
      setStartingId(null);
    }
  };

  return (
    <AnimatePresence>
      {isOpen && (
        <div className="fm-modal-root" role="dialog" aria-modal="true" aria-labelledby="msg-new-title">
          <motion.div
            className="fm-modal-backdrop"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={onClose}
          />
          <motion.div
            className="fm-modal-card fm-modal-card--sm msg-new-modal"
            initial={{ opacity: 0, y: 12, scale: 0.985 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: 8, scale: 0.985 }}
            transition={{ duration: 0.2, ease: [0.22, 1, 0.36, 1] }}
          >
            <header className="msg-new-modal__head">
              <h2 id="msg-new-title" className="fm-modal-title">New message</h2>
              <button type="button" className="fs-icon-btn" aria-label="Close" onClick={onClose}>
                <X size={18} />
              </button>
            </header>

            <div className="msg-search-wrap">
              <Search size={15} className="msg-search-icon" />
              <input
                type="text"
                className="msg-search-input"
                placeholder="Search accepted connections"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
            </div>

            {error && <div className="fm-alert-error" role="alert">{error}</div>}

            <div className="msg-new-list">
              {loading ? (
                <p className="msg-new-empty">Loading connections…</p>
              ) : connections.length === 0 ? (
                <div className="msg-new-empty">
                  <Users size={22} strokeWidth={1.7} />
                  <span>No accepted flatmate connections yet.</span>
                </div>
              ) : (
                connections.map((c) => (
                  <button
                    key={c.requestId || c.profileId}
                    type="button"
                    className="msg-new-item"
                    disabled={startingId === c.profileId}
                    onClick={() => handleStart(c)}
                  >
                    <FlatmateAvatar src={c.avatarUrl} name={c.displayName} size={40} />
                    <div className="msg-new-item__info">
                      <strong>{c.displayName}</strong>
                      <small>{c.city || 'FlatSync Member'}</small>
                    </div>
                    <MessageSquare size={16} className="msg-new-item__icon" />
                  </button>
                ))
              )}
            </div>
          </motion.div>
        </div>
      )}
    </AnimatePresence>
  );
}
