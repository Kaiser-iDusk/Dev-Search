import { useState } from 'react';
import ReactMarkdown from 'react-markdown';
import { Prism as SyntaxHighlighter } from 'react-syntax-highlighter';
import { oneDark } from 'react-syntax-highlighter/dist/esm/styles/prism';
import SourceCard from './SourceCard';

const COLORS = {
  border: '#2a2a30',
  text: '#e4e4e7',
  textMuted: '#71717a',
  textDim: '#52525b',
  accent: '#4a6cf7',
  green: '#22c55e',
  bgCode: '#131318',
  bgInlineCode: '#1e1e26',
};

function CopyButton({ text }) {
  const [copied, setCopied] = useState(false);

  const handleCopy = () => {
    navigator.clipboard.writeText(text);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  };

  return (
    <button
      onClick={handleCopy}
      style={{
        position: 'absolute',
        top: 8,
        right: 8,
        padding: '4px 10px',
        background: copied ? 'rgba(34,197,94,0.15)' : 'rgba(255,255,255,0.06)',
        border: `1px solid ${copied ? 'rgba(34,197,94,0.3)' : 'rgba(255,255,255,0.1)'}`,
        borderRadius: 6,
        color: copied ? '#22c55e' : '#a1a1aa',
        fontSize: '11px',
        fontWeight: 500,
        cursor: 'pointer',
        transition: 'all 0.2s',
        fontFamily: "'DM Sans', sans-serif",
      }}
    >
      {copied ? '✓ Copied' : 'Copy'}
    </button>
  );
}

function MarkdownContent({ content }) {
  return (
    <ReactMarkdown
      components={{
        // Code blocks with syntax highlighting
        code({ node, inline, className, children, ...props }) {
          const match = /language-(\w+)/.exec(className || '');
          const codeString = String(children).replace(/\n$/, '');

          if (!inline && (match || codeString.includes('\n'))) {
            return (
              <div style={{ position: 'relative', margin: '16px 0' }}>
                {match && (
                  <div
                    style={{
                      position: 'absolute',
                      top: 8,
                      left: 14,
                      fontSize: '10px',
                      fontWeight: 600,
                      color: '#71717a',
                      textTransform: 'uppercase',
                      letterSpacing: '0.05em',
                      zIndex: 1,
                    }}
                  >
                    {match[1]}
                  </div>
                )}
                <CopyButton text={codeString} />
                <SyntaxHighlighter
                  style={oneDark}
                  language={match ? match[1] : 'text'}
                  PreTag="div"
                  customStyle={{
                    background: COLORS.bgCode,
                    border: `1px solid ${COLORS.border}`,
                    borderRadius: 10,
                    padding: match ? '32px 16px 16px' : '16px',
                    margin: 0,
                    fontSize: '13px',
                    lineHeight: 1.6,
                  }}
                  codeTagProps={{
                    style: {
                      fontFamily: "'JetBrains Mono', monospace",
                    },
                  }}
                  {...props}
                >
                  {codeString}
                </SyntaxHighlighter>
              </div>
            );
          }

          // Inline code
          return (
            <code
              style={{
                background: COLORS.bgInlineCode,
                padding: '2px 7px',
                borderRadius: 5,
                fontSize: '13px',
                fontFamily: "'JetBrains Mono', monospace",
                color: '#c4b5fd',
                border: `1px solid rgba(255,255,255,0.06)`,
              }}
              {...props}
            >
              {children}
            </code>
          );
        },

        // Paragraphs
        p({ children }) {
          return (
            <p style={{ margin: '10px 0', lineHeight: 1.75 }}>{children}</p>
          );
        },

        // Headings
        h1({ children }) {
          return (
            <h1 style={{ fontSize: '22px', fontWeight: 700, margin: '20px 0 10px', color: COLORS.text }}>
              {children}
            </h1>
          );
        },
        h2({ children }) {
          return (
            <h2 style={{ fontSize: '18px', fontWeight: 600, margin: '18px 0 8px', color: COLORS.text }}>
              {children}
            </h2>
          );
        },
        h3({ children }) {
          return (
            <h3 style={{ fontSize: '16px', fontWeight: 600, margin: '14px 0 6px', color: COLORS.text }}>
              {children}
            </h3>
          );
        },

        // Bold
        strong({ children }) {
          return <strong style={{ fontWeight: 600, color: '#f4f4f5' }}>{children}</strong>;
        },

        // Links
        a({ href, children }) {
          return (
            <a
              href={href}
              target="_blank"
              rel="noopener noreferrer"
              style={{
                color: COLORS.accent,
                textDecoration: 'none',
                borderBottom: `1px solid rgba(74,108,247,0.3)`,
                transition: 'border-color 0.2s',
              }}
              onMouseEnter={(e) => (e.currentTarget.style.borderColor = COLORS.accent)}
              onMouseLeave={(e) => (e.currentTarget.style.borderColor = 'rgba(74,108,247,0.3)')}
            >
              {children}
            </a>
          );
        },

        // Lists
        ul({ children }) {
          return (
            <ul style={{ margin: '10px 0', paddingLeft: 24, listStyleType: 'disc' }}>
              {children}
            </ul>
          );
        },
        ol({ children }) {
          return (
            <ol style={{ margin: '10px 0', paddingLeft: 24 }}>
              {children}
            </ol>
          );
        },
        li({ children }) {
          return (
            <li style={{ margin: '6px 0', lineHeight: 1.7 }}>
              {children}
            </li>
          );
        },

        // Blockquote
        blockquote({ children }) {
          return (
            <blockquote
              style={{
                borderLeft: `3px solid ${COLORS.accent}`,
                paddingLeft: 16,
                margin: '12px 0',
                color: COLORS.textMuted,
                fontStyle: 'italic',
              }}
            >
              {children}
            </blockquote>
          );
        },

        // Horizontal rule
        hr() {
          return (
            <hr
              style={{
                border: 'none',
                borderTop: `1px solid ${COLORS.border}`,
                margin: '20px 0',
              }}
            />
          );
        },
      }}
    >
      {content}
    </ReactMarkdown>
  );
}

export default function MessageBubble({ message, isStreaming }) {
  return (
    <div
      style={{
        display: 'flex',
        gap: 14,
        padding: '28px 0',
        borderBottom: `1px solid ${COLORS.border}`,
        animation: 'fadeSlideIn 0.35s ease-out',
      }}
    >
      {/* Avatar */}
      <div
        style={{
          width: 34,
          height: 34,
          borderRadius: message.role === 'user' ? 10 : '50%',
          background:
            message.role === 'user'
              ? 'linear-gradient(135deg, #6366f1, #4a6cf7)'
              : 'linear-gradient(135deg, #059669, #22c55e)',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          fontSize: '14px',
          fontWeight: 600,
          color: '#fff',
          flexShrink: 0,
          marginTop: 2,
        }}
      >
        {message.role === 'user' ? 'Y' : 'D'}
      </div>

      <div style={{ flex: 1, minWidth: 0 }}>
        {/* Role label */}
        <div
          style={{
            fontSize: '13px',
            fontWeight: 600,
            color: COLORS.textMuted,
            marginBottom: 8,
            letterSpacing: '0.03em',
            textTransform: 'uppercase',
          }}
        >
          {message.role === 'user' ? 'You' : 'DevQuery'}
          {isStreaming && (
            <span
              style={{
                marginLeft: 8,
                color: COLORS.green,
                fontSize: '11px',
                fontWeight: 500,
                textTransform: 'none',
              }}
            >
              ● generating...
            </span>
          )}
        </div>

        {/* Content - Markdown rendered for assistant, plain for user */}
        <div
          style={{
            fontSize: '15px',
            lineHeight: 1.75,
            color: COLORS.text,
            wordBreak: 'break-word',
          }}
        >
          {message.role === 'assistant' ? (
            <>
              <MarkdownContent content={message.content} />
              {isStreaming && (
                <span
                  style={{
                    display: 'inline-block',
                    width: 2,
                    height: 18,
                    background: COLORS.accent,
                    marginLeft: 2,
                    verticalAlign: 'text-bottom',
                    animation: 'blink 1s step-end infinite',
                  }}
                />
              )}
            </>
          ) : (
            <span style={{ whiteSpace: 'pre-wrap' }}>{message.content}</span>
          )}
        </div>

        {/* Sources */}
        {message.sources && message.sources.length > 0 && (
          <div style={{ marginTop: 20 }}>
            <div
              style={{
                fontSize: '12px',
                fontWeight: 600,
                color: COLORS.textDim,
                marginBottom: 10,
                letterSpacing: '0.05em',
                textTransform: 'uppercase',
              }}
            >
              Sources ({message.sources.length})
            </div>
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
              {message.sources.map((src, i) => (
                <SourceCard key={i} source={src} />
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
