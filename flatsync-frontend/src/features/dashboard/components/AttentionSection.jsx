import { AnimatePresence, motion } from 'framer-motion';
import { ArrowRight, ChevronUp, RotateCcw } from 'lucide-react';
import { AttentionItem } from './AttentionItem';
import { AttentionEmptyState } from './AttentionEmptyState';

export function AttentionSection({
  items,
  totalCount,
  hasMore,
  expanded,
  loading,
  error,
  busyItemId,
  onToggleExpand,
  onAction,
  onRetry,
}) {
  return (
    <motion.section
      className="db-section"
      aria-labelledby="db-attention-heading"
      initial={{ opacity: 0, y: 10 }}
      whileInView={{ opacity: 1, y: 0 }}
      viewport={{ once: true, amount: 0.15 }}
      transition={{ duration: 0.28, ease: [0.22, 1, 0.36, 1] }}
    >
      <div className="db-section__head">
        <div className="db-section__title-group">
          <h2 id="db-attention-heading" className="db-section__title">Needs your attention</h2>
          {!error && (
            <span
              className={`db-count-badge ${totalCount === 0 ? 'is-zero' : ''}`}
              aria-label={`${totalCount} pending ${totalCount === 1 ? 'item' : 'items'}`}
            >
              {totalCount}
            </span>
          )}
        </div>
      </div>

      {error ? (
        <div className="db-error-box" role="alert">
          <span>{error}</span>
          <button type="button" className="db-error-box__retry" onClick={onRetry}>
            <RotateCcw size={14} /> <span>Retry</span>
          </button>
        </div>
      ) : loading && items.length === 0 ? (
        <div className="db-skel-surface">
          {[0, 1].map((i) => (
            <div
              key={i}
              style={{
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'space-between',
                gap: 16,
                padding: '10px 0',
                borderBottom: i === 0 ? '1px solid #E6E8EB' : 'none',
              }}
            >
              <div style={{ display: 'flex', alignItems: 'center', gap: 14, flex: 1 }}>
                <div className="db-skel" style={{ width: 38, height: 38, borderRadius: 11 }} />
                <div style={{ flex: 1 }}>
                  <div className="db-skel" style={{ width: 160, height: 14, marginBottom: 6 }} />
                  <div className="db-skel" style={{ width: '65%', maxWidth: 280, height: 12 }} />
                </div>
              </div>
              <div className="db-skel" style={{ width: 76, height: 32, borderRadius: 9 }} />
            </div>
          ))}
        </div>
      ) : (
        <div className="db-surface">
          {items.length === 0 ? (
            <AttentionEmptyState />
          ) : (
            <ul className="db-att-list" aria-label="Pending actions">
              <AnimatePresence initial={false}>
                {items.map((item) => (
                  <AttentionItem
                    key={item.id}
                    item={item}
                    busy={busyItemId === item.id}
                    onAction={onAction}
                  />
                ))}
              </AnimatePresence>
            </ul>
          )}

          {(hasMore || (expanded && totalCount > 5)) && (
            <div className="db-att-footer">
              <button
                type="button"
                className="db-att-expand"
                onClick={onToggleExpand}
                disabled={loading}
              >
                {expanded ? (
                  <>
                    <span>Show less</span>
                    <ChevronUp size={15} />
                  </>
                ) : (
                  <>
                    <span>Show all ({totalCount})</span>
                    <ArrowRight size={15} />
                  </>
                )}
              </button>
            </div>
          )}
        </div>
      )}
    </motion.section>
  );
}
