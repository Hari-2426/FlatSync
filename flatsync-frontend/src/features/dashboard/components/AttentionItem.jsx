import { motion } from 'framer-motion';
import {
  AlertCircle,
  ArrowLeftRight,
  Building2,
  CalendarClock,
  CheckSquare,
  IndianRupee,
  MailOpen,
  MessageSquare,
  ShieldCheck,
  UserPlus,
  Users,
} from 'lucide-react';
import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';

function getItemVisual(type) {
  switch (type) {
    case 'OVERDUE_TASK':
      return { Icon: AlertCircle, cls: 'is-overdue', tag: 'Overdue' };
    case 'TASK_DUE_TODAY':
      return { Icon: CheckSquare, cls: '', tag: null };
    case 'TASK_SWAP_REQUEST':
      return { Icon: ArrowLeftRight, cls: '', tag: null };
    case 'SETTLEMENT_CONFIRMATION':
    case 'PAYER_CONFIRMATION':
    case 'SETTLEMENT_CORRECTION':
      return { Icon: IndianRupee, cls: 'is-financial', tag: 'Action needed' };
    case 'OUTSTANDING_BALANCE':
      return { Icon: IndianRupee, cls: '', tag: null };
    case 'HOUSEHOLD_JOIN_REQUEST':
      return { Icon: UserPlus, cls: 'is-household', tag: null };
    case 'HOUSEHOLD_INVITATION':
      return { Icon: MailOpen, cls: 'is-household', tag: null };
    case 'ADMIN_TRANSFER':
      return { Icon: ShieldCheck, cls: 'is-household', tag: null };
    case 'CONNECTION_REQUEST':
      return { Icon: Users, cls: '', tag: null };
    case 'PROPERTY_ENQUIRY':
      return { Icon: MessageSquare, cls: '', tag: null };
    case 'LISTING_EXPIRING':
      return { Icon: CalendarClock, cls: '', tag: null };
    default:
      return { Icon: Building2, cls: '', tag: null };
  }
}

export function AttentionItem({ item, busy, onAction }) {
  const { Icon, cls, tag } = getItemVisual(item.type);
  const isPrimary = item.actionType === 'COMPLETE_TASK'
    || item.actionType === 'REVIEW_SETTLEMENT'
    || item.actionType === 'REVIEW_PAYER_EXPENSE'
    || item.actionType === 'REVIEW_CORRECTION';

  return (
    <motion.li
      layout
      className="db-att-row"
      initial={{ opacity: 0, y: 6 }}
      animate={{ opacity: 1, y: 0 }}
      exit={{ opacity: 0, height: 0, paddingTop: 0, paddingBottom: 0, overflow: 'hidden' }}
      transition={{ duration: 0.2, ease: [0.22, 1, 0.36, 1] }}
    >
      <div className="db-att-row__left">
        {item.actorAvatarUrl ? (
          <FlatmateAvatar src={item.actorAvatarUrl} name={item.actorName || item.title} size={38} />
        ) : (
          <span className={`db-att-icon ${cls}`} aria-hidden="true">
            <Icon size={17} strokeWidth={1.85} />
          </span>
        )}
        <div className="db-att-body">
          <div className="db-att-title-row">
            <h3 className="db-att-title">{item.title}</h3>
            {tag && (
              <span className={`db-att-tag ${item.type === 'OVERDUE_TASK' ? 'is-overdue' : 'is-financial'}`}>
                {tag}
              </span>
            )}
          </div>
          <p className="db-att-sub">{item.subtitle}</p>
        </div>
      </div>

      <div className="db-att-right">
        {item.timestampLabel && (
          <span className="db-att-meta">{item.timestampLabel}</span>
        )}
        <button
          type="button"
          className={isPrimary ? 'db-btn-primary' : 'db-btn-secondary'}
          disabled={busy}
          onClick={() => onAction?.(item)}
        >
          {busy ? 'Working…' : item.actionLabel}
        </button>
      </div>
    </motion.li>
  );
}
