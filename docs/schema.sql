-- =====================================================================
-- IntelliAssist – reference schema (MySQL 8)
-- You do NOT need to run this: Hibernate creates these tables from the
-- @Entity classes (spring.jpa.hibernate.ddl-auto=update).
-- It is here so you can read/explain the design, or build an ER diagram
-- in MySQL Workbench (Database > Reverse Engineer) after the app has started.
-- =====================================================================

CREATE TABLE users (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    full_name   VARCHAR(100) NOT NULL,
    email       VARCHAR(150) NOT NULL,
    password    VARCHAR(100) NOT NULL,             -- BCrypt hash, never plain text
    role        VARCHAR(20)  NOT NULL,             -- CUSTOMER | ADMIN
    phone       VARCHAR(20),
    company     VARCHAR(100),
    created_at  DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email),
    INDEX idx_users_role (role)
);

CREATE TABLE conversations (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    user_id     BIGINT       NOT NULL,
    title       VARCHAR(200) NOT NULL,
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_conversations_user_updated (user_id, updated_at),
    CONSTRAINT fk_conversations_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE chat_messages (
    id               BIGINT      NOT NULL AUTO_INCREMENT,
    conversation_id  BIGINT      NOT NULL,
    role             VARCHAR(20) NOT NULL,         -- USER | ASSISTANT
    content          TEXT        NOT NULL,
    sources_json     TEXT,                         -- JSON array of cited chunks (assistant only)
    created_at       DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_chat_messages_conversation_created (conversation_id, created_at),
    CONSTRAINT fk_chat_messages_conversation FOREIGN KEY (conversation_id)
        REFERENCES conversations (id) ON DELETE CASCADE
);

CREATE TABLE support_tickets (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    customer_id     BIGINT       NOT NULL,
    subject         VARCHAR(150) NOT NULL,
    description     TEXT         NOT NULL,
    category        VARCHAR(20)  NOT NULL,         -- GENERAL | BILLING | TECHNICAL | ACCOUNT | OTHER
    priority        VARCHAR(20)  NOT NULL,         -- LOW | MEDIUM | HIGH | URGENT
    status          VARCHAR(20)  NOT NULL,         -- OPEN | IN_PROGRESS | RESOLVED | CLOSED
    admin_response  TEXT,
    created_at      DATETIME(6)  NOT NULL,
    updated_at      DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_tickets_customer (customer_id),
    INDEX idx_tickets_status (status),
    INDEX idx_tickets_created (created_at),
    CONSTRAINT fk_tickets_customer FOREIGN KEY (customer_id) REFERENCES users (id)
);

CREATE TABLE knowledge_documents (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    title          VARCHAR(200) NOT NULL,
    file_name      VARCHAR(255) NOT NULL,
    file_size      BIGINT       NOT NULL,
    page_count     INT,
    chunk_count    INT,
    status         VARCHAR(20)  NOT NULL,          -- PROCESSING | READY | FAILED
    error_message  VARCHAR(500),
    uploaded_by    BIGINT,
    created_at     DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_documents_status (status),
    CONSTRAINT fk_documents_uploaded_by FOREIGN KEY (uploaded_by) REFERENCES users (id)
);

CREATE TABLE document_chunks (
    id           BIGINT   NOT NULL AUTO_INCREMENT,
    document_id  BIGINT   NOT NULL,
    chunk_index  INT      NOT NULL,
    page_number  INT      NOT NULL,
    content      TEXT     NOT NULL,
    embedding    LONGBLOB NOT NULL,                -- 768 float32 values = 3072 bytes
    PRIMARY KEY (id),
    CONSTRAINT uk_chunks_document_index UNIQUE (document_id, chunk_index),
    CONSTRAINT fk_chunks_document FOREIGN KEY (document_id)
        REFERENCES knowledge_documents (id) ON DELETE CASCADE
);

-- Relationships
--   users 1 ── * conversations 1 ── * chat_messages
--   users 1 ── * support_tickets
--   users 1 ── * knowledge_documents (uploaded_by) 1 ── * document_chunks
