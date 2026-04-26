import { useState, useRef, useEffect } from 'react';
import Header from './components/Header';
import MessageBubble from './components/MessageBubble';
import ChatInput from './components/ChatInput';
import WelcomeScreen from './components/WelcomeScreen';
import { fetchStats, searchWithSources, searchStream } from './api';

export default function App() {
  const [messages, setMessages] = useState([]);
  const [input, setInput] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const [stats, setStats] = useState(null);
  const messagesEndRef = useRef(null);

  useEffect(() => {
    fetchStats().then(setStats).catch(() => {});
  }, []);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  const handleNewChat = () => {
    setMessages([]);
    setInput('');
  };

  const handleSubmit = async (queryText) => {
    const query = queryText || input.trim();
    if (!query || isLoading) return;

    setInput('');

    const userMsg = { role: 'user', content: query };
    const assistantMsg = { role: 'assistant', content: '', sources: [] };
    setMessages((prev) => [...prev, userMsg, assistantMsg]);
    setIsLoading(true);

    try {
      // Fire both requests in parallel
      const sourcePromise = searchWithSources(query, 5).catch(() => null);

      // Stream the answer
      await searchStream(query, 5, (text) => {
        setMessages((prev) => {
          const updated = [...prev];
          updated[updated.length - 1] = {
            ...updated[updated.length - 1],
            content: text,
          };
          return updated;
        });
      });

      // Attach sources
      const sourceData = await sourcePromise;
      if (sourceData?.sources) {
        setMessages((prev) => {
          const updated = [...prev];
          updated[updated.length - 1] = {
            ...updated[updated.length - 1],
            sources: sourceData.sources,
          };
          return updated;
        });
      }
    } catch (err) {
      setMessages((prev) => {
        const updated = [...prev];
        updated[updated.length - 1] = {
          ...updated[updated.length - 1],
          content:
            'Sorry, something went wrong. Make sure the backend is running on localhost:8080.',
        };
        return updated;
      });
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div
      style={{
        height: '100vh',
        display: 'flex',
        flexDirection: 'column',
        background: '#0a0a0b',
      }}
    >
      <Header stats={stats} onNewChat={handleNewChat} />

      {/* Chat area */}
      <div
        style={{
          flex: 1,
          overflow: 'auto',
          padding: '0 24px',
          maxWidth: 780,
          width: '100%',
          margin: '0 auto',
        }}
      >
        {messages.length === 0 ? (
          <WelcomeScreen onSelect={handleSubmit} />
        ) : (
          <>
            {messages.map((msg, i) => (
              <MessageBubble
                key={i}
                message={msg}
                isStreaming={isLoading && i === messages.length - 1 && msg.role === 'assistant'}
              />
            ))}
            <div ref={messagesEndRef} style={{ height: 24 }} />
          </>
        )}
      </div>

      <ChatInput
        value={input}
        onChange={setInput}
        onSubmit={() => handleSubmit()}
        isLoading={isLoading}
      />
    </div>
  );
}
