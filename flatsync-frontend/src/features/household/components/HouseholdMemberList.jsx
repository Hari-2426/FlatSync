import { AnimatePresence } from 'framer-motion';
import { HouseholdMemberCard } from './HouseholdMemberCard';

export function HouseholdMemberList({ members = [], isAdmin, onViewProfile, onRemove }) {
  return (
    <div className="hh-member-list">
      <AnimatePresence initial={false}>
        {members.map((m, idx) => (
          <HouseholdMemberCard
            key={m.id || m.userId}
            member={m}
            index={idx}
            isAdmin={isAdmin}
            onViewProfile={onViewProfile}
            onRemove={onRemove}
          />
        ))}
      </AnimatePresence>
    </div>
  );
}
