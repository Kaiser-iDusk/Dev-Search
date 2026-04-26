const COLORS = {
  bgChat: '#111113',
  border: '#2a2a30',
  text: '#e4e4e7',
  textDim: '#52525b',
  accent: '#4a6cf7',
  green: '#22c55e',
  orange: '#f59e0b',
};

export default function Header({ stats, onNewChat }) {
  return (
    <div
      style={{
        padding: '12px 24px',
        borderBottom: `1px solid ${COLORS.border}`,
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'space-between',
        background: COLORS.bgChat,
        flexShrink: 0,
      }}
    >
      <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
        <div
          style={{
            width: 28,
            height: 28,
            borderRadius: 8,
            background: 'linear-gradient(135deg, #4a6cf7, #059669)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            fontSize: '14px',
            fontWeight: 700,
            color: '#fff',
          }}
        >
          D
        </div>
        <span
          style={{
            fontFamily: "'Instrument Serif', Georgia, serif",
            fontSize: '18px',
            fontWeight: 400,
            letterSpacing: '-0.01em',
            color: COLORS.text,
          }}
        >
          DevQuery
        </span>
      </div>

      <div style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
        {stats && (
          <div style={{ display: 'flex', gap: 16, fontSize: '12px', color: COLORS.textDim }}>
            <span><span style={{ color: COLORS.orange }}>●</span> {stats.stackOverflowDocs} SO</span>
            <span><span style={{ color: COLORS.green }}>●</span> {stats.githubIssueDocs} GH</span>
            <span><span style={{ color: COLORS.accent }}>●</span> {stats.embeddedDocs} embedded</span>
          </div>
        )}

        <button
          onClick={onNewChat}
          style={{
            padding: '6px 14px',
            background: 'transparent',
            border: `1px solid ${COLORS.border}`,
            borderRadius: 8,
            color: COLORS.textDim,
            fontSize: '12px',
            fontWeight: 500,
            cursor: 'pointer',
            transition: 'all 0.2s',
            fontFamily: "'DM Sans', sans-serif",
          }}
          onMouseEnter={(e) => {
            e.currentTarget.style.borderColor = COLORS.text;
            e.currentTarget.style.color = COLORS.text;
          }}
          onMouseLeave={(e) => {
            e.currentTarget.style.borderColor = COLORS.border;
            e.currentTarget.style.color = COLORS.textDim;
          }}
        >
          + New Chat
        </button>
      </div>
    </div>
  );
}
