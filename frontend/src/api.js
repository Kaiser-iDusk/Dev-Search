const API_BASE = '/api';

export async function fetchStats() {
  const res = await fetch(`${API_BASE}/admin/stats`);
  if (!res.ok) throw new Error('Failed to fetch stats');
  return res.json();
}

export async function searchWithSources(query, topK = 5) {
  const res = await fetch(`${API_BASE}/search`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ query, topK }),
  });
  if (!res.ok) throw new Error('Search failed');
  return res.json();
}

export async function searchStream(query, topK = 5, onChunk) {
  const res = await fetch(`${API_BASE}/search/stream`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ query, topK }),
  });

  if (!res.ok) throw new Error('Stream failed');

  const reader = res.body.getReader();
  const decoder = new TextDecoder();
  let fullText = '';

  while (true) {
    const { done, value } = await reader.read();
    if (done) break;

    const chunk = decoder.decode(value, { stream: true });
    const lines = chunk.split('\n');

    for (const line of lines) {
      if (line.startsWith('data:')) {
        const data = line.slice(5);
        if (data.trim() === '[DONE]') continue;
        fullText += data;
      } else if (line.trim() && !line.startsWith(':')) {
        fullText += line;
      }
    }

    onChunk(fullText);
  }

  return fullText;
}
