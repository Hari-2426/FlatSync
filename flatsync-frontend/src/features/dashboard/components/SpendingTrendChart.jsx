import {
  Area,
  AreaChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { formatAxisInr, formatINR, formatSignedPercent } from '../utils/dashboardFormatters';

function CustomTooltip({ active, payload, scope }) {
  if (!active || !payload?.length) return null;
  const pt = payload[0]?.payload;
  if (!pt) return null;

  const pct = pt.changePercent !== null && pt.changePercent !== undefined
    ? formatSignedPercent(pt.changePercent)
    : null;
  const scopeLabel = scope === 'HOUSEHOLD' ? 'Household spending' : 'Your spending';

  return (
    <div className="db-chart-tooltip">
      <p className="db-chart-tooltip__month">
        {pt.fullLabel || pt.label}
        {pt.partialMonth ? ' (MTD)' : ''}
      </p>
      <div className="db-chart-tooltip__row">
        <span>{scopeLabel}</span>
        <strong>{formatINR(pt.amount)}</strong>
      </div>
      <div className="db-chart-tooltip__row">
        <span>{pt.partialMonth ? 'Prev. same period' : 'Previous month'}</span>
        <strong>{pt.beforeJoined ? '—' : formatINR(pt.previousAmount)}</strong>
      </div>
      {pct && !pt.beforeJoined && (
        <div className="db-chart-tooltip__row">
          <span>Change</span>
          <strong>{pct.signed}</strong>
        </div>
      )}
      {pt.beforeJoined && (
        <p className="db-chart-tooltip__note">Before you joined this household.</p>
      )}
    </div>
  );
}

export function SpendingTrendChart({ monthly = [], scope, hasAnySpending, loading }) {
  if (!hasAnySpending) {
    return (
      <div className="db-chart-empty">
        <p>No spending recorded yet.</p>
        <span>Posted household expenses will appear here automatically.</span>
      </div>
    );
  }

  const chartData = monthly.map((m) => ({
    ...m,
    numericAmount: Number(m.amount || 0),
  }));
  const hasPreJoinMonths = monthly.some((m) => m.beforeJoined);

  return (
    <>
      <div
        className={`db-chart-box ${loading ? 'is-loading' : ''}`}
        role="img"
        aria-label={`Monthly ${scope === 'HOUSEHOLD' ? 'household' : 'personal'} spending trend chart`}
      >
        <ResponsiveContainer width="100%" height="100%">
          <AreaChart data={chartData} margin={{ top: 10, right: 14, left: 0, bottom: 4 }}>
            <CartesianGrid stroke="#ECEEF1" strokeDasharray="3 3" vertical={false} />
            <XAxis
              dataKey="label"
              axisLine={false}
              tickLine={false}
              tick={{ fill: '#626870', fontSize: 12, fontWeight: 500 }}
              dy={8}
            />
            <YAxis
              axisLine={false}
              tickLine={false}
              width={56}
              tickFormatter={formatAxisInr}
              tick={{ fill: '#747B84', fontSize: 12 }}
            />
            <Tooltip
              content={<CustomTooltip scope={scope} />}
              cursor={{ stroke: '#DDE1E5', strokeWidth: 1 }}
            />
            <Area
              type="monotone"
              dataKey="numericAmount"
              stroke="#FF6855"
              strokeWidth={2}
              fill="#FF6855"
              fillOpacity={0.07}
              dot={{ r: 3.5, fill: '#FFFFFF', stroke: '#FF6855', strokeWidth: 2 }}
              activeDot={{ r: 5.5, fill: '#FF6855', stroke: '#FFFFFF', strokeWidth: 2 }}
              isAnimationActive
              animationDuration={680}
              animationEasing="ease-out"
            />
          </AreaChart>
        </ResponsiveContainer>
      </div>

      {/* Accessible text summary alternative for screen readers */}
      <div className="db-sr-only">
        {monthly.map((m) => `${m.fullLabel}: ${formatINR(m.amount)}${m.beforeJoined ? ' (before joined)' : ''}`).join('. ')}
      </div>

      {hasPreJoinMonths && (
        <p className="db-chart-footnote">
          Months prior to joining this household are marked in the tooltip and excluded from zero-spend assumptions.
        </p>
      )}
    </>
  );
}
