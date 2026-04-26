import { useState } from 'react';

const COLORS = {
  bgInput: '#1a1a1e',
  bgHover: '#1e1e23',
  border: '#2a2a30',
  text: '#e4e4e7',
  textMuted: '#71717a',
  textDim: '#52525b',
};

const SUGGESTIONS = [
  'How to configure multiple datasources in Spring Boot?',
  'What is the difference between @Component and @Bean?',
  'How to handle exceptions globally in Spring Boot?',
  'How to use Spring Boot with Docker?',
  'How to secure REST APIs with Spring Security?',
  'How to implement caching in Spring Boot?',
];

export default function WelcomeScreen({ onSelect }) {
  return (
    <div
      style={{
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'center',
        height: '100%',
        gap: 36,
        padding: '0 20px',
      }}
    >
      {/* Logo */}
      <div style={{ textAlign: 'center' }}>
        <div
          style={{
            width: 72,
            height: 72,
            borderRadius: 22,
            background: 'linear-gradient(135deg, #4a6cf7, #059669)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            margin: '0 auto 18px',
            fontSize: '32px',
            fontWeight: 700,
            color: '#fff',
            boxShadow: '0 8px 32px rgba(74,108,247,0.25)',
          }}
        >
          D
        </div>
        <h1
          style={{
            fontSize: '32px',
            fontWeight: 700,
            color: COLORS.text,
            margin: 0,
            fontFamily: "'Instrument Serif', Georgia, serif",
            letterSpacing: '-0.02em',
          }}
        >
          DevQuery
        </h1>
        <p
          style={{
            fontSize: '15px',
            color: COLORS.textMuted,
            marginTop: 8,
            lineHeight: 1.5,
          }}
        >
          RAG-powered search across Stack Overflow & GitHub Issues
        </p>
      </div>

      {/* Suggestion chips */}
      <div
        style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(2, 1fr)',
          gap: 10,
          maxWidth: 580,
          width: '100%',
        }}
      >
        {SUGGESTIONS.map((s, i) => (
          <SuggestionChip key={i} text={s} onClick={() => onSelect(s)} />
        ))}
      </div>
    </div>
  );
}

function SuggestionChip({ text, onClick }) {
  const [hovered, setHovered] = useState(false);

  return (
    <button
      onClick={onClick}
      onMouseEnter={() => setHovered(true)}
      onMouseLeave={() => setHovered(false)}
      style={{
        padding: '14px 16px',
        background: hovered ? COLORS.bgHover : COLORS.bgInput,
        border: `1px solid ${hovered ? COLORS.textDim : COLORS.border}`,
        borderRadius: 12,
        color: hovered ? COLORS.text : COLORS.textMuted,
        fontSize: '13px',
        lineHeight: 1.5,
        cursor: 'pointer',
        textAlign: 'left',
        transition: 'all 0.2s',
        fontFamily: "'DM Sans', sans-serif",
      }}
    >
      {text}
    </button>
  );
}
