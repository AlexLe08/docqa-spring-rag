-- DocQA's first schema: users own documents, documents are split into
-- chunks, and each chunk has an embedding for vector search.

create extension if not exists vector;

-- Sign-in comes in milestone 1.5, which adds its own columns.
create table users (
    id bigint generated always as identity primary key,
    email text not null,
    created_at timestamptz not null default now()
);

-- One account per address, whatever its case: A@x.com and a@x.com are
-- the same person.
create unique index users_email_lower_idx on users (lower(email));

-- status follows ingestion: queued when uploaded, then processing, and
-- ready or failed (milestone 1.4 runs it in a background worker). The
-- app sets updated_at with each status change; nothing here updates it.
create table documents (
    id bigint generated always as identity primary key,
    user_id bigint not null references users (id) on delete cascade,
    filename text not null,
    content_type text not null,
    status text not null default 'queued'
        check (status in ('queued', 'processing', 'ready', 'failed')),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create index documents_user_id_idx on documents (user_id);

-- chunk_index orders a document's chunks; the pair is unique so a
-- re-run of ingestion can't store a chunk twice.
create table chunks (
    id bigint generated always as identity primary key,
    document_id bigint not null references documents (id) on delete cascade,
    chunk_index integer not null check (chunk_index >= 0),
    content text not null,
    token_count integer not null check (token_count > 0),
    unique (document_id, chunk_index)
);

-- One embedding per chunk. The vector's length isn't fixed here because
-- the embedding model isn't chosen until milestone 1.2: model and
-- dimensions record which produced it, and the check keeps them honest.
-- The vector index (HNSW) needs a fixed length, so it comes with 1.2.
create table embeddings (
    chunk_id bigint primary key references chunks (id) on delete cascade,
    model text not null,
    dimensions integer not null check (dimensions > 0),
    embedding vector not null check (vector_dims(embedding) = dimensions),
    created_at timestamptz not null default now()
);
