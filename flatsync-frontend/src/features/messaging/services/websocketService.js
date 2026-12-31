import { Client } from '@stomp/stompjs';
import { getAccessToken, getApiBaseUrl, restoreServerSession } from '../../../services/apiClient';

const SUBSCRIPTIONS = [
  '/user/queue/messages',
  '/user/queue/message-ack',
  '/user/queue/receipts',
  '/user/queue/typing',
  '/user/queue/presence',
  '/user/queue/conversations',
  '/user/queue/notifications',
  '/user/queue/notification-updates',
  '/user/queue/task-updates',
  '/user/queue/expense-updates',
  '/user/queue/errors',
];

function buildBrokerUrl() {
  const apiBase = getApiBaseUrl().replace(/\/api\/v1\/?$/, '');
  const wsBase = apiBase.replace(/^http/, 'ws');
  return `${wsBase}/ws`;
}

/**
 * Single shared authenticated STOMP WebSocket client per browser tab.
 * - Uses native WebSocket transport (no SockJS, no token in URL query params)
 * - Sends in-memory Bearer JWT on STOMP CONNECT
 * - Reuses restoreServerSession() on reconnect if token is missing/expired
 * - Exponential backoff with jitter (1s -> 2s -> 4s ... capped at 30s)
 */
class FlatSyncWebSocketService {
  constructor() {
    this.client = null;
    this.connected = false;
    this.active = false;
    this.reconnectAttempts = 0;
    this.reconnectTimer = null;
    this.subscriptions = [];
    this.handlers = {};
    this.listeners = new Map();
    this.statusListeners = new Set();
    this.onStatusChange = null;
  }

  configure({ handlers, onStatusChange }) {
    this.handlers = handlers || {};
    this.onStatusChange = onStatusChange || null;
  }

  addListener(destination, callback) {
    if (!this.listeners.has(destination)) {
      this.listeners.set(destination, new Set());
    }
    const set = this.listeners.get(destination);
    set.add(callback);
    return () => {
      set.delete(callback);
    };
  }

  addStatusListener(callback) {
    this.statusListeners.add(callback);
    return () => {
      this.statusListeners.delete(callback);
    };
  }

  emitStatus(status) {
    this.onStatusChange?.(status);
    this.statusListeners.forEach((cb) => {
      try { cb(status); } catch {}
    });
  }

  async connect() {
    if (this.active && this.client?.active) return;
    this.active = true;
    clearTimeout(this.reconnectTimer);

    let token = getAccessToken();
    if (!token) {
      const restored = await restoreServerSession();
      if (restored?.status === 'authenticated') {
        token = getAccessToken();
      }
    }
    if (!this.active || !token) {
      if (this.active) this.scheduleReconnect();
      return;
    }

    this.emitStatus(this.reconnectAttempts > 0 ? 'reconnecting' : 'connecting');

    const client = new Client({
      brokerURL: buildBrokerUrl(),
      connectHeaders: {
        Authorization: `Bearer ${token}`,
      },
      heartbeatIncoming: 15000,
      heartbeatOutgoing: 15000,
      reconnectDelay: 0, // Managed manually for jitter + token refresh
      beforeConnect: async () => {
        const fresh = getAccessToken();
        if (fresh) {
          client.connectHeaders = { Authorization: `Bearer ${fresh}` };
        }
      },
      onConnect: () => {
        if (!this.active || this.client !== client) return;
        const wasReconnect = this.reconnectAttempts > 0;
        this.connected = true;
        this.reconnectAttempts = 0;
        this.subscribeAll(client);
        this.emitStatus(wasReconnect ? 'restored' : 'connected');
      },
      onStompError: (frame) => {
        if (!this.active || this.client !== client) return;
        const msg = frame?.headers?.message || '';
        this.connected = false;
        this.emitStatus('error');
        if (/TOKEN|UNAUTH/i.test(msg)) {
          this.refreshAndReconnect();
        } else {
          this.scheduleReconnect();
        }
      },
      onWebSocketClose: () => {
        if (!this.active || this.client !== client) return;
        this.connected = false;
        this.clearSubscriptions({ transmitUnsubscribe: false });
        this.emitStatus('reconnecting');
        this.scheduleReconnect();
      },
      onWebSocketError: () => {
        if (!this.active || this.client !== client) return;
        this.connected = false;
      },
    });

    this.client = client;
    client.activate();
  }

  isSocketOpen(client = this.client) {
    const ws = client?.webSocket;
    return Boolean(ws && ws.readyState === WebSocket.OPEN);
  }

  subscribeAll(client) {
    this.clearSubscriptions();
    if (!this.isSocketOpen(client)) return;
    SUBSCRIPTIONS.forEach((dest) => {
      const sub = client.subscribe(dest, (frame) => {
        if (!frame?.body) return;
        try {
          const payload = JSON.parse(frame.body);
          this.handlers[dest]?.(payload);
          const extra = this.listeners.get(dest);
          if (extra) {
            extra.forEach((cb) => {
              try { cb(payload); } catch {}
            });
          }
        } catch {
          // Ignore malformed JSON frames safely
        }
      });
      this.subscriptions.push(sub);
    });
  }

  clearSubscriptions({ transmitUnsubscribe = true } = {}) {
    const canUnsubscribe = transmitUnsubscribe
      && this.connected
      && Boolean(this.client?.connected)
      && this.isSocketOpen(this.client);
    this.subscriptions.forEach((s) => {
      if (canUnsubscribe) {
        try { s.unsubscribe(); } catch {}
      }
    });
    this.subscriptions = [];
  }

  async refreshAndReconnect() {
    if (!this.active) return;
    await restoreServerSession();
    this.forceDisconnectClient();
    this.scheduleReconnect(600);
  }

  scheduleReconnect(overrideDelayMs = null) {
    clearTimeout(this.reconnectTimer);
    if (!this.active) return;
    const base = Math.min(30000, 1000 * Math.pow(2, this.reconnectAttempts));
    const jitter = Math.floor(Math.random() * 600);
    const delay = overrideDelayMs ?? base + jitter;
    this.reconnectAttempts = Math.min(this.reconnectAttempts + 1, 6);
    this.reconnectTimer = setTimeout(() => {
      this.forceDisconnectClient();
      if (this.active) this.connect();
    }, delay);
  }

  forceDisconnectClient() {
    const old = this.client;
    const open = this.isSocketOpen(old);
    this.clearSubscriptions({ transmitUnsubscribe: open });
    this.connected = false;
    this.client = null;
    if (old) {
      try {
        // Force immediate close when socket is already closing/closed/connecting
        // so STOMP does not attempt to transmit DISCONNECT on a non-OPEN socket.
        old.deactivate({ force: !open });
      } catch {}
    }
  }

  disconnect() {
    this.active = false;
    this.reconnectAttempts = 0;
    clearTimeout(this.reconnectTimer);
    this.forceDisconnectClient();
    this.emitStatus('disconnected');
  }

  retryNow() {
    this.reconnectAttempts = 0;
    clearTimeout(this.reconnectTimer);
    this.forceDisconnectClient();
    if (this.active) this.connect();
  }

  publish(destination, body) {
    if (!this.client || !this.connected || !this.client.connected || !this.isSocketOpen(this.client)) {
      return false;
    }
    try {
      this.client.publish({
        destination,
        body: JSON.stringify(body),
      });
      return true;
    } catch {
      return false;
    }
  }

  isConnected() {
    return this.connected && Boolean(this.client?.connected) && this.isSocketOpen(this.client);
  }
}

export const websocketService = new FlatSyncWebSocketService();
