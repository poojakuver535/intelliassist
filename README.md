# IntelliAssist – AI-Powered Customer Support Platform

IntelliAssist is a full-stack customer support platform. Customers chat with an AI assistant that answers **only from the company's own documents** (Retrieval-Augmented Generation with Google Gemini), shows **which document and page** each answer came from, and can escalate to a **support ticket** that admins manage.

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 3.5, Spring Web, Spring Data JPA / Hibernate, Spring Security, JWT (jjwt 0.12), Bean Validation, Maven |
| Database | MySQL 8 |
| AI | Google Gemini API (`gemini-3.8-flash` for answers, `gemini-embedding-001` for embeddings), Apache PDFBox 3, in-memory vector index backed by MySQL |
| Frontend | React 18, Vite 6, React Router 7, Axios, Tailwind CSS 4, lucide-react icons, react-hot-toast, react-markdown |
| Testing | JUnit 5, Mockito, Spring MockMvc, H2 (in-memory DB for tests), Postman collection |

---

## Features

**Customer:** register / login (JWT) · dashboard with stats · AI chat with cited sources · conversation history (search, reopen, delete) · create support tickets (pre-filled from a chat) · track and close tickets · profile and password change

**Admin:** admin login · dashboard statistics (customers, tickets by status, documents, chunks, AI status) · upload PDF documents (drag and drop) · knowledge base management (status, pages, chunks, delete) · ticket management (filter, search, change status, reply) · customer list with activity counts

**AI (genuine RAG):**
1. Admin uploads a PDF → PDFBox extracts text per page → text is split into ~1000-character overlapping chunks.
2. Each chunk is converted to a 768-dimension vector by Gemini embeddings and stored in MySQL (`document_chunks.embedding`).
3. A customer question is embedded → cosine similarity finds the top-4 most relevant chunks.
4. Those chunks (numbered, with document title and page) plus the question and recent chat history are sent to Gemini with strict grounding rules.
5. Gemini answers with citations like `[1]`. The backend maps the citations back to documents/pages and saves everything in the conversation history.

---

## Project structure

```
intelliassist/
├── backend/                         Spring Boot REST API
│   ├── pom.xml
│   ├── .env.example                 copy to .env and fill in your secrets
│   └── src/main/java/com/intelliassist/
│       ├── config/       SecurityConfig, typed @ConfigurationProperties, DataInitializer (creates admin)
│       ├── controller/   REST endpoints (Auth, User, Customer, Chat, Ticket, Admin, Health)
│       ├── service/      business logic (AuthService, ChatService, TicketService, DocumentService, ...)
│       ├── repository/   Spring Data JPA interfaces
│       ├── entity/       JPA entities: User, Conversation, ChatMessage, SupportTicket, KnowledgeDocument, DocumentChunk
│       ├── dto/          request/response records with validation annotations
│       ├── security/     JwtService, JwtAuthenticationFilter, UserPrincipal, 401/403 JSON handlers
│       ├── exception/    custom exceptions + GlobalExceptionHandler
│       ├── ai/           GeminiClient, PdfTextExtractor, TextChunker, VectorStore, RagService
│       └── util/         VectorUtils (cosine similarity, float[] <-> bytes)
├── frontend/                        React + Vite app
│   └── src/ api/ context/ components/ pages/ utils/
├── sample-data/NovaMart-Help-Center.pdf   fictional help-center PDF to demo RAG
├── postman/IntelliAssist.postman_collection.json
└── docs/
    ├── INTERVIEW_GUIDE.md           architecture, flows, 40 Q&A, demo script
    └── schema.sql                   reference DDL of the MySQL tables
```

---

## 1. Prerequisites

Check each one in a terminal (PowerShell, Command Prompt or VS Code terminal):

| Tool | Check | Expected |
|---|---|---|
| JDK 21 | `java -version` | `openjdk version "21..."` |
| Maven 3.9+ | `mvn -v` | `Apache Maven 3.9.x` and `Java version: 21` |
| Node.js 20+ | `node -v` | `v20.x` or `v22.x` |
| npm | `npm -v` | `10.x` |
| MySQL 8 | `mysql --version` (or open MySQL Workbench) | `8.x` |
| Git | `git --version` | `git version 2.x` |

- **Maven not installed?** Download the binary zip from maven.apache.org, extract it (e.g. `C:\tools\maven`), add `C:\tools\maven\bin` to your `PATH`, and open a new terminal. In VS Code, install **Extension Pack for Java** and **Spring Boot Extension Pack** too.
- **Gemini API key:** create one for free at https://aistudio.google.com/apikey

## 2. Database

Start the MySQL server (Windows: Services → MySQL80 → Start). You don't need to create tables yourself:
- the JDBC URL has `createDatabaseIfNotExist=true`, so the `intelliassist` database is created on first start;
- Hibernate (`ddl-auto: update`) creates the tables, foreign keys and indexes from the `@Entity` classes.

Optional: a dedicated MySQL user instead of `root` (run in MySQL Workbench):

```sql
CREATE DATABASE IF NOT EXISTS intelliassist;
CREATE USER 'intelliassist'@'localhost' IDENTIFIED BY 'choose_a_password';
GRANT ALL PRIVILEGES ON intelliassist.* TO 'intelliassist'@'localhost';
FLUSH PRIVILEGES;
```

## 3. Backend

```bash
cd backend
copy .env.example .env        # Windows   (macOS/Linux: cp .env.example .env)
```

Edit `backend/.env`:

```properties
DB_USERNAME=root
DB_PASSWORD=<your MySQL password>
JWT_SECRET=<at least 32 random characters>
ADMIN_EMAIL=admin@intelliassist.com
ADMIN_PASSWORD=<a strong admin password>
GEMINI_API_KEY=<your Gemini key>
```

`.env` is git-ignored, so your secrets never reach GitHub. Spring Boot reads it via `spring.config.import` in `application.yml`.

Run:

```bash
mvn spring-boot:run
```

Expected log lines:

```
Admin account created for admin@intelliassist.com
Vector store ready: 0 chunks loaded
Tomcat started on port 8080 (http) with context path '/'
Started IntelliAssistApplication in 4.2 seconds
```

Check it: open http://localhost:8080/api/health →

```json
{"status":"UP","aiConfigured":true,"indexedChunks":0}
```

## 4. Frontend

In a second terminal:

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. If your backend is on another URL, copy `frontend/.env.example` to `frontend/.env` and change `VITE_API_BASE_URL`.

## 5. Demo in 3 minutes

1. Log in with your `ADMIN_EMAIL` / `ADMIN_PASSWORD` → **Knowledge Base** → upload `sample-data/NovaMart-Help-Center.pdf`. Status becomes **Ready** with 4 pages and about 6 chunks (1000 characters each, set by `app.rag.chunk-size`).
2. Log out → **Register** a customer account.
3. **AI Assistant** → ask:
   - *"How many days do I have to return a product?"* → 30 days, cites the Returns section (page 1)
   - *"I was charged twice, what should I do?"* → cites the Payments section (page 3)
   - *"Do you sell cars?"* → says it isn't in the knowledge base and suggests a ticket (proves grounding)
4. Click **Not helpful? Create a ticket** → the form is pre-filled → submit.
5. Log in as admin → **Tickets** → open it, set **In progress**, write a reply → the customer sees the status and reply under **My Tickets**.

## 6. Tests

```bash
cd backend
mvn test
```

| Test | What it proves |
|---|---|
| `VectorUtilsTest` | cosine similarity, normalisation, float↔byte conversion |
| `TextChunkerTest` | chunk size limit, overlap, no split words, page numbers, whitespace clean-up |
| `InMemoryVectorStoreTest` | top-K ranking, minimum score filter, document removal |
| `RagServiceTest` (Mockito) | retrieved chunks go into the prompt, low-score chunks don't, citations map to sources |
| `AuthServiceTest` (Mockito) | password is BCrypt-hashed, email normalised, duplicate email → 409 |
| `TicketServiceTest` (Mockito) | status update, closed tickets can't reopen, ownership check |
| `IntelliAssistIntegrationTest` (MockMvc + H2) | full HTTP flows: validation 400, duplicate 409, wrong password 401, missing token 401, wrong role 403, ticket lifecycle, PDF upload → chunking → retrieval → chat with sources → history |

The integration test replaces only the external Gemini API with a Mockito mock, which returns deterministic "bag of words" embeddings. Everything else (security, controllers, services, JPA, PDF parsing, chunking, vector search) runs for real.

**Postman:** import `postman/IntelliAssist.postman_collection.json`. Run **Login (admin)** or **Login (customer)** first; the token is saved automatically for the other requests.

---

## REST API

All endpoints except `/api/auth/**` and `/api/health` need the header `Authorization: Bearer <token>`.

| Method | Endpoint | Role | Description |
|---|---|---|---|
| POST | `/api/auth/register` | public | Create customer account → `{token, user}` |
| POST | `/api/auth/login` | public | Log in → `{token, user}` |
| GET | `/api/health` | public | Status, AI configured, indexed chunks |
| GET / PUT | `/api/users/me` | any | View / update profile |
| PUT | `/api/users/me/password` | any | Change password |
| GET | `/api/customer/dashboard` | CUSTOMER | Customer stats |
| POST | `/api/chat` | CUSTOMER | Ask AI `{message, conversationId?}` |
| GET | `/api/conversations` | CUSTOMER | My conversations |
| GET | `/api/conversations/{id}/messages` | CUSTOMER | Messages with sources |
| DELETE | `/api/conversations/{id}` | CUSTOMER | Delete conversation |
| POST | `/api/tickets` | CUSTOMER | Create ticket |
| GET | `/api/tickets` | CUSTOMER | My tickets |
| GET | `/api/tickets/{id}` | CUSTOMER | One of my tickets |
| PATCH | `/api/tickets/{id}/close` | CUSTOMER | Close my ticket |
| GET | `/api/admin/dashboard` | ADMIN | Platform statistics |
| GET | `/api/admin/users` | ADMIN | Customers with ticket/chat counts |
| GET | `/api/admin/tickets?status=OPEN` | ADMIN | All tickets (optional filter) |
| PATCH | `/api/admin/tickets/{id}/status` | ADMIN | `{status, adminResponse}` |
| POST | `/api/admin/documents` | ADMIN | Upload PDF (multipart `file`, optional `title`) |
| GET | `/api/admin/documents` | ADMIN | Knowledge base documents |
| DELETE | `/api/admin/documents/{id}` | ADMIN | Delete document and its chunks |

Errors always use one JSON shape:

```json
{ "timestamp": "...", "status": 400, "error": "Bad Request", "message": "Validation failed",
  "path": "/api/auth/register", "fieldErrors": { "email": "Email must be valid" } }
```

---

## Troubleshooting

| Problem | Fix |
|---|---|
| `Could not resolve placeholder 'DB_PASSWORD'` | `backend/.env` is missing or you ran Maven from another folder. Run `mvn spring-boot:run` inside `backend/`. |
| `JWT_SECRET is missing or shorter than 32 characters` | Put a longer secret in `.env`. |
| `Access denied for user 'root'@'localhost'` | Wrong `DB_PASSWORD`. |
| `Communications link failure` | MySQL server is not running, or not on port 3306. |
| Frontend shows "Cannot reach the server" | Backend is not running on 8080. |
| CORS error in the browser console | Frontend is not on `http://localhost:5173`. Set `CORS_ALLOWED_ORIGINS` in `.env`. |
| Chat returns "AI is not configured" | Set `GEMINI_API_KEY` and restart the backend. |
| `Gemini API error 404 ... model not found` | Google renamed or retired the model. Set `GEMINI_CHAT_MODEL` to a current model from https://ai.google.dev/gemini-api/docs/models |
| `Gemini API error 429` | Free-tier rate limit. Wait a minute and retry. |
| PDF upload fails with "No readable text found" | The PDF is a scanned image. Use a text-based PDF. |

## Publishing to GitHub

```bash
git init
git add .
git commit -m "IntelliAssist: AI customer support platform with Spring Boot, React and Gemini RAG"
git branch -M main
git remote add origin https://github.com/<your-username>/intelliassist.git
git push -u origin main
```

Before pushing, run `git status` and confirm that `backend/.env` is **not** listed. Optionally run `mvn -N wrapper:wrapper` inside `backend/` once, so others can build with `./mvnw` without installing Maven.

## Design decisions and limitations (be ready to discuss)

- **Vector store:** MySQL 8 has no vector type, so embeddings are stored as bytes in MySQL and searched in memory with exact cosine similarity. This is fast and accurate for thousands of chunks. For millions, move to a vector database (Qdrant, pgvector, Pinecone) or MySQL HeatWave. Only the `VectorStore` implementation would change.
- **Synchronous PDF indexing:** uploads are indexed during the request (simple and easy to explain). A production system would use a background job queue and show progress.
- **Schema management:** `ddl-auto=update` is used for development. Production would use Flyway migrations and `ddl-auto=validate`.
- **JWT in localStorage:** simple for a SPA. A stricter setup would use short-lived access tokens plus an httpOnly refresh-token cookie.
