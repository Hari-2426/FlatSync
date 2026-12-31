import { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { Inbox } from 'lucide-react';
import { connectionService } from '../services/connectionService';
import { useFlatmateContext } from '../context/FlatmateContext';
import { FlatmateTabs } from '../components/FlatmateTabs';
import { ConnectionRequestCard } from '../components/ConnectionRequestCard';
import { FlatmateProfileModal } from '../components/FlatmateProfileModal';
import { FlatmateEmptyState } from '../components/FlatmateEmptyState';
import '../styles/flatmate.css';
import '../styles/flatmateCard.css';
import '../styles/flatmateProfile.css';
import '../styles/connections.css';

export function ConnectionRequestsPage() {
  const navigate = useNavigate();
  const { counts, refreshCounts, showToast } = useFlatmateContext();
  const [subTab, setSubTab] = useState('received'); // 'received' | 'sent'
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState(null);
  const [activeProfileId, setActiveProfileId] = useState(null);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = subTab === 'received'
        ? await connectionService.getReceived({ page: 0, size: 24 })
        : await connectionService.getSent({ page: 0, size: 24 });
      setItems(res?.items || []);
    } catch {
      setItems([]);
    } finally {
      setLoading(false);
    }
  }, [subTab]);

  useEffect(() => {
    load();
    refreshCounts();
  }, [load, refreshCounts]);

  const act = async (item, fn, msg) => {
    setBusyId(item.requestId);
    try {
      await fn(item.requestId);
      setItems((prev) => prev.filter((x) => x.requestId !== item.requestId));
      refreshCounts();
      showToast(msg);
    } catch (err) {
      showToast(err?.message || 'Action failed.', 'error');
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div className="fm-page">
      <header className="fm-header">
        <h1 className="fm-header__title">Requests</h1>
      </header>

      <FlatmateTabs activeTab="requests" />

      <div className="fm-subtabs" role="tablist">
        <button
          type="button"
          role="tab"
          aria-selected={subTab === 'received'}
          className={`fm-subtab ${subTab === 'received' ? 'is-active' : ''}`}
          onClick={() => setSubTab('received')}
        >
          Received ({counts.receivedPending || 0})
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={subTab === 'sent'}
          className={`fm-subtab ${subTab === 'sent' ? 'is-active' : ''}`}
          onClick={() => setSubTab('sent')}
        >
          Sent ({counts.sentPending || 0})
        </button>
      </div>

      {!loading && items.length === 0 ? (
        <FlatmateEmptyState
          icon={Inbox}
          title="You're all caught up"
          description={
            subTab === 'received'
              ? 'No pending incoming connection requests right now.'
              : 'You have no outgoing pending requests.'
          }
          primaryLabel="Discover people"
          onPrimary={() => navigate('/find-flatmate')}
        />
      ) : (
        <div className="fm-req-list">
          <AnimatePresence initial={false}>
            {items.map((item) => (
              <motion.div
                key={item.requestId}
                layout
                initial={{ opacity: 0, y: 8 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, height: 0, overflow: 'hidden' }}
                transition={{ duration: 0.2 }}
              >
                <ConnectionRequestCard
                  item={item}
                  mode={subTab}
                  busy={busyId === item.requestId}
                  onOpenProfile={(pid) => setActiveProfileId(pid)}
                  onAccept={(it) => act(it, connectionService.accept, `Connected with ${it.displayName}.`)}
                  onDecline={(it) => act(it, connectionService.decline, 'Request declined.')}
                  onCancel={(it) => act(it, connectionService.cancel, 'Request cancelled.')}
                />
              </motion.div>
            ))}
          </AnimatePresence>
        </div>
      )}

      <FlatmateProfileModal
        profileId={activeProfileId}
        onClose={() => setActiveProfileId(null)}
        onConnectionChange={() => load()}
      />
    </div>
  );
}
