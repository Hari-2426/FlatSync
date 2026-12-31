import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ArrowRight } from 'lucide-react';
import { motion } from 'framer-motion';
import { megaMenuItemVariants } from '../../animations/navigationVariants';
import { MOTION_EASE } from '../../animations/motionConfig';
import {
  AnimatedFlatmatesIcon,
  AnimatedListingsIcon,
  AnimatedListPlusIcon,
  AnimatedMyFlatIcon,
  AnimatedSearchIcon,
  AnimatedTasksIcon,
  AnimatedWalletIcon,
} from '../icons/AnimatedIcons';

function renderItemIcon(iconKey, hovered) {
  switch (iconKey) {
    case 'search':
      return <AnimatedSearchIcon size={20} hovered={hovered} />;
    case 'flatmates':
      return <AnimatedFlatmatesIcon size={20} hovered={hovered} />;
    case 'list-plus':
      return <AnimatedListPlusIcon size={20} hovered={hovered} />;
    case 'listings':
      return <AnimatedListingsIcon size={20} hovered={hovered} />;
    case 'my-flat':
      return <AnimatedMyFlatIcon size={20} hovered={hovered} />;
    case 'wallet':
      return <AnimatedWalletIcon size={20} hovered={hovered} />;
    case 'tasks':
      return <AnimatedTasksIcon size={20} hovered={hovered} />;
    default:
      return null;
  }
}

export function MegaMenuItem({ item, isActive, onSelect, registerRef }) {
  const navigate = useNavigate();
  const [hovered, setHovered] = useState(false);

  const handleClick = () => {
    navigate(item.to);
    onSelect();
  };

  return (
    <motion.button
      ref={registerRef}
      type="button"
      role="menuitem"
      className={`fs-mega__item ${isActive ? 'is-active' : ''}`}
      variants={megaMenuItemVariants}
      onMouseEnter={() => setHovered(true)}
      onMouseLeave={() => setHovered(false)}
      onFocus={() => setHovered(true)}
      onBlur={() => setHovered(false)}
      onClick={handleClick}
    >
      <motion.span
        className="fs-mega__icon"
        animate={{ x: hovered ? 2 : 0 }}
        transition={{ duration: 0.2, ease: MOTION_EASE }}
      >
        {renderItemIcon(item.icon, hovered)}
      </motion.span>

      <span className="fs-mega__text">
        <motion.span
          className="fs-mega__title"
          animate={{ x: hovered ? 2 : 0 }}
          transition={{ duration: 0.2, ease: MOTION_EASE }}
        >
          {item.label}
        </motion.span>
        <span className="fs-mega__desc">{item.description}</span>
      </span>

      <motion.span
        className="fs-mega__arrow"
        animate={{
          opacity: hovered || isActive ? 1 : 0,
          x: hovered ? 0 : -6,
        }}
        transition={{ duration: 0.2, ease: MOTION_EASE }}
        aria-hidden="true"
      >
        <ArrowRight size={15} strokeWidth={2} />
      </motion.span>
    </motion.button>
  );
}
