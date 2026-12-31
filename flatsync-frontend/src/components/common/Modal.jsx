import { useEffect, useRef } from 'react';
import { X } from 'lucide-react';
import { useScrollLock } from '../../hooks/useScrollLock';
import './Modal.css';

export function Modal({ isOpen, title, subtitle, onClose, maxWidth = 680, children }) {
  const cardRef = useRef(null);

  useScrollLock(isOpen);

  useEffect(() => {
    if (!isOpen) return undefined;

    const previouslyFocused = document.activeElement;

    const handleKeyDown = (event) => {
      if (event.key === 'Escape') {
        onClose();
      }
    };

    document.addEventListener('keydown', handleKeyDown);
    cardRef.current?.focus();

    return () => {
      document.removeEventListener('keydown', handleKeyDown);
      if (previouslyFocused instanceof HTMLElement) {
        previouslyFocused.focus();
      }
    };
  }, [isOpen, onClose]);

  if (!isOpen) return null;

  return (
    <div
      className="fs-modal__backdrop"
      role="dialog"
      aria-modal="true"
      aria-labelledby="fs-modal-title"
      onClick={(event) => {
        if (event.target === event.currentTarget) onClose();
      }}
    >
      <div
        ref={cardRef}
        className="fs-modal__card"
        style={{ maxWidth: `${maxWidth}px` }}
        tabIndex={-1}
      >
        <div className="fs-modal__header">
          <div>
            <h2 id="fs-modal-title" className="fs-modal__title">
              {title}
            </h2>
            {subtitle && <p className="fs-modal__subtitle">{subtitle}</p>}
          </div>
          <button
            type="button"
            className="fs-modal__close"
            onClick={onClose}
            aria-label="Close dialog"
          >
            <X size={20} strokeWidth={1.8} />
          </button>
        </div>

        <div className="fs-modal__body">{children}</div>
      </div>
    </div>
  );
}
