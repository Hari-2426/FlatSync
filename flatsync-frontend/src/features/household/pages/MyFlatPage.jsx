import { useCallback, useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { Shield } from 'lucide-react';
import { useHousehold } from '../hooks/useHousehold';
import { householdService } from '../services/householdService';
import { householdMemberService } from '../services/householdMemberService';
import { householdJoinRequestService } from '../services/householdJoinRequestService';
import { FlatmateProfileModal } from '../../flatmate/components/FlatmateProfileModal';
import { GroupCompatibilityModal } from '../../groupcompatibility/components/GroupCompatibilityModal';
import { HouseholdEmptyState } from '../components/HouseholdEmptyState';
import { HouseholdHeader } from '../components/HouseholdHeader';
import { HouseholdOverview } from '../components/HouseholdOverview';
import { HouseholdMemberList } from '../components/HouseholdMemberList';
import { JoinRequestCard } from '../components/JoinRequestCard';
import { HouseholdRules } from '../components/HouseholdRules';
import { HouseholdActivityFeed } from '../components/HouseholdActivityFeed';
import { CreateHouseholdModal } from '../components/CreateHouseholdModal';
import { JoinHouseholdModal } from '../components/JoinHouseholdModal';
import { InviteMemberModal } from '../components/InviteMemberModal';
import { RemoveMemberModal } from '../components/RemoveMemberModal';
import { LeaveHouseholdModal } from '../components/LeaveHouseholdModal';
import { TransferAdminModal } from '../components/TransferAdminModal';
import '../styles/household.css';
import '../styles/householdMembers.css';
import '../styles/householdRequests.css';
import '../styles/householdRules.css';
import '../styles/householdModal.css';
import '../../groupcompatibility/styles/groupCompatibility.css';

export function MyFlatPage() {
  const navigate = useNavigate();
  const {
    household,
    setHousehold,
    pendingInvitations,
    myJoinRequests,
    pendingTransfer,
    loaded,
    isAdmin,
    showToast,
    refreshHousehold,
  } = useHousehold();

  const [tab, setTab] = useState('overview');
  const [createOpen, setCreateOpen] = useState(false);
  const [joinOpen, setJoinOpen] = useState(false);
  const [inviteOpen, setInviteOpen] = useState(false);
  const [joinTokenForModal, setJoinTokenForModal] = useState('');
  const [removeTarget, setRemoveTarget] = useState(null);
  const [leaveOpen, setLeaveOpen] = useState(false);
  const [archiveMode, setArchiveMode] = useState(false);
  const [transferOpen, setTransferOpen] = useState(false);
  const [busy, setBusy] = useState(false);

  const [joinRequests, setJoinRequests] = useState([]);
  const [reqLoading, setReqLoading] = useState(false);
  const [profilePreviewId, setProfilePreviewId] = useState(null);
  const [compatModal, setCompatModal] = useState(null);

  const loadJoinRequests = useCallback(async () => {
    if (!household?.id || !isAdmin) return;
    setReqLoading(true);
    try {
      const list = await householdJoinRequestService.listForHousehold(household.id);
      setJoinRequests(Array.isArray(list) ? list : []);
    } catch {
      setJoinRequests([]);
    } finally {
      setReqLoading(false);
    }
  }, [household?.id, isAdmin]);

  useEffect(() => {
    if (household?.id && isAdmin && (tab === 'requests' || tab === 'overview')) {
      loadJoinRequests();
    }
  }, [household?.id, isAdmin, tab, loadJoinRequests]);

  const tabs = useMemo(() => {
    const base = [
      { id: 'overview', label: 'Overview' },
      { id: 'members', label: 'Members' },
    ];
    if (isAdmin) {
      base.push({
        id: 'requests',
        label: 'Join Requests',
        count: joinRequests.length || household?.pendingJoinRequestsCount || 0,
      });
    }
    base.push({ id: 'rules', label: 'House Rules' });
    base.push({ id: 'activity', label: 'Activity' });
    return base;
  }, [isAdmin, joinRequests.length, household?.pendingJoinRequestsCount]);

  const handleReviewRequest = async (req, action) => {
    setBusy(true);
    try {
      await householdJoinRequestService.review(household.id, req.id, action);
      setJoinRequests((prev) => prev.filter((r) => r.id !== req.id));
      await refreshHousehold();
      showToast(action === 'APPROVE'
        ? `${req.applicantName} joined the flat.`
        : 'Join request declined.');
    } catch (err) {
      showToast(err?.message || 'Could not process join request.', 'error');
    } finally {
      setBusy(false);
    }
  };

  const handleRemoveMember = async () => {
    if (!removeTarget) return;
    setBusy(true);
    try {
      await householdMemberService.remove(household.id, removeTarget.userId);
      setRemoveTarget(null);
      await refreshHousehold();
      showToast(`${removeTarget.displayName} was removed.`);
    } catch (err) {
      showToast(err?.message || 'Could not remove member.', 'error');
    } finally {
      setBusy(false);
    }
  };

  const handleLeaveOrArchive = async () => {
    setBusy(true);
    try {
      if (archiveMode) {
        await householdService.archive(household.id);
        showToast('Household archived.');
      } else {
        await householdMemberService.leave(household.id);
        showToast('You left the household.');
      }
      setLeaveOpen(false);
      await refreshHousehold();
    } catch (err) {
      showToast(err?.message || 'Could not complete action.', 'error');
    } finally {
      setBusy(false);
    }
  };

  const handleTransferSubmit = async (targetUserId) => {
    setBusy(true);
    try {
      await householdMemberService.requestAdminTransfer(household.id, targetUserId);
      setTransferOpen(false);
      await refreshHousehold();
      showToast('Admin transfer request sent.');
    } catch (err) {
      showToast(err?.message || 'Could not send transfer request.', 'error');
    } finally {
      setBusy(false);
    }
  };

  const handleRespondTransfer = async (action) => {
    if (!pendingTransfer?.id) return;
    setBusy(true);
    try {
      await householdMemberService.respondToTransfer(pendingTransfer.id, action);
      await refreshHousehold();
      showToast(action === 'ACCEPT' ? 'You are now the household admin.' : 'Transfer declined.');
    } catch (err) {
      showToast(err?.message || 'Could not respond to transfer.', 'error');
    } finally {
      setBusy(false);
    }
  };

  if (!loaded) {
    return (
      <div className="hh-page">
        <div className="hh-skel hh-skel--header" />
        <div className="hh-skel hh-skel--card" />
      </div>
    );
  }

  // Empty state: user does not belong to an active household
  if (!household) {
    return (
      <div className="hh-page">
        <HouseholdEmptyState
          onCreate={() => setCreateOpen(true)}
          onJoin={() => { setJoinTokenForModal(''); setJoinOpen(true); }}
        />

        {(pendingInvitations.length > 0 || myJoinRequests.length > 0) && (
          <div className="hh-pending-blocks">
            {pendingInvitations.length > 0 && (
              <section className="hh-section">
                <h2 className="hh-section__title">Pending invitations</h2>
                <div className="hh-pending-list">
                  {pendingInvitations.map((inv) => (
                    <div key={inv.id} className="hh-pending-row">
                      <div>
                        <strong>{inv.householdName}</strong>
                        <p className="hh-muted">
                          {inv.locality}, {inv.city} · Invited by {inv.invitedByName || 'Admin'}
                        </p>
                      </div>
                      <button
                        type="button"
                        className="hh-btn-primary-sm"
                        onClick={() => navigate(`/my-flat`)}
                        disabled
                        title="Open the invitation link shared by the admin"
                      >
                        Invitation active
                      </button>
                    </div>
                  ))}
                </div>
              </section>
            )}

            {myJoinRequests.length > 0 && (
              <section className="hh-section">
                <h2 className="hh-section__title">Your pending join requests</h2>
                <div className="hh-pending-list">
                  {myJoinRequests.map((req) => (
                    <div key={req.id} className="hh-pending-row">
                      <div>
                        <strong>{req.householdName}</strong>
                        <p className="hh-muted">{req.locality}, {req.city} · Waiting for admin approval</p>
                      </div>
                      <button
                        type="button"
                        className="hh-btn-secondary-sm"
                        onClick={async () => {
                          try {
                            await householdJoinRequestService.cancel(req.id);
                            await refreshHousehold();
                            showToast('Join request cancelled.');
                          } catch (err) {
                            showToast(err?.message || 'Could not cancel request.', 'error');
                          }
                        }}
                      >
                        Cancel
                      </button>
                    </div>
                  ))}
                </div>
              </section>
            )}
          </div>
        )}

        <CreateHouseholdModal
          isOpen={createOpen}
          onClose={() => setCreateOpen(false)}
          onCreated={(created) => {
            setHousehold(created);
            showToast('Your flat is ready. Invite your flatmates to join.');
            refreshHousehold();
          }}
        />

        <JoinHouseholdModal
          isOpen={joinOpen}
          initialToken={joinTokenForModal}
          onClose={() => setJoinOpen(false)}
          onSubmitted={() => {
            showToast('Join request sent to the household admin.');
            refreshHousehold();
          }}
        />
      </div>
    );
  }

  return (
    <div className="hh-page">
      {pendingTransfer && pendingTransfer.householdId === household.id && (
        <div className="hh-attention-bar is-transfer">
          <span className="hh-attention-inline">
            <Shield size={16} strokeWidth={2} />
            <span>{pendingTransfer.fromAdminName} asked to transfer admin ownership of {household.name} to you.</span>
          </span>
          <div className="hh-section__actions">
            <button type="button" className="hh-btn-secondary-sm" disabled={busy} onClick={() => handleRespondTransfer('DECLINE')}>
              Decline
            </button>
            <button type="button" className="hh-btn-primary-sm" disabled={busy} onClick={() => handleRespondTransfer('ACCEPT')}>
              Accept admin
            </button>
          </div>
        </div>
      )}

      <HouseholdHeader
        household={household}
        isAdmin={isAdmin}
        onInvite={() => setInviteOpen(true)}
        onSettings={() => navigate('/my-flat/settings')}
        onLeave={() => { setArchiveMode(false); setLeaveOpen(true); }}
        onArchive={() => { setArchiveMode(true); setLeaveOpen(true); }}
        onTransferAdmin={() => setTransferOpen(true)}
      />

      <div className="hh-tabs" role="tablist" aria-label="Household sections">
        {tabs.map((t) => {
          const active = tab === t.id;
          return (
            <button
              key={t.id}
              type="button"
              role="tab"
              aria-selected={active}
              className={`hh-tab ${active ? 'is-active' : ''}`}
              onClick={() => setTab(t.id)}
            >
              <span>{t.label}</span>
              {t.count > 0 && <span className="hh-tab__count">{t.count}</span>}
              {active && (
                <motion.span
                  className="hh-tab__indicator"
                  layoutId="hh-tab-underline"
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
        >
          {tab === 'overview' && (
            <HouseholdOverview
              household={household}
              isAdmin={isAdmin}
              pendingRequestsCount={joinRequests.length || household.pendingJoinRequestsCount || 0}
              onOpenTab={setTab}
              onViewProfile={setProfilePreviewId}
              onRemoveMember={setRemoveTarget}
            />
          )}

          {tab === 'members' && (
            <section className="hh-section">
              <div className="hh-section__head">
                <h2 className="hh-section__title">Active members ({household.activeMembers} of {household.maximumMembers})</h2>
              </div>
              <HouseholdMemberList
                members={household.members || []}
                isAdmin={isAdmin}
                onViewProfile={setProfilePreviewId}
                onRemove={setRemoveTarget}
              />
            </section>
          )}

          {tab === 'requests' && isAdmin && (
            <section className="hh-section">
              <h2 className="hh-section__title">Join requests ({joinRequests.length})</h2>
              {reqLoading ? (
                <p className="hh-muted">Loading requests…</p>
              ) : joinRequests.length === 0 ? (
                <div className="hh-empty-inline">No pending join requests right now.</div>
              ) : (
                <div className="hh-req-list">
                  <AnimatePresence initial={false}>
                    {joinRequests.map((r) => (
                      <JoinRequestCard
                        key={r.id}
                        request={r}
                        busy={busy}
                        onViewProfile={setProfilePreviewId}
                        onViewCompatibility={(it) => setCompatModal({
                          title: `Compatibility with ${it.applicantName}`,
                          compatibility: it.compatibility,
                        })}
                        onAccept={(it) => handleReviewRequest(it, 'APPROVE')}
                        onDecline={(it) => handleReviewRequest(it, 'REJECT')}
                      />
                    ))}
                  </AnimatePresence>
                </div>
              )}
            </section>
          )}

          {tab === 'rules' && (
            <HouseholdRules
              householdId={household.id}
              rules={household.rules || []}
              isAdmin={isAdmin}
              hasLinkedListing={Boolean(household.linkedListing)}
              onSaved={(updated) => setHousehold((prev) => (prev ? { ...prev, rules: updated } : prev))}
              onToast={showToast}
            />
          )}

          {tab === 'activity' && (
            <section className="hh-section">
              <h2 className="hh-section__title">Activity history</h2>
              <HouseholdActivityFeed householdId={household.id} limit={20} />
            </section>
          )}
        </motion.div>
      </AnimatePresence>

      <InviteMemberModal
        isOpen={inviteOpen}
        householdId={household.id}
        onClose={() => setInviteOpen(false)}
        onToast={showToast}
      />

      <RemoveMemberModal
        member={removeTarget}
        busy={busy}
        onCancel={() => setRemoveTarget(null)}
        onConfirm={handleRemoveMember}
      />

      <LeaveHouseholdModal
        isOpen={leaveOpen}
        archiveMode={archiveMode}
        busy={busy}
        onCancel={() => setLeaveOpen(false)}
        onConfirm={handleLeaveOrArchive}
      />

      <TransferAdminModal
        isOpen={transferOpen}
        members={household.members || []}
        busy={busy}
        onClose={() => setTransferOpen(false)}
        onSubmit={handleTransferSubmit}
      />

      <GroupCompatibilityModal
        isOpen={Boolean(compatModal)}
        title={compatModal?.title}
        compatibility={compatModal?.compatibility}
        onClose={() => setCompatModal(null)}
      />

      <FlatmateProfileModal
        profileId={profilePreviewId}
        onClose={() => setProfilePreviewId(null)}
      />
    </div>
  );
}
