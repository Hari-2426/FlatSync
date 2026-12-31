import { Home } from 'lucide-react';
import { motion } from 'framer-motion';
import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';
import { formatConversationTime, formatUnreadBadge } from '../utils/messageUtils';
import { MessageReceipt } from './MessageReceipt';
import { OnlineIndicator } from './OnlineIndicator';

export function ConversationItem({
  conversation,
  selected = false,
  currentUserId,
  typing = false,
  onSelect,
}) {
  const peer = conversation.peer || {};
  const unread = Number(conversation.unreadCount || 0);
  const isEnquiry = conversation.conversationType === 'PROPERTY_ENQUIRY';
  const lastMine = conversation.lastMessageSenderId && conversation.lastMessageSenderId === currentUserId;
  const preview = typing
    ? 'Typing…'
    : conversation.lastMessagePreview
    ? `${lastMine ? 'You: ' : ''}${conversation.lastMessagePreview}`
    : isEnquiry
    ? 'Property enquiry started'
    : 'Start a conversation';

  return (
    <motion.button
      layout
      type="button"
      className={`msg-conv-item ${selected ? 'is-selected' : ''} ${unread > 0 ? 'is-unread' : ''}`}
      onClick={() => onSelect?.(conversation.id)}
      transition={{ duration: 0.2, ease: [0.22, 1, 0.36, 1] }}
    >
      <div className="msg-conv-item__avatar">
        <FlatmateAvatar src={peer.avatarUrl} name={peer.displayName} size={46} />
        {!conversation.blocked && (
          <span className="msg-conv-item__dot-wrap">
            <OnlineIndicator online={peer.online} size={10} />
          </span>
        )}
      </div>

      <div className="msg-conv-item__body">
        <div className="msg-conv-item__top">
          <span className="msg-conv-item__name">{peer.displayName || 'FlatSync Member'}</span>
          <span className="msg-conv-item__time">
            {formatConversationTime(conversation.lastMessageAt || conversation.updatedAt)}
          </span>
        </div>

        {isEnquiry && conversation.property?.title && (
          <div className="msg-conv-item__prop">
            <Home size={11.5} strokeWidth={2} aria-hidden="true" />
            <span>
              {conversation.property.title}
              {conversation.property.locality ? ` · ${conversation.property.locality}` : ''}
            </span>
          </div>
        )}

        <div className="msg-conv-item__bottom">
          <span className={`msg-conv-item__preview ${typing ? 'is-typing' : ''}`}>
            {lastMine && !typing && conversation.lastMessageStatus && (
              <MessageReceipt status={conversation.lastMessageStatus} />
            )}
            <span className="msg-conv-item__preview-text">{preview}</span>
          </span>
          {unread > 0 && (
            <span className="msg-unread-badge" aria-label={`${unread} unread messages`}>
              {formatUnreadBadge(unread)}
            </span>
          )}
        </div>
      </div>
    </motion.button>
  );
}
