import { ListingPreview } from '../components/ListingPreview';

export function ReviewStep({
  draft,
  publisherFirstName,
  termsConfirmed,
  onToggleTerms,
  onTitleChange,
  onEditStep,
}) {
  return (
    <div className="lsw-step">
      <h2 className="lsw-step__heading">Review your listing</h2>
      <ListingPreview
        draft={draft}
        publisherFirstName={publisherFirstName}
        editable
        onTitleChange={onTitleChange}
        termsConfirmed={termsConfirmed}
        onToggleTerms={onToggleTerms}
        onEditStep={onEditStep}
      />
    </div>
  );
}
