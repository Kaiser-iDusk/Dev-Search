import { useRef } from 'react';

const COLORS = {
  bgInput: '#1a1a1e',
  bgHover: '#1e1e23',
  border: '#2a2a30',
  borderFocus: '#4a6cf7',
  text: '#e4e4e7',
  textDim: '#52525b',
  accent: '#4a6cf7',
};

export default function ChatInput({ value, onChange, onSubmit, isLoading }) {
  const textareaRef = useRef(null);

  const handleKeyDown = (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      onSubmit();
    }
  };

  const handleInput = (e) => {
    e.target.style.height = 'auto';
    e.target.style.height = Math.min(e.target.scrollHeight, 160) + 'px';
  };

  const canSend = value.trim() && !isLoading;

  return (
    <div style={{ padding: '16px 24px 24px', maxWidth: 780, width: '100%', margin: '0 auto', flexShrink: 0 }}>
      <div
        style={{
          position: 'relative',
          background: COLORS.bgInput,
          border: `1px solid ${COLORS.border}`,
          borderRadius: 16,
          transition: 'border-color 0.2s',
        }}
        onFocus={(e) => (e.currentTarget.style.borderColor = COLORS.borderFocus)}
        onBlur={(e) => (e.currentTarget.style.borderColor = COLORS.border)}
      >
        <textarea
          ref={textareaRef}
          value={value}
          onChange={(e) => onChange(e.target.value)}
          onKeyDown={handleKeyDown}
          onInput={handleInput}
          placeholder="Ask a Spring Boot question..."
          rows={1}
          style={{
            width: '100%',
            padding: '16px 56px 16px 18px',
            background: 'transparent',
            border: 'none',
            outline: 'none',
            color: COLORS.text,
            fontSize: '15px',
            fontFamily: "'DM Sans', sans-serif",
            lineHeight: 1.5,
            resize: 'none',
            minHeight: 52,
            maxHeight: 160,
          }}
        />

        <button
          onClick={onSubmit}
          disabled={!canSend}
          style={{
            position: 'absolute',
            right: 10,
            bottom: 10,
            width: 34,
            height: 34,
            borderRadius: 10,
            border: 'none',
            background: canSend ? COLORS.accent : COLORS.bgHover,
            color: canSend ? '#fff' : COLORS.textDim,
            cursor: canSend ? 'pointer' : 'default',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            transition: 'all 0.2s',
          }}
        >
          {isLoading ? (
            <div
              style={{
                width: 16,
                height: 16,
                border: `2px solid ${COLORS.textDim}`,
                borderTopColor: COLORS.accent,
                borderRadius: '50%',
                animation: 'spin 0.8s linear infinite',
              }}
            />
          ) : (
            <svg width="16" height="16" viewBox="0 0 16 16" fill="none">
              <path
                d="M8 14V2M8 2L3 7M8 2L13 7"
                stroke="currentColor"
                strokeWidth="2"
                strokeLinecap="round"
                strokeLinejoin="round"
              />
            </svg>
          )}
        </button>
      </div>

      <div style={{ textAlign: 'center', fontSize: '11px', color: COLORS.textDim, marginTop: 10 }}>
        Powered by Ollama + PGVector · Answers grounded in Stack Overflow & GitHub Issues
      </div>
    </div>
  );
}
