import { useEffect } from 'react';
import { websocketService } from '../../messaging/services/websocketService';

/**
 * Subscribes to /user/queue/notification-updates on the EXISTING single shared
 * STOMP WebSocket connection (no duplicate connections, StrictMode-safe cleanup).
 */
export function useNotificationSocket({ enabled, onEvent, onReconnect }) {
  useEffect(() => {
    if (!enabled) return undefined;
    const unsubEvent = websocketService.addListener('/user/queue/notification-updates', (payload) => {
      onEvent?.(payload);
    });
    const unsubStatus = websocketService.addStatusListener((status) => {
      if (status === 'restored') {
        onReconnect?.();
      }
    });
    return () => {
      unsubEvent();
      unsubStatus();
    };
  }, [enabled, onEvent, onReconnect]);
}
