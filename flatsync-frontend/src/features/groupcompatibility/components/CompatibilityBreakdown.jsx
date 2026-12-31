import { useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import {
  ChevronDown,
  Cigarette,
  HelpCircle,
  Moon,
  PawPrint,
  Sparkles,
  Users,
  Utensils,
  Wine,
} from 'lucide-react';
import { CompatibilityCoverage } from './CompatibilityCoverage';

const FACTOR_ICONS = {
  cleanliness: Sparkles,
  food: Utensils,
  smoking: Cigarette,
  sleep: Moon,
  guests: Users,
  drinking: Wine,
  pets: PawPrint,
};

function FactorRow({ factor, index }) {
  const Icon = FACTOR_ICONS[factor.factor] || HelpCircle;
  const cls = factor.classification || 'UNAVAILABLE';
  const tone = cls === 'COMPATIBLE'
    ? 'is-compatible'
    : cls === 'PARTIALLY_COMPATIBLE'
    ? 'is-partial'
    : cls === 'DIFFERENT'
    ? 'is-different'
    : 'is-unavailable';

  return (
    <motion.div
      className={`gc-factor-row ${tone}`}
      initial={{ opacity: 0, y: 5 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.2, delay: Math.min(index * 0.035, 0.24) }}
    >
      <span className="gc-factor-row__icon" aria-hidden="true">
        <Icon size={15} strokeWidth={1.85} />
      </span>

      <div className="gc-factor-row__body">
        <div className="gc-factor-row__top">
          <strong className="gc-factor-row__name">{factor.label}</strong>
          <span className={`gc-factor-pill ${tone}`}>
            {factor.classificationLabel || (cls === 'UNAVAILABLE' ? 'Not enough information' : cls)}
          </span>
        </div>

        {typeof factor.scorePercent === 'number' && (
          <div className="gc-factor-bar" aria-hidden="true">
            <motion.div
              className="gc-factor-bar__fill"
              initial={{ width: 0 }}
              animate={{ width: `${Math.max(0, Math.min(100, factor.scorePercent))}%` }}
              transition={{ duration: 0.42, delay: 0.08, ease: [0.22, 1, 0.36, 1] }}
            />
          </div>
        )}

        {factor.summary && (
          <p className="gc-factor-row__summary">{factor.summary}</p>
        )}
      </div>
    </motion.div>
  );
}

export function CompatibilityBreakdown({ compatibility, showFormulaAccordion = true }) {
  const [formulaOpen, setFormulaOpen] = useState(false);

  if (!compatibility) return null;

  const {
    sufficientData,
    comparedMembers,
    totalActiveMembers,
    comparedFactorsCount,
    totalFactorsCount,
    averageWeightPct = 70,
    minimumWeightPct = 30,
    coverageText,
    privacyNote,
    limitedComparison,
    locationSuitability,
    factors = [],
  } = compatibility;

  const compatibleFactors = factors.filter((f) => f.classification === 'COMPATIBLE');
  const discussFactors = factors.filter(
    (f) => f.classification === 'PARTIALLY_COMPATIBLE' || f.classification === 'DIFFERENT'
  );
  const unavailableFactors = factors.filter((f) => f.classification === 'UNAVAILABLE' || !f.classification);

  return (
    <div className="gc-breakdown">
      <div className="gc-meta-row">
        <CompatibilityCoverage
          comparedMembers={comparedMembers}
          totalActiveMembers={totalActiveMembers}
          coverageText={coverageText}
          limitedComparison={limitedComparison}
        />
        {typeof totalFactorsCount === 'number' && totalFactorsCount > 0 && (
          <span className="gc-factors-count">
            {comparedFactorsCount ?? 0} of {totalFactorsCount} lifestyle factors compared
          </span>
        )}
      </div>

      {locationSuitability && (
        <p className="gc-location-note">{locationSuitability}</p>
      )}

      {!sufficientData ? (
        <div className="gc-insufficient">
          Add more lifestyle preferences (food, sleep, cleanliness, guests, smoking) to see how well you align with this household.
        </div>
      ) : (
        <div className="gc-sections">
          {compatibleFactors.length > 0 && (
            <div className="gc-sec">
              <h4 className="gc-sec__title">Things that match</h4>
              <div className="gc-factor-list">
                {compatibleFactors.map((f, i) => (
                  <FactorRow key={f.factor} factor={f} index={i} />
                ))}
              </div>
            </div>
          )}

          {discussFactors.length > 0 && (
            <div className="gc-sec">
              <h4 className="gc-sec__title">Things to discuss</h4>
              <div className="gc-factor-list">
                {discussFactors.map((f, i) => (
                  <FactorRow key={f.factor} factor={f} index={i} />
                ))}
              </div>
            </div>
          )}

          {unavailableFactors.length > 0 && (
            <div className="gc-sec">
              <h4 className="gc-sec__title">Not enough information</h4>
              <div className="gc-factor-list">
                {unavailableFactors.map((f, i) => (
                  <FactorRow key={f.factor} factor={f} index={i} />
                ))}
              </div>
            </div>
          )}
        </div>
      )}

      <p className="gc-privacy-note">
        {privacyNote || 'Household compatibility aggregates shared preferences privately without revealing individual member scores.'}
      </p>

      {showFormulaAccordion && (
        <div className="gc-accordion">
          <button
            type="button"
            className="gc-accordion__trigger"
            aria-expanded={formulaOpen}
            onClick={() => setFormulaOpen((o) => !o)}
          >
            <span>How is this calculated?</span>
            <ChevronDown
              size={15}
              style={{
                transform: formulaOpen ? 'rotate(180deg)' : 'rotate(0deg)',
                transition: 'transform 200ms ease',
              }}
            />
          </button>

          <AnimatePresence initial={false}>
            {formulaOpen && (
              <motion.div
                className="gc-accordion__body"
                initial={{ opacity: 0, height: 0 }}
                animate={{ opacity: 1, height: 'auto' }}
                exit={{ opacity: 0, height: 0 }}
                transition={{ duration: 0.22 }}
              >
                <div className="gc-accordion__inner">
                  <p>
                    Your household match considers your shared living preferences with existing flatmates.
                  </p>
                  <ul>
                    <li>
                      <strong>{averageWeightPct}%</strong> comes from your average compatibility with participating household members.
                    </li>
                    <li>
                      <strong>{minimumWeightPct}%</strong> comes from your lowest compatibility score, helping account for differences within the group.
                    </li>
                  </ul>
                  {factors.some((f) => typeof f.weightPercent === 'number') && (
                    <div className="gc-weight-chips" aria-label="Lifestyle factor weights">
                      {factors.filter((f) => typeof f.weightPercent === 'number').map((f) => (
                        <span key={f.factor} className="gc-weight-chip">
                          {f.label} {f.weightPercent}%
                        </span>
                      ))}
                    </div>
                  )}
                  <p className="gc-accordion__foot">
                    Only available and authorised preferences are considered. Compatibility is a guide to help you make an informed decision.
                  </p>
                </div>
              </motion.div>
            )}
          </AnimatePresence>
        </div>
      )}
    </div>
  );
}
