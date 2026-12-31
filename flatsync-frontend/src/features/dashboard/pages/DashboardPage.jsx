import { useCallback, useEffect, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../authentication/hooks/useAuth';
import { useDashboard } from '../hooks/useDashboard';
import { useDashboardAttention } from '../hooks/useDashboardAttention';
import { useDashboardFinancials } from '../hooks/useDashboardFinancials';
import { useWeeklyPlanner } from '../hooks/useWeeklyPlanner';
import { getAttentionRoute } from '../utils/dashboardNavigation';
import { DailySummary } from '../components/DailySummary';
import { AttentionSection } from '../components/AttentionSection';
import { FinancialOverview } from '../components/FinancialOverview';
import { WeeklyPlanner } from '../components/WeeklyPlanner';
import { DashboardSkeleton } from '../components/DashboardSkeleton';
import { taskService } from '../../task/services/taskService';
import { taskSwapService } from '../../taskswap/services/taskSwapService';
import { TaskDetailsDrawer } from '../../task/components/TaskDetailsDrawer';
import { settlementService } from '../../settlement/services/settlementService';
import { ConfirmSettlementModal } from '../../settlement/components/ConfirmSettlementModal';
import { ExpenseDetailsDrawer } from '../../expense/components/ExpenseDetailsDrawer';
import { householdJoinRequestService } from '../../household/services/householdJoinRequestService';
import { householdMemberService } from '../../household/services/householdMemberService';
import { useHouseholdContext } from '../../household/context/HouseholdContext';
import { useTaskContext } from '../../task/context/TaskContext';
import { useExpenseContext } from '../../expense/context/ExpenseContext';
import '../styles/dashboard.css';
import '../styles/dashboardGreeting.css';
import '../styles/dashboardAttention.css';
import '../styles/dashboardFinancial.css';
import '../styles/dashboardPlanner.css';

export function DashboardPage() {
  const navigate = useNavigate();
  const { refreshHousehold } = useHouseholdContext();
  const { refreshAll: refreshTaskModule } = useTaskContext();
  const { refreshAll: refreshExpenseModule } = useExpenseContext();

  const {
    summary,
    summaryLoading,
    summaryError,
    bootstrapLoading,
    initialAttention,
    initialFinancial,
    initialPlanner,
    attentionTick,
    financialTick,
    plannerTick,
    refreshSummary,
    triggerAttentionRefresh,
    triggerFinancialRefresh,
    triggerPlannerRefresh,
    retryBootstrap,
  } = useDashboard();

  const { user } = useAuth();
  const attention = useDashboardAttention({ initialData: initialAttention, refreshTick: attentionTick, userId: user?.id });
  const financial = useDashboardFinancials({ initialData: initialFinancial, refreshTick: financialTick, userId: user?.id });
  const planner = useWeeklyPlanner({ initialData: initialPlanner, refreshTick: plannerTick, userId: user?.id });

  const [busyItemId, setBusyItemId] = useState(null);
  const [busyTaskId, setBusyTaskId] = useState(null);
  const [toast, setToast] = useState(null);
  const toastTimerRef = useRef(null);

  // Reused existing modals/drawers for authentic business validations
  const [reviewSettlement, setReviewSettlement] = useState(null);
  const [settlementBusy, setSettlementBusy] = useState(false);
  const [reviewExpenseId, setReviewExpenseId] = useState(null);
  const [detailTaskId, setDetailTaskId] = useState(null);
  const [inlineReviewItem, setInlineReviewItem] = useState(null);
  const [inlineBusy, setInlineBusy] = useState(false);

  const showToast = useCallback((message, { variant = 'info', onUndo = null } = {}) => {
    setToast({ message, variant, onUndo });
    clearTimeout(toastTimerRef.current);
    toastTimerRef.current = setTimeout(() => setToast(null), onUndo ? 5500 : 3800);
  }, []);

  useEffect(() => () => clearTimeout(toastTimerRef.current), []);

  const syncAfterTaskChange = useCallback(() => {
    refreshSummary();
    triggerAttentionRefresh();
    triggerPlannerRefresh();
    refreshTaskModule();
  }, [refreshSummary, triggerAttentionRefresh, triggerPlannerRefresh, refreshTaskModule]);

  const syncAfterFinanceChange = useCallback(() => {
    refreshSummary();
    triggerAttentionRefresh();
    triggerFinancialRefresh();
    refreshExpenseModule();
  }, [refreshSummary, triggerAttentionRefresh, triggerFinancialRefresh, refreshExpenseModule]);

  const handleCompleteTask = useCallback(async (taskId, title, fromAttentionId = null) => {
    setBusyTaskId(taskId);
    if (fromAttentionId) setBusyItemId(fromAttentionId);
    try {
      await taskService.complete(taskId, null);
      if (fromAttentionId) attention.removeItemOptimistically(fromAttentionId);
      syncAfterTaskChange();
      showToast(`Completed "${title}".`, {
        onUndo: async () => {
          try {
            await taskService.reopen(taskId);
            syncAfterTaskChange();
            showToast(`Reopened "${title}".`);
          } catch (err) {
            showToast(err?.message || 'Unable to undo task completion.', { variant: 'error' });
          }
        },
      });
    } catch (err) {
      showToast(err?.message || 'Could not complete task.', { variant: 'error' });
    } finally {
      setBusyTaskId(null);
      setBusyItemId(null);
    }
  }, [attention, showToast, syncAfterTaskChange]);

  const handleReopenTask = useCallback(async (task) => {
    if (!task?.id) return;
    setBusyTaskId(task.id);
    try {
      await taskService.reopen(task.id);
      syncAfterTaskChange();
      showToast(`Reopened "${task.title}".`);
    } catch (err) {
      showToast(err?.message || 'Could not reopen task.', { variant: 'error' });
    } finally {
      setBusyTaskId(null);
    }
  }, [showToast, syncAfterTaskChange]);

  const handleAttentionAction = useCallback(async (item) => {
    if (!item) return;

    if (item.actionType === 'COMPLETE_TASK' && item.referenceId) {
      await handleCompleteTask(item.referenceId, item.title, item.id);
      return;
    }

    if (item.actionType === 'REVIEW_SETTLEMENT' && item.referenceId) {
      setBusyItemId(item.id);
      try {
        const list = await settlementService.list('PENDING_CONFIRMATION');
        const found = (Array.isArray(list) ? list : []).find((s) => s.id === item.referenceId);
        if (found) {
          setReviewSettlement(found);
        } else {
          navigate('/expenses');
        }
      } catch {
        navigate('/expenses');
      } finally {
        setBusyItemId(null);
      }
      return;
    }

    if (item.actionType === 'REVIEW_PAYER_EXPENSE' && item.referenceId) {
      setReviewExpenseId(item.referenceId);
      return;
    }

    if (item.actionType === 'RESPOND_SWAP'
      || item.actionType === 'REVIEW_JOIN_REQUEST'
      || item.actionType === 'REVIEW_ADMIN_TRANSFER') {
      setInlineReviewItem(item);
      return;
    }

    navigate(getAttentionRoute(item));
  }, [handleCompleteTask, navigate]);

  const handleConfirmSettlement = useCallback(async (settlement) => {
    setSettlementBusy(true);
    try {
      await settlementService.confirm(settlement.id, 'Confirmed from dashboard');
      setReviewSettlement(null);
      syncAfterFinanceChange();
      showToast('Payment confirmed and balances updated.');
    } catch (err) {
      showToast(err?.message || 'Could not confirm payment.', { variant: 'error' });
    } finally {
      setSettlementBusy(false);
    }
  }, [showToast, syncAfterFinanceChange]);

  const handleInlineDecision = useCallback(async (decision) => {
    const item = inlineReviewItem;
    if (!item) return;
    setInlineBusy(true);
    try {
      if (item.actionType === 'RESPOND_SWAP') {
        if (decision === 'accept') {
          await taskSwapService.accept(item.referenceId);
          showToast('Task swap accepted.');
        } else {
          await taskSwapService.reject(item.referenceId);
          showToast('Task swap declined.');
        }
        syncAfterTaskChange();
      } else if (item.actionType === 'REVIEW_JOIN_REQUEST') {
        await householdJoinRequestService.review(
          item.secondaryReferenceId,
          item.referenceId,
          decision === 'accept' ? 'APPROVE' : 'REJECT'
        );
        showToast(decision === 'accept' ? 'Member approved.' : 'Join request declined.');
        refreshHousehold();
        triggerAttentionRefresh();
        refreshSummary();
      } else if (item.actionType === 'REVIEW_ADMIN_TRANSFER') {
        await householdMemberService.respondToTransfer(
          item.referenceId,
          decision === 'accept' ? 'ACCEPT' : 'REJECT'
        );
        showToast(decision === 'accept' ? 'You are now the household admin.' : 'Transfer declined.');
        refreshHousehold();
        triggerAttentionRefresh();
        refreshSummary();
      }
      setInlineReviewItem(null);
    } catch (err) {
      showToast(err?.message || 'Action could not be completed.', { variant: 'error' });
    } finally {
      setInlineBusy(false);
    }
  }, [inlineReviewItem, refreshHousehold, refreshSummary, showToast, syncAfterTaskChange, triggerAttentionRefresh]);

  if (bootstrapLoading && !summary) {
    return <DashboardSkeleton />;
  }

  return (
    <div className="db-page">
      {/* 1. Personalised Daily Summary */}
      <DailySummary
        summary={summary}
        loading={summaryLoading}
        error={summaryError}
        onRetry={retryBootstrap}
      />

      {/* 2. Needs Your Attention */}
      <AttentionSection
        items={attention.items}
        totalCount={attention.totalCount}
        hasMore={attention.hasMore}
        expanded={attention.expanded}
        loading={attention.loading}
        error={attention.error}
        busyItemId={busyItemId}
        onToggleExpand={attention.toggleExpand}
        onAction={handleAttentionAction}
        onRetry={attention.refetch}
      />

      {/* 3. Financial Overview (conditionally hidden when no household / restricted former member) */}
      <FinancialOverview
        data={financial.data}
        months={financial.months}
        scope={financial.scope}
        loading={financial.loading}
        switching={financial.switching}
        error={financial.error}
        onChangeMonths={financial.changeMonths}
        onChangeScope={financial.changeScope}
        onRetry={() => financial.refetch({ isSwitch: false })}
      />

      {/* 4. Weekly Planner (conditionally hidden when no active household) */}
      <WeeklyPlanner
        data={planner.data}
        days={planner.days}
        selectedDay={planner.selectedDay}
        selectedDate={planner.selectedDate}
        loading={planner.loading}
        error={planner.error}
        busyTaskId={busyTaskId}
        onSelectDate={planner.setSelectedDate}
        onPrevWeek={planner.goPrevWeek}
        onNextWeek={planner.goNextWeek}
        onToday={planner.goToday}
        onCompleteTask={(task) => handleCompleteTask(task.id, task.title)}
        onReopenTask={handleReopenTask}
        onOpenTaskDetails={(task) => setDetailTaskId(task.id)}
        onRetry={planner.refetch}
      />

      {/* Reused existing confirmation & detail drawers */}
      <ConfirmSettlementModal
        settlement={reviewSettlement}
        busy={settlementBusy}
        onCancel={() => !settlementBusy && setReviewSettlement(null)}
        onConfirm={handleConfirmSettlement}
      />

      <ExpenseDetailsDrawer
        expenseId={reviewExpenseId}
        onClose={() => setReviewExpenseId(null)}
        onEdit={() => {
          setReviewExpenseId(null);
          navigate('/expenses');
        }}
        onChanged={(msg) => {
          syncAfterFinanceChange();
          if (msg) showToast(msg);
        }}
      />

      <TaskDetailsDrawer
        taskId={detailTaskId}
        onClose={() => setDetailTaskId(null)}
        onEdit={() => {
          setDetailTaskId(null);
          navigate('/tasks');
        }}
        onSwap={() => {
          setDetailTaskId(null);
          navigate('/tasks');
        }}
        onChanged={(msg) => {
          syncAfterTaskChange();
          if (msg) showToast(msg);
        }}
      />

      {inlineReviewItem && createPortal(
        <div
          className="db-modal-backdrop"
          role="dialog"
          aria-modal="true"
          aria-labelledby="db-inline-title"
          onClick={() => !inlineBusy && setInlineReviewItem(null)}
        >
          <div className="db-modal-card" onClick={(e) => e.stopPropagation()}>
            <h3 id="db-inline-title" className="db-modal-title">{inlineReviewItem.title}</h3>
            <p className="db-modal-body">{inlineReviewItem.subtitle}</p>
            <div className="db-modal-foot">
              <button
                type="button"
                className="db-btn-secondary"
                disabled={inlineBusy}
                onClick={() => setInlineReviewItem(null)}
              >
                Cancel
              </button>
              <button
                type="button"
                className="db-btn-danger-outline"
                disabled={inlineBusy}
                onClick={() => handleInlineDecision('reject')}
              >
                Decline
              </button>
              <button
                type="button"
                className="db-btn-primary"
                disabled={inlineBusy}
                onClick={() => handleInlineDecision('accept')}
              >
                {inlineBusy
                  ? 'Saving…'
                  : inlineReviewItem.actionType === 'REVIEW_JOIN_REQUEST'
                    ? 'Approve'
                    : 'Accept'}
              </button>
            </div>
          </div>
        </div>,
        document.body
      )}

      {toast && createPortal(
        <div className={`db-toast ${toast.variant === 'error' ? 'is-error' : ''}`} role="status">
          <span>{toast.message}</span>
          {toast.onUndo && (
            <button
              type="button"
              className="db-toast__undo"
              onClick={() => {
                const fn = toast.onUndo;
                clearTimeout(toastTimerRef.current);
                setToast(null);
                fn();
              }}
            >
              Undo
            </button>
          )}
        </div>,
        document.body
      )}
    </div>
  );
}
