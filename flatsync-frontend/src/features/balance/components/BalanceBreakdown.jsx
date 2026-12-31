import { useState } from 'react';
import { ChevronDown } from 'lucide-react';

export function BalanceBreakdown() {
  const [open, setOpen] = useState(false);

  return (
    <div className="bl-accordion">
      <button type="button" className="bl-accordion__trigger" aria-expanded={open} onClick={() => setOpen((o) => !o)}>
        <span>How balances are calculated</span>
        <ChevronDown size={15} style={{ transform: open ? 'rotate(180deg)' : 'rotate(0deg)', transition: 'transform 180ms ease' }} />
      </button>
      {open && (
        <div className="bl-accordion__body">
          <p>
            <strong>Net balance</strong> = Total expenses paid − Your allocated shares + Confirmed payments sent − Confirmed payments received.
          </p>
          <p>
            FlatSync uses a greedy debt-simplification algorithm to reduce unnecessary back-and-forth payments while preserving original expense records.
          </p>
          <p className="bl-note">
            FlatSync records payments made externally (UPI, cash, bank transfer). It never transfers money itself.
          </p>
        </div>
      )}
    </div>
  );
}
