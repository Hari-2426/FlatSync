import { useEffect, useState } from 'react';
import { createPortal } from 'react-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { X } from 'lucide-react';
import { useScrollLock } from '../../../hooks/useScrollLock';
import { listingService } from '../../listings/services/listingService';
import { householdService } from '../services/householdService';

const BHK_OPTIONS = [
  { value: 'RK_1', label: '1 RK' },
  { value: 'BHK_1', label: '1 BHK' },
  { value: 'BHK_2', label: '2 BHK' },
  { value: 'BHK_3', label: '3 BHK' },
  { value: 'BHK_4', label: '4 BHK' },
  { value: 'BHK_5_PLUS', label: '5+ BHK' },
];

export function CreateHouseholdModal({ isOpen, onClose, onCreated }) {
  const [step, setStep] = useState(1);
  const [name, setName] = useState('');
  const [city, setCity] = useState('');
  const [locality, setLocality] = useState('');
  const [bhkConfiguration, setBhkConfiguration] = useState('BHK_2');
  const [maximumMembers, setMaximumMembers] = useState(2);
  const [propertyType, setPropertyType] = useState('');
  const [furnishingStatus, setFurnishingStatus] = useState('');
  const [description, setDescription] = useState('');
  const [linkedListingId, setLinkedListingId] = useState('');
  const [allowListingApplications, setAllowListingApplications] = useState(false);
  const [myListings, setMyListings] = useState([]);
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  useScrollLock(isOpen);

  useEffect(() => {
    if (!isOpen) return;
    setStep(1);
    setError('');
    listingService.getMyListings({ page: 0, size: 20 })
      .then((res) => {
        const list = (res?.items || []).filter((l) => l.status !== 'REMOVED');
        setMyListings(list);
      })
      .catch(() => setMyListings([]));
  }, [isOpen]);

  const applyListing = (id) => {
    setLinkedListingId(id);
    const chosen = myListings.find((l) => l.listingId === id);
    if (!chosen) return;
    if (!name && chosen.listingTitle) setName(chosen.listingTitle);
    if (chosen.city) setCity(chosen.city);
    if (chosen.locality) setLocality(chosen.locality);
    if (chosen.bhkConfiguration) setBhkConfiguration(chosen.bhkConfiguration);
  };

  const nextStep = () => {
    if (!name.trim() || !city.trim() || !locality.trim()) {
      setError('Please enter flat name, city, and locality.');
      return;
    }
    setError('');
    setStep(2);
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError('');
    try {
      const created = await householdService.create({
        name: name.trim(),
        city: city.trim(),
        locality: locality.trim(),
        bhkConfiguration,
        maximumMembers: Number(maximumMembers),
        propertyType: propertyType || null,
        furnishingStatus: furnishingStatus || null,
        description: description.trim() || null,
        linkedListingId: linkedListingId || null,
        allowListingApplications: Boolean(linkedListingId && allowListingApplications),
      });
      onCreated?.(created);
      onClose?.();
    } catch (err) {
      setError(err?.message || 'Could not create household.');
    } finally {
      setSaving(false);
    }
  };

  return createPortal(
    <AnimatePresence>
      {isOpen && (
        <div className="hh-modal-root" role="dialog" aria-modal="true" aria-labelledby="hh-create-title">
          <motion.div className="hh-modal-backdrop" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} onClick={() => !saving && onClose?.()} />
          <motion.div
            className="hh-modal-card"
            initial={{ opacity: 0, y: 12, scale: 0.98 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: 8, scale: 0.98 }}
            transition={{ duration: 0.22 }}
          >
            <div className="hh-modal-head">
              <div>
                <h3 id="hh-create-title" className="hh-modal-title">Create a Flat</h3>
                <p className="hh-modal-sub">Step {step} of 2 · {step === 1 ? 'Basic details' : 'Review & optional listing link'}</p>
              </div>
              <button type="button" className="hh-icon-close" aria-label="Close" onClick={onClose}><X size={18} /></button>
            </div>

            {error && <div className="hh-alert-error">{error}</div>}

            <form onSubmit={handleSubmit} className="hh-form">
              {step === 1 ? (
                <>
                  {myListings.length > 0 && (
                    <label className="hh-field">
                      <span>Use details from my listing (optional)</span>
                      <select className="hh-input" value={linkedListingId} onChange={(e) => applyListing(e.target.value)}>
                        <option value="">Create without linking a listing</option>
                        {myListings.map((l) => (
                          <option key={l.listingId} value={l.listingId}>
                            {l.listingTitle || 'Untitled listing'} · {l.locality || l.city || ''}
                          </option>
                        ))}
                      </select>
                    </label>
                  )}

                  <label className="hh-field">
                    <span>Flat name</span>
                    <input type="text" className="hh-input" placeholder="e.g. Sunrise Residency" value={name} onChange={(e) => setName(e.target.value)} maxLength={120} />
                  </label>

                  <div className="hh-grid-2">
                    <label className="hh-field">
                      <span>City</span>
                      <input type="text" className="hh-input" placeholder="e.g. Bengaluru" value={city} onChange={(e) => setCity(e.target.value)} maxLength={100} />
                    </label>
                    <label className="hh-field">
                      <span>Locality</span>
                      <input type="text" className="hh-input" placeholder="e.g. BTM Layout" value={locality} onChange={(e) => setLocality(e.target.value)} maxLength={120} />
                    </label>
                  </div>

                  <div className="hh-grid-2">
                    <label className="hh-field">
                      <span>BHK configuration</span>
                      <select className="hh-input" value={bhkConfiguration} onChange={(e) => setBhkConfiguration(e.target.value)}>
                        {BHK_OPTIONS.map((o) => <option key={o.value} value={o.value}>{o.label}</option>)}
                      </select>
                    </label>
                    <label className="hh-field">
                      <span>Maximum members</span>
                      <input type="number" min={1} max={20} className="hh-input" value={maximumMembers} onChange={(e) => setMaximumMembers(e.target.value)} />
                    </label>
                  </div>

                  <div className="hh-modal-foot">
                    <button type="button" className="hh-btn-secondary" onClick={onClose}>Cancel</button>
                    <button type="button" className="hh-btn-primary" onClick={nextStep}>Continue</button>
                  </div>
                </>
              ) : (
                <>
                  <div className="hh-grid-2">
                    <label className="hh-field">
                      <span>Property type (optional)</span>
                      <select className="hh-input" value={propertyType} onChange={(e) => setPropertyType(e.target.value)}>
                        <option value="">Not specified</option>
                        <option value="APARTMENT">Apartment</option>
                        <option value="INDEPENDENT_HOUSE">Independent house</option>
                        <option value="VILLA">Villa</option>
                        <option value="STUDIO">Studio</option>
                        <option value="OTHER">Other</option>
                      </select>
                    </label>
                    <label className="hh-field">
                      <span>Furnishing (optional)</span>
                      <select className="hh-input" value={furnishingStatus} onChange={(e) => setFurnishingStatus(e.target.value)}>
                        <option value="">Not specified</option>
                        <option value="FULLY_FURNISHED">Fully furnished</option>
                        <option value="SEMI_FURNISHED">Semi furnished</option>
                        <option value="UNFURNISHED">Unfurnished</option>
                      </select>
                    </label>
                  </div>

                  <label className="hh-field">
                    <span>Short description (optional)</span>
                    <textarea className="hh-textarea" rows={3} placeholder="A quick note about your home and vibe..." value={description} onChange={(e) => setDescription(e.target.value)} maxLength={600} />
                  </label>

                  {linkedListingId && (
                    <label className="hh-checkbox-row">
                      <input type="checkbox" checked={allowListingApplications} onChange={(e) => setAllowListingApplications(e.target.checked)} />
                      <span>Allow interested seekers to request to join directly from the linked listing</span>
                    </label>
                  )}

                  <div className="hh-modal-foot">
                    <button type="button" className="hh-btn-secondary" disabled={saving} onClick={() => setStep(1)}>Back</button>
                    <button type="submit" className="hh-btn-primary" disabled={saving}>
                      {saving ? 'Creating…' : 'Create flat'}
                    </button>
                  </div>
                </>
              )}
            </form>
          </motion.div>
        </div>
      )}
    </AnimatePresence>,
    document.body
  );
}
