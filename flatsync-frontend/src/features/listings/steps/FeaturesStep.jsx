import { AmenitySelector } from '../components/AmenitySelector';
import { LivingPreferences } from '../components/LivingPreferences';

export function FeaturesStep({
  listingType,
  catalog = [],
  amenityCodes = [],
  preferences = {},
  onAmenitiesChange,
  onPreferencesChange,
}) {
  return (
    <div className="lsw-step">
      <div className="lsw-step__title-row">
        <h2 className="lsw-step__heading">What comes with the flat?</h2>
        <span className="lsw-opt-badge">Optional</span>
      </div>

      <AmenitySelector
        catalog={catalog}
        selectedCodes={amenityCodes}
        onChange={onAmenitiesChange}
      />

      <div className="lsw-divider" />

      <LivingPreferences
        listingType={listingType}
        data={preferences}
        onChange={onPreferencesChange}
      />
    </div>
  );
}
