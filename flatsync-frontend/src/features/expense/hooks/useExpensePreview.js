import { useEffect, useRef, useState } from 'react';
import { expenseService } from '../services/expenseService';

/**
 * Debounced live split preview hook backed by POST /api/v1/expenses/preview.
 * Guards against stale out-of-order responses.
 */
export function useExpensePreview({ enabled, totalAmount, splitType, participants }) {
  const [preview, setPreview] = useState(null);
  const [loading, setLoading] = useState(false);
  const seqRef = useRef(0);

  useEffect(() => {
    if (!enabled) return undefined;
    const amt = Number(totalAmount);
    if (!amt || amt <= 0 || !participants?.length) {
      setPreview(null);
      return undefined;
    }
    const seq = ++seqRef.current;
    setLoading(true);
    const timer = setTimeout(() => {
      expenseService.preview({
        totalAmount: amt,
        splitType,
        participants,
      })
        .then((res) => {
          if (seq === seqRef.current) setPreview(res);
        })
        .catch(() => {
          if (seq === seqRef.current) setPreview(null);
        })
        .finally(() => {
          if (seq === seqRef.current) setLoading(false);
        });
    }, 240);

    return () => clearTimeout(timer);
  }, [enabled, totalAmount, splitType, JSON.stringify(participants)]);

  return { preview, loading };
}
