import { forwardRef } from 'react';
import { motion } from 'framer-motion';
import { iconButtonTapMotion } from '../../animations/interactionVariants';
import './ui.css';

export const IconButton = forwardRef(function IconButton(
  { label, active = false, className = '', children, ...rest },
  ref
) {
  return (
    <motion.button
      ref={ref}
      type="button"
      aria-label={label}
      className={`fs-icon-btn ${active ? 'is-active' : ''} ${className}`.trim()}
      {...iconButtonTapMotion}
      {...rest}
    >
      {children}
    </motion.button>
  );
});
