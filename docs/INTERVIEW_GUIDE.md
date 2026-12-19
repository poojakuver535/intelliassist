# IntelliAssist – Interview and Demo Guide

Use this guide to explain the project as you would to a client in the UK or Germany: clearly, calmly, and with the business value first.

---

## 1. Project introduction

### 30-second version
> "IntelliAssist is an AI-powered customer support platform I built with Spring Boot, React, MySQL and Google Gemini. Customers ask questions in a chat, and the AI answers **only from the company's own documents** using Retrieval-Augmented Generation. Every answer shows the document and page it came from. If the AI can't help, the customer raises a support ticket in one click, and admins manage tickets and the knowledge base from their own dashboard."

### 2-minute version (add these points)
- **Problem:** support teams answer the same questions again and again; generic chatbots invent answers ("hallucinate").
- **Solution:** admins upload PDFs (policies, FAQs). The system splits them into chunks, converts each chunk into an embedding vector, and stores it. A question is matched to the most relevant chunks by meaning, and Gemini must answer from those chunks only, with citations.
- **Two roles:** customer (chat, history, tickets, profile) and admin (statistics, documents, tickets, customers). Access is enforced in the backend with JWT and Spring Security roles.
- **Engineering:** layered architecture (controller → service → repository), DTOs with validation, a global exception handler, BCrypt passwords, and unit plus integration tests with JUnit 5, Mockito and MockMvc.

---

## 2. Architecture

```
┌──────────────────────┐   HTTPS + JSON    ┌─────────────────────────────────────────────┐
│  React SPA (Vite)    │  Authorization:   │  Spring Boot 3 (Java 21)                     │
│  React Router        │  Bearer <JWT>     │                                             │
│  Axios interceptors  │ ────────────────► │  JwtAuthenticationFilter → SecurityFilterChain│
│  AuthContext         │                   │          │                                  │
│  Tailwind UI         │ ◄──────────────── │  Controllers (REST, @Valid DTOs)             │
└──────────────────────┘                   │          │                                  │
                                           │  Services (business logic, @Transactional)  │
                                           │     │                     │                 │
                                           │  Repositories (JPA)     AI layer            │
                                           │     │                 GeminiClient ─────────┼──► Google Gemini API
                                           │     │                 RagService            │    (embeddings + chat)
                                           │     │                 InMemoryVectorStore   │
                                           │     │                 PdfTextExtractor      │
                                           └─────┼───────────────────────────────────────┘
                                                 ▼
                                           MySQL 8 (users, conversations, chat_messages,
                                           support_tickets, knowledge_documents, document_chunks)
```

**Why layers?** Each layer has one job. Controllers handle HTTP only. Services hold the business rules and transactions. Repositories talk to the database. This makes the code testable: I can test a service with mocked repositories, without HTTP or a database.

---

## 3. Request–response flows

### 3.1 Login
1. React `Login.jsx` validates the form, then calls `authApi.login()` → `POST /api/auth/login`.
2. `AuthController.login()` receives a `LoginRequest`; `@Valid` checks `@NotBlank` and `@Email`.
3. `AuthService.login()` calls `AuthenticationManager.authenticate()`. Spring's `DaoAuthenticationProvider` loads the user through `CustomUserDetailsService` and compares the password with the BCrypt hash.
4. If it matches, `JwtService.generateToken()` signs a JWT (HS256) with `sub=email`, `uid`, `role`, `iat`, `exp`.
5. The response `{token, tokenType, expiresInMs, user}` goes back. React stores the token in `localStorage` and the user in `AuthContext`, then redirects by role.
6. Wrong password → `BadCredentialsException` → `GlobalExceptionHandler` → **401** JSON.

### 3.2 Any protected request (e.g. "My tickets")
1. The Axios request interceptor adds `Authorization: Bearer <token>`.
2. `JwtAuthenticationFilter` (runs once per request) validates the signature and expiry, loads the user and puts an `Authentication` in the `SecurityContext`.
3. `SecurityFilterChain` checks the URL rule: `/api/tickets/**` needs `ROLE_CUSTOMER`.
4. `TicketController.myTickets(@AuthenticationPrincipal UserPrincipal p)` → `TicketService.listForCustomer(p.id())` → `findByCustomerIdOrderByCreatedAtDesc` → entity → `TicketResponse` DTO → JSON.
5. No token → **401** (`RestAuthenticationEntryPoint`). Wrong role → **403** (`RestAccessDeniedHandler`).

### 3.3 AI chat (RAG)
1. `Chat.jsx` shows the question immediately (optimistic UI) and calls `POST /api/chat {message, conversationId}`.
2. `ChatService.ask()` finds the conversation (with an **ownership check**: `findByIdAndUserId`) or creates one, loads the last 6 messages as history, and saves the user message.
3. `RagService.answer()`:
   - **Retrieve:** `GeminiClient.embed(question, RETRIEVAL_QUERY)` → 768-number vector → `InMemoryVectorStore.search()` computes cosine similarity with every chunk vector and keeps the top 4 with score ≥ 0.50.
   - **Augment:** builds a prompt: `CONTEXT: [1] (Source: Return Policy, page 2) ...text... QUESTION: ...`
   - **Generate:** `GeminiClient.generate(systemInstruction, history + prompt)`. The system instruction says: answer only from CONTEXT, cite with [n], admit when the answer is not there.
4. `selectSources()` reads the `[n]` citations in the answer and maps them back to document title, page, score and snippet.
5. The assistant message plus sources (as JSON) is saved, and the response returns both messages. React renders markdown and the source chips.
6. **Design choice:** the Gemini call is **not** inside a DB transaction, so we don't hold a database connection open while waiting several seconds for an external API.

### 3.4 Admin uploads a PDF (indexing)
1. `Documents.jsx` sends `multipart/form-data` → `POST /api/admin/documents`.
2. `DocumentService.upload()` validates: `.pdf` extension **and** `%PDF` magic bytes, max 20 MB.
3. Saves a `KnowledgeDocument` with status `PROCESSING`.
4. `PdfTextExtractor` (PDFBox) reads the text **page by page**, so we can cite page numbers.
5. `TextChunker` normalises whitespace and splits each page into ~1000-character chunks with 200 characters of overlap, cutting at sentence or word boundaries.
6. `GeminiClient.embedBatch()` embeds up to 100 chunks per API call (`RETRIEVAL_DOCUMENT`, with the document title).
7. Chunks and vectors (as bytes) are saved in `document_chunks`; the document becomes `READY`; vectors are added to the in-memory store.
8. Any failure → status `FAILED` with the error message shown in the UI.

---

## 4. Database design

| Table | Key columns | Relationship |
|---|---|---|
| `users` | id, full_name, email (UNIQUE), password (BCrypt), role | 1 user → many conversations, tickets |
| `conversations` | id, user_id (FK), title, created_at, updated_at | 1 conversation → many messages |
| `chat_messages` | id, conversation_id (FK, ON DELETE CASCADE), role, content, sources_json | many → 1 conversation |
| `support_tickets` | id, customer_id (FK), subject, description, category, priority, status, admin_response | many → 1 user |
| `knowledge_documents` | id, title, file_name, status, page_count, chunk_count, uploaded_by (FK) | 1 document → many chunks |
| `document_chunks` | id, document_id (FK, CASCADE), chunk_index, page_number, content, embedding (LONGBLOB) | UNIQUE(document_id, chunk_index) |

**Indexes and why:**
- `users.email` UNIQUE → fast login lookup and no duplicate accounts.
- `conversations(user_id, updated_at)` → "my conversations, newest first" in one index scan.
- `chat_messages(conversation_id, created_at)` → load a conversation in order.
- `support_tickets(status)`, `(customer_id)`, `(created_at)` → admin filters and the customer's list.

**Enums stored as strings** (`@Enumerated(EnumType.STRING)`), so adding a new value never breaks existing rows.

---

## 5. Spring annotations cheat sheet

| Annotation | Meaning |
|---|---|
| `@SpringBootApplication` | `@Configuration` + `@EnableAutoConfiguration` + `@ComponentScan` |
| `@RestController` | Controller whose return values are written as JSON |
| `@RequestMapping`, `@GetMapping`, `@PostMapping`, `@PatchMapping` | Map URLs and HTTP methods to methods |
| `@RequestBody` / `@PathVariable` / `@RequestParam` / `@RequestPart` | Read the JSON body, a URL segment, a query parameter, or a multipart file |
| `@Valid` | Run Bean Validation on the DTO (`@NotBlank`, `@Email`, `@Size`, `@Pattern`) |
| `@AuthenticationPrincipal` | Inject the logged-in user from the SecurityContext |
| `@Service`, `@Component`, `@Repository` | Spring-managed beans (singletons) found by component scan |
| `@Transactional` | All DB work in the method commits or rolls back together; `readOnly = true` for queries |
| `@Entity`, `@Table`, `@Id`, `@GeneratedValue`, `@Column` | JPA mapping of a class to a table |
| `@ManyToOne(fetch = LAZY)`, `@JoinColumn` | Foreign-key relationship, loaded only when used |
| `@CreationTimestamp`, `@UpdateTimestamp` | Hibernate fills the dates automatically |
| `@EntityGraph` | Fetch a relation in the same query (avoids N+1) |
| `@Query`, `@Modifying` | Custom JPQL, and an update/delete query |
| `@RestControllerAdvice`, `@ExceptionHandler` | Global error handling for all controllers |
| `@ConfigurationProperties` | Bind `app.*` settings from `application.yml` into a typed record |
| `@Configuration`, `@Bean` | Declare beans manually (SecurityFilterChain, PasswordEncoder) |
| `@EventListener(ApplicationReadyEvent.class)` | Run code once the app has started (load vectors) |

**Dependency injection:** every class receives its dependencies through the **constructor** (no `@Autowired` on fields). This makes dependencies explicit and lets tests pass mocks.

---

## 6. How React talks to Spring Boot
- `api/client.js` creates one Axios instance with `baseURL = http://localhost:8080/api`.
- **Request interceptor:** adds the JWT to every call. **Response interceptor:** on 401, logs out.
- `api/services.js` has one function per endpoint, e.g. `ticketApi.create(data)`.
- `AuthContext` (React Context) shares `user`, `login`, `logout` with all components.
- `ProtectedRoute` hides pages from the wrong role. This is only for UX: **the backend is the real security**.
- **CORS:** the browser blocks calls from `localhost:5173` to `localhost:8080` unless the server allows it. `SecurityConfig.corsConfigurationSource()` allows the frontend origin, methods and headers.

## 7. How Spring Boot connects to MySQL
`spring-boot-starter-data-jpa` + `mysql-connector-j` + the `spring.datasource.*` properties → Spring Boot auto-configures a **HikariCP connection pool**, Hibernate as the JPA provider and the `EntityManager`. Repository interfaces extend `JpaRepository`; Spring generates their implementations at runtime, and derived method names such as `findByCustomerIdOrderByCreatedAtDesc` become SQL.

## 8. JWT in simple words
A JWT is a signed ID card: `header.payload.signature` (Base64). The payload says who you are and when the token expires. The server signs it with a secret key (HMAC-SHA256). On each request the server recomputes the signature: if someone changed the payload, the signature doesn't match and the token is rejected. Because the token contains everything needed, the server keeps **no session** (stateless), which scales horizontally.

## 9. Embeddings and vector search in simple words
An embedding model turns text into a list of numbers (here 768) so that **texts with similar meaning get similar vectors**. "How do I get my money back?" and "Refund policy" share no words, but their vectors point in a similar direction. **Cosine similarity** measures that angle: 1 = same meaning, about 0 = unrelated. We compare the question vector with every chunk vector and take the closest ones. That's semantic search; keyword search would miss it.

---

## 10. Testing strategy
- **Unit tests (JUnit 5 + Mockito):** services and AI logic in isolation. Repositories and Gemini are mocked, so tests are fast and deterministic. Examples: password is hashed before saving; a closed ticket cannot be reopened; the RAG prompt contains the retrieved chunk and not the low-score one.
- **Pure logic tests:** chunker (size, overlap, word boundaries), vector math, vector store ranking.
- **Integration test (`@SpringBootTest` + MockMvc + H2):** real security filters, controllers, services, JPA and PDF parsing. It checks the status codes 201/400/401/403/404/409, the ticket lifecycle across two roles, and the full RAG pipeline with a generated PDF. Only the external Gemini API is mocked, with deterministic embeddings.
- **Manual/API tests:** Postman collection with scripts that save tokens and assert status codes.
- **Why mock Gemini?** Tests must not depend on network, cost or non-deterministic AI output. The real integration is verified manually with a real key.

---

## 11. Technical challenges (and how I solved them)
1. **Hallucination.** Strict system instruction, low temperature (0.2), a similarity threshold, mandatory `[n]` citations, and an explicit "say you don't know and suggest a ticket" rule.
2. **Citing pages.** Text is extracted page by page and chunks never cross pages, so every chunk knows its page number.
3. **Words or sentences cut in half.** The chunker cuts at sentence ends or spaces and overlaps 200 characters.
4. **No vector type in MySQL 8.** Vectors are stored as bytes in MySQL (persistent) and searched in memory (fast), behind a `VectorStore` interface so a real vector DB can replace it.
5. **Long external calls inside transactions.** The Gemini call happens outside `@Transactional`, so the DB connection pool isn't blocked.
6. **LazyInitializationException** after a transaction closed. DTOs are built inside the service transaction, and `@EntityGraph` fetches related data in one query.
7. **Security of other users' data.** Every customer query includes the user id (`findByIdAndCustomerId`), so a customer can never read someone else's ticket or conversation; the API answers 404.
8. **Secrets.** Nothing is hardcoded; values come from environment variables or a git-ignored `.env`.

---

## 12. Demo script (8–10 minutes, client style)

1. **Context (30 s):** "Imagine you are an online retailer with hundreds of repeated support questions a day."
2. **Landing page (30 s):** value proposition and how RAG works in 4 steps.
3. **Admin → Knowledge Base (1.5 min):** upload `NovaMart-Help-Center.pdf`. "The system has read 4 pages, split them into chunks and created embeddings. It is now searchable."
4. **Customer → AI Assistant (3 min):**
   - "How many days do I have to return a product?" → open the **sources**: "Here is exactly where the answer came from: page 1."
   - Follow-up: "And how long does the refund take?" → it uses conversation history.
   - "Do you sell cars?" → "It doesn't invent answers. It says it doesn't know and offers a ticket. For a business, that's the most important property."
5. **Escalation (1 min):** "Not helpful? Create a ticket" → pre-filled form → submit.
6. **Admin → Tickets (1 min):** filter Open, set In progress, reply. **Customer → My Tickets:** sees the status and reply.
7. **Admin dashboard (30 s):** statistics.
8. **Code tour (2 min, if asked):** `RagService` → `ChatService` → `SecurityConfig` → `IntelliAssistIntegrationTest`.
9. **Close:** "Next steps would be streaming answers, background indexing, a dedicated vector database and a mobile app on the same REST API."

**Tips for the call:** share only the browser window; zoom to 110–125%; log in as admin in one browser profile and as customer in an incognito window; upload the PDF *before* the call as a fallback; have Postman ready in case the UI has an issue; speak slowly and pause after each key point.

---

## 13. 40 interview questions with answers

### Project and architecture
**1. Explain your project in one minute.** → Use the 30-second version above, then name the stack.

**2. Why a layered architecture?** Separation of concerns: controllers handle HTTP, services hold business rules and transactions, repositories handle data. Each layer can be tested and changed independently.

**3. Why DTOs instead of returning entities?** Entities are the database model. DTOs are the API contract. DTOs hide sensitive fields (the password hash), avoid lazy-loading errors and infinite JSON recursion, and let the API stay stable when the database changes.

**4. Why Java records for DTOs?** They're immutable, concise, and give constructor, accessors, `equals`/`hashCode` automatically. That's ideal for data carriers.

**5. What happens when a request arrives at Spring Boot?** Tomcat → security filter chain (JWT filter, authorization) → `DispatcherServlet` → controller method (JSON converted to a DTO, validated) → service → repository → response DTO → Jackson writes JSON.

**6. How do you handle errors?** Services throw meaningful exceptions (`ResourceNotFoundException`, `ConflictException`...). `GlobalExceptionHandler` (`@RestControllerAdvice`) maps them to HTTP status codes with one JSON shape, and never leaks stack traces.

**7. Constructor injection vs field injection?** Constructor injection makes dependencies explicit and final, prevents half-built objects, and makes unit testing easy without Spring.

### Database / JPA
**8. Explain your entities and relationships.** See the database section: users 1–N conversations 1–N messages; users 1–N tickets; documents 1–N chunks.

**9. What is the N+1 problem and how did you avoid it?** Loading a list (N tickets) and then lazily loading each ticket's customer causes N extra queries. I used `@EntityGraph(attributePaths = "customer")` to fetch them in one join.

**10. LAZY vs EAGER fetching?** LAZY loads a relation only when accessed (default here, for performance). EAGER always loads it. LAZY needs an open session, so I build DTOs inside transactions.

**11. What does `@Transactional` do?** It opens a transaction before the method and commits after it, or rolls back on a runtime exception. Inside it, entity changes are automatically flushed (dirty checking). That's why `updateProfile` needs no `save()`.

**12. Why `EnumType.STRING`?** `ORDINAL` stores 0, 1, 2; reordering the enum would silently corrupt data. `STRING` stores the name.

**13. `ddl-auto=update` in production?** No. Use Flyway or Liquibase versioned migrations and `validate`. `update` is convenient only for development.

**14. Why indexes, and what's the trade-off?** Indexes make searches and sorts fast. The cost is extra storage and slower inserts/updates. I indexed the columns used in WHERE and ORDER BY.

### Security
**15. How does JWT authentication work in your app?** Login verifies the BCrypt password and returns a signed JWT. The client sends it as a Bearer token. `JwtAuthenticationFilter` validates the signature and expiry on each request and sets the SecurityContext. Rules in `SecurityConfig` decide access by role.

**16. Why stateless sessions?** No server-side session storage, so any server instance can handle any request. This makes horizontal scaling simple.

**17. Why disable CSRF?** CSRF exploits cookies that the browser sends automatically. We use an Authorization header, which the browser does not attach automatically, so CSRF does not apply.

**18. Why BCrypt?** It is slow and salted by design, so brute force and rainbow tables are impractical, and two identical passwords get different hashes.

**19. How do you implement role-based access?** Roles become authorities `ROLE_CUSTOMER` / `ROLE_ADMIN`; URL rules use `hasRole()`; data-level checks (owner id in queries) stop customers from reading each other's data.

**20. What would you improve in security?** Short-lived access tokens with httpOnly refresh-token cookies, token revocation, rate limiting on login and chat, account lockout, HTTPS everywhere, and secrets in a vault.

**21. What is CORS?** A browser rule that blocks cross-origin requests unless the server allows them. I allowed only the frontend origin, the needed methods, and the Authorization/Content-Type headers.

### React
**22. How is state managed?** Local `useState` for page state; React Context (`AuthContext`) for the global login state. That was enough here; Redux or React Query could be added as it grows.

**23. How do you protect routes?** `ProtectedRoute` checks login and role and redirects. It's for UX only; the backend enforces real security.

**24. How do you call the API?** One Axios instance with interceptors (JWT header, global 401 handling) and a service module with one function per endpoint.

**25. How do you show loading, errors and validation?** Each page has loading/error/empty states; buttons show spinners; forms validate on the client (same rules as the backend) and also display backend `fieldErrors`; toasts show success and failure.

**26. What is optimistic UI in your chat?** The question appears immediately, before the server answers. If the call fails, an error bubble replaces the AI answer.

### AI, RAG, embeddings
**27. What is RAG?** Retrieval-Augmented Generation: retrieve relevant passages from your own data, put them in the prompt, and let the LLM generate an answer grounded in them. It gives current, company-specific and verifiable answers without retraining the model.

**28. Why RAG instead of fine-tuning?** It's cheaper and immediate: new documents work as soon as they are uploaded. It gives citations, and removing a document removes its knowledge. Fine-tuning changes style or behaviour but is poor at reliably storing facts.

**29. What is an embedding?** A numeric vector that represents the meaning of a text. Similar meanings give nearby vectors.

**30. What is cosine similarity?** The cosine of the angle between two vectors: dot product divided by the product of their lengths. 1 = same direction (same meaning).

**31. Why chunking, and how did you choose the size?** Smaller chunks give precise retrieval and fit the prompt limits. Too small loses context. 1000 characters with 200 overlap is a common, balanced starting point, and it's configurable.

**32. Why different task types (RETRIEVAL_DOCUMENT / RETRIEVAL_QUERY)?** Gemini optimises the vectors for asymmetric search: short questions versus longer passages. This improves retrieval quality.

**33. How do you reduce hallucinations?** Grounding instructions, low temperature, a similarity threshold, required citations, an explicit "I don't know" path, and showing sources to the user.

**34. How do you handle conversation context?** The last 6 messages are sent as previous turns, so follow-up questions such as "and how long does that take?" work.

**35. Is your vector store production-ready?** For thousands of chunks, yes: it's exact and takes milliseconds, and vectors persist in MySQL. For millions I'd use an ANN index (HNSW) in Qdrant, pgvector or a managed vector DB. The `VectorStore` interface makes that a contained change.

**36. What if the Gemini API is down or slow?** Timeouts are configured; errors become a clear 503 message; the customer can still create a ticket. Improvements: retry with backoff, a circuit breaker (Resilience4j), and response caching for frequent questions.

**37. How is the API key protected?** It lives only on the backend (env var or `.env`), is sent in a header (not the URL), and is never exposed to the browser.

### Testing and process
**38. How did you test the application?** Unit tests with Mockito for services and RAG logic, pure tests for the chunker and vector math, a MockMvc + H2 integration test for full flows and security, and a Postman collection for manual API testing.

**39. Why mock the AI in tests?** External APIs are slow, cost money and are non-deterministic. Mocks make tests fast and repeatable. Real behaviour is verified manually with a key.

**40. If you had more time, what would you add?** Streaming answers (Server-Sent Events), background document indexing with progress, Flyway migrations, Docker Compose, CI on GitHub Actions, refresh tokens, answer feedback (thumbs up/down) to measure quality, multi-language support, and a **React Native mobile app reusing the same REST API and JWT auth**.

---

## 14. If they ask about mobile apps
The backend is a stateless REST API with JWT, so a mobile client needs **no backend changes**. A React Native (Expo) app could reuse the same `services.js` API functions, store the token in secure storage (Keychain/Keystore) instead of localStorage, and use push notifications when a ticket status changes.

## 15. Honest limitations (say them before they ask)
- Scanned (image-only) PDFs are not supported (it would need OCR).
- Indexing is synchronous; very large PDFs make the admin wait.
- The in-memory vector index is per server instance. For several instances, use a shared vector DB.
- Answers are not streamed yet.

Being open about trade-offs shows engineering maturity. Interviewers value that more than a "perfect" project.
