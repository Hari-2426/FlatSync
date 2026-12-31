import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import { useAuth } from '../../authentication/hooks/useAuth';
import { conversationService } from '../services/conversationService';
import { messagingService } from '../services/messagingService';
import { websocketService } from '../services/websocketService';
import {
  generateClientMessageId,
  mergeMessages,
  pickHigherStatus,
  sortConversations,
} from '../utils/messageUtils';

const MessagingContext = createContext(null);

/**
 * Single shared MessagingProvider mounted inside AppLayout.
 * - One authenticated STOMP WebSocket connection per browser tab
 * - Persistent PostgreSQL-backed conversation list & unread counts
 * - Optimistic SENDING -> SENT -> DELIVERED -> READ / FAILED retry (keeps same clientMessageId)
 * - In-memory unsent drafts per conversation (cleared on logout; never localStorage)
 * - Subtle in-app notifications for messages outside the currently active visible chat
 */
export function MessagingProvider({ children }) {
  const { isAuthenticated, user } = useAuth();

  const [conversations, setConversations] = useState([]);
  const [conversationsLoaded, setConversationsLoaded] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);
  const [activeConversationId, setActiveConversationId] = useState(null);
  const [messagesByConv, setMessagesByConv] = useState({});
  const [metaByConv, setMetaByConv] = useState({});
  const [typingByConv, setTypingByConv] = useState({});
  const [draftsByConv, setDraftsByConv] = useState({});
  const [wsStatus, setWsStatus] = useState('disconnected'); // disconnected | connecting | connected | reconnecting | restored | error
  const [notification, setNotification] = useState(null);

  const loadedForUserRef = useRef(null);
  const activeConvRef = useRef(null);
  const typingTimersRef = useRef({});
  const ackTimersRef = useRef({});
  const notifTimerRef = useRef(null);
  const statusTimerRef = useRef(null);

  activeConvRef.current = activeConversationId;

  const refreshUnreadCount = useCallback(async () => {
    if (!isAuthenticated) return;
    try {
      const data = await conversationService.getUnreadCount();
      setUnreadCount(Number(data?.totalUnread || 0));
    } catch {
      // Non-fatal
    }
  }, [isAuthenticated]);

  const refreshConversations = useCallback(async () => {
    if (!isAuthenticated) return [];
    try {
      const list = await conversationService.list();
      const sorted = sortConversations(list || []);
      setConversations(sorted);
      setConversationsLoaded(true);
      const total = sorted.reduce((sum, c) => sum + Number(c.unreadCount || 0), 0);
      setUnreadCount(total);
      return sorted;
    } catch {
      setConversationsLoaded(true);
      return [];
    }
  }, [isAuthenticated]);

  const upsertConversation = useCallback((summary) => {
    if (!summary?.id) return;
    setConversations((prev) => {
      const exists = prev.some((c) => c.id === summary.id);
      const next = exists
        ? prev.map((c) => (c.id === summary.id ? { ...c, ...summary } : c))
        : [summary, ...prev];
      const sorted = sortConversations(next);
      setUnreadCount(sorted.reduce((sum, c) => sum + Number(c.unreadCount || 0), 0));
      return sorted;
    });
  }, []);

  const showNotification = useCallback((payload) => {
    setNotification(payload);
    clearTimeout(notifTimerRef.current);
    notifTimerRef.current = setTimeout(() => setNotification(null), 4500);
  }, []);

  const dismissNotification = useCallback(() => {
    clearTimeout(notifTimerRef.current);
    setNotification(null);
  }, []);

  const syncMissedMessages = useCallback(async (conversationId) => {
    if (!conversationId) return;
    try {
      const lastSeq = metaByConv[conversationId]?.newestSequence;
      const res = await messagingService.getHistory(conversationId, {
        afterSequence: lastSeq || undefined,
        limit: 50,
      });
      if (res?.items?.length) {
        setMessagesByConv((prev) => ({
          ...prev,
          [conversationId]: mergeMessages(prev[conversationId] || [], res.items),
        }));
        setMetaByConv((prev) => ({
          ...prev,
          [conversationId]: {
            ...(prev[conversationId] || {}),
            newestSequence: res.newestSequence ?? prev[conversationId]?.newestSequence,
            peerLastReadSequence: res.peerLastReadSequence ?? prev[conversationId]?.peerLastReadSequence ?? 0,
            peerLastDeliveredSequence: res.peerLastDeliveredSequence ?? prev[conversationId]?.peerLastDeliveredSequence ?? 0,
          },
        }));
      }
    } catch {
      // Non-fatal
    }
  }, [metaByConv]);

  // STOMP event handlers
  useEffect(() => {
    if (!isAuthenticated) {
      websocketService.disconnect();
      loadedForUserRef.current = null;
      setConversations([]);
      setConversationsLoaded(false);
      setUnreadCount(0);
      setActiveConversationId(null);
      setMessagesByConv({});
      setMetaByConv({});
      setTypingByConv({});
      setDraftsByConv({});
      setNotification(null);
      setWsStatus('disconnected');
      Object.values(typingTimersRef.current).forEach(clearTimeout);
      Object.values(ackTimersRef.current).forEach(clearTimeout);
      typingTimersRef.current = {};
      ackTimersRef.current = {};
      return undefined;
    }

    const handlers = {
      '/user/queue/messages': (msg) => {
        if (!msg?.conversationId) return;
        const cid = msg.conversationId;
        if (ackTimersRef.current[msg.clientMessageId]) {
          clearTimeout(ackTimersRef.current[msg.clientMessageId]);
          delete ackTimersRef.current[msg.clientMessageId];
        }
        setMessagesByConv((prev) => ({
          ...prev,
          [cid]: mergeMessages(prev[cid] || [], [{ ...msg, _isNew: true }]),
        }));
        setMetaByConv((prev) => ({
          ...prev,
          [cid]: {
            ...(prev[cid] || {}),
            newestSequence: Math.max(prev[cid]?.newestSequence || 0, msg.messageSequence || 0),
          },
        }));

        // Clear typing indicator immediately when a real message arrives
        if (!msg.ownMessage) {
          setTypingByConv((prev) => ({ ...prev, [cid]: false }));
          // Acknowledge delivery once received by this authenticated tab
          websocketService.publish('/app/chat.delivered', {
            conversationId: cid,
            messageSequence: msg.messageSequence,
          });
          // Mark read ONLY when user is actively viewing this conversation in a visible tab
          const isActivelyViewing =
            activeConvRef.current === cid && document.visibilityState === 'visible';
          if (isActivelyViewing) {
            websocketService.publish('/app/chat.read', {
              conversationId: cid,
              messageSequence: msg.messageSequence,
            });
          }
        }
      },

      '/user/queue/message-ack': (ack) => {
        if (!ack?.conversationId) return;
        if (ackTimersRef.current[ack.clientMessageId]) {
          clearTimeout(ackTimersRef.current[ack.clientMessageId]);
          delete ackTimersRef.current[ack.clientMessageId];
        }
        setMessagesByConv((prev) => ({
          ...prev,
          [ack.conversationId]: mergeMessages(prev[ack.conversationId] || [], [ack]),
        }));
      },

      '/user/queue/receipts': (receipt) => {
        if (!receipt?.conversationId) return;
        const cid = receipt.conversationId;
        const isPeerReceipt = receipt.userId !== user?.id;
        if (isPeerReceipt) {
          const pDeliv = receipt.lastDeliveredMessageSequence || 0;
          const pRead = receipt.lastReadMessageSequence || 0;
          setMetaByConv((prev) => ({
            ...prev,
            [cid]: {
              ...(prev[cid] || {}),
              peerLastDeliveredSequence: Math.max(prev[cid]?.peerLastDeliveredSequence || 0, pDeliv),
              peerLastReadSequence: Math.max(prev[cid]?.peerLastReadSequence || 0, pRead),
            },
          }));
          setMessagesByConv((prev) => {
            const list = prev[cid];
            if (!list) return prev;
            return {
              ...prev,
              [cid]: list.map((m) => {
                if (!m.ownMessage || !m.messageSequence) return m;
                let nextSt = m.status;
                if (pRead >= m.messageSequence) nextSt = pickHigherStatus(nextSt, 'READ');
                else if (pDeliv >= m.messageSequence) nextSt = pickHigherStatus(nextSt, 'DELIVERED');
                return nextSt === m.status ? m : { ...m, status: nextSt };
              }),
            };
          });
        } else {
          // Own read receipt synced from another tab — clear unread badge locally
          setConversations((prev) => {
            const next = prev.map((c) => (c.id === cid ? { ...c, unreadCount: 0 } : c));
            setUnreadCount(next.reduce((sum, c) => sum + Number(c.unreadCount || 0), 0));
            return next;
          });
        }
      },

      '/user/queue/typing': (ev) => {
        if (!ev?.conversationId || ev.userId === user?.id) return;
        const cid = ev.conversationId;
        clearTimeout(typingTimersRef.current[cid]);
        setTypingByConv((prev) => ({ ...prev, [cid]: Boolean(ev.typing) }));
        if (ev.typing) {
          typingTimersRef.current[cid] = setTimeout(() => {
            setTypingByConv((prev) => ({ ...prev, [cid]: false }));
          }, 5000);
        }
      },

      '/user/queue/presence': (ev) => {
        if (!ev?.userId) return;
        setConversations((prev) =>
          prev.map((c) =>
            c.peer?.userId === ev.userId
              ? { ...c, peer: { ...c.peer, online: Boolean(ev.online) } }
              : c
          )
        );
      },

      '/user/queue/conversations': (summary) => {
        upsertConversation(summary);
      },

      '/user/queue/notifications': (notif) => {
        if (!notif?.conversationId || notif.senderId === user?.id) return;
        const isCurrentlyViewing =
          activeConvRef.current === notif.conversationId && document.visibilityState === 'visible';
        if (!isCurrentlyViewing) {
          showNotification(notif);
        }
      },

      '/user/queue/errors': (err) => {
        if (err?.clientMessageId && err?.conversationId) {
          if (ackTimersRef.current[err.clientMessageId]) {
            clearTimeout(ackTimersRef.current[err.clientMessageId]);
            delete ackTimersRef.current[err.clientMessageId];
          }
          setMessagesByConv((prev) => ({
            ...prev,
            [err.conversationId]: (prev[err.conversationId] || []).map((m) =>
              m.clientMessageId === err.clientMessageId
                ? { ...m, status: 'FAILED', errorMessage: err.message }
                : m
            ),
          }));
        }
      },
    };

    websocketService.configure({
      handlers,
      onStatusChange: (status) => {
        setWsStatus(status);
        if (status === 'restored') {
          refreshConversations();
          if (activeConvRef.current) {
            syncMissedMessages(activeConvRef.current);
          }
          clearTimeout(statusTimerRef.current);
          statusTimerRef.current = setTimeout(() => setWsStatus('connected'), 2600);
        }
      },
    });

    const uid = user?.id || 'authenticated';
    if (loadedForUserRef.current !== uid) {
      loadedForUserRef.current = uid;
      refreshConversations();
      websocketService.connect();
    }

    return undefined;
  }, [isAuthenticated, user?.id, refreshConversations, upsertConversation, showNotification, syncMissedMessages]);

  // Clean up timers on unmount
  useEffect(() => () => {
    clearTimeout(notifTimerRef.current);
    clearTimeout(statusTimerRef.current);
    Object.values(typingTimersRef.current).forEach(clearTimeout);
    Object.values(ackTimersRef.current).forEach(clearTimeout);
  }, []);

  const loadHistory = useCallback(async (conversationId, { beforeSequence = null } = {}) => {
    if (!conversationId) return null;
    try {
      const res = await messagingService.getHistory(conversationId, { beforeSequence, limit: 30 });
      setMessagesByConv((prev) => ({
        ...prev,
        [conversationId]: mergeMessages(prev[conversationId] || [], res?.items || []),
      }));
      setMetaByConv((prev) => {
        const cur = prev[conversationId] || {};
        return {
          ...prev,
          [conversationId]: {
            hasMoreBefore: res?.hasMoreBefore ?? cur.hasMoreBefore ?? false,
            oldestSequence: res?.oldestSequence ?? cur.oldestSequence,
            newestSequence: Math.max(cur.newestSequence || 0, res?.newestSequence || 0),
            myLastReadSequence: res?.myLastReadSequence ?? cur.myLastReadSequence ?? 0,
            peerLastReadSequence: Math.max(cur.peerLastReadSequence || 0, res?.peerLastReadSequence || 0),
            peerLastDeliveredSequence: Math.max(cur.peerLastDeliveredSequence || 0, res?.peerLastDeliveredSequence || 0),
            loaded: true,
          },
        };
      });
      return res;
    } catch {
      return null;
    }
  }, []);

  const markConversationRead = useCallback(async (conversationId, sequence) => {
    if (!conversationId || !sequence || sequence < 1) return;
    if (document.visibilityState !== 'visible') return;
    const sent = websocketService.publish('/app/chat.read', {
      conversationId,
      messageSequence: sequence,
    });
    if (!sent) {
      messagingService.markRead(conversationId, sequence).catch(() => {});
    }
    setConversations((prev) => {
      const next = prev.map((c) => (c.id === conversationId ? { ...c, unreadCount: 0 } : c));
      setUnreadCount(next.reduce((sum, c) => sum + Number(c.unreadCount || 0), 0));
      return next;
    });
  }, []);

  const sendMessage = useCallback(async (conversationId, rawContent, existingClientMessageId = null) => {
    const content = String(rawContent || '').replace(/\r\n/g, '\n').trim();
    if (!conversationId || !content) return;
    const clientMessageId = existingClientMessageId || generateClientMessageId();

    const optimistic = {
      id: null,
      conversationId,
      senderId: user?.id,
      senderName: user?.fullName || 'You',
      clientMessageId,
      messageSequence: null,
      messageType: 'TEXT',
      content,
      status: 'SENDING',
      ownMessage: true,
      createdAt: new Date().toISOString(),
      _isNew: true,
    };

    setMessagesByConv((prev) => ({
      ...prev,
      [conversationId]: mergeMessages(prev[conversationId] || [], [optimistic]),
    }));

    // Try STOMP first; fall back seamlessly to REST (same idempotency key!)
    const sentViaWs = websocketService.publish('/app/chat.send', {
      conversationId,
      clientMessageId,
      content,
    });

    if (sentViaWs) {
      clearTimeout(ackTimersRef.current[clientMessageId]);
      ackTimersRef.current[clientMessageId] = setTimeout(() => {
        setMessagesByConv((prev) => ({
          ...prev,
          [conversationId]: (prev[conversationId] || []).map((m) =>
            m.clientMessageId === clientMessageId && m.status === 'SENDING'
              ? { ...m, status: 'FAILED', errorMessage: 'Delivery timed out. Retry?' }
              : m
          ),
        }));
      }, 10000);
      return;
    }

    try {
      const persisted = await messagingService.sendMessageRest(conversationId, {
        clientMessageId,
        content,
      });
      setMessagesByConv((prev) => ({
        ...prev,
        [conversationId]: mergeMessages(prev[conversationId] || [], [persisted]),
      }));
      refreshConversations();
    } catch (err) {
      setMessagesByConv((prev) => ({
        ...prev,
        [conversationId]: (prev[conversationId] || []).map((m) =>
          m.clientMessageId === clientMessageId
            ? { ...m, status: 'FAILED', errorMessage: err?.message || 'Unable to send message.' }
            : m
        ),
      }));
    }
  }, [user?.id, user?.fullName, refreshConversations]);

  const retryMessage = useCallback((conversationId, msg) => {
    if (!msg?.clientMessageId || !msg?.content) return;
    sendMessage(conversationId, msg.content, msg.clientMessageId);
  }, [sendMessage]);

  const setDraft = useCallback((conversationId, text) => {
    if (!conversationId) return;
    setDraftsByConv((prev) => ({ ...prev, [conversationId]: text }));
  }, []);

  const sendTyping = useCallback((conversationId, isTyping) => {
    if (!conversationId) return;
    websocketService.publish(isTyping ? '/app/chat.typing' : '/app/chat.stop-typing', {
      conversationId,
    });
  }, []);

  const value = useMemo(() => ({
    conversations,
    conversationsLoaded,
    unreadCount,
    activeConversationId,
    setActiveConversationId,
    messagesByConv,
    metaByConv,
    typingByConv,
    draftsByConv,
    setDraft,
    wsStatus,
    notification,
    dismissNotification,
    refreshConversations,
    refreshUnreadCount,
    upsertConversation,
    loadHistory,
    markConversationRead,
    sendMessage,
    retryMessage,
    sendTyping,
    retryConnection: () => websocketService.retryNow(),
  }), [
    conversations,
    conversationsLoaded,
    unreadCount,
    activeConversationId,
    messagesByConv,
    metaByConv,
    typingByConv,
    draftsByConv,
    setDraft,
    wsStatus,
    notification,
    dismissNotification,
    refreshConversations,
    refreshUnreadCount,
    upsertConversation,
    loadHistory,
    markConversationRead,
    sendMessage,
    retryMessage,
    sendTyping,
  ]);

  return (
    <MessagingContext.Provider value={value}>
      {children}
    </MessagingContext.Provider>
  );
}

export function useMessaging() {
  const ctx = useContext(MessagingContext);
  if (!ctx) {
    throw new Error('useMessaging must be used inside MessagingProvider');
  }
  return ctx;
}
