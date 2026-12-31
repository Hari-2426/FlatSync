import { useEffect, useRef } from 'react';
import { Send } from 'lucide-react';
import { MAX_MESSAGE_LENGTH } from '../utils/messageUtils';

export function MessageComposer({
  value = '',
  onChange,
  onSend,
  onTyping,
  disabled = false,
  disabledMessage = '',
  placeholder = 'Type a message...',
}) {
  const textareaRef = useRef(null);
  const stopTimerRef = useRef(null);
  const isTypingRef = useRef(false);

  // Auto-expand textarea height up to 140px
  useEffect(() => {
    const el = textareaRef.current;
    if (!el) return;
    el.style.height = 'auto';
    el.style.height = `${Math.min(el.scrollHeight, 140)}px`;
  }, [value]);

  useEffect(() => () => {
    clearTimeout(stopTimerRef.current);
    if (isTypingRef.current) {
      isTypingRef.current = false;
      onTyping?.(false);
    }
  }, [onTyping]);

  const stopTypingNow = () => {
    clearTimeout(stopTimerRef.current);
    if (isTypingRef.current) {
      isTypingRef.current = false;
      onTyping?.(false);
    }
  };

  const handleChange = (e) => {
    const next = e.target.value;
    if (next.length > MAX_MESSAGE_LENGTH) return;
    onChange?.(next);

    if (!disabled) {
      if (next.trim()) {
        if (!isTypingRef.current) {
          isTypingRef.current = true;
          onTyping?.(true);
        }
        clearTimeout(stopTimerRef.current);
        stopTimerRef.current = setTimeout(stopTypingNow, 2000);
      } else {
        stopTypingNow();
      }
    }
  };

  const triggerSend = () => {
    const trimmed = value.trim();
    if (disabled || !trimmed) return;
    stopTypingNow();
    onSend?.(trimmed);
  };

  const handleKeyDown = (e) => {
    if (e.nativeEvent?.isComposing) return;
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      triggerSend();
    }
  };

  if (disabled) {
    return (
      <div className="msg-composer msg-composer--disabled" role="status">
        <p className="msg-composer__notice">{disabledMessage || 'Messaging is currently unavailable.'}</p>
      </div>
    );
  }

  const canSubmit = Boolean(value.trim());

  return (
    <div className="msg-composer">
      <div className="msg-composer__box">
        <textarea
          ref={textareaRef}
          rows={1}
          maxLength={MAX_MESSAGE_LENGTH}
          className="msg-composer__input"
          placeholder={placeholder}
          aria-label="Message input"
          value={value}
          onChange={handleChange}
          onKeyDown={handleKeyDown}
          onBlur={stopTypingNow}
        />
        <button
          type="button"
          className={`msg-send-btn ${canSubmit ? 'is-ready' : ''}`}
          disabled={!canSubmit}
          aria-label="Send message"
          onClick={triggerSend}
        >
          <Send size={17} strokeWidth={2.1} />
        </button>
      </div>
      {value.length > MAX_MESSAGE_LENGTH - 300 && (
        <span className="msg-composer__count">
          {value.length} / {MAX_MESSAGE_LENGTH}
        </span>
      )}
    </div>
  );
}
