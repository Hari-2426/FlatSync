export function DashboardSkeleton() {
  return (
    <div className="db-page" aria-busy="true" aria-label="Loading dashboard">
      <div className="db-section">
        <div className="db-skel" style={{ width: 260, height: 34, marginBottom: 10 }} />
        <div className="db-skel" style={{ width: 220, height: 16, marginBottom: 12 }} />
        <div className="db-skel" style={{ width: '60%', maxWidth: 420, height: 18 }} />
      </div>

      <div className="db-section">
        <div className="db-skel" style={{ width: 180, height: 22, marginBottom: 14 }} />
        <div className="db-skel-surface">
          {[0, 1, 2].map((i) => (
            <div
              key={i}
              style={{
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'space-between',
                gap: 16,
                padding: '12px 0',
                borderBottom: i < 2 ? '1px solid #E6E8EB' : 'none',
              }}
            >
              <div style={{ display: 'flex', alignItems: 'center', gap: 14, flex: 1 }}>
                <div className="db-skel" style={{ width: 38, height: 38, borderRadius: 11, flexShrink: 0 }} />
                <div style={{ flex: 1 }}>
                  <div className="db-skel" style={{ width: 180, height: 15, marginBottom: 6 }} />
                  <div className="db-skel" style={{ width: '70%', maxWidth: 320, height: 13 }} />
                </div>
              </div>
              <div className="db-skel" style={{ width: 78, height: 32, borderRadius: 9 }} />
            </div>
          ))}
        </div>
      </div>

      <div className="db-section">
        <div className="db-skel" style={{ width: 170, height: 22, marginBottom: 14 }} />
        <div className="db-skel-surface">
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, minmax(0, 1fr))', gap: 20, marginBottom: 24 }}>
            {[0, 1, 2].map((i) => (
              <div key={i}>
                <div className="db-skel" style={{ width: 120, height: 13, marginBottom: 8 }} />
                <div className="db-skel" style={{ width: 100, height: 26 }} />
              </div>
            ))}
          </div>
          <div className="db-skel" style={{ width: '100%', height: 240, borderRadius: 12 }} />
        </div>
      </div>

      <div className="db-section">
        <div className="db-skel" style={{ width: 150, height: 22, marginBottom: 14 }} />
        <div className="db-skel-surface">
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(7, minmax(0, 1fr))', gap: 8 }}>
            {[0, 1, 2, 3, 4, 5, 6].map((i) => (
              <div key={i} className="db-skel" style={{ height: 70, borderRadius: 12 }} />
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
