import { useCallback, useEffect, useMemo, useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import { ChevronLeft, ChevronRight } from 'lucide-react';
import { useAuth } from '../../authentication/hooks/useAuth';
import { useHousehold } from '../../household/hooks/useHousehold';
import { CreateHouseholdModal } from '../../household/components/CreateHouseholdModal';
import { JoinHouseholdModal } from '../../household/components/JoinHouseholdModal';
import { useTasks } from '../hooks/useTasks';
import { taskService } from '../services/taskService';
import { taskReportService } from '../services/taskReportService';
import { taskRotationService } from '../../taskrotation/services/taskRotationService';
import { taskSwapService } from '../../taskswap/services/taskSwapService';
import { TASK_CATEGORIES } from '../utils/taskIcons';
import { TaskHeader } from '../components/TaskHeader';
import { TaskSummary } from '../components/TaskSummary';
import { TaskFilters } from '../components/TaskFilters';
import { TaskList } from '../components/TaskList';
import { TaskEmptyState } from '../components/TaskEmptyState';
import { AddTaskModal } from '../components/AddTaskModal';
import { EditTaskModal } from '../components/EditTaskModal';
import { TaskDetailsDrawer } from '../components/TaskDetailsDrawer';
import { RotationCard } from '../../taskrotation/components/RotationCard';
import { SwapRequestModal } from '../../taskswap/components/SwapRequestModal';
import { SwapRequestList } from '../../taskswap/components/SwapRequestList';
import { WeeklyCalendar } from '../../taskcalendar/components/WeeklyCalendar';
import { MonthlyCalendar } from '../../taskcalendar/components/MonthlyCalendar';
import { TaskInsightsSummary } from '../../taskinsights/components/TaskInsightsSummary';
import { TaskCompletionChart } from '../../taskinsights/components/TaskCompletionChart';
import { MemberContributionChart } from '../../taskinsights/components/MemberContributionChart';
import '../styles/task.css';
import '../styles/taskList.css';
import '../styles/taskModal.css';
import '../../taskrotation/styles/taskRotation.css';
import '../../taskswap/styles/taskSwap.css';
import '../../taskcalendar/styles/taskCalendar.css';
import '../../taskinsights/styles/taskInsights.css';

function getMonday(date) {
  const d = new Date(date.getFullYear(), date.getMonth(), date.getDate());
  const day = (d.getDay() + 6) % 7;
  d.setDate(d.getDate() - day);
  return d;
}

const TABS = [
  { id: 'mine', label: 'My Tasks' },
  { id: 'all', label: 'All Tasks' },
  { id: 'calendar', label: 'Calendar' },
  { id: 'rotations', label: 'Rotations' },
  { id: 'insights', label: 'Insights' },
];

export function TasksPage() {
  const { user } = useAuth();
  const { household, loaded: hhLoaded, isAdmin, setHousehold, refreshHousehold } = useHousehold();
  const {
    tasks,
    summary,
    schedules,
    swaps,
    loading,
    refreshTick,
    activeFilters,
    setActiveFilters,
    showToast,
    refreshTasks,
    refreshSchedules,
    refreshSwaps,
    refreshAll,
  } = useTasks();

  const [tab, setTab] = useState('mine');
  const [addOpen, setAddOpen] = useState(false);
  const [addInitialDate, setAddInitialDate] = useState('');
  const [detailTaskId, setDetailTaskId] = useState(null);
  const [editTask, setEditTask] = useState(null);
  const [swapOfferTask, setSwapOfferTask] = useState(null);
  const [expandedScheduleId, setExpandedScheduleId] = useState(null);
  const [swapBusy, setSwapBusy] = useState(false);

  const [createFlatOpen, setCreateFlatOpen] = useState(false);
  const [joinFlatOpen, setJoinFlatOpen] = useState(false);

  // Calendar state
  const [calMode, setCalMode] = useState('week'); // week | month
  const [weekStart, setWeekStart] = useState(() => getMonday(new Date()));
  const [monthDate, setMonthDate] = useState(() => new Date(new Date().getFullYear(), new Date().getMonth(), 1));
  const [calTasks, setCalTasks] = useState([]);
  const [calMember, setCalMember] = useState('');
  const [calCategory, setCalCategory] = useState('');
  const [calMineOnly, setCalMineOnly] = useState(false);

  // Insights state
  const [reportPeriod, setReportPeriod] = useState('THIS_MONTH');
  const [report, setReport] = useState(null);

  const members = useMemo(() => household?.members || [], [household?.members]);

  // Keep task scope synced with active tab
  useEffect(() => {
    if (!household?.id) return;
    if (tab === 'mine' || tab === 'all') {
      const scope = tab === 'mine' ? 'MINE' : 'ALL';
      const next = { ...activeFilters, scope };
      setActiveFilters(next);
      refreshTasks(next);
    }
    if (tab === 'rotations') {
      refreshSchedules();
    }
    if (tab === 'mine') {
      refreshSwaps();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [tab, household?.id]);

  // Refetch tasks whenever filters change while on mine/all
  const handleFilterChange = useCallback((next) => {
    setActiveFilters(next);
    refreshTasks(next);
  }, [setActiveFilters, refreshTasks]);

  // Load calendar window
  useEffect(() => {
    if (!household?.id || tab !== 'calendar') return;
    let from;
    let to;
    if (calMode === 'week') {
      from = new Date(weekStart.getTime());
      to = new Date(weekStart.getTime());
      to.setDate(to.getDate() + 7);
    } else {
      from = new Date(monthDate.getFullYear(), monthDate.getMonth(), 1);
      to = new Date(monthDate.getFullYear(), monthDate.getMonth() + 1, 1);
    }
    taskService.getCalendar({
      from: from.toISOString(),
      to: to.toISOString(),
      assigneeUserId: calMember || undefined,
      category: calCategory || undefined,
      mineOnly: calMineOnly,
    })
      .then((list) => setCalTasks(Array.isArray(list) ? list : []))
      .catch(() => setCalTasks([]));
  }, [household?.id, tab, calMode, weekStart, monthDate, calMember, calCategory, calMineOnly, refreshTick]);

  // Load insights report
  useEffect(() => {
    if (!household?.id || tab !== 'insights') return;
    taskReportService.getSummary(reportPeriod)
      .then((res) => setReport(res))
      .catch(() => setReport(null));
  }, [household?.id, tab, reportPeriod, refreshTick]);

  const handleToggleComplete = async (task) => {
    try {
      if (task.status === 'COMPLETED') {
        await taskService.reopen(task.id);
        showToast(`Reopened "${task.title}".`);
      } else {
        await taskService.complete(task.id);
        showToast(`Completed "${task.title}".`, {
          undoLabel: 'Undo',
          onUndo: async () => {
            try {
              await taskService.reopen(task.id);
              await refreshAll();
              showToast('Task reopened.');
            } catch (err) {
              showToast(err?.message || 'Could not undo completion.', { variant: 'error' });
            }
          },
        });
      }
      await refreshAll();
    } catch (err) {
      showToast(err?.message || 'Could not update task.', { variant: 'error' });
    }
  };

  const handleClaim = async (task) => {
    try {
      await taskService.claim(task.id);
      showToast(`You claimed "${task.title}".`);
      await refreshAll();
    } catch (err) {
      showToast(err?.message || 'Could not claim task.', { variant: 'error' });
    }
  };

  const handleDelete = async (task) => {
    try {
      await taskService.remove(task.id, 'THIS_OCCURRENCE');
      showToast(`Deleted "${task.title}".`);
      await refreshAll();
    } catch (err) {
      showToast(err?.message || 'Could not delete task.', { variant: 'error' });
    }
  };

  const handleSwapAction = async (swap, action) => {
    setSwapBusy(true);
    try {
      if (action === 'accept') {
        await taskSwapService.accept(swap.id);
        showToast('Task swap accepted.');
      } else if (action === 'reject') {
        await taskSwapService.reject(swap.id);
        showToast('Swap request declined.');
      } else {
        await taskSwapService.cancel(swap.id);
        showToast('Swap request cancelled.');
      }
      await refreshAll();
    } catch (err) {
      showToast(err?.message || 'Swap action failed.', { variant: 'error' });
    } finally {
      setSwapBusy(false);
    }
  };

  const handleScheduleAction = async (sched, action) => {
    try {
      if (action === 'pause') await taskRotationService.pause(sched.id);
      else if (action === 'resume') await taskRotationService.resume(sched.id);
      else if (action === 'end') await taskRotationService.end(sched.id);
      showToast(`Rotation ${action === 'pause' ? 'paused' : action === 'resume' ? 'resumed' : 'ended'}.`);
      await refreshAll();
    } catch (err) {
      showToast(err?.message || 'Could not update schedule.', { variant: 'error' });
    }
  };

  if (!hhLoaded) {
    return (
      <div className="tk-page">
        <div className="tk-skel-row" style={{ height: 64 }} />
        <div className="tk-skel-row" style={{ height: 180 }} />
      </div>
    );
  }

  if (!household) {
    return (
      <div className="tk-page">
        <TaskEmptyState
          onCreateFlat={() => setCreateFlatOpen(true)}
          onJoinFlat={() => setJoinFlatOpen(true)}
        />
        <CreateHouseholdModal
          isOpen={createFlatOpen}
          onClose={() => setCreateFlatOpen(false)}
          onCreated={(created) => {
            setHousehold(created);
            refreshHousehold();
          }}
        />
        <JoinHouseholdModal
          isOpen={joinFlatOpen}
          onClose={() => setJoinFlatOpen(false)}
          onSubmitted={() => refreshHousehold()}
        />
      </div>
    );
  }

  const calTitle = calMode === 'week'
    ? (() => {
        const end = new Date(weekStart.getTime());
        end.setDate(end.getDate() + 6);
        return `${weekStart.toLocaleDateString('en-IN', { day: 'numeric', month: 'short' })} – ${end.toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' })}`;
      })()
    : monthDate.toLocaleDateString('en-IN', { month: 'long', year: 'numeric' });

  return (
    <div className="tk-page">
      <TaskHeader
        householdName={household.name}
        onAddTask={() => {
          setAddInitialDate('');
          setAddOpen(true);
        }}
      />

      <TaskSummary summary={summary} />

      <div className="tk-tabs" role="tablist" aria-label="Task sections">
        {TABS.map((t) => {
          const active = tab === t.id;
          const badge = t.id === 'mine' && summary?.pendingSwapsForMe > 0 ? summary.pendingSwapsForMe : 0;
          return (
            <button
              key={t.id}
              type="button"
              role="tab"
              aria-selected={active}
              className={`tk-tab ${active ? 'is-active' : ''}`}
              onClick={() => setTab(t.id)}
            >
              <span>{t.label}</span>
              {badge > 0 && <span className="tk-tab__badge">{badge}</span>}
              {active && (
                <motion.span
                  className="tk-tab__indicator"
                  layoutId="tk-tab-underline"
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
          className="tk-tab-panel"
        >
          {(tab === 'mine' || tab === 'all') && (
            <>
              {tab === 'mine' && (
                <SwapRequestList
                  swaps={swaps}
                  busy={swapBusy}
                  onAccept={(s) => handleSwapAction(s, 'accept')}
                  onReject={(s) => handleSwapAction(s, 'reject')}
                  onCancel={(s) => handleSwapAction(s, 'cancel')}
                />
              )}

              <TaskFilters
                filters={activeFilters}
                members={members}
                showMemberFilter={tab === 'all'}
                onChange={handleFilterChange}
              />

              <TaskList
                tasks={tasks}
                loading={loading}
                isAdmin={isAdmin}
                emptyTitle={tab === 'mine' ? 'All caught up on your tasks' : 'No household tasks found'}
                emptyDescription={tab === 'mine'
                  ? 'Add a task for yourself or check All Tasks to claim an unassigned chore.'
                  : 'Try adjusting your filters or create a new task for your household.'}
                onOpenDetails={(t) => setDetailTaskId(t.id)}
                onToggleComplete={handleToggleComplete}
                onClaim={handleClaim}
                onRequestSwap={(t) => setSwapOfferTask(t)}
                onDelete={handleDelete}
                onAddTask={() => { setAddInitialDate(''); setAddOpen(true); }}
              />
            </>
          )}

          {tab === 'calendar' && (
            <div className="tc-container">
              <div className="tc-toolbar">
                <div className="tc-nav">
                  <button
                    type="button"
                    className="tk-btn-secondary-sm"
                    onClick={() => {
                      setWeekStart(getMonday(new Date()));
                      setMonthDate(new Date(new Date().getFullYear(), new Date().getMonth(), 1));
                    }}
                  >
                    Today
                  </button>
                  <button
                    type="button"
                    className="tk-icon-btn"
                    aria-label="Previous"
                    onClick={() => {
                      if (calMode === 'week') {
                        const d = new Date(weekStart.getTime());
                        d.setDate(d.getDate() - 7);
                        setWeekStart(d);
                      } else {
                        setMonthDate(new Date(monthDate.getFullYear(), monthDate.getMonth() - 1, 1));
                      }
                    }}
                  >
                    <ChevronLeft size={16} />
                  </button>
                  <button
                    type="button"
                    className="tk-icon-btn"
                    aria-label="Next"
                    onClick={() => {
                      if (calMode === 'week') {
                        const d = new Date(weekStart.getTime());
                        d.setDate(d.getDate() + 7);
                        setWeekStart(d);
                      } else {
                        setMonthDate(new Date(monthDate.getFullYear(), monthDate.getMonth() + 1, 1));
                      }
                    }}
                  >
                    <ChevronRight size={16} />
                  </button>
                  <h2 className="tc-title">{calTitle}</h2>
                </div>

                <div className="tc-controls">
                  <select className="tk-select" value={calMember} onChange={(e) => setCalMember(e.target.value)}>
                    <option value="">All members</option>
                    {members.map((m) => <option key={m.userId} value={m.userId}>{m.displayName}</option>)}
                  </select>
                  <select className="tk-select" value={calCategory} onChange={(e) => setCalCategory(e.target.value)}>
                    <option value="">All categories</option>
                    {TASK_CATEGORIES.map((c) => <option key={c.code} value={c.code}>{c.label}</option>)}
                  </select>
                  <button
                    type="button"
                    className={`tk-toggle-chip ${calMineOnly ? 'is-active' : ''}`}
                    onClick={() => setCalMineOnly((v) => !v)}
                  >
                    My tasks
                  </button>
                  <div className="tk-seg">
                    <button type="button" className={`tk-seg__btn ${calMode === 'week' ? 'is-active' : ''}`} onClick={() => setCalMode('week')}>Week</button>
                    <button type="button" className={`tk-seg__btn ${calMode === 'month' ? 'is-active' : ''}`} onClick={() => setCalMode('month')}>Month</button>
                  </div>
                </div>
              </div>

              {calMode === 'week' ? (
                <WeeklyCalendar
                  weekStart={weekStart}
                  tasks={calTasks}
                  onSelectTask={(t) => setDetailTaskId(t.id)}
                  onPickDate={(dateStr) => { setAddInitialDate(dateStr); setAddOpen(true); }}
                />
              ) : (
                <MonthlyCalendar
                  monthDate={monthDate}
                  tasks={calTasks}
                  onSelectTask={(t) => setDetailTaskId(t.id)}
                  onPickDate={(dateStr) => { setAddInitialDate(dateStr); setAddOpen(true); }}
                />
              )}
            </div>
          )}

          {tab === 'rotations' && (
            <div className="tr-list">
              {schedules.length === 0 ? (
                <div className="tk-empty-box">
                  <p className="tk-empty-box__title">No recurring schedules yet</p>
                  <p className="tk-empty-box__desc">
                    Use Add task with Repeat or Automatic rotation to distribute recurring chores automatically.
                  </p>
                  <button type="button" className="tk-btn-secondary" onClick={() => { setAddInitialDate(''); setAddOpen(true); }}>
                    Add recurring task
                  </button>
                </div>
              ) : (
                schedules.map((s) => (
                  <RotationCard
                    key={s.id}
                    schedule={s}
                    isAdmin={isAdmin}
                    expanded={expandedScheduleId === s.id}
                    onToggleExpand={() => setExpandedScheduleId((cur) => (cur === s.id ? null : s.id))}
                    onPause={(it) => handleScheduleAction(it, 'pause')}
                    onResume={(it) => handleScheduleAction(it, 'resume')}
                    onEnd={(it) => handleScheduleAction(it, 'end')}
                  />
                ))
              )}
            </div>
          )}

          {tab === 'insights' && (
            <div className="ti-wrap">
              <div className="ti-toolbar">
                <div className="tk-seg">
                  {[
                    { id: 'THIS_WEEK', label: 'This week' },
                    { id: 'THIS_MONTH', label: 'This month' },
                    { id: 'LAST_MONTH', label: 'Last month' },
                  ].map((p) => (
                    <button
                      key={p.id}
                      type="button"
                      className={`tk-seg__btn ${reportPeriod === p.id ? 'is-active' : ''}`}
                      onClick={() => setReportPeriod(p.id)}
                    >
                      {p.label}
                    </button>
                  ))}
                </div>
              </div>

              <TaskInsightsSummary report={report} />

              <div className="ti-grid">
                <TaskCompletionChart report={report} />
                <MemberContributionChart members={report?.members || []} />
              </div>

              {report?.categories?.length > 0 && (
                <div className="ti-card">
                  <h3 className="ti-card__title">Category distribution</h3>
                  <div className="ti-cats">
                    {report.categories.map((c) => (
                      <div key={c.category} className="ti-cat-chip">
                        <span>{c.label}</span>
                        <strong>{c.completedCount}/{c.totalCount}</strong>
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </div>
          )}
        </motion.div>
      </AnimatePresence>

      <AddTaskModal
        isOpen={addOpen}
        initialDateStr={addInitialDate}
        members={members}
        isAdmin={isAdmin}
        onClose={() => setAddOpen(false)}
        onCreated={() => {
          showToast('Task created.');
          refreshAll();
        }}
      />

      <EditTaskModal
        task={editTask}
        isAdmin={isAdmin}
        onClose={() => setEditTask(null)}
        onSaved={() => {
          showToast('Task updated.');
          refreshAll();
        }}
      />

      <TaskDetailsDrawer
        taskId={detailTaskId}
        members={members}
        onClose={() => setDetailTaskId(null)}
        onEdit={(t) => { setDetailTaskId(null); setEditTask(t); }}
        onSwap={(t) => { setDetailTaskId(null); setSwapOfferTask(t); }}
        onChanged={(msg) => {
          if (msg) showToast(msg);
          refreshAll();
        }}
      />

      <SwapRequestModal
        offeredTask={swapOfferTask}
        members={members}
        currentUserId={user?.id}
        onClose={() => setSwapOfferTask(null)}
        onSubmitted={() => {
          showToast('Task swap request sent.');
          refreshAll();
        }}
      />
    </div>
  );
}
