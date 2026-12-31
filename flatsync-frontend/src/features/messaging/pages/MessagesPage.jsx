import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useLocation, useNavigate, useParams } from 'react-router-dom';
import { AnimatePresence, motion } from 'framer-motion';
import {
  ArrowLeft,
  Ban,
  Flag,
  Home,
  MessageSquare,
  MoreVertical,
  Search,
  SquarePen,
  UserRound,
  WifiOff,
} from 'lucide-react';
import { useAuth } from '../../authentication/hooks/useAuth';
import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';
import { FlatmateProfileModal } from '../../flatmate/components/FlatmateProfileModal';
import { BlockUserModal } from '../../flatmate/components/BlockUserModal';
import { ReportUserModal } from '../../flatmate/components/ReportUserModal';
import { Button } from '../../../components/ui/Button';
import { useMessaging } from '../context/MessagingContext';
import { conversationService } from '../services/conversationService';
import { formatDateSeparator, getDateKey } from '../utils/messageUtils';
import { ConversationItem } from '../components/ConversationItem';
import { NewConversationModal } from '../components/NewConversationModal';
import { PropertyEnquiryCard } from '../components/PropertyEnquiryCard';
import { MessageBubble } from '../components/MessageBubble';
import { MessageComposer } from '../components/MessageComposer';
import { TypingIndicator } from '../components/TypingIndicator';
import { OnlineIndicator } from '../components/OnlineIndicator';
import { DateSeparator } from '../components/DateSeparator';
import { UnreadDivider } from '../components/UnreadDivider';
import { NewMessagesButton } from '../components/NewMessagesButton';
import '../styles/messaging.css';
import '../styles/conversationList.css';
import '../styles/chatPanel.css';
import '../../flatmate/styles/flatmate.css';
import '../../flatmate/styles/flatmateProfile.css';

const CONV_TABS = [
  { id: 'ALL', label: 'All' },
  { id: 'UNREAD', label: 'Unread' },
  { id: 'FLATMATE', label: 'Flatmates' },
  { id: 'ENQUIRY', label: 'Enquiries' },
];

const READ_ONLY_TEXT = {
  BLOCKED: 'This conversation is unavailable.',
  CONNECTION_REMOVED: 'You can view previous messages, but messaging is unavailable until you reconnect.',
  ENQUIRY_WAITING: "Waiting for the property owner's response.",
  ENQUIRY_DECLINED: 'This property enquiry has been declined.',
  LISTING_UNAVAILABLE: 'This listing is no longer available for new messages.',
  ACCOUNT_UNAVAILABLE: 'This account is currently unavailable for messaging.',
};

export function MessagesPage() {
  const { conversationId } = useParams();
  const navigate = useNavigate();
  const location = useLocation();
  const { user } = useAuth();

  const {
    conversations,
    conversationsLoaded,
    activeConversationId,
    setActiveConversationId,
    messagesByConv,
    metaByConv,
    typingByConv,
    draftsByConv,
    setDraft,
    wsStatus,
    refreshConversations,
    upsertConversation,
    loadHistory,
    markConversationRead,
    sendMessage,
    retryMessage,
    sendTyping,
    retryConnection,
  } = useMessaging();

  const [tab, setTab] = useState('ALL');
  const [search, setSearch] = useState('');
  const [newModalOpen, setNewModalOpen] = useState(false);
  const [menuOpen, setMenuOpen] = useState(false);
  const [profilePreviewId, setProfilePreviewId] = useState(null);
  const [blockOpen, setBlockOpen] = useState(false);
  const [reportOpen, setReportOpen] = useState(false);
  const [enquiryBusy, setEnquiryBusy] = useState(false);
  const [loadingOlder, setLoadingOlder] = useState(false);
  const [showNewBtn, setShowNewBtn] = useState(false);
  const [unreadDividerSeq, setUnreadDividerSeq] = useState(null);
  const [unreadDividerCount, setUnreadDividerCount] = useState(0);

  const menuRef = useRef(null);
  const scrollRef = useRef(null);
  const nearBottomRef = useRef(true);
  const initialScrolledForRef = useRef(null);
  const prevMsgLenRef = useRef(0);

  // Sync URL param -> activeConversationId & reset window scroll when entering from scrolled pages
  useEffect(() => {
    window.scrollTo(0, 0);
    setActiveConversationId(conversationId || null);
    setMenuOpen(false);
    setShowNewBtn(false);
    return () => {
      if (!window.location.pathname.startsWith('/messages')) {
        setActiveConversationId(null);
      }
    };
  }, [conversationId, setActiveConversationId]);

  // Apply prefilled editable property enquiry draft passed from FlatDetailsPage (never auto-sends!)
  useEffect(() => {
    const prefill = location.state?.prefillDraft;
    if (conversationId && prefill && !draftsByConv[conversationId]) {
      setDraft(conversationId, prefill);
    }
  }, [conversationId, location.state, draftsByConv, setDraft]);

  // Ensure direct URL /messages/:id loads even if conversation wasn't cached yet
  useEffect(() => {
    if (!conversationId) return;
    if (!conversations.some((c) => c.id === conversationId)) {
      conversationService.getOne(conversationId)
        .then((summary) => upsertConversation(summary))
        .catch(() => {});
    }
  }, [conversationId, conversations, upsertConversation]);

  // Load recent history when opening a conversation
  useEffect(() => {
    if (!conversationId) return;
    initialScrolledForRef.current = null;
    prevMsgLenRef.current = 0;

    const conv = conversations.find((c) => c.id === conversationId);
    const prevUnread = conv?.unreadCount || 0;

    loadHistory(conversationId).then((res) => {
      if (res && prevUnread > 0 && res.myLastReadSequence != null) {
        setUnreadDividerSeq(res.myLastReadSequence);
        setUnreadDividerCount(prevUnread);
      } else {
        setUnreadDividerSeq(null);
        setUnreadDividerCount(0);
      }
      if (res?.newestSequence) {
        markConversationRead(conversationId, res.newestSequence);
      }
    });
  }, [conversationId]); // eslint-disable-line react-hooks/exhaustive-deps

  // Close 3-dot menu on outside click / Escape
  useEffect(() => {
    if (!menuOpen) return undefined;
    const onDown = (e) => {
      if (menuRef.current && !menuRef.current.contains(e.target)) setMenuOpen(false);
    };
    const onKey = (e) => {
      if (e.key === 'Escape') setMenuOpen(false);
    };
    document.addEventListener('mousedown', onDown);
    document.addEventListener('keydown', onKey);
    return () => {
      document.removeEventListener('mousedown', onDown);
      document.removeEventListener('keydown', onKey);
    };
  }, [menuOpen]);

  const activeConv = useMemo(
    () => conversations.find((c) => c.id === activeConversationId) || null,
    [conversations, activeConversationId]
  );

  const messages = useMemo(
    () => (activeConversationId ? messagesByConv[activeConversationId] || [] : []),
    [messagesByConv, activeConversationId]
  );

  const activeMeta = activeConversationId ? metaByConv[activeConversationId] || {} : {};
  const peerTyping = activeConversationId ? Boolean(typingByConv[activeConversationId]) : false;

  // Smart scroll: jump to bottom on initial load, follow only if near bottom on new messages
  useEffect(() => {
    const el = scrollRef.current;
    if (!el || !activeConversationId || messages.length === 0) return;

    if (initialScrolledForRef.current !== activeConversationId) {
      initialScrolledForRef.current = activeConversationId;
      el.scrollTop = el.scrollHeight;
      nearBottomRef.current = true;
      prevMsgLenRef.current = messages.length;
      return;
    }

    if (messages.length > prevMsgLenRef.current && !loadingOlder) {
      const last = messages[messages.length - 1];
      if (nearBottomRef.current || last?.ownMessage) {
        el.scrollTo({ top: el.scrollHeight, behavior: 'smooth' });
        setShowNewBtn(false);
      } else {
        setShowNewBtn(true);
      }
    }
    prevMsgLenRef.current = messages.length;
  }, [messages, activeConversationId, loadingOlder]);

  // Mark newly visible messages read when tab regains visibility
  useEffect(() => {
    const onVis = () => {
      if (document.visibilityState === 'visible' && activeConversationId && activeMeta.newestSequence) {
        markConversationRead(activeConversationId, activeMeta.newestSequence);
      }
    };
    document.addEventListener('visibilitychange', onVis);
    return () => document.removeEventListener('visibilitychange', onVis);
  }, [activeConversationId, activeMeta.newestSequence, markConversationRead]);

  const handleScroll = async () => {
    const el = scrollRef.current;
    if (!el || !activeConversationId) return;
    const distanceFromBottom = el.scrollHeight - el.scrollTop - el.clientHeight;
    nearBottomRef.current = distanceFromBottom < 80;
    if (nearBottomRef.current && showNewBtn) setShowNewBtn(false);

    // Load older messages on upward scroll while preserving scroll position
    if (el.scrollTop < 80 && activeMeta.hasMoreBefore && activeMeta.oldestSequence && !loadingOlder) {
      setLoadingOlder(true);
      const prevHeight = el.scrollHeight;
      await loadHistory(activeConversationId, { beforeSequence: activeMeta.oldestSequence });
      requestAnimationFrame(() => {
        el.scrollTop = el.scrollHeight - prevHeight + el.scrollTop;
        setLoadingOlder(false);
      });
    }
  };

  const scrollToBottom = () => {
    const el = scrollRef.current;
    if (!el) return;
    el.scrollTo({ top: el.scrollHeight, behavior: 'smooth' });
    setShowNewBtn(false);
    nearBottomRef.current = true;
  };

  const filteredConversations = useMemo(() => {
    const q = search.trim().toLowerCase();
    return conversations.filter((c) => {
      if (tab === 'UNREAD' && Number(c.unreadCount || 0) <= 0) return false;
      if (tab === 'FLATMATE' && c.conversationType !== 'FLATMATE') return false;
      if (tab === 'ENQUIRY' && c.conversationType !== 'PROPERTY_ENQUIRY') return false;
      if (!q) return true;
      const peerMatch = c.peer?.displayName?.toLowerCase().includes(q);
      const propMatch = c.property?.title?.toLowerCase().includes(q)
        || c.property?.locality?.toLowerCase().includes(q);
      const msgMatch = c.lastMessagePreview?.toLowerCase().includes(q);
      return peerMatch || propMatch || msgMatch;
    });
  }, [conversations, tab, search]);

  const handleStartFlatmateChat = async (profileId) => {
    const summary = await conversationService.openFlatmate(profileId);
    upsertConversation(summary);
    navigate(`/messages/${summary.id}`);
  };

  const handleSend = useCallback(async (text) => {
    if (!activeConversationId) return;
    setDraft(activeConversationId, '');
    await sendMessage(activeConversationId, text);
  }, [activeConversationId, setDraft, sendMessage]);

  const handleAcceptEnquiry = async () => {
    if (!activeConversationId) return;
    setEnquiryBusy(true);
    try {
      const updated = await conversationService.acceptEnquiry(activeConversationId);
      upsertConversation(updated);
    } finally {
      setEnquiryBusy(false);
    }
  };

  const handleDeclineEnquiry = async () => {
    if (!activeConversationId) return;
    setEnquiryBusy(true);
    try {
      const updated = await conversationService.declineEnquiry(activeConversationId);
      upsertConversation(updated);
    } finally {
      setEnquiryBusy(false);
    }
  };

  const hasActive = Boolean(activeConversationId);
  const currentDraft = activeConversationId ? draftsByConv[activeConversationId] || '' : '';

  return (
    <motion.div
      className="msg-page"
      initial={{ opacity: 0, y: 8 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.28, ease: [0.22, 1, 0.36, 1] }}
    >
      {/* Compact Connection Status Strip */}
      {(wsStatus === 'reconnecting' || wsStatus === 'error' || wsStatus === 'restored') && (
        <div
          className={`msg-conn-strip ${wsStatus === 'restored' ? 'is-restored' : ''}`}
          role="status"
          aria-live="polite"
        >
          {wsStatus === 'restored' ? (
            <span>Connection restored</span>
          ) : wsStatus === 'error' ? (
            <>
              <WifiOff size={14} />
              <span>Unable to connect.</span>
              <button type="button" className="msg-conn-strip__btn" onClick={retryConnection}>
                Retry
              </button>
            </>
          ) : (
            <>
              <WifiOff size={14} />
              <span>Reconnecting…</span>
            </>
          )}
        </div>
      )}

      <div className={`msg-shell ${hasActive ? 'has-active-chat' : ''}`}>
        {/* LEFT PANEL — Conversation List */}
        <aside className="msg-sidebar" aria-label="Conversations">
          <div className="msg-sidebar__head">
            <h1 className="msg-sidebar__title">Messages</h1>
            <button
              type="button"
              className="fs-icon-btn"
              aria-label="New message"
              title="New conversation with a connected flatmate"
              onClick={() => setNewModalOpen(true)}
            >
              <SquarePen size={18} strokeWidth={1.9} />
            </button>
          </div>

          <div className="msg-sidebar__search">
            <div className="msg-search-wrap">
              <Search size={15} className="msg-search-icon" aria-hidden="true" />
              <input
                type="text"
                className="msg-search-input"
                placeholder="Search conversations"
                aria-label="Search conversations"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
            </div>
          </div>

          <div className="msg-tabs" role="tablist" aria-label="Filter conversations">
            {CONV_TABS.map((t) => (
              <button
                key={t.id}
                type="button"
                role="tab"
                aria-selected={tab === t.id}
                className={`msg-tab ${tab === t.id ? 'is-active' : ''}`}
                onClick={() => setTab(t.id)}
              >
                <span>{t.label}</span>
              </button>
            ))}
          </div>

          <div className="msg-conv-list">
            {!conversationsLoaded ? (
              <div className="msg-list-empty">Loading conversations…</div>
            ) : filteredConversations.length === 0 ? (
              search.trim() ? (
                <div className="msg-list-empty">
                  <p>No conversations found.</p>
                </div>
              ) : tab === 'UNREAD' ? (
                <div className="msg-list-empty">
                  <p>You&apos;re all caught up.</p>
                </div>
              ) : conversations.length === 0 ? (
                <div className="msg-list-empty">
                  <MessageSquare size={26} strokeWidth={1.6} />
                  <strong>No conversations yet</strong>
                  <p>Connect with flatmates or enquire about a property to start a conversation.</p>
                  <div className="msg-list-empty__actions">
                    <Button variant="primary" size="sm" onClick={() => navigate('/find-flat')}>
                      Find a Flat
                    </Button>
                    <Button variant="secondary" size="sm" onClick={() => navigate('/find-flatmate')}>
                      Find a Flatmate
                    </Button>
                  </div>
                </div>
              ) : (
                <div className="msg-list-empty">
                  <p>No conversations in this tab yet.</p>
                </div>
              )
            ) : (
              filteredConversations.map((c) => (
                <ConversationItem
                  key={c.id}
                  conversation={c}
                  selected={c.id === activeConversationId}
                  currentUserId={user?.id}
                  typing={Boolean(typingByConv[c.id])}
                  onSelect={(cid) => navigate(`/messages/${cid}`)}
                />
              ))
            )}
          </div>
        </aside>

        {/* RIGHT PANEL — Active Chat */}
        <section className="msg-chat" aria-label="Chat window">
          {!activeConv ? (
            <div className="msg-chat-empty">
              <div className="msg-chat-empty__icon" aria-hidden="true">
                <MessageSquare size={26} strokeWidth={1.6} />
              </div>
              <h2>Your messages</h2>
              <p>Select a conversation to start chatting.</p>
            </div>
          ) : (
            <>
              <header className="msg-chat__head">
                <div className="msg-chat__head-left">
                  <button
                    type="button"
                    className="msg-back-btn"
                    aria-label="Back to conversations"
                    onClick={() => navigate('/messages')}
                  >
                    <ArrowLeft size={19} strokeWidth={2} />
                  </button>
                  <button
                    type="button"
                    className="msg-chat__identity"
                    onClick={() => {
                      if (activeConv.peer?.flatmateProfileId && !activeConv.blocked) {
                        setProfilePreviewId(activeConv.peer.flatmateProfileId);
                      }
                    }}
                  >
                    <FlatmateAvatar
                      src={activeConv.peer?.avatarUrl}
                      name={activeConv.peer?.displayName}
                      size={40}
                    />
                    <div className="msg-chat__id-text">
                      <strong>{activeConv.peer?.displayName || 'FlatSync Member'}</strong>
                      {activeConv.blocked ? (
                        <span className="msg-chat__status">Unavailable</span>
                      ) : peerTyping ? (
                        <span className="msg-chat__status is-typing">Typing…</span>
                      ) : (
                        <OnlineIndicator online={activeConv.peer?.online} showLabel size={8} />
                      )}
                    </div>
                  </button>
                </div>

                <div className="msg-chat__menu-wrap" ref={menuRef}>
                  <button
                    type="button"
                    className="fs-icon-btn"
                    aria-label="Conversation options"
                    aria-expanded={menuOpen}
                    onClick={() => setMenuOpen((o) => !o)}
                  >
                    <MoreVertical size={18} strokeWidth={2} />
                  </button>

                  <AnimatePresence>
                    {menuOpen && (
                      <motion.div
                        className="msg-menu"
                        role="menu"
                        initial={{ opacity: 0, y: 4, scale: 0.98 }}
                        animate={{ opacity: 1, y: 0, scale: 1 }}
                        exit={{ opacity: 0, y: 4, scale: 0.98 }}
                        transition={{ duration: 0.16 }}
                      >
                        {activeConv.peer?.flatmateProfileId && !activeConv.blocked && (
                          <button
                            type="button"
                            role="menuitem"
                            className="msg-menu__item"
                            onClick={() => {
                              setMenuOpen(false);
                              setProfilePreviewId(activeConv.peer.flatmateProfileId);
                            }}
                          >
                            <UserRound size={15} />
                            <span>View profile</span>
                          </button>
                        )}
                        {activeConv.property?.available && (
                          <button
                            type="button"
                            role="menuitem"
                            className="msg-menu__item"
                            onClick={() => {
                              setMenuOpen(false);
                              navigate(`/find-flat/${activeConv.property.listingId}`);
                            }}
                          >
                            <Home size={15} />
                            <span>View property</span>
                          </button>
                        )}
                        {activeConv.peer?.flatmateProfileId && (
                          <>
                            <button
                              type="button"
                              role="menuitem"
                              className="msg-menu__item"
                              onClick={() => {
                                setMenuOpen(false);
                                setReportOpen(true);
                              }}
                            >
                              <Flag size={15} />
                              <span>Report user</span>
                            </button>
                            <button
                              type="button"
                              role="menuitem"
                              className="msg-menu__item is-danger"
                              onClick={() => {
                                setMenuOpen(false);
                                setBlockOpen(true);
                              }}
                            >
                              <Ban size={15} />
                              <span>Block user</span>
                            </button>
                          </>
                        )}
                      </motion.div>
                    )}
                  </AnimatePresence>
                </div>
              </header>

              {activeConv.conversationType === 'PROPERTY_ENQUIRY' && activeConv.property && (
                <PropertyEnquiryCard
                  property={activeConv.property}
                  enquiryStatus={activeConv.enquiryStatus}
                  incomingPendingEnquiry={activeConv.incomingPendingEnquiry}
                  waitingForOwnerResponse={activeConv.waitingForOwnerResponse}
                  busy={enquiryBusy}
                  onAccept={handleAcceptEnquiry}
                  onDecline={handleDeclineEnquiry}
                  onReport={() => setReportOpen(true)}
                />
              )}

              <div className="msg-scroll-wrap">
                <div className="msg-messages" ref={scrollRef} onScroll={handleScroll}>
                  {loadingOlder && <div className="msg-loading-older">Loading earlier messages…</div>}

                  {messages.length === 0 ? (
                    <div className="msg-thread-empty">
                      <p>
                        {activeConv.conversationType === 'PROPERTY_ENQUIRY'
                          ? 'Review the message below and press Send to enquire about this property.'
                          : `Say hello to ${activeConv.peer?.displayName || 'your new flatmate'}.`}
                      </p>
                    </div>
                  ) : (
                    messages.map((m, idx) => {
                      const prev = idx > 0 ? messages[idx - 1] : null;
                      const showDate = !prev || getDateKey(prev.createdAt) !== getDateKey(m.createdAt);
                      const grouped = Boolean(
                        prev &&
                        !showDate &&
                        prev.senderId === m.senderId &&
                        Math.abs(new Date(m.createdAt) - new Date(prev.createdAt)) < 180000
                      );
                      const showUnreadDiv =
                        unreadDividerSeq != null &&
                        unreadDividerCount > 0 &&
                        !m.ownMessage &&
                        m.messageSequence > unreadDividerSeq &&
                        (!prev || prev.messageSequence <= unreadDividerSeq);

                      return (
                        <div key={m.clientMessageId || m.id} className="msg-item-block">
                          {showDate && <DateSeparator label={formatDateSeparator(m.createdAt)} />}
                          {showUnreadDiv && <UnreadDivider count={unreadDividerCount} />}
                          <MessageBubble
                            message={m}
                            grouped={grouped}
                            onRetry={(failed) => retryMessage(activeConversationId, failed)}
                          />
                        </div>
                      );
                    })
                  )}

                  <AnimatePresence>
                    {peerTyping && !activeConv.blocked && (
                      <TypingIndicator name={activeConv.peer?.displayName} />
                    )}
                  </AnimatePresence>
                </div>

                {showNewBtn && <NewMessagesButton onClick={scrollToBottom} />}
              </div>

              <MessageComposer
                value={currentDraft}
                onChange={(val) => setDraft(activeConversationId, val)}
                onSend={handleSend}
                onTyping={(isTyping) => sendTyping(activeConversationId, isTyping)}
                disabled={!activeConv.canSend}
                disabledMessage={
                  READ_ONLY_TEXT[activeConv.readOnlyReason] || 'Messaging is currently unavailable.'
                }
              />
            </>
          )}
        </section>
      </div>

      <NewConversationModal
        isOpen={newModalOpen}
        onClose={() => setNewModalOpen(false)}
        onStartConversation={handleStartFlatmateChat}
      />

      <FlatmateProfileModal
        profileId={profilePreviewId}
        onClose={() => setProfilePreviewId(null)}
        onBlocked={() => refreshConversations()}
      />

      {activeConv?.peer?.flatmateProfileId && (
        <>
          <BlockUserModal
            isOpen={blockOpen}
            profileId={activeConv.peer.flatmateProfileId}
            displayName={activeConv.peer.displayName}
            onClose={() => setBlockOpen(false)}
            onBlocked={() => refreshConversations()}
          />
          <ReportUserModal
            isOpen={reportOpen}
            profileId={activeConv.peer.flatmateProfileId}
            displayName={activeConv.peer.displayName}
            onClose={() => setReportOpen(false)}
          />
        </>
      )}
    </motion.div>
  );
}
