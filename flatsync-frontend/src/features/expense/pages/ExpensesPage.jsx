import { useCallback, useEffect, useMemo, useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import { useAuth } from '../../authentication/hooks/useAuth';
import { useHousehold } from '../../household/hooks/useHousehold';
import { CreateHouseholdModal } from '../../household/components/CreateHouseholdModal';
import { JoinHouseholdModal } from '../../household/components/JoinHouseholdModal';
import { useExpenses } from '../hooks/useExpenses';
import { expenseReportService } from '../services/expenseReportService';
import { settlementService } from '../../settlement/services/settlementService';
import { ExpenseHeader } from '../components/ExpenseHeader';
import { ExpenseSummary } from '../components/ExpenseSummary';
import { ExpenseFilters } from '../components/ExpenseFilters';
import { ExpenseList } from '../components/ExpenseList';
import { ExpenseEmptyState } from '../components/ExpenseEmptyState';
import { AddExpenseModal } from '../components/AddExpenseModal';
import { EditExpenseModal } from '../components/EditExpenseModal';
import { ExpenseDetailsDrawer } from '../components/ExpenseDetailsDrawer';
import { BalanceSummary } from '../../balance/components/BalanceSummary';
import { SettlementSuggestions } from '../../balance/components/SettlementSuggestions';
import { BalanceBreakdown } from '../../balance/components/BalanceBreakdown';
import { SettleUpModal } from '../../settlement/components/SettleUpModal';
import { ConfirmSettlementModal } from '../../settlement/components/ConfirmSettlementModal';
import { SettlementFilters } from '../../settlement/components/SettlementFilters';
import { SettlementHistory } from '../../settlement/components/SettlementHistory';
import { PersonalExpenseSummary } from '../../expenseinsights/components/PersonalExpenseSummary';
import { CategoryDonutChart } from '../../expenseinsights/components/CategoryDonutChart';
import { MonthlySpendingChart } from '../../expenseinsights/components/MonthlySpendingChart';
import '../styles/expense.css';
import '../styles/expenseHistory.css';
import '../styles/expenseModal.css';
import '../../balance/styles/balance.css';
import '../../settlement/styles/settlement.css';
import '../../expenseinsights/styles/expenseInsights.css';

const TABS = [
  { id: 'expenses', label: 'Expenses' },
  { id: 'balances', label: 'Balances' },
  { id: 'settlements', label: 'Settlements' },
  { id: 'insights', label: 'Insights' },
];

export function ExpensesPage() {
  const { user } = useAuth();
  const { household, loaded: hhLoaded, setHousehold, refreshHousehold } = useHousehold();
  const {
    summary,
    expenses,
    nextCursor,
    hasMore,
    balances,
    settlements,
    loading,
    refreshTick,
    filters,
    setFilters,
    showToast,
    refreshExpenses,
    refreshBalances,
    refreshSettlements,
    refreshAll,
  } = useExpenses();

  const [tab, setTab] = useState('expenses');
  const [addOpen, setAddOpen] = useState(false);
  const [detailId, setDetailId] = useState(null);
  const [editTarget, setEditTarget] = useState(null);
  const [settleSuggestion, setSettleSuggestion] = useState(null);
  const [confirmTarget, setConfirmTarget] = useState(null);
  const [setFilter, setSetFilter] = useState('ALL');
  const [busy, setBusy] = useState(false);

  const [reportScope, setReportScope] = useState('PERSONAL');
  const [reportMonths, setReportMonths] = useState(6);
  const [report, setReport] = useState(null);

  const [createFlatOpen, setCreateFlatOpen] = useState(false);
  const [joinFlatOpen, setJoinFlatOpen] = useState(false);

  const members = useMemo(() => household?.members || [], [household?.members]);

  useEffect(() => {
    if (!household?.id) return;
    refreshAll();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [household?.id]);

  useEffect(() => {
    if (!household?.id || tab !== 'settlements') return;
    refreshSettlements(setFilter);
  }, [household?.id, tab, setFilter, refreshSettlements, refreshTick]);

  useEffect(() => {
    if (!household?.id || tab !== 'balances') return;
    refreshBalances();
  }, [household?.id, tab, refreshBalances, refreshTick]);

  useEffect(() => {
    if (!household?.id || tab !== 'insights') return;
    expenseReportService.getSummary({ scope: reportScope, months: reportMonths })
      .then((res) => setReport(res))
      .catch(() => setReport(null));
  }, [household?.id, tab, reportScope, reportMonths, refreshTick]);

  const handleFilterChange = useCallback((next) => {
    setFilters(next);
    refreshExpenses(next);
  }, [setFilters, refreshExpenses]);

  const handleClearFilters = useCallback(() => {
    const clean = {
      search: '', month: '', category: '', memberUserId: '',
      fromDate: '', toDate: '', mineOnly: false, includeReversed: false,
    };
    setFilters(clean);
    refreshExpenses(clean);
  }, [setFilters, refreshExpenses]);

  const mySettleSuggestion = useMemo(() => {
    return (balances?.suggestions || []).find(
      (s) => s.fromUserId === user?.id && Number(s.remainingAmount ?? s.amount) > 0
    ) || null;
  }, [balances?.suggestions, user?.id]);

  const handleSettlementAction = async (s, action) => {
    setBusy(true);
    try {
      if (action === 'confirm') {
        await settlementService.confirm(s.id);
        setConfirmTarget(null);
        showToast('Payment confirmed and posted to ledger.');
      } else if (action === 'reject') {
        await settlementService.reject(s.id);
        showToast('Payment record declined.');
      } else {
        await settlementService.cancel(s.id);
        showToast('Payment request cancelled.');
      }
      await refreshAll();
    } catch (err) {
      showToast(err?.message || 'Could not update settlement.', 'error');
    } finally {
      setBusy(false);
    }
  };

  if (!hhLoaded) {
    return (
      <div className="ex-page">
        <div className="ex-skel-row" style={{ height: 64 }} />
        <div className="ex-skel-row" style={{ height: 180 }} />
      </div>
    );
  }

  if (!household) {
    return (
      <div className="ex-page">
        <ExpenseEmptyState
          onCreateFlat={() => setCreateFlatOpen(true)}
          onJoinFlat={() => setJoinFlatOpen(true)}
        />
        <CreateHouseholdModal
          isOpen={createFlatOpen}
          onClose={() => setCreateFlatOpen(false)}
          onCreated={(c) => { setHousehold(c); refreshHousehold(); }}
        />
        <JoinHouseholdModal
          isOpen={joinFlatOpen}
          onClose={() => setJoinFlatOpen(false)}
          onSubmitted={() => refreshHousehold()}
        />
      </div>
    );
  }

  return (
    <div className="ex-page">
      <ExpenseHeader
        householdName={household.name}
        canSettle={Boolean(mySettleSuggestion)}
        onSettleUp={() => mySettleSuggestion && setSettleSuggestion(mySettleSuggestion)}
        onAddExpense={() => setAddOpen(true)}
      />

      <ExpenseSummary summary={summary} />

      <div className="ex-tabs" role="tablist" aria-label="Expense sections">
        {TABS.map((t) => {
          const active = tab === t.id;
          const badge = t.id === 'settlements' && summary?.pendingSettlements > 0 ? summary.pendingSettlements : 0;
          return (
            <button
              key={t.id}
              type="button"
              role="tab"
              aria-selected={active}
              className={`ex-tab ${active ? 'is-active' : ''}`}
              onClick={() => setTab(t.id)}
            >
              <span>{t.label}</span>
              {badge > 0 && <span className="ex-tab__badge">{badge}</span>}
              {active && (
                <motion.span
                  className="ex-tab__indicator"
                  layoutId="ex-tab-underline"
                  transition={{ type: 'spring', stiffness: 460, damping: 36 }}
                />
              )}
            </button>
          );
        })}
      </div>

      <AnimatePresence mode="wait">
        <motion.div
          key={tab}
          initial={{ opacity: 0, y: 6 }}
          animate={{ opacity: 1, y: 0 }}
          exit={{ opacity: 0, y: -4 }}
          transition={{ duration: 0.18 }}
          className="ex-panel"
        >
          {tab === 'expenses' && (
            <>
              <ExpenseFilters
                filters={filters}
                members={members}
                onChange={handleFilterChange}
                onClear={handleClearFilters}
              />
              <ExpenseList
                items={expenses}
                loading={loading}
                hasMore={hasMore}
                onLoadMore={() => refreshExpenses(filters, { append: true, cursor: nextCursor })}
                onOpen={(e) => setDetailId(e.id)}
                onAdd={() => setAddOpen(true)}
              />
            </>
          )}

          {tab === 'balances' && (
            <div className="bl-wrap">
              <BalanceSummary balances={balances} />
              <SettlementSuggestions
                suggestions={balances?.suggestions || []}
                currentUserId={user?.id}
                onSettle={(s) => setSettleSuggestion(s)}
              />
              <BalanceBreakdown />
            </div>
          )}

          {tab === 'settlements' && (
            <div className="st-wrap">
              <SettlementFilters value={setFilter} onChange={setSetFilter} />
              <SettlementHistory
                items={settlements}
                busy={busy}
                onRequestConfirm={(s) => setConfirmTarget(s)}
                onReject={(s) => handleSettlementAction(s, 'reject')}
                onCancel={(s) => handleSettlementAction(s, 'cancel')}
              />
            </div>
          )}

          {tab === 'insights' && (
            <div className="ei-wrap">
              <div className="ei-toolbar">
                <div className="ex-seg">
                  <button type="button" className={`ex-seg__btn ${reportScope === 'PERSONAL' ? 'is-active' : ''}`} onClick={() => setReportScope('PERSONAL')}>My spending</button>
                  <button type="button" className={`ex-seg__btn ${reportScope === 'HOUSEHOLD' ? 'is-active' : ''}`} onClick={() => setReportScope('HOUSEHOLD')}>Household spending</button>
                </div>
                <div className="ex-seg">
                  {[3, 6, 12].map((m) => (
                    <button key={m} type="button" className={`ex-seg__btn ${reportMonths === m ? 'is-active' : ''}`} onClick={() => setReportMonths(m)}>
                      Last {m}m
                    </button>
                  ))}
                </div>
              </div>

              <PersonalExpenseSummary report={report} />

              <div className="ei-grid">
                <CategoryDonutChart categories={report?.categories || []} />
                <MonthlySpendingChart monthly={report?.monthly || []} />
              </div>
            </div>
          )}
        </motion.div>
      </AnimatePresence>

      <AddExpenseModal
        isOpen={addOpen}
        members={members}
        currentUserId={user?.id}
        onClose={() => setAddOpen(false)}
        onCreated={() => {
          showToast('Expense saved.');
          refreshAll();
        }}
      />

      <EditExpenseModal
        expense={editTarget}
        onClose={() => setEditTarget(null)}
        onSaved={() => {
          showToast('Expense updated and balances recalculated.');
          refreshAll();
        }}
      />

      <ExpenseDetailsDrawer
        expenseId={detailId}
        onClose={() => setDetailId(null)}
        onEdit={(e) => { setDetailId(null); setEditTarget(e); }}
        onChanged={(msg) => {
          if (msg) showToast(msg);
          refreshAll();
        }}
      />

      <SettleUpModal
        isOpen={Boolean(settleSuggestion)}
        suggestion={settleSuggestion}
        onClose={() => setSettleSuggestion(null)}
        onSubmitted={() => {
          showToast('Payment recorded. Waiting for receiver confirmation.');
          refreshAll();
        }}
      />

      <ConfirmSettlementModal
        settlement={confirmTarget}
        busy={busy}
        onCancel={() => setConfirmTarget(null)}
        onConfirm={(s) => handleSettlementAction(s, 'confirm')}
      />
    </div>
  );
}
