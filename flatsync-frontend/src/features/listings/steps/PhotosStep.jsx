import { PhotoUploader } from '../components/PhotoUploader';

export function PhotosStep({
  listingId,
  ensureDraftExists,
  images = [],
  onImagesChange,
  error = '',
}) {
  return (
    <div className="lsw-step">
      <h2 className="lsw-step__heading">Show your space</h2>
      <PhotoUploader
        listingId={listingId}
        ensureDraftExists={ensureDraftExists}
        images={images}
        onImagesChange={onImagesChange}
        error={error}
      />
    </div>
  );
}
