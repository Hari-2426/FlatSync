import { motion } from 'framer-motion';
import { buttonTapMotion } from '../../animations/interactionVariants';
import './ui.css';

export function Button({
  variant = 'primary',
  size = 'md',
  type = 'button',
  className = '',
  disabled = false,
  children,
  ...rest
}) {
  const sizeClass = size === 'sm' ? 'fs-ui-btn--sm' : size === 'lg' ? 'fs-ui-btn--lg' : '';
  return (
    <motion.button
      type={type}
      disabled={disabled}
      className={`fs-ui-btn fs-ui-btn--${variant} ${sizeClass} ${className}`.trim()}
      {...(disabled ? {} : buttonTapMotion)}
      {...rest}
    >
      {children}
    </motion.button>
  );
}
