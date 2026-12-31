import { useEffect } from 'react';

let activeLockCount = 0;
let lockedScrollY = 0;
let previousStyles = null;

/**
 * Bulletproof ref-counted scroll lock for modals/dialogs.
 * Uses the classic position:fixed body lock + saved scrollY restore so that
 * wheel, trackpad, touch, keyboard, and programmatic scrolls cannot move the
 * background page behind an open modal, while keeping inner modal scrolling smooth.
 */
export function useScrollLock(isLocked) {
  useEffect(() => {
    if (!isLocked || typeof window === 'undefined') return undefined;

    const html = document.documentElement;
    const body = document.body;

    if (activeLockCount === 0) {
      lockedScrollY = window.scrollY || window.pageYOffset || 0;
      const scrollbarWidth = window.innerWidth - html.clientWidth;

      previousStyles = {
        htmlOverflow: html.style.overflow,
        htmlScrollBehavior: html.style.scrollBehavior,
        bodyOverflow: body.style.overflow,
        bodyPosition: body.style.position,
        bodyTop: body.style.top,
        bodyLeft: body.style.left,
        bodyRight: body.style.right,
        bodyWidth: body.style.width,
        bodyPaddingRight: body.style.paddingRight,
      };

      html.classList.add('modal-open');
      body.classList.add('modal-open');

      html.style.overflow = 'hidden';
      html.style.scrollBehavior = 'auto';

      body.style.overflow = 'hidden';
      body.style.position = 'fixed';
      body.style.top = `-${lockedScrollY}px`;
      body.style.left = '0';
      body.style.right = '0';
      body.style.width = '100%';

      if (scrollbarWidth > 0) {
        body.style.paddingRight = `${scrollbarWidth}px`;
      }
    }

    activeLockCount += 1;

    return () => {
      activeLockCount = Math.max(0, activeLockCount - 1);
      if (activeLockCount === 0 && previousStyles) {
        html.classList.remove('modal-open');
        body.classList.remove('modal-open');

        const saved = previousStyles;
        previousStyles = null;

        html.style.overflow = saved.htmlOverflow;
        html.style.scrollBehavior = 'auto';

        body.style.overflow = saved.bodyOverflow;
        body.style.position = saved.bodyPosition;
        body.style.top = saved.bodyTop;
        body.style.left = saved.bodyLeft;
        body.style.right = saved.bodyRight;
        body.style.width = saved.bodyWidth;
        body.style.paddingRight = saved.bodyPaddingRight;

        window.scrollTo(0, lockedScrollY);

        // Restore smooth scroll preference on the next frame so jump is instant
        requestAnimationFrame(() => {
          if (activeLockCount === 0) {
            html.style.scrollBehavior = saved.htmlScrollBehavior;
          }
        });
      }
    };
  }, [isLocked]);
}
