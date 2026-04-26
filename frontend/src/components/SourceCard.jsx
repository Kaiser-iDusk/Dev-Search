import { useState } from 'react';

const COLORS = {
  bgSource: '#16161a',
  border: '#2a2a30',
  accent: '#4a6cf7',
  accentSoft: 'rgba(74,108,247,0.12)',
  text: '#e4e4e7',
  textMuted: '#a1a1aa',
  textDim: '#52525b',
  green: '#22c55e',
  greenSoft: 'rgba(34,197,94,0.12)',
  orange: '#f59e0b',
  orangeSoft: 'rgba(245,158,11,0.12)',
};

export default function SourceCard({ source }) {
  const [hovered, setHovered] = useState(false);
  const isSO = source.sourceType === 'STACKOVERFLOW';

  return (
    <a
      href={source.sourceUrl}
      target="_blank"
      rel="noopener noreferrer"
      onMouseEnter={() => setHovered(true)}
      onMouseLeave={() => setHovered(false)}
      style={{
        display: 'flex',
        alignItems: 'center',
        gap: 10,
        padding: '10px 14px',
        background: hovered ? COLORS.accentSoft : COLORS.bgSource,
        border: `1px solid ${hovered ? COLORS.accent : COLORS.border}`,
        borderRadius: 10,
        textDecoration: 'none',
        transition: 'all 0.2s',
        maxWidth: 340,
        minWidth: 200,
      }}
    >
      {/* Source type badge */}
      <div
        style={{
          width: 28,
          height: 28,
          borderRadius: 7,
          background: isSO ? COLORS.orangeSoft : COLORS.greenSoft,
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          fontSize: '10px',
          fontWeight: 700,
          color: isSO ? COLORS.orange : COLORS.green,
          flexShrink: 0,
        }}
      >
        {isSO ? 'SO' : 'GH'}
      </div>

      {/* Title + meta */}
      <div style={{ minWidth: 0, flex: 1 }}>
        <div
          style={{
            fontSize: '12.5px',
            color: hovered ? COLORS.text : COLORS.textMuted,
            fontWeight: 500,
            overflow: 'hidden',
            textOverflow: 'ellipsis',
            whiteSpace: 'nowrap',
            transition: 'color 0.2s',
          }}
        >
          {source.title?.replace(/^\[.*?\]\s*/, '').substring(0, 55) || 'Source'}
        </div>
        <div style={{ fontSize: '11px', color: COLORS.textDim, marginTop: 3, display: 'flex', gap: 8 }}>
          {source.score > 0 && <span>▲ {source.score}</span>}
          <span>{isSO ? 'Stack Overflow' : 'GitHub Issue'}</span>
        </div>
      </div>

      {/* External link icon */}
      <svg
        width="14"
        height="14"
        viewBox="0 0 14 14"
        fill="none"
        style={{ flexShrink: 0, opacity: hovered ? 0.8 : 0.3, transition: 'opacity 0.2s' }}
      >
        <path
          d="M5.5 2.5H3.5C2.948 2.5 2.5 2.948 2.5 3.5V10.5C2.5 11.052 2.948 11.5 3.5 11.5H10.5C11.052 11.5 11.5 11.052 11.5 10.5V8.5M8.5 2.5H11.5V5.5M11.5 2.5L6.5 7.5"
          stroke={COLORS.textMuted}
          strokeWidth="1.2"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
      </svg>
    </a>
  );
}
