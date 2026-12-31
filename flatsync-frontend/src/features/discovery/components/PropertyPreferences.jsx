import { findOptionLabel, LISTING_PREF_FIELDS } from '../../listings/constants/listingOptions';

export function PropertyPreferences({ preferences }) {
  if (!preferences) return null;

  const entries = LISTING_PREF_FIELDS.map((f) => {
    const val = preferences[f.key];
    if (!val || val === 'NO_PREFERENCE') return null;
    return { key: f.key, label: f.label, value: findOptionLabel(f.options, val) };
  }).filter(Boolean);

  const rules = (preferences.houseRules || '').trim();
  if (entries.length === 0 && !rules) return null;

  return (
    <section className="pd-section">
      <h2 className="pd-section__title">Living preferences &amp; house rules</h2>

      {entries.length > 0 && (
        <dl className="lsw-suggest-list">
          {entries.map((item) => (
            <div key={item.key} className="lsw-suggest-row">
              <dt>{item.label}</dt>
              <dd>{item.value}</dd>
            </div>
          ))}
        </dl>
      )}

      {rules && (
        <p className="pd-desc" style={{ marginTop: entries.length > 0 ? 14 : 0 }}>
          {rules}
        </p>
      )}
    </section>
  );
}
