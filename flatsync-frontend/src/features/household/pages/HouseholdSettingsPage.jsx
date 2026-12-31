import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ArrowLeft, Save } from 'lucide-react';
import { useHousehold } from '../hooks/useHousehold';
import { householdService } from '../services/householdService';
import { listingService } from '../../listings/services/listingService';
import '../styles/household.css';
import '../styles/householdModal.css';

export function HouseholdSettingsPage() {
  const navigate = useNavigate();
  const { household, isAdmin, loaded, showToast, refreshHousehold } = useHousehold();

  const [name, setName] = useState('');
  const [city, setCity] = useState('');
  const [locality, setLocality] = useState('');
  const [bhkConfiguration, setBhkConfiguration] = useState('BHK_2');
  const [maximumMembers, setMaximumMembers] = useState(2);
  const [description, setDescription] = useState('');
  const [linkedListingId, setLinkedListingId] = useState('');
  const [allowListingApplications, setAllowListingApplications] = useState(false);
  const [myListings, setMyListings] = useState([]);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!household) return;
    setName(household.name || '');
    setCity(household.city || '');
    setLocality(household.locality || '');
    setBhkConfiguration(household.bhkConfiguration || 'BHK_2');
    setMaximumMembers(household.maximumMembers || 2);
    setDescription(household.description || '');
    setLinkedListingId(household.linkedListing?.listingId || '');
    setAllowListingApplications(Boolean(household.allowListingApplications));
  }, [household]);

  useEffect(() => {
    listingService.getMyListings({ page: 0, size: 20 })
      .then((res) => setMyListings((res?.items || []).filter((l) => l.status !== 'REMOVED')))
      .catch(() => setMyListings([]));
  }, []);

  if (loaded && (!household || !isAdmin)) {
    return (
      <div className="hh-page">
        <button type="button" className="hh-back-link" onClick={() => navigate('/my-flat')}>
          <ArrowLeft size={15} /> <span>Back to My Flat</span>
        </button>
        <div className="hh-empty-inline">Only household admins can edit household settings.</div>
      </div>
    );
  }

  const handleSave = async (e) => {
    e.preventDefault();
    if (!household) return;
    setSaving(true);
    setError('');
    try {
      const hadListing = Boolean(household.linkedListing?.listingId);
      await householdService.update(household.id, {
        name: name.trim(),
        city: city.trim(),
        locality: locality.trim(),
        bhkConfiguration,
        maximumMembers: Number(maximumMembers),
        description: description.trim() || null,
        linkedListingId: linkedListingId || null,
        clearLinkedListing: hadListing && !linkedListingId,
        allowListingApplications: Boolean(linkedListingId && allowListingApplications),
      });
      await refreshHousehold();
      showToast('Household settings saved.');
      navigate('/my-flat');
    } catch (err) {
      setError(err?.message || 'Could not update household.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="hh-page hh-page--narrow">
      <button type="button" className="hh-back-link" onClick={() => navigate('/my-flat')}>
        <ArrowLeft size={15} /> <span>Back to My Flat</span>
      </button>

      <h1 className="hh-header__title">Household settings</h1>
      {error && <div className="hh-alert-error">{error}</div>}

      <form className="hh-section hh-form" onSubmit={handleSave}>
        <label className="hh-field">
          <span>Flat name</span>
          <input type="text" className="hh-input" value={name} onChange={(e) => setName(e.target.value)} maxLength={120} required />
        </label>

        <div className="hh-grid-2">
          <label className="hh-field">
            <span>City</span>
            <input type="text" className="hh-input" value={city} onChange={(e) => setCity(e.target.value)} maxLength={100} required />
          </label>
          <label className="hh-field">
            <span>Locality</span>
            <input type="text" className="hh-input" value={locality} onChange={(e) => setLocality(e.target.value)} maxLength={120} required />
          </label>
        </div>

        <div className="hh-grid-2">
          <label className="hh-field">
            <span>BHK configuration</span>
            <select className="hh-input" value={bhkConfiguration} onChange={(e) => setBhkConfiguration(e.target.value)}>
              <option value="RK_1">1 RK</option>
              <option value="BHK_1">1 BHK</option>
              <option value="BHK_2">2 BHK</option>
              <option value="BHK_3">3 BHK</option>
              <option value="BHK_4">4 BHK</option>
              <option value="BHK_5_PLUS">5+ BHK</option>
            </select>
          </label>
          <label className="hh-field">
            <span>Maximum members</span>
            <input
              type="number"
              min={household?.activeMembers || 1}
              max={20}
              className="hh-input"
              value={maximumMembers}
              onChange={(e) => setMaximumMembers(e.target.value)}
            />
          </label>
        </div>

        <label className="hh-field">
          <span>Description</span>
          <textarea className="hh-textarea" rows={3} value={description} onChange={(e) => setDescription(e.target.value)} maxLength={600} />
        </label>

        <label className="hh-field">
          <span>Linked property listing</span>
          <select className="hh-input" value={linkedListingId} onChange={(e) => setLinkedListingId(e.target.value)}>
            <option value="">No linked listing</option>
            {myListings.map((l) => (
              <option key={l.listingId} value={l.listingId}>
                {l.listingTitle || 'Untitled listing'} · {l.status}
              </option>
            ))}
          </select>
        </label>

        {linkedListingId && (
          <label className="hh-checkbox-row">
            <input
              type="checkbox"
              checked={allowListingApplications}
              onChange={(e) => setAllowListingApplications(e.target.checked)}
            />
            <span>Allow seekers to send join requests from the linked property listing</span>
          </label>
        )}

        <div className="hh-modal-foot">
          <button type="button" className="hh-btn-secondary" onClick={() => navigate('/my-flat')}>Cancel</button>
          <button type="submit" className="hh-btn-primary" disabled={saving}>
            <Save size={15} /> <span>{saving ? 'Saving…' : 'Save changes'}</span>
          </button>
        </div>
      </form>
    </div>
  );
}
