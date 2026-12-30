package dev.alexle.docqa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

// RANDOM_PORT like HealthEndpointTest, so both share one Spring context and one container.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(PostgresContainerConfig.class)
class SchemaMigrationTest {

  @Autowired JdbcTemplate jdbc;

  @BeforeEach
  void emptyTables() {
    jdbc.execute("truncate users, documents, chunks, embeddings restart identity cascade");
  }

  @Test
  void flywayAppliedTheInitialSchema() {
    Boolean success =
        jdbc.queryForObject(
            "select success from flyway_schema_history where version = '1'", Boolean.class);

    assertThat(success).isTrue();
  }

  @Test
  void pgvectorIsInstalled() {
    Integer count =
        jdbc.queryForObject(
            "select count(*) from pg_extension where extname = 'vector'", Integer.class);

    assertThat(count).isEqualTo(1);
  }

  @Test
  void aDocumentStartsQueued() {
    long documentId = insertDocument(insertUser("a@example.com"));

    String status =
        jdbc.queryForObject("select status from documents where id = ?", String.class, documentId);

    assertThat(status).isEqualTo("queued");
  }

  @Test
  void anUnknownDocumentStatusIsRejected() {
    long documentId = insertDocument(insertUser("a@example.com"));

    assertThatThrownBy(
            () -> jdbc.update("update documents set status = 'done' where id = ?", documentId))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void aChunkIndexIsUniqueWithinADocument() {
    long documentId = insertDocument(insertUser("a@example.com"));
    insertChunk(documentId, 0);

    assertThatThrownBy(() -> insertChunk(documentId, 0))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void anEmbeddingIsStoredAndSearchableByDistance() {
    long chunkId = insertChunk(insertDocument(insertUser("a@example.com")), 0);
    insertEmbedding(chunkId, 3, "[1,0,0]");

    Double distance =
        jdbc.queryForObject(
            "select embedding <=> '[1,0,0]'::vector from embeddings where chunk_id = ?",
            Double.class,
            chunkId);

    assertThat(distance).isZero();
  }

  @Test
  void anEmbeddingWhoseLengthDiffersFromItsDimensionsIsRejected() {
    long chunkId = insertChunk(insertDocument(insertUser("a@example.com")), 0);

    assertThatThrownBy(() -> insertEmbedding(chunkId, 4, "[1,0,0]"))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void deletingAUserDeletesTheirDocumentsChunksAndEmbeddings() {
    long userId = insertUser("a@example.com");
    long chunkId = insertChunk(insertDocument(userId), 0);
    insertEmbedding(chunkId, 3, "[1,0,0]");

    jdbc.update("delete from users where id = ?", userId);

    assertThat(count("documents")).isZero();
    assertThat(count("chunks")).isZero();
    assertThat(count("embeddings")).isZero();
  }

  @Test
  void anEmailBelongsToOneUserWhateverItsCase() {
    insertUser("a@example.com");

    assertThatThrownBy(() -> insertUser("A@Example.com"))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void aNegativeChunkIndexIsRejected() {
    long documentId = insertDocument(insertUser("a@example.com"));

    assertThatThrownBy(() -> insertChunk(documentId, -1))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void aChunkWithNoTokensIsRejected() {
    long documentId = insertDocument(insertUser("a@example.com"));

    assertThatThrownBy(() ->
            jdbc.update(
                "insert into chunks (document_id, chunk_index, content, token_count) values"
                    + " (?, 0, '', 0)",
                documentId))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void anEmbeddingWithNoDimensionsIsRejected() {
    long chunkId = insertChunk(insertDocument(insertUser("a@example.com")), 0);

    assertThatThrownBy(() -> insertEmbedding(chunkId, 0, "[1,0,0]"))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  private long insertUser(String email) {
    return jdbc.queryForObject(
        "insert into users (email) values (?) returning id", Long.class, email);
  }

  private long insertDocument(long userId) {
    return jdbc.queryForObject(
        "insert into documents (user_id, filename, content_type) values (?, 'notes.md',"
            + " 'text/markdown') returning id",
        Long.class,
        userId);
  }

  private long insertChunk(long documentId, int chunkIndex) {
    return jdbc.queryForObject(
        "insert into chunks (document_id, chunk_index, content, token_count) values (?, ?,"
            + " 'Some text.', 3) returning id",
        Long.class,
        documentId,
        chunkIndex);
  }

  private void insertEmbedding(long chunkId, int dimensions, String vector) {
    jdbc.update(
        "insert into embeddings (chunk_id, model, dimensions, embedding) values (?, 'test-model',"
            + " ?, ?::vector)",
        chunkId,
        dimensions,
        vector);
  }

  private int count(String table) {
    return jdbc.queryForObject("select count(*) from " + table, Integer.class);
  }
}
