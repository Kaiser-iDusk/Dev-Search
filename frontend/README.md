# DevQuery UI

React frontend for the DevQuery RAG-powered developer search engine.

## Setup

```bash
npm install
npm run dev
```

The app runs on `http://localhost:3000` and proxies API requests to the Spring Boot backend on `http://localhost:8080`.

## Prerequisites

Make sure the DevQuery Spring Boot backend is running on port 8080 with data ingested and embedded.

## Features

- Dark theme chat interface
- Streaming responses with typing indicator
- Source citation cards (Stack Overflow / GitHub)
- Suggestion chips for quick queries
- New Chat button to reset conversation
- Stats bar showing ingested document counts
- Auto-resizing input textarea
- Responsive layout

## Project Structure

```
src/
├── api.js                  # API service layer
├── App.jsx                 # Main app component
├── main.jsx                # Entry point
├── index.css               # Global styles
└── components/
    ├── Header.jsx           # Top bar with logo + stats
    ├── WelcomeScreen.jsx    # Landing page with suggestions
    ├── MessageBubble.jsx    # Chat message with sources
    ├── SourceCard.jsx       # Individual source citation
    └── ChatInput.jsx        # Input area with send button
```
