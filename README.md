# DevQuery — RAG-Powered Developer Q&A Search Engine

A full-stack RAG search system that indexes Stack Overflow and GitHub content, then uses LLM search to answer developer questions with cited sources. Built with Spring Boot 3.5 and React 18.

## Architecture

```
┌──────────────┐     ┌──────────────┐
│ Stack Overflow│     │   GitHub     │
│   API v2.3   │     │   REST API   │
└──────┬───────┘     └──────┬───────┘
       │                    │
       └────────┬───────────┘
                │
    ┌───────────▼───────────┐
    │   Ingestion Services  │   ← Spring Boot @Service
    │  (fetch, deduplicate) │
    └───────────┬───────────┘
                │
    ┌───────────▼───────────┐
    │   PostgreSQL (JPA)    │   ← Raw content storage
    │   ingested_content    │
    └───────────┬───────────┘
                │
    ┌───────────▼───────────┐
    │   Embedding Service   │   ← Chunk + embed via Spring AI
    │   (OpenAI embeddings) │
    └───────────┬───────────┘
                │
    ┌───────────▼───────────┐
    │   PGVector Store      │   ← Vector similarity search
    │   (vector_store table)│
    └───────────┬───────────┘
                │
    ┌───────────▼───────────┐
    │   RAG Search Service  │   ← Retrieve + Generate
    │   (ChatClient + LLM)  │
    └───────────┬───────────┘
                │
    ┌───────────▼───────────┐
    │   REST API            │   ← /api/search, /api/admin
    │   (Spring MVC)        │
    └───────────────────────┘
```

## Prerequisites

- **Java 21+** (JDK 21 or later)
- **Node.js 18+** (for React frontend)
- **Docker & Docker Compose** (for PostgreSQL + pgvector)
- **OpenAI API Key** or Ollama (for embeddings and LLM)
- Optional: Stack Exchange API key, GitHub token (for higher API rate limits)

## Quick Start

### 1. Start PostgreSQL with pgvector

```bash
docker-compose up -d
```

### 2. Set environment variables

**On Linux/macOS:**
```bash
export OPENAI_API_KEY=sk-your-key-here

# Optional: higher API rate limits
export STACKEXCHANGE_API_KEY=your-se-key
export GITHUB_TOKEN=ghp_your-token
```

**On Windows (PowerShell):**
```powershell
$env:OPENAI_API_KEY="sk-your-key-here"
$env:STACKEXCHANGE_API_KEY="your-se-key"
$env:GITHUB_TOKEN="ghp_your-token"
```

### 3. Build and Run Backend

```bash
# Build the project
./mvnw clean package

# Or run directly with hot-reload
./mvnw spring-boot:run
```

The backend will be available at `http://localhost:8080`

### 4. Build and Run Frontend

```bash
cd frontend

# Install dependencies
npm install

# Run development server
npm run dev

# Or build for production
npm run build
```

The frontend is available at `http://localhost:5173`

### 5. Ingest Data

Trigger data ingestion from Stack Overflow and GitHub:

```bash
# Ingest Stack Overflow questions
curl -X POST http://localhost:8080/api/admin/ingest/stackoverflow

# Ingest GitHub issues
curl -X POST http://localhost:8080/api/admin/ingest/github

# Embed all pending content
curl -X POST http://localhost:8080/api/admin/embed

# Or run the full pipeline at once
curl -X POST http://localhost:8080/api/admin/ingest/all
```

### 6. Search

Use the web UI at `http://localhost:5173` to ask questions, or use the API directly:

```bash
# Standard search
curl -X POST http://localhost:8080/api/search \
  -H "Content-Type: application/json" \
  -d '{"query": "How do I handle circular dependencies in Spring Boot?"}'

# Streaming search (Server-Sent Events)
curl -X POST http://localhost:8080/api/search/stream \
  -H "Content-Type: application/json" \
  -d '{"query": "How to configure multiple datasources?"}'

# Check stats
curl http://localhost:8080/api/admin/stats
```

## API Endpoints

### Search Endpoints

#### `POST /api/search` — Search with Sources
Returns answers with cited sources.

**Request:**
```json
{
  "query": "How do I handle circular dependencies in Spring Boot?"
}
```

**Response:**
```json
{
  "query": "How do I handle circular dependencies in Spring Boot?",
  "answer": "In Spring Boot, circular dependencies can be handled in several ways...",
  "sources": [
    {
      "title": "Circular Dependency Resolution",
      "url": "https://stackoverflow.com/questions/...",
      "sourceType": "STACKOVERFLOW",
      "relevanceScore": 0.92
    }
  ]
}
```

#### `POST /api/search/stream` — Streaming Search
Token-by-token answers via Server-Sent Events (SSE).

**Request:**
```json
{
  "query": "How to configure multiple datasources in Spring Boot?"
}
```

**Response:** Server-Sent Events stream with tokens sent progressively

### Admin/Ingestion Endpoints

#### `POST /api/admin/ingest/stackoverflow`
Trigger Stack Overflow question ingestion.

**Response:**
```json
{
  "source": "stackoverflow",
  "newDocuments": 42,
  "message": "Ingestion complete"
}
```

#### `POST /api/admin/ingest/github`
Trigger GitHub issues ingestion.

**Response:**
```json
{
  "source": "github",
  "newDocuments": 28,
  "message": "Ingestion complete"
}
```

#### `POST /api/admin/embed`
Embed all pending content into vectors.

**Response:**
```json
{
  "chunksEmbedded": 156,
  "message": "Embedding complete"
}
```

#### `POST /api/admin/ingest/all`
Ingest all sources and embed vectors in one request.

**Response:**
```json
{
  "stackOverflowDocs": 42,
  "githubDocs": 28,
  "chunksEmbedded": 156,
  "message": "Full pipeline complete"
}
```

#### `GET /api/admin/stats`
Get ingestion and embedding statistics.

**Response:**
```json
{
  "totalDocuments": 70,
  "stackOverflowDocs": 42,
  "githubIssueDocs": 28,
  "embeddedDocs": 70,
  "status": "OK"
}
```

### Health & Monitoring

#### `GET /actuator/health`
Health status.

#### `GET /actuator/info`
Application information.

#### `GET /actuator/metrics`
Application metrics.

## Configuration

Configuration is in `src/main/resources/application.yaml`.

### Database Configuration
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5433/devquery
    username: devquery
    password: devquery
  jpa:
    hibernate:
      ddl-auto: update    # Auto-create/update schema
```

### LLM & Embeddings Configuration
```yaml
spring:
  ai:
    openai:
      api-key: ${OPENAI_API_KEY}
      chat:
        options:
          model: gpt-4o-mini
      embedding:
        options:
          model: text-embedding-3-small
    vectorstore:
      pgvector:
        initialize-schema: true
        index-type: HNSW
        distance-type: COSINE_DISTANCE
        dimensions: 1536
```

Or use local Ollama:
```yaml
spring:
  ai:
    openai:
      base-url: http://localhost:11434
      chat:
        options:
          model: llama2
      embedding:
        options:
          model: nomic-embed-text
```

### Ingestion Configuration
```yaml
devquery:
  stackexchange:
    api-url: https://api.stackexchange.com/2.3
    site: stackoverflow
    tags: spring-boot                    # Comma-separated tags
    page-size: 50
    max-pages: 10
    api-key: ${STACKEXCHANGE_API_KEY:}

  github:
    api-url: https://api.github.com
    repos: spring-projects/spring-boot  # Comma-separated repos
    per-page: 50
    max-pages: 5
    token: ${GITHUB_TOKEN:}

  ingestion:
    chunk-size: 200                      # Words per chunk
    chunk-overlap: 30                    # Overlap between chunks
    batch-size: 1
```

### Server Configuration
```yaml
server:
  port: 8080

management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics
```

## Tech Stack

### Backend
- **Spring Boot 3.5.14** - Java framework
- **Spring AI 1.1.4** - LLM integration and embeddings
- **Spring Data JPA** - ORM
- **Spring WebFlux** - Streaming responses
- **PostgreSQL 16 + PGVector** - Vector search database
- **Lombok** - Reduced boilerplate

### Frontend
- **React 18.3** - UI library
- **Vite 5.4** - Build tool
- **React Markdown** - Markdown rendering
- **React Syntax Highlighter** - Code highlighting

### Infrastructure
- **Docker & Docker Compose** - Local stack
- **Maven 3.9+** - Java build tool
- **Node.js 18+** - Runtime

## Project Structure

### Backend

```
src/main/java/com/devquery/devquery/
├── DevQueryApplication.java
├── controller/
│   ├── SearchController.java
│   └── AdminController.java
├── dto/
│   ├── SearchRequest.java
│   ├── SearchResponse.java
│   ├── SourceDocument.java
│   └── IngestionStats.java
├── models/
│   └── IngestedContent.java
├── repo/
│   └── IngestedContentRepository.java
└── service/
    ├── EmbeddingService.java
    ├── GitHubIssueIngestionService.java
    ├── RagSearchService.java
    └── StackOverflowIngestionService.java
```

### Frontend

```
frontend/
├── index.html
├── package.json
├── vite.config.js
├── public/
│   └── favicon.svg
└── src/
    ├── main.jsx
    ├── App.jsx
    ├── api.js
    ├── index.css
    └── components/
        ├── Header.jsx
        ├── ChatInput.jsx
        ├── MessageBubble.jsx
        ├── WelcomeScreen.jsx
        └── SourceCard.jsx
```

### Project Root

```
.
├── pom.xml
├── docker-compose.yml
├── application.yaml
├── mvnw, mvnw.cmd
├── api-requests/
│   ├── search-request.http
│   ├── ingestion-request.http
│   └── health-check.http
└── frontend/
```

## Building

### Backend

```bash
./mvnw clean package
java -jar target/DevQuery-0.0.1-SNAPSHOT.jar

# Development with hot-reload
./mvnw spring-boot:run

# Run tests
./mvnw test
```

### Frontend

```bash
cd frontend
npm install
npm run dev      # Opens at http://localhost:5173
npm run build    # Production build
```

### Docker

```bash
docker-compose up --build
```

## Usage

### Web Interface

1. `./mvnw spring-boot:run` - Start backend
2. `npm run dev` - Start frontend (in `frontend/` directory)
3. Open `http://localhost:5173` in your browser

### API Examples

**Ingest data:**
```bash
curl -X POST http://localhost:8080/api/admin/ingest/stackoverflow
```

**Search:**
```bash
curl -X POST http://localhost:8080/api/search \
  -H "Content-Type: application/json" \
  -d '{"query": "How do I implement pagination in Spring Boot?"}'
```

**Stream results:**
```bash
curl -X POST http://localhost:8080/api/search/stream \
  -H "Content-Type: application/json" \
  -d '{"query": "How to handle transactions in Spring?"}'
```

**Check stats:**
```bash
curl http://localhost:8080/api/admin/stats
```

## Roadmap

- [✅] React frontend with streaming responses
- [ ] Hybrid search (vector + full-text)
- [ ] Metadata filtering (tags, dates, scores)
- [ ] Cross-encoder re-ranking
- [ ] Conversation memory for follow-ups
- [ ] Evaluation metrics (precision/recall)
- [ ] Rate limiting and caching
- [ ] More data sources (Reddit, docs)
- [ ] Background refresh and cache warming

## License

MIT