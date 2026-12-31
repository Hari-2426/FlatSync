import { useRef, useState } from 'react';
import { ArrowLeft, ArrowRight, RotateCw, Star, Trash2, Upload } from 'lucide-react';
import { motion } from 'framer-motion';
import { LISTING_IMAGE_LIMITS } from '../constants/listingOptions';
import { validateListingImageFile } from '../validators/listingValidators';
import { listingImageService } from '../services/listingImageService';
import { ListingAuthImage } from './ListingAuthImage';

export function PhotoUploader({
  listingId,
  ensureDraftExists,
  images = [],
  onImagesChange,
  error = '',
}) {
  const inputRef = useRef(null);
  const [dragOver, setDragOver] = useState(false);
  const [uploads, setUploads] = useState([]); // { id, name, progress, file, error }
  const [fileError, setFileError] = useState('');
  const [busyId, setBusyId] = useState(null);

  const uploadSingleFile = async (file, tempId) => {
    try {
      const targetListingId = listingId || (await ensureDraftExists());
      const saved = await listingImageService.uploadWithProgress(
        targetListingId,
        file,
        (pct) => {
          setUploads((prev) => prev.map((u) => (u.id === tempId ? { ...u, progress: pct } : u)));
        }
      );
      setUploads((prev) => prev.filter((u) => u.id !== tempId));
      onImagesChange((prev) => [...prev, saved]);
    } catch (err) {
      setUploads((prev) =>
        prev.map((u) => (u.id === tempId ? { ...u, error: err.message || 'Upload failed.' } : u))
      );
    }
  };

  const handleFiles = async (fileList) => {
    const files = Array.from(fileList || []);
    if (files.length === 0) return;

    setFileError('');
    const remainingSlots = LISTING_IMAGE_LIMITS.maxCount - images.length - uploads.length;
    if (remainingSlots <= 0) {
      setFileError(`Maximum ${LISTING_IMAGE_LIMITS.maxCount} photos allowed.`);
      return;
    }

    const toProcess = files.slice(0, remainingSlots);
    if (files.length > remainingSlots) {
      setFileError(`Only the first ${remainingSlots} photo(s) were added (max ${LISTING_IMAGE_LIMITS.maxCount}).`);
    }

    for (const file of toProcess) {
      const invalid = validateListingImageFile(file);
      if (invalid) {
        setFileError(`${file.name}: ${invalid}`);
        continue;
      }
      const tempId = `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`;
      setUploads((prev) => [...prev, { id: tempId, name: file.name, progress: 0, file, error: '' }]);
      // eslint-disable-next-line no-await-in-loop
      await uploadSingleFile(file, tempId);
    }
  };

  const handleSetCover = async (imageId) => {
    const targetId = listingId || (await ensureDraftExists());
    if (!targetId) return;
    setBusyId(imageId);
    try {
      const updated = await listingImageService.setCover(targetId, imageId);
      onImagesChange(updated);
    } catch (err) {
      setFileError(err.message || 'Could not update cover photo.');
    } finally {
      setBusyId(null);
    }
  };

  const handleMove = async (index, direction) => {
    const nextIdx = index + direction;
    if (!listingId || nextIdx < 0 || nextIdx >= images.length) return;
    const copy = [...images];
    const [moved] = copy.splice(index, 1);
    copy.splice(nextIdx, 0, moved);
    setBusyId(moved.id);
    try {
      const updated = await listingImageService.reorder(listingId, copy.map((i) => i.id));
      onImagesChange(updated);
    } catch (err) {
      setFileError(err.message || 'Could not reorder photos.');
    } finally {
      setBusyId(null);
    }
  };

  const handleRemove = async (imageId) => {
    if (!listingId) return;
    setBusyId(imageId);
    try {
      const updated = await listingImageService.remove(listingId, imageId);
      onImagesChange(updated);
    } catch (err) {
      setFileError(err.message || 'Could not remove photo.');
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div>
      <div className="lsw-photo-meta">
        <span>
          {images.length} / {LISTING_IMAGE_LIMITS.maxCount} photos
        </span>
        {images.length < LISTING_IMAGE_LIMITS.minForPublish && (
          <span className="lsw-photo-meta__hint">
            Add {LISTING_IMAGE_LIMITS.minForPublish - images.length} more to publish
          </span>
        )}
      </div>

      <div
        className={`ls-dropzone ${dragOver ? 'is-dragover' : ''}`}
        role="button"
        tabIndex={0}
        onClick={() => inputRef.current?.click()}
        onKeyDown={(e) => {
          if (e.key === 'Enter' || e.key === ' ') {
            e.preventDefault();
            inputRef.current?.click();
          }
        }}
        onDragOver={(e) => {
          e.preventDefault();
          setDragOver(true);
        }}
        onDragLeave={() => setDragOver(false)}
        onDrop={(e) => {
          e.preventDefault();
          setDragOver(false);
          handleFiles(e.dataTransfer.files);
        }}
      >
        <Upload size={22} strokeWidth={1.7} style={{ margin: '0 auto 8px', color: '#424850' }} />
        <p style={{ fontSize: 14, fontWeight: 700, color: '#17191C' }}>
          Drag and drop photos here, or click to browse
        </p>
        <p style={{ fontSize: 12.5, color: '#626870', marginTop: 4 }}>
          JPEG, PNG, or WebP · max 5 MB each · min {LISTING_IMAGE_LIMITS.minForPublish} photos
        </p>
        <input
          ref={inputRef}
          type="file"
          multiple
          accept=".jpg,.jpeg,.png,.webp,image/jpeg,image/png,image/webp"
          hidden
          onChange={(e) => {
            handleFiles(e.target.files);
            e.target.value = '';
          }}
        />
      </div>

      {(fileError || error) && (
        <div className="pf-notice-banner pf-notice-banner--error" style={{ marginTop: 12 }} role="alert">
          {fileError || error}
        </div>
      )}

      {(images.length > 0 || uploads.length > 0) && (
        <div className="ls-photo-grid">
          {images.map((img, idx) => (
            <motion.div layout key={img.id} className="ls-photo-card">
              <div className="ls-photo-card__media">
                <ListingAuthImage src={img.url} alt={`Property photo ${idx + 1}`} />
                {img.cover && <span className="ls-cover-badge">Cover</span>}
              </div>

              <div className="ls-photo-card__actions">
                <div style={{ display: 'flex', gap: 2 }}>
                  <button
                    type="button"
                    className="ls-photo-icon-btn"
                    title="Move left"
                    aria-label="Move photo left"
                    disabled={idx === 0 || busyId === img.id}
                    onClick={() => handleMove(idx, -1)}
                  >
                    <ArrowLeft size={14} />
                  </button>
                  <button
                    type="button"
                    className="ls-photo-icon-btn"
                    title="Move right"
                    aria-label="Move photo right"
                    disabled={idx === images.length - 1 || busyId === img.id}
                    onClick={() => handleMove(idx, 1)}
                  >
                    <ArrowRight size={14} />
                  </button>
                </div>

                <div style={{ display: 'flex', gap: 2 }}>
                  {!img.cover && (
                    <button
                      type="button"
                      className="ls-photo-icon-btn"
                      title="Set as cover photo"
                      aria-label="Set as cover photo"
                      disabled={busyId === img.id}
                      onClick={() => handleSetCover(img.id)}
                    >
                      <Star size={14} />
                    </button>
                  )}
                  <button
                    type="button"
                    className="ls-photo-icon-btn ls-photo-icon-btn--danger"
                    title="Remove photo"
                    aria-label="Remove photo"
                    disabled={busyId === img.id}
                    onClick={() => handleRemove(img.id)}
                  >
                    <Trash2 size={14} />
                  </button>
                </div>
              </div>
            </motion.div>
          ))}

          {uploads.map((u) => (
            <div key={u.id} className="ls-photo-card">
              <div className="ls-photo-card__media">
                <div className="ls-photo-progress">
                  {u.error ? (
                    <>
                      <span style={{ fontSize: 12, textAlign: 'center' }}>{u.error}</span>
                      <button
                        type="button"
                        className="pf-choice-btn"
                        onClick={() => {
                          setUploads((prev) =>
                            prev.map((x) => (x.id === u.id ? { ...x, error: '', progress: 0 } : x))
                          );
                          uploadSingleFile(u.file, u.id);
                        }}
                      >
                        <RotateCw size={12} /> Retry
                      </button>
                    </>
                  ) : (
                    <span>Uploading {u.progress}%</span>
                  )}
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
