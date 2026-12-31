import { useEffect, useRef, useState } from 'react';
import { ChevronLeft, ChevronRight, Home, Maximize2, X } from 'lucide-react';
import { AnimatePresence, motion } from 'framer-motion';
import { ListingAuthImage } from '../../listings/components/ListingAuthImage';
import { SavePropertyButton } from '../../saved/components/SavePropertyButton';

export function PropertyGallery({ listingId, images = [], title = 'Property' }) {
  const [activeIdx, setActiveIdx] = useState(0);
  const [lightboxOpen, setLightboxOpen] = useState(false);
  const touchStartXRef = useRef(null);

  const safeIdx = images.length > 0 ? Math.min(activeIdx, images.length - 1) : 0;
  const activeImg = images[safeIdx] || null;

  const step = (delta) => {
    if (images.length <= 1) return;
    setActiveIdx((prev) => (prev + delta + images.length) % images.length);
  };

  useEffect(() => {
    if (!lightboxOpen) return undefined;
    const onKey = (e) => {
      if (e.key === 'Escape') setLightboxOpen(false);
      else if (e.key === 'ArrowRight') step(1);
      else if (e.key === 'ArrowLeft') step(-1);
    };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  });

  const handleTouchStart = (e) => {
    touchStartXRef.current = e.touches[0]?.clientX ?? null;
  };
  const handleTouchEnd = (e) => {
    if (touchStartXRef.current === null) return;
    const delta = (e.changedTouches[0]?.clientX ?? touchStartXRef.current) - touchStartXRef.current;
    touchStartXRef.current = null;
    if (Math.abs(delta) > 40) step(delta < 0 ? 1 : -1);
  };

  if (images.length === 0) {
    return (
      <div className="pd-gallery-empty" aria-label="No photographs available">
        <Home size={34} strokeWidth={1.4} />
        <span>No photographs uploaded</span>
      </div>
    );
  }

  return (
    <div className="pd-gallery">
      <div
        className="pd-gallery__main"
        onTouchStart={handleTouchStart}
        onTouchEnd={handleTouchEnd}
      >
        <ListingAuthImage
          src={activeImg?.url}
          alt={`${title} photo ${safeIdx + 1}`}
          className="pd-gallery__img"
        />

        <span className="pd-gallery__count">
          {safeIdx + 1} / {images.length}
        </span>

        <SavePropertyButton listingId={listingId} className="pd-gallery__heart" />

        <button
          type="button"
          className="pd-gallery__expand"
          aria-label="Open full-screen viewer"
          onClick={() => setLightboxOpen(true)}
        >
          <Maximize2 size={15} />
        </button>

        {images.length > 1 && (
          <>
            <button
              type="button"
              className="pd-gallery__nav pd-gallery__nav--prev"
              aria-label="Previous photograph"
              onClick={() => step(-1)}
            >
              <ChevronLeft size={20} />
            </button>
            <button
              type="button"
              className="pd-gallery__nav pd-gallery__nav--next"
              aria-label="Next photograph"
              onClick={() => step(1)}
            >
              <ChevronRight size={20} />
            </button>
          </>
        )}
      </div>

      {images.length > 1 && (
        <div className="pd-gallery__thumbs" role="tablist" aria-label="Property thumbnails">
          {images.map((img, i) => (
            <button
              key={img.id || i}
              type="button"
              role="tab"
              aria-selected={i === safeIdx}
              className={`pd-gallery__thumb ${i === safeIdx ? 'is-active' : ''}`}
              onClick={() => setActiveIdx(i)}
            >
              <ListingAuthImage src={img.url} alt={`Thumbnail ${i + 1}`} />
            </button>
          ))}
        </div>
      )}

      {/* Fullscreen Lightbox */}
      <AnimatePresence>
        {lightboxOpen && (
          <motion.div
            className="pd-lightbox"
            role="dialog"
            aria-modal="true"
            aria-label="Photograph viewer"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            onClick={() => setLightboxOpen(false)}
          >
            <button
              type="button"
              className="pd-lightbox__close"
              aria-label="Close viewer"
              onClick={() => setLightboxOpen(false)}
            >
              <X size={24} />
            </button>

            <div className="pd-lightbox__stage" onClick={(e) => e.stopPropagation()}>
              <ListingAuthImage
                src={activeImg?.url}
                alt={`${title} photo ${safeIdx + 1}`}
                className="pd-lightbox__img"
              />
              {images.length > 1 && (
                <>
                  <button
                    type="button"
                    className="pd-gallery__nav pd-gallery__nav--prev"
                    aria-label="Previous photo"
                    onClick={() => step(-1)}
                  >
                    <ChevronLeft size={22} />
                  </button>
                  <button
                    type="button"
                    className="pd-gallery__nav pd-gallery__nav--next"
                    aria-label="Next photo"
                    onClick={() => step(1)}
                  >
                    <ChevronRight size={22} />
                  </button>
                </>
              )}
            </div>
            <p className="pd-lightbox__meta">
              {safeIdx + 1} / {images.length}
            </p>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
}
