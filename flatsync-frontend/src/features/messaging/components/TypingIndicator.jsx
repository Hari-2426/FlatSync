import { motion } from 'framer-motion';

export function TypingIndicator({ name }) {
  return (
    <motion.div
      className="msg-typing"
      role="status"
      aria-live="polite"
      aria-label={`${name || 'Participant'} is typing`}
      initial={{ opacity: 0, y: 4 }}
      animate={{ opacity: 1, y: 0 }}
      exit={{ opacity: 0, y: 4 }}
      transition={{ duration: 0.16 }}
    >
      <span className="msg-typing__dots" aria-hidden="true">
        <span />
        <span />
        <span />
      </span>
      <span className="msg-typing__text">Typing…</span>
    </motion.div>
  );
}
