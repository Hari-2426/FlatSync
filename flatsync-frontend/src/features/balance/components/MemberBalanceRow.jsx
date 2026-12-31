import { FlatmateAvatar } from '../../flatmate/components/FlatmateAvatar';
import { formatINR } from '../../expense/utils/expenseUtils';

export function MemberBalanceRow({ member }) {
  const net = Number(member.netBalance || 0);
  const cls = net > 0 ? 'is-pos' : net < 0 ? 'is-neg' : 'is-zero';

  return (
    <li className="bl-row">
      <div className="bl-row__who">
        <FlatmateAvatar src={member.avatarUrl} name={member.displayName} size={32} />
        <div>
          <strong className="bl-row__name">{member.displayName}{!member.activeMember ? ' (Former)' : ''}</strong>
          <p className="bl-row__sub">Paid {formatINR(member.totalPaid)} · Share {formatINR(member.totalShare)}</p>
        </div>
      </div>
      <span className={`bl-row__net ${cls}`}>
        {net === 0 ? 'Settled' : formatINR(net, { showSign: true })}
      </span>
    </li>
  );
}
