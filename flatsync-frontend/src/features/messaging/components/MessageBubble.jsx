import { motion } from 'framer-motion';
import { formatMessageTime } from '../utils/messageUtils';
import { MessageReceipt } from './MessageReceipt';

export function MessageBubble({
  message,
  grouped = false,
  onRetry,
}) {
  const own = Boolean(message.ownMessage);
  const animateNew = Boolean(message._isNew);

  return (
    <motion.div
      className={`msg-row ${own ? 'is-own' : 'is-peer'} ${grouped ? 'is-grouped' : ''}`}
      initial={animateNew ? { opacity: 0, y: own ? 7 : 0, x: own ? 0 : -8, scale: own ? 0.98 : 1 } : false}
      animate={{ opacity: 1, y: 0, x: 0, scale: 1 }}
      transition={{ duration: 0.2, ease: [0.22, 1, 0.36, 1] }}
    >
      <div className={`msg-bubble ${own ? 'is-own' : 'is-peer'} ${message.status === 'FAILED' ? 'is-failed' : ''}`}>
        <p className="msg-bubble__text">{message.content}</p>
        <div className="msg-bubble__meta">
          <span className="msg-bubble__time">{formatMessageTime(message.createdAt)}</span>
          {own && (
            <MessageReceipt
              status={message.status}
              onRetry={message.status === 'FAILED' ? () => onRetry?.(message) : undefined}
            />
          )}
        </div>
      </div>
      {message.status === 'FAILED' && message.errorMessage && (
        <span className="msg-bubble__err">{message.errorMessage}</span>
      )}
    </motion.div>
  );
}
