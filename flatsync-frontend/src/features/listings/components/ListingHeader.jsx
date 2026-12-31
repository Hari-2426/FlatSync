import { Save } from 'lucide-react';
import { Button } from '../../../components/ui/Button';
import { DraftSaveIndicator } from './DraftSaveIndicator';

export function ListingHeader({ title = 'List a flat', saveStatus, onRetrySave, onSaveAndExit, isExiting = false }) {
  return (
    <header className="lsw-header">
      <h1 className="lsw-header__title">{title}</h1>
      <div className="lsw-header__right">
        <DraftSaveIndicator status={saveStatus} onRetry={onRetrySave} />
        <Button variant="secondary" size="sm" disabled={isExiting} onClick={onSaveAndExit}>
          <Save size={14} strokeWidth={2} />
          <span>{isExiting ? 'Saving…' : 'Save & Exit'}</span>
        </Button>
      </div>
    </header>
  );
}
