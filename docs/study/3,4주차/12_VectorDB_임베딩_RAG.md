# 12. VectorDB, 임베딩, RAG

### **이번에 배울 것**

이번 학습에서는 현대적인 AI 애플리케이션의 핵심 저장소인 PostgreSQL과 pgvector를 활용하여 고성능 Vector Database를 직접 구축합니다. 단순히 데이터를 쌓는 것을 넘어, LLM이 이해할 수 없는 기업 내부의 기밀 문서나 최신 기술 매뉴얼 같은 '비정형 데이터'를 AI가 읽을 수 있는 형태로 변환하는 과정을 깊이 있게 다룹니다.

특히 텍스트를 수치화하는 임베딩(Embedding)의 원리를 파악하고, 대용량 문서를 효율적으로 관리하기 위한 문서 분할(Chunking) 전략을 실습하며, Spring AI를 통해 데이터가 벡터화되어 저장되는 전체 파이프라인을 완벽히 이해하게 됩니다.

## **1. AI의 언어, 임베딩(Embedding)과 벡터 DB**

### 임베딩(Embedding)과 필요성

기계는 텍스트(Text)를 직접 이해할 수 없습니다. 따라서 텍스트에 담긴 '의미'를 숫자의 나열(Vector)로 변환해야 합니다. 이를 **임베딩**이라고 합니다.

- **전통적 방식 (Keyword Matching):** "강아지"와 "개"를 서로 다른 단어로 인식함.
- **임베딩 방식 (Semantic Understanding):** 두 단어가 좌표 평면상에서 가까운 위치에 있음을 파악하여 '유사하다'고 판단함.

```
텍스트: "강아지가 뛰어놉니다"
↓ 임베딩 모델
벡터: [0.2, 0.8, 0.1, 0.5, 0.3, ..., 0.7] (1536차원)
```

### 고차원 벡터와 수학적 거리

임베딩 모델(예: OpenAI의 `text-embedding-3-small`)은 단어를 수백~천 개 이상의 차원을 가진 좌표로 보냅니다.

#### A. 다차원 특징 (Dimensions)

우리가 사는 세상은 3차원(가로, 세로, 높이)이지만, AI가 사용하는 임베딩 공간은 보통 **768차원~1536차원**에 달합니다.

차원이 높다는 것은 **하나의 단어를 설명하는 '기준(특징)'이 그만큼 많다**는 뜻입니다.

- **1차원:** [크기] → (개미는 작고, 코끼리는 크다)
- **2차원:** [크기, 공격성] → (개미는 작고 순하지만, 벌은 작고 공격적이다)
- **1536차원:** [크기, 공격성, 서식지, 포유류여부, 색상, 수명, 식성, ...]

이렇게 수많은 기준(차원)을 통해 단어를 정의하면, "강아지"와 "개"가 단순히 글자가 달라도 **수천 개의 특징 값이 거의 일치**하기 때문에 AI는 두 단어가 매우 유사하다고 판단할 수 있습니다.

- **특징 1 (생물인가?):** 강아지(0.9), 고양이(0.9), 자동차(0.1)
- **특징 2 (바퀴가 있는가?):** 강아지(0.0), 고양이(0.0), 자동차(1.0)
- **특징 3 (귀여운가?):** 강아지(0.8), 고양이(0.7), 자동차(0.2)

```json
"고양이" → [0.8, 0.2, 0.1, ...]
"강아지" → [0.7, 0.3, 0.1, ...]  ← 유사!
"자동차" → [0.1, 0.1, 0.9, ...]  ← 다름!
```

#### B. 거리 계산법 (Similarity Metrics)

임베딩 공간에서 두 데이터가 얼마나 유사한지는 두 벡터 사이의 거리를 계산하여 유사도를 측정합니다.

| **방식** | **설명** | **특징** |
| --- | --- | --- |
| **코사인 유사도** | 두 벡터 사이의 **각도**를 측정 | 가장 대중적. 데이터의 크기보다 방향성(의미)이 중요할 때 사용 |
| **유클리드 거리** | 두 점 사이의 **직선 거리**를 측정 | 값이 작을수록 유사함. 물리적인 값의 차이가 중요할 때 사용 |
| **내적 (Dot Product)** | 두 벡터의 방향과 크기를 모두 고려 | 검색 속도가 빠르며, 추천 시스템에서 자주 활용 |

```
거리:
"고양이" ↔ "강아지" = 0.15 (가까움)
"고양이" ↔ "자동차" = 0.95 (멀음)
```

### 일반 DB vs **Vector**DB : AI에게 **Vector DB가 필요한 이유**

| **구분** | **일반 관계형 DB (RDB)** | **벡터 데이터베이스 (Vector DB)** |
| --- | --- | --- |
| **핵심 기술** | SQL (B-Tree 인덱스) | 임베딩 & ANN (근사 최근접 이웃) |
| **검색 방식** | **키워드 일치 (Exact Match)** | **의미적 유사도 (Semantic Search)** |
| **데이터 형태** | 텍스트, 숫자, 날짜 (정형) | 고차원 수치 배열 (비정형 벡터) |
| **검색 결과** | 단어가 포함되어야만 나옴 | 단어가 달라도 의미가 같으면 나옴 |

#### ❌ 일반 DB의 한계 (Keyword Search)

```sql
질문: "병가는 어떻게 신청하나요?"

일반 DB:
SELECT * FROM documents WHERE content LIKE '%병가%'
→ "병가"라는 단어가 있는 문서만 찾음
```

#### ✅ 벡터 DB의 혁신 (Vector Search)

```sql
질문: "병가는 어떻게 신청하나요?"

Vector DB:
SELECT * FROM documents ORDER BY embedding <-> query_embedding LIMIT 5
→ "병가", "휴가", "결근", "아플 때" 등 의미적으로 유사한 키워드를 가지고 있는 모든 문서 찾음
```

### PostgreSQL + pgvector 선택 이유

#### pgvector란 무엇인가?

**pgvector**는 PostgreSQL을 벡터 데이터베이스로 변환시켜주는 확장 도구(Extension)입니다.

#### 왜 pgvector를 선택해야 하는가?

**① 기존 인프라와의 완벽한 통합**

별도의 Vector DB를 도입하면 데이터 동기화, 보안 설정, 모니터링 시스템을 새로 만들어야 하지만, pgvector는 기존 DB에 명령어 한 줄(`CREATE EXTENSION pgvector;`)만 실행하면 즉시 사용 가능합니다.

**② ACID 트랜잭션의 강력한 보호**

PostgreSQL은 수십 년간 검증된 ACID(원자성, 일관성, 고립성, 지속성)를 지원합니다.

**③ 익숙한 SQL 언어 사용**

```sql
-- 1. 벡터 데이터를 포함한 테이블 생성
CREATE TABLE items (
  id serial PRIMARY KEY,
  content text,
  embedding vector(1536)  -- 1536차원 벡터 저장
);

-- 2. 유사도 기반 검색 (L2 거리가 가장 가까운 5개 찾기)
SELECT content FROM items
ORDER BY embedding <-> '[0.12, 0.05, ...]'
LIMIT 5;
```

**④ 데이터 거버넌스 및 보안**

사용자 정보와 해당 사용자의 벡터 데이터를 **한 곳에서 관리**할 수 있습니다.

**⑤ 비용 효율성**

pgvector는 **완전 무료 오픈소스**입니다.

#### **다른 Vector DB 옵션과의 비교 분석**

| **옵션** | **특징** | **PostgreSQL + pgvector와의 차이점** |
| --- | --- | --- |
| **Pinecone** | 클라우드 전용 (SaaS) | 관리가 편하지만, 데이터가 외부 서버에 저장되며 비용이 높음. |
| **Weaviate** | 객체 지향 Vector DB | 별도의 서버 인프라를 구축하고 관리해야 하는 운영 부담이 있음. |
| **ChromaDB** | Python 기반 경량 DB | 로컬 테스트나 프로토타이핑엔 좋지만, 대규모 운영 환경의 안정성은 부족함. |
| **Milvus** | 대규모 분산 처리 전용 | 수억 건 이상의 초거대 데이터를 다룰 때 유리하지만, 설정이 매우 복잡함. |

---

## **2. pgvector 개발 환경 구축 가이드**

#### **Docker 컨테이너 실행**

```bash
docker run -d --name local-postgres --restart always -e POSTGRES_PASSWORD=postgres -e POSTGRES_DB=concert -p 5432:5432 pgvector/pgvector:pg16
```

#### 데이터베이스 접속 및 확장 활성화

```sql
-- 벡터 기능을 이 데이터베이스에서 활성화합니다.
CREATE EXTENSION IF NOT EXISTS vector;
```

```sql
SELECT * FROM pg_extension WHERE extname = 'vector';
```

#### RAG 시스템을 위한 pgvector 테이블 설계

**1. 데이터베이스 스키마 정의 (V5__create_vector_table.sql)**

```sql
-- [Step 1] 원본 문서 관리 테이블
CREATE TABLE vector_documents
(
    id           UUID PRIMARY KEY      DEFAULT gen_random_uuid(),
    file_name    VARCHAR(255) NOT NULL,
    content      TEXT         NOT NULL,
    content_type VARCHAR(50)  NOT NULL,
    metadata     TEXT,
    chunk_count  INTEGER      NOT NULL DEFAULT 0,
    created_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- [Step 2] 벡터 데이터 저장 테이블 (청크 단위)
CREATE TABLE vector_store
(
    id         UUID PRIMARY KEY   DEFAULT gen_random_uuid(),
    content    TEXT      NOT NULL,
    metadata   JSONB,
    embedding  vector(3072),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- [Step 3] 검색 성능 최적화 인덱스
CREATE INDEX idx_documents_filename ON vector_documents (file_name);

-- 메타데이터 필터링 가속화
CREATE INDEX idx_vector_store_metadata ON vector_store USING gin (metadata);
```

#### 의존성 관리 (`build.gradle`)

```groovy
dependencyManagement {
    imports {
        mavenBom "org.springframework.cloud:spring-cloud-dependencies:2023.0.2"
        mavenBom "org.springframework.ai:spring-ai-bom:1.0.0"
    }
}

dependencies {
    implementation 'org.springframework.ai:spring-ai-starter-model-openai'
    implementation 'org.springframework.ai:spring-ai-starter-vector-store-pgvector'
}
```

#### 애플리케이션 환경 설정 (`application.yml`)

```yaml
spring:
  application:
    name: lesson

  autoconfigure:
    exclude:
      - org.springframework.ai.vectorstore.pgvector.autoconfigure.PgVectorStoreAutoConfiguration

  ai:
    openai:
      api-key: GOOGLE_AI_GEMINI_API_KEY
      embedding:
        base-url: https://generativelanguage.googleapis.com/v1beta/openai/
        options:
          model: gemini-embedding-001
      chat:
        base-url: "https://generativelanguage.googleapis.com/v1beta/openai/"
        options:
          model: "gemini-2.5-flash-lite"
          temperature: 0.7
        completions-path: "/chat/completions"

    vectorstore:
      pgvector:
        initialize-schema: false
        dimensions: 3072
        distance-type: COSINE_DISTANCE
        index-type: hnsw
```

**① `initialize-schema: false`인 이유**

직접 SQL로 테이블을 관리하므로 자동 생성 기능을 끄고 우리가 만든 테이블을 그대로 사용합니다.

**② `dimensions:`의 중요성**

임베딩 모델이 내뱉는 숫자 개수와 DB 컬럼의 방 크기(`vector(N)`)가 정확히 맞아야 데이터가 저장됩니다. 하나라도 틀리면 `Dimension Mismatch` 에러가 발생합니다.

**③ `COSINE_DISTANCE` vs `L2_DISTANCE`**

- **Cosine**: 단어의 '방향성(의미)'을 중시합니다. 문서 검색(RAG)에 가장 적합합니다.
- **L2 (Euclidean)**: 두 점 사이의 '절대적 거리'를 잽니다. 이미지 비교 등에 자주 쓰입니다.

---

## 3. 임베딩 모델 구축 가이드

**임베딩 모델별 차원(Dimension)**

| **모델 구분** | **모델명** | **차원 수 (Dim)** | **특징 및 추천 용도** |
| --- | --- | --- | --- |
| **Google Cloud** | **gemini-embedding-001** | **3072** | 제미나이 표준 모델. 한국어 성능이 매우 뛰어나며 효율적인 성능을 보여줌. |
| **Ollama (Local)** | **nomic-embed-text** | **768** | 로컬 임베딩의 표준. 제미나이와 차원이 같아 교체 테스트에 용이함. |
| **Ollama (Local)** | **mxbai-embed-large** | **1024** | 고성능 임베딩. 더 깊은 문맥 파악이 필요할 때 사용 (성능 위주). |
| **Ollama (Local)** | **bge-large** | **1024** | 검색 정확도가 매우 높기로 유명한 오픈소스 모델. |
| **Ollama (Local)** | **all-minilm** | **384** | **초경량 모델.** 매우 빠르고 메모리를 적게 먹지만 복잡한 문장 파악은 약함. |

---

## 4. Spring AI & pgvector 실전 구현 가이드

### 원본 문서 엔티티

```java
@Entity
@Getter
@DynamicInsert
@DynamicUpdate
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Table(name = "vector_documents")
public class VectorDocument {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  UUID id;

  @Column(nullable = false)
  String fileName;

  @Column(nullable = false, columnDefinition = "TEXT")
  String content;

  @Column(nullable = false, length = 50)
  String contentType;

  @Column(columnDefinition = "TEXT")
  String metadata;

  @Setter
  @Column(nullable = false)
  Integer chunkCount;

  @Column(nullable = false, updatable = false)
  @CreationTimestamp
  LocalDateTime createdAt;

  @Column(nullable = false)
  @UpdateTimestamp
  LocalDateTime updatedAt;

  @Builder
  public VectorDocument(
      UUID id,
      String fileName,
      String content,
      String contentType,
      String metadata,
      Integer chunkCount
  ) {
    this.id = id;
    this.fileName = fileName;
    this.content = content;
    this.contentType = contentType;
    this.metadata = metadata;
    this.chunkCount = chunkCount;
  }
}
```

```java
@Repository
public interface VectorDocumentRepository extends JpaRepository<VectorDocument, UUID> {

}
```

### 벡터 저장소 설정 (`VectorStoreConfig`)

```java
@Setter
@Configuration
@ConfigurationProperties(prefix = "spring.ai.vectorstore.pgvector")
public class VectorStoreConfig {

  private int dimensions;

  @Bean
  public VectorStore vectorStore(DataSource dataSource, EmbeddingModel embeddingModel) {

    JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);

    return PgVectorStore.builder(jdbcTemplate, embeddingModel)
        .dimensions(dimensions)
        .distanceType(PgVectorStore.PgDistanceType.COSINE_DISTANCE)
        .indexType(PgVectorStore.PgIndexType.HNSW)
        .initializeSchema(false)
        .removeExistingVectorStoreTable(false)
        .vectorTableValidationsEnabled(true)
        .schemaName("public")
        .vectorTableName("vector_store")
        .build();
  }
}
```

### Vector Request & Response 데이터 객체 생성

```java
@Getter
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SimilaritySearchRequest {

  UUID documentId;

  String query;

  Integer topK;

}
```

```java
@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DocumentUploadResponse {

  String documentId;

  String filename;

  Integer chunkCount;

}
```

```java
@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SimilaritySearchResponse {

  String query;

  int resultCount;

  List<SearchResult> results;

  @Getter
  @Builder
  @FieldDefaults(level = AccessLevel.PRIVATE)
  public static class SearchResult {

    String id;

    String content;

    Map<String, Object> metadata;

  }
}
```

### VectorDocumentService: 벡터 문서 관리 및 검색 서비스

```java
@Slf4j
@Service
@RequiredArgsConstructor
public class VectorDocumentService {

  private final VectorStore vectorStore;
  private final VectorDocumentRepository vectorDocumentRepository;

  // 1. 문서 업로드 및 벡터화 (Main Flow)
  @Transactional
  public DocumentUploadResponse uploadDocument(MultipartFile file) throws IOException {
    String filename = file.getOriginalFilename();
    String contentType = file.getContentType();
    String content = new String(file.getBytes(), StandardCharsets.UTF_8);

    // [STEP 1] 원본 엔티티 생성 (ID 선발급)
    VectorDocument vectorDocument = VectorDocument.builder()
        .id(UUID.randomUUID())
        .fileName(filename)
        .content(content)
        .contentType(contentType)
        .build();

    // [STEP 2] 먼저 DB에 저장하여 확정된 ID를 얻습니다.
    VectorDocument savedDocument = vectorDocumentRepository.save(vectorDocument);

    // [STEP 3] 확정된 ID를 전달하여 문서 분할 및 메타데이터 설정
    List<Document> chunks = createChunks(content, savedDocument);

    // [STEP 4] 청크 개수 업데이트 및 Vector Store 저장
    vectorDocument.setChunkCount(chunks.size());
    vectorStore.add(chunks);

    return DocumentUploadResponse.builder()
        .documentId(savedDocument.getId().toString())
        .filename(savedDocument.getFileName())
        .chunkCount(savedDocument.getChunkCount())
        .build();
  }

  // 2. 문서 분할 로직 (추상화)
  private List<Document> createChunks(String content, VectorDocument entity) {
    // TokenTextSplitter 설정: (토큰수, 오버랩, 최소문장고정, 최대반복, 유무선 구분)
    TextSplitter splitter = new TokenTextSplitter(500, 100, 5, 10000, true);

    // 공통 메타데이터 생성
    Map<String, Object> metadata = Map.of(
        "document_id", entity.getId().toString(),
        "filename", entity.getFileName(),
        "source", "user_upload"
    );

    // Spring AI Document 객체 생성 후 분할
    Document rawVectorDocument = new Document(content, metadata);
    List<Document> splitChunks = splitter.split(rawVectorDocument);

    // 각 청크에 랜덤 UUID 부여 (충돌 방지 및 고유 식별자 확보)
    return splitChunks.stream()
        .map(chunk -> new Document(UUID.randomUUID().toString(), chunk.getText(),
            chunk.getMetadata()))
        .toList();
  }

  // 3. 특정 문서 내 유사도 검색
  public SimilaritySearchResponse similaritySearchByDocument(UUID documentId, String query,
      Integer topK) {
    // [STEP 1] Vector Store에서 검색 수행
    List<Document> searchResults = vectorStore.similaritySearch(
        SearchRequest.builder()
            .filterExpression(new Filter.Expression(
                Filter.ExpressionType.EQ,
                new Filter.Key("document_id"),
                new Filter.Value(documentId.toString())
            ))
            .query(query)
            .topK(topK)
            .build()
    );

    // [STEP 2] 검색 결과를 SearchResult DTO 리스트로 변환
    List<SimilaritySearchResponse.SearchResult> results = searchResults.stream()
        .map(doc -> SimilaritySearchResponse.SearchResult.builder()
            .id(doc.getId())
            .content(doc.getText())
            .metadata(doc.getMetadata())
            .build())
        .toList();

    // [STEP 3] 최종 Response 객체 생성 및 반환
    return SimilaritySearchResponse.builder()
        .query(query)
        .resultCount(results.size())
        .results(results)
        .build();
  }

  // 4. 문서 삭제 (DB & Vector Store 동기화)
  @Transactional
  public void deleteDocument(UUID documentId) {
    VectorDocument entity = vectorDocumentRepository.findById(documentId)
        .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 문서입니다."));

    // [STEP 1] DB 삭제
    vectorDocumentRepository.delete(entity);

    // [STEP 2] Vector Store 삭제
    try {
      List<String> chunkIds = vectorStore.similaritySearch(
          SearchRequest.builder()
              .query("*")
              .filterExpression(new Filter.Expression(
                  Filter.ExpressionType.EQ,
                  new Filter.Key("document_id"),
                  new Filter.Value(documentId.toString())
              ))
              .topK(10000)
              .build()
      ).stream().map(Document::getId).toList();

      if (!chunkIds.isEmpty()) {
        vectorStore.delete(chunkIds);
        log.info("Vector Store 내 관련 청크 {}개 삭제 완료", chunkIds.size());
      }
    } catch (Exception e) {
      log.error("Vector Store 삭제 중 오류 발생 (DB는 삭제됨): {}", e.getMessage());
    }
  }
}
```

#### **문서 분할 (`TokenTextSplitter`)**

```java
new TokenTextSplitter(
    500,   // defaultChunkSize: 한 청크당 약 500 토큰(단어 조각)씩 자름
    100,   // minChunkSizeChars: 최소 100자 이상은 되어야 의미가 있다고 판단
    5,     // minChunkLengthToEmbed: 너무 짧은 문장(예: "네.")은 임베딩 제외
    10000, // maxNumChunks: 한 파일당 생성될 수 있는 최대 조각 수
    true   // keepSeparator: 문단 구분자를 유지하여 가독성 보존
)
```

**오버랩(Overlap)의 중요성**

청크가 잘릴 때 문장의 맥락이 끊기는 것을 방지하기 위해 앞뒤 청크를 조금씩 겹치게 설계합니다.

- **청크 1**: "... 인공지능의 핵심은 **머신러닝입니다.**"
- **청크 2**: "**머신러닝입니다.** 이는 데이터를 통해 학습하며..."

### Vector Document API 가이드

```java
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/vector-document")
public class VectorDocumentController {

  private final VectorDocumentService vectorDocumentService;

  // 1. 파일 업로드 및 벡터화
  @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public ApiResponse<DocumentUploadResponse> uploadDocument(
      @RequestPart("file") MultipartFile file) throws IOException {
    return ApiResponse.ok(vectorDocumentService.uploadDocument(file));
  }

  // 2. 특정 문서 내에서 유사도 검색
  @GetMapping("/similarity")
  public ApiResponse<SimilaritySearchResponse> searchInDocument(SimilaritySearchRequest request) {
    return ApiResponse.ok(
        vectorDocumentService.similaritySearchByDocument(request.getDocumentId(),
            request.getQuery(), request.getTopK()));
  }

  // 3. 문서 삭제 (DB & Vector Store)
  @DeleteMapping("/{documentId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public ApiResponse<Void> deleteDocument(@PathVariable UUID documentId) {
    vectorDocumentService.deleteDocument(documentId);
    return ApiResponse.ok();
  }
}
```

#### 검색의 핵심 변수: Top-K 전략

| **구분** | **값이 작을 때 (1~2)** | **값이 적당할 때 (3~5)** | **값이 클 때 (10 이상)** |
| --- | --- | --- | --- |
| **정확도** | 핵심 내용만 집어낼 수 있지만, 문맥이 끊길 수 있습니다. | 필요한 정보를 충분히 가져오면서 노이즈를 최소화합니다. | 관련 없는 정보가 섞여 답변의 질이 떨어질 수 있습니다. |
| **속도** | LLM이 읽을 양이 적어 답변이 매우 빠릅니다. | 성능과 속도 사이의 최적의 균형점입니다. | LLM의 컨텍스트 제한을 초과하거나 비용이 증가할 수 있습니다. |
| **비용** | 토큰 사용량이 적어 경제적입니다. | 합리적인 수준의 토큰을 소비합니다. | 입력 토큰 수가 많아져 API 비용이 상승합니다. |

#### 실습 가이드: API 호출 예시

**Step 1. 가이드 파일 업로드**

```bash
curl -X POST http://localhost:8080/api/vector-document/upload \
  -F "file=@example-service-guide.txt"
```

**Step 2. 유사도 검색 (Top-K=3 설정)**

```bash
curl -G http://localhost:8080/api/vector-document/similarity \
  -d "documentId=550e8400-e29b-41d4-a716-446655440000" \
  -d "query=서비스 이용 요금은 얼마인가요?" \
  -d "topK=3"
```

---

# 2일차. Spring AI와 RAG

### **이번에 배울 것**

이번 학습에서는 Vector DB를 기반으로, AI 서비스의 표준 모델인 RAG(Retrieval-Augmented Generation) 패턴을 본격적으로 구현합니다.

사용자의 질문이 들어왔을 때 Vector DB에서 가장 관련성이 높은 정보를 찾아내는 유사도 검색(Similarity Search) 기법을 익히고, 검색된 컨텍스트를 LLM의 프롬프트와 결합하여 환각 현상(Hallucination)이 억제된 정확한 답변을 도출하는 과정을 학습합니다.

## 1. RAG(Retrieval-Augmented Generation)

### RAG(검색 증강 생성)란 무엇인가?

RAG(Retrieval-Augmented Generation)는 외부의 신뢰할 수 있는 데이터 소스에서 정보를 검색(Retrieval)한 후, 그 내용을 바탕으로 LLM이 답변을 생성(Generation)하도록 하는 기술입니다.

### 왜 RAG가 필요한가? (LLM의 한계)

**❌ 문제 상황: LLM의 3대 약점**

1. **지식의 단절 (Knowledge Cutoff):** 모델이 학습을 마친 시점 이후의 최신 정보는 알지 못합니다.
2. **폐쇄적 데이터 (Private Data):** 기업 내부 문서, 개인 일정 등 공개되지 않은 데이터는 학습 데이터에 포함되지 않습니다.
3. **환각 현상 (Hallucination):** 모르는 내용에 대해 마치 아는 것처럼 그럴듯한 거짓말을 지어낼 위험이 있습니다.

### RAG 적용 아키텍처

#### Phase 1: 문서 저장 (사전 준비 작업)

| **단계** | **작업 내용** | **상세 설명** |
| --- | --- | --- |
| **1. 문서 수집** | **Data Loading** | PDF, Word, 사내 Wiki 등 다양한 형태의 비정형 데이터를 불러옵니다. |
| **2. 문서 분할** | **Chunking** | 문서가 너무 길면 LLM이 읽기 힘들기 때문에, 의미 있는 단위(문단 등)로 쪼갭니다. |
| **3. 임베딩 생성** | **Embedding** | 텍스트를 AI가 이해할 수 있는 다차원 수치(Vector)로 변환합니다. |
| **4. Vector DB 저장** | **Storing** | 변환된 벡터 데이터와 원문 조각을 검색 엔진(Vector DB)에 저장합니다. |

#### Phase 2: 질문 응답 (런타임/실행)

1. **질문 임베딩:** 사용자의 질문을 Phase 1과 동일한 방식으로 벡터화합니다.
2. **유사도 검색 (Similarity Search):** 질문 벡터와 가장 가까운 위치에 있는 문서 조각(Chunk)을 Vector DB에서 찾습니다.
3. **컨텍스트 증강 (Augmentation):** 검색된 조각과 질문을 하나로 합쳐 LLM에게 보낼 프롬프트를 만듭니다.
4. **최종 생성 (Generation):** LLM은 **방금 전달받은 문서 조각**만을 근거로 답변합니다.

### RAG vs Fine-tuning 핵심 비교

| **비교 항목** | **RAG (검색 증강 생성)** | **Fine-tuning (미세 조정)** |
| --- | --- | --- |
| **핵심 원리** | 외부 DB에서 관련 지식을 **검색** | 모델의 파라미터(뇌)를 직접 **수정** |
| **비용** | **저렴** (데이터 저장/검색 비용만 발생) | **매우 비쌈** (고성능 GPU 자원 필요) |
| **업데이트 속도** | **즉시 반영** (문서만 추가하면 끝) | **느림** (데이터 준비 및 재학습에 수일 소요) |
| **정보의 최신성** | 실시간 뉴스, 최신 문서 반영 유리 | 학습 시점의 데이터에 머무름 |
| **투명성 (근거)** | **높음** (답변의 출처 제공 가능) | **낮음** (모델 내부에서 나온 결과 - 블랙박스) |
| **주요 목적** | 특정 지식, 문서 기반의 **정확한 답변** | 특정 말투, 형식, **도메인 특화 스타일** 학습 |

---

## 2. 지능형 사내 문서 QA 시스템 가이드

#### RagService 구현

```java
@Slf4j
@Service
@RequiredArgsConstructor
public class RagService {

  private final ChatClient chatClient;
  private final VectorStore vectorStore;

  private static final String RAG_PROMPT_TEMPLATE = """
      다음 문서들을 참고하여 질문에 답변해주세요.
      문서에 없는 내용은 답변하지 마세요.
      답변은 한국어로 작성해주세요.

      [참고 문서]
      %s

      [질문]
      %s

      [답변]
      """;

  public AnswerResponse ask(String question) {
    List<Document> relevantDocs = searchDocuments(question, 5, 0.0);
    if (relevantDocs.isEmpty()) {
      throw new DomainException(DomainExceptionCode.NOT_FOUND_CONVERSATION);
    }

    return AnswerResponse.builder()
        .answer(generateAnswer(question, relevantDocs))
        .build();
  }

  public AnswerResponse askInDocument(String question, String documentId) {
    List<Document> relevantDocs = searchDocumentsWithFilter(question, documentId, 3);
    if (relevantDocs.isEmpty()) {
      throw new DomainException(DomainExceptionCode.NOT_FOUND_CONVERSATION);
    }

    String answer = chatClient.prompt()
        .system("당신은 전문 문서 기반 응답 시스템입니다. 제공된 문서 내용만 사용하세요.")
        .user(String.format(RAG_PROMPT_TEMPLATE, combineDocuments(relevantDocs), question))
        .call()
        .content();

    return AnswerResponse.builder()
        .answer(answer)
        .build();
  }

  public RagResponse askWithSource(String question) {
    List<Document> docs = searchDocuments(question, 5, 0.7);
    String answer = generateAnswer(question, docs);

    List<RagResponse.DocumentSource> sources = docs.stream()
        .map(doc -> RagResponse.DocumentSource.builder()
            .filename((String) doc.getMetadata().get("filename"))
            .documentId(doc.getId())
            .preview(doc.getText().substring(0, Math.min(doc.getText().length(), 100)))
            .build())
        .toList();

    return RagResponse.builder()
        .answer(answer)
        .sources(sources)
        .build();
  }

  public List<Document> searchDocuments(String query, int topK, double threshold) {
    return vectorStore.similaritySearch(
        SearchRequest.builder()
            .query(query)
            .topK(topK)
            .similarityThreshold(threshold)
            .build()
    );
  }

  public List<Document> searchDocumentsWithFilter(String query, String documentId, int topK) {
    return vectorStore.similaritySearch(
        SearchRequest.builder()
            .query(query)
            .topK(topK)
            .filterExpression("document_id == '" + documentId + "'")
            .build()
    );
  }

  public SearchSummaryResponse getSearchSummary(String query) {
    List<Document> docs = searchDocuments(query, 3, 0.7);
    String summary = chatClient.prompt()
        .user("다음 검색 결과들을 한 문장으로 요약해줘: " + combineDocuments(docs))
        .call()
        .content();

    return SearchSummaryResponse.builder()
        .query(query)
        .summary(summary)
        .build();
  }

  private String generateAnswer(String question, List<Document> docs) {
    return chatClient.prompt()
        .user(String.format(RAG_PROMPT_TEMPLATE, combineDocuments(docs), question))
        .call()
        .content();
  }

  private String combineDocuments(List<Document> documents) {
    return documents.stream()
        .map(doc -> String.format("[%s]: %s",
            doc.getMetadata().getOrDefault("filename", "Unknown"),
            doc.getText()))
        .collect(Collectors.joining("\n\n---\n\n"));
  }
}
```

#### RagController 구현

```java
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/rag")
public class RagController {

  private final RagService ragService;

  @PostMapping("/ask")
  public ApiResponse<AnswerResponse> ask(@RequestBody QuestionRequest request) {
    return ApiResponse.ok(ragService.ask(request.getQuestion()));
  }

  @PostMapping("/ask-with-source")
  public ApiResponse<RagResponse> askWithSource(@RequestBody QuestionRequest request) {
    return ApiResponse.ok(ragService.askWithSource(request.getQuestion()));
  }

  @PostMapping("/ask-in-document/{documentId}")
  public ApiResponse<AnswerResponse> askInDocument(@PathVariable String documentId,
      @RequestBody QuestionRequest request) {
    return ApiResponse.ok(ragService.askInDocument(request.getQuestion(), documentId));
  }

  @GetMapping("/search")
  public ApiResponse<SimilaritySearchResponse> search(
      @RequestParam String query,
      @RequestParam(defaultValue = "5") int topK) {
    List<Document> docs = ragService.searchDocuments(query, topK, 0.0);
    return ApiResponse.ok(ragService.toSearchResponse(query, docs));
  }

  @GetMapping("/search-summary")
  public ApiResponse<SearchSummaryResponse> getSummary(@RequestParam String query) {
    return ApiResponse.ok(ragService.getSearchSummary(query));
  }
}
```

---

## 3. 실습 가이드: 사내 문서 기반 RAG 시스템 검증

#### **SCENARIO 1: 단순 지식 검색 (Fact Retrieval)**

```bash
curl -X POST http://localhost:8080/api/rag/ask \
  -H "Content-Type: application/json" \
  -d '{"question": "연차는 몇 일인가요?"}'
```

#### **SCENARIO 2: 조건부 질문 (Conditional Logic)**

```bash
curl -X POST http://localhost:8080/api/rag/ask \
  -H "Content-Type: application/json" \
  -d '{"question": "급여는 언제 나오나요?"}'
```

#### **SCENARIO 3: 복합 조건 추론 (Complex Reasoning)**

```bash
curl -X POST http://localhost:8080/api/rag/ask \
  -H "Content-Type: application/json" \
  -d '{"question": "재택 근무는 가능한가요? 조건이 있나요?"}'
```

#### **SCENARIO 4: 검색 결과 요약 (Search Summary)**

```bash
curl -X GET "http://localhost:8080/api/rag/search-summary?query=%EC%9E%AC%ED%83%9D%20%EA%B7%BC%EB%AC%B4%20%EA%B0%80%EB%8A%A5%20%EC%97%AC%EB%B6%80%EC%99%80%20%EC%A1%B0%EA%B1%B4" \
  -H "Accept: application/json"
```

### 결과 분석 및 튜닝 가이드

| **현상** | **원인** | **해결 방안** |
| --- | --- | --- |
| **엉뚱한 문서 참조** | 유사도 임계값(Threshold) 낮음 | `withSimilarityThreshold(0.7)` 이상으로 상향 |
| **답변이 너무 짧음** | 컨텍스트 문서 조각이 너무 작음 | Chunk Size를 키우거나 `TopK` 값을 5 이상으로 설정 |
| **할루시네이션 발생** | LLM이 문서 외 지식으로 답변 | 프롬프트에 "제공된 문서에 내용이 없으면 모른다고 답하세요" 추가 |

---

## 4. RAG 시스템 최적화 및 운영 가이드

### 트러블슈팅: 자주 발생하는 문제와 해결책

#### **문제 1: 검색 결과의 품질 저하 (Noise)**

```java
// 0.7 이상의 유사도를 가진 상위 10개 문서만 선별
List<Document> docs = vectorStore.similaritySearch(
    SearchRequest.query(question)
        .withTopK(10)
        .withSimilarityThreshold(0.7)
);
```

#### **문제 2: 답변의 장황함 및 불필요한 비용 발생**

```java
ChatResponse response = chatClient.prompt()
    .user(prompt)
    .options(AnthropicChatOptions.builder()
        .withMaxTokens(500)
        .build())
    .call()
    .chatResponse();
```

#### **문제 3: 대량 문서 인덱싱 속도 저하**

```java
int BATCH_SIZE = 100;
for (int i = 0; i < documents.size(); i += BATCH_SIZE) {
    int end = Math.min(i + BATCH_SIZE, documents.size());
    List<Document> batch = documents.subList(i, end);
    vectorStore.add(batch); // 묶음 단위 저장
}
```

### 성능 모니터링: AOP를 활용한 지연 시간 측정

```java
@Aspect
@Component
@Slf4j
public class RagPerformanceMonitor {

    @Around("execution(* org.sprain.ai.service.RagService.ask(..))")
    public Object monitorAsk(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();

        try {
            return joinPoint.proceed();
        } finally {
            long duration = System.currentTimeMillis() - startTime;
            log.info("⏱️ RAG 전체 처리 시간: {}ms", duration);
        }
    }
}
```

---

# 3일차. **Advisor와** FunctionCalling

### **이번에 배울 것**

이번 학습에서는 Spring AI의 Advisor 패턴과 Function Calling을 깊이 있게 다룹니다.

비즈니스 로직과 AI 공통 관심사를 명확하게 분리해 주는 Advisor 패턴을 학습합니다. Spring AOP처럼 채팅 메시지 흐름을 가로채어 로깅, 보안 검증, 컨텍스트 보강 등을 처리하는 내장 Advisor의 동작 원리를 이해하고, 커스텀 Advisor를 직접 구축하며 유지보수하기 쉬운 AI 코드 작성법을 체득합니다.

## **1. 코드를 더 아름답게: Spring AI Advisor 가이드**

### Advisor란 무엇인가?

**Advisor**는 Spring AI에서 `ChatClient`의 요청(Request)과 응답(Response) 사이를 가로채어 추가적인 로직을 수행하는 미들웨어(Middleware)이자 **인터셉터(Interceptor)** 패턴의 구현체입니다.

### Advisor의 동작 방식

```
사용자 질문
    ↓
[Advisor 1] ← 전처리; before()
[Advisor 2] ← 전처리; before() - Advisor Chain
    ↓
LLM 호출
    ↓
[Advisor 2] ← 후처리; after()
[Advisor 1] ← 후처리; after() - Advisor Chain
    ↓
최종 응답
```

### 왜 Advisor를 사용해야 하는가?

**❌ 사용하지 않을 때 (Spaghetti Code)**

```java
public String chat(String message) {
    // 1. 대화 기록 조회 (관심사 1)
    List<Message> history = chatMemory.get(conversationId);

    // 2. 문서 검색 (관심사 2)
    List<Document> docs = vectorStore.similaritySearch(message);

    // 3. 프롬프트 구성 (지저분한 문자열 결합)
    String context = docs.stream().map(Document::getContent).collect(Collectors.joining());
    String fullPrompt = "Context: " + context + "\nHistory: " + history + "\nQuestion: " + message;

    // 4. LLM 호출
    String response = chatClient.call(fullPrompt);

    // 5. 대화 기록 저장 (관심사 1의 마무리)
    chatMemory.add(conversationId, message, response);

    return response;
}
```

**✅ Advisor 사용할 때 (Clean Code)**

```java
// 1. 설정 단계: 필요한 기능을 조립(Compose)합니다.
ChatClient chatClient = chatClientBuilder
    .defaultAdvisors(
        new MessageChatMemoryAdvisor(chatMemory),
        new QuestionAnswerAdvisor(vectorStore)
    )
    .build();

// 2. 실행 단계: 비즈니스 로직이 매우 단순해집니다.
public String chat(String message) {
    return chatClient.prompt()
        .user(message)
        .call()
        .content();
}
```

### BaseAdvisor 아키텍처 상세 분석

```java
public interface BaseAdvisor extends CallAdvisor, StreamAdvisor {

    @Override
    default ChatClientResponse adviseCall(
            ChatClientRequest request,
            CallAdvisorChain chain) {

        // 1. 요청 전처리
        ChatClientRequest processedRequest = before(request, chain);

        // 2. 다음 Advisor 또는 LLM 호출
        ChatClientResponse response = chain.nextCall(processedRequest);

        // 3. 응답 후처리
        return after(response, chain);
    }

    ChatClientRequest before(ChatClientRequest request, AdvisorChain chain);

    ChatClientResponse after(ChatClientResponse response, AdvisorChain chain);
}
```

### ChatMemoryAdvisor

```java
@Slf4j
public class ChatMemoryAdvisor implements BaseAdvisor {

  private static final String CONTEXT_USER_TEXT = "chat_memory_user_text";

  private final Map<String, List<Message>> conversationStore = new ConcurrentHashMap<>();
  private final String conversationId;
  private final int maxMessages;

  public ChatMemoryAdvisor(String conversationId, int maxMessages) {
    this.conversationId = conversationId;
    this.maxMessages = maxMessages;
  }

  @Override
  public ChatClientRequest before(ChatClientRequest request, AdvisorChain chain) {
    List<Message> history = conversationStore.getOrDefault(conversationId,
        new CopyOnWriteArrayList<>());

    List<Message> fullMessages = new ArrayList<>(history);
    fullMessages.addAll(request.prompt().getInstructions());

    String userText = request.prompt().getInstructions().stream()
        .filter(m -> m.getMessageType() == MessageType.USER)
        .map(Message::getText)
        .findFirst().orElse("");

    return request.mutate()
        .prompt(new Prompt(fullMessages))
        .context(CONTEXT_USER_TEXT, userText)
        .build();
  }

  @Override
  public ChatClientResponse after(ChatClientResponse response, AdvisorChain chain) {
    List<Message> history = conversationStore.computeIfAbsent(
        conversationId, k -> new CopyOnWriteArrayList<>()
    );

    Optional.ofNullable(response.context().get(CONTEXT_USER_TEXT))
        .map(Object::toString)
        .filter(text -> !text.isBlank())
        .ifPresent(text -> history.add(new UserMessage(text)));

    if (response.chatResponse() != null && response.chatResponse().getResult() != null) {
      var output = response.chatResponse().getResult().getOutput();
      history.add(new AssistantMessage(output.getText(), output.getMetadata()));
    }

    while (history.size() > maxMessages && !history.isEmpty()) {
      history.remove(0);
    }

    return response;
  }

  @Override
  public String getName() {
    return "ChatMemoryAdvisor";
  }

  @Override
  public int getOrder() {
    return 0;
  }
}
```

```java
@Configuration
public class ChatConfig {

  @Bean
  public ChatClient chatClient(ChatClient.Builder builder) {
    ChatMemoryAdvisor myAdvisor = new ChatMemoryAdvisor("user-123", 10);

    return builder
        .defaultSystem("""
            당신은 친절하고 도움이 되는 AI 어시스턴트입니다.
            사용자의 질문에 정확하고 이해하기 쉽게 답변해주세요.
            """)
        .defaultAdvisors(myAdvisor)
        .build();
  }
}
```

---

## 2. LLM의 손과 발: Function Calling

### Function Calling이란?

**Function Calling**은 LLM이 단순히 텍스트를 생성하는 것을 넘어, **외부 시스템이나 특정 도구(API, 데이터베이스, 계산기 등)를 직접 호출**할 수 있게 해주는 기술입니다.

### Function Calling 동작 원리

1. **함수 정의 (Step 1)**: 개발자가 실제 로직(예: 날씨 API 호출)을 코드로 작성합니다.
2. **함수 등록 (Step 2)**: LLM에게 함수의 이름, 용도, 필요한 파라미터 정보를 JSON 형식으로 설명합니다.
3. **사용자 질문 (Step 3)**: "서울 날씨 알려줘"라고 질문합니다.
4. **LLM 판단 (Step 4)**: LLM은 등록된 함수 중 적합한 것을 골라 호출 인자를 뽑아냅니다.
5. **함수 실행 (Step 5)**: 개발자의 서버가 LLM이 준 인자로 실제 함수를 실행합니다.
6. **최종 답변 (Step 6)**: LLM이 결과값을 받아 자연스러운 문장으로 변환하여 사용자에게 전달합니다.

---

## **4. Spring AI Function Calling 구현하기**

### 도구(Tools) 정의하기

```java
@Slf4j
@Service
public class FunctionTools {

  @Tool(description = "특정 도시의 현재 날씨 정보를 조회합니다")
  public WeatherResponse getWeather(WeatherRequest request) {
    log.info("날씨 조회: {}", request.getCity());

    Random random = new Random();
    int temperature = 10 + random.nextInt(20);
    String[] conditions = {"맑음", "흐림", "비", "눈"};
    String condition = conditions[random.nextInt(conditions.length)];

    return WeatherResponse.builder()
        .city(request.getCity())
        .temperature(temperature)
        .condition(condition)
        .timestamp(LocalDateTime.now())
        .build();
  }

  @Tool(description = "두 숫자의 사칙연산을 수행합니다")
  public CalculatorResponse calculator(CalculatorRequest request) {
    log.info("계산: {} {} {}", request.getA(), request.getOperation(), request.getB());

    double result = switch (request.getOperation()) {
      case "add" -> request.getA() + request.getB();
      case "subtract" -> request.getA() - request.getB();
      case "multiply" -> request.getA() * request.getB();
      case "divide" -> {
        if (request.getB() == 0) {
          throw new IllegalArgumentException("0으로 나눌 수 없습니다");
        }
        yield request.getA() / request.getB();
      }
      default -> throw new IllegalArgumentException("지원하지 않는 연산: " + request.getOperation());
    };

    return CalculatorResponse.builder()
        .result(result)
        .build();
  }

  @Tool(description = "현재 날짜와 시간을 반환합니다")
  public CurrentTimeResponse getCurrentTime() {
    log.info("현재 시간 조회");

    LocalDateTime now = LocalDateTime.now();
    return CurrentTimeResponse.builder()
        .isoFormat(now.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
        .readableFormat(now.format(DateTimeFormatter.ofPattern("yyyy년 MM월 dd일 HH시 mm분")))
        .build();
  }

}
```

### 서비스 계층 구현

```java
@Slf4j
@Service
@RequiredArgsConstructor
public class FunctionCallingService {

  private final ChatClient.Builder clientBuilder;
  private final FunctionTools functionTools;

  public String chat(String userMessage) {
    log.info("[Chat] User Message: {}", userMessage);
    try {
      return clientBuilder.build()
          .prompt()
          .user(userMessage)
          .tools(functionTools)
          .call()
          .content();
    } catch (Exception e) {
      log.error(e.getMessage(), e);
      throw new DomainException(DomainExceptionCode.AI_RESPONSE_ERROR);
    }
  }

  public String chatWithSystemMessage(String systemMessage, String userMessage) {
    log.info("[System Chat] System: {}, User: {}", systemMessage, userMessage);
    try {
      return clientBuilder.build()
          .prompt()
          .system(systemMessage)
          .user(userMessage)
          .tools(functionTools)
          .call()
          .content();
    } catch (Exception e) {
      log.error(e.getMessage(), e);
      throw new DomainException(DomainExceptionCode.AI_RESPONSE_ERROR);
    }
  }

}
```

---

# 4일차. Agentic Workflow

### **이번에 배울 것**

이번 학습에서는 Agentic Workflow를 구축하며, AI가 스스로 목표를 설정하고 실행 계획을 수립하는 자율형 시스템을 완성합니다.

먼저 AI 에이전트의 핵심 사고 방식인 ReAct(Reasoning + Acting) 패턴을 이해하고, 상황을 분석(Reason)하고 필요한 도구를 선택해 실행(Act)하며 스스로 답을 찾아가는 능동적인 아키텍처를 Spring AI 환경에서 직접 구현합니다.

## **1. Agent 패턴**

### **Agent란?**

에이전트(Agent)는 사전에 정의된 답변만 내놓는 것이 아니라, **LLM(대형 언어 모델)을 '두뇌'로 삼아 스스로 판단하고 행동하는 시스템**입니다.

| **항목** | **일반 ChatBot (수동적)** | **AI Agent (능동적)** |
| --- | --- | --- |
| **작동 원리** | 입력에 대한 즉각적인 텍스트 생성 | 목표 달성을 위한 **계획 → 실행 → 평가** 반복 |
| **자율성** | 사용자의 가이드에 의존 | 목표 설정 시 스스로 다음 단계 결정 |
| **도구 활용** | 모델 내부 지식만 사용 (검색 등 제한적) | 브라우저, 계산기, API 등 **외부 도구 자유 활용** |
| **복잡도** | 단발성 질문 해결 | 다단계의 복잡한 워크플로우 수행 |

### Agent의 사고 방식: ReAct 패턴

ReAct(Reasoning + Acting)는 에이전트가 인간처럼 **'생각하고(Reason)' '행동하는(Act)'** 과정을 결합한 것입니다.

**🔄 ReAct의 4단계 루프**

1. **Thought (추론):** 현재 상황을 분석하고, 목표 달성을 위해 '무엇을 해야 할지' 스스로 판단합니다.
2. **Action (행동):** 판단에 따라 특정 도구를 선택하고 실행합니다.
3. **Observation (관찰):** 도구의 실행 결과(데이터)를 확인하고 학습합니다.
4. **Final Answer (최종 답변):** 모든 정보가 수집되면 사용자에게 최종 결과를 전달합니다.

### 실습 가이드: 다양한 에이전트 설계 패턴 테스트

```java
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentService {

    private final ChatClient.Builder chatClientBuilder;
    private final FunctionTools functionTools;

    public String solveWithAgent(String goal) {
        log.info("Standard ReAct Agent 실행: {}", goal);

        String systemPrompt = """
            당신은 자율적인 AI 에이전트입니다. 목표 달성을 위해 다음 단계를 반복하세요:
            1. Thought: 현재 상황을 분석하고 필요한 행동을 생각합니다.
            2. Action: 적절한 도구를 선택하여 실행합니다.
            3. Observation: 도구의 결과를 확인하고 지식을 업데이트합니다.
            4. Answer: 모든 정보가 모이면 최종 답변을 작성합니다.
            """;

        return chatClientBuilder.build().prompt()
                .system(systemPrompt)
                .tools("getWeather", "calculator", "getCurrentTime")
                .user(goal)
                .call()
                .content();
    }

    public String planAndExecute(String goal) {
        log.info("Plan-and-Execute 시작: {}", goal);

        // 1. 계획 수립 (Planner)
        String plan = chatClientBuilder.build().prompt()
                .system("당신은 복잡한 목표를 위한 논리적인 단계를 수립하는 전략가입니다.")
                .user("목표: " + goal + "\n이 목표를 달성하기 위한 상세 계획을 번호를 매겨 세워주세요.")
                .call()
                .content();

        log.info("생성된 계획: \n{}", plan);

        // 2. 계획 실행 (Executor)
        return chatClientBuilder.build().prompt()
                .system("당신은 주어진 계획을 정확히 이행하는 실행 전문가입니다. 제공된 도구를 활용하세요.")
                .tools("getWeather", "calculator", "getCurrentTime")
                .user("수립된 계획: " + plan + "\n위 계획을 실행하고 최종 결과를 보고하세요.")
                .call()
                .content();
    }

    public String solveWithReflection(String problem, int maxIterations) {
        log.info("Self-Reflection Agent 시작: {}", problem);

        ChatClient client = chatClientBuilder.build();
        String currentResponse = "";
        String feedback = "초기 시도";

        for (int i = 0; i < maxIterations; i++) {
            log.info("반복 단계: {}/{}", i + 1, maxIterations);

            currentResponse = client.prompt()
                    .system("도구를 사용하여 문제를 해결하세요. 이전 피드백이 있다면 반영하여 답변을 개선하세요.")
                    .tools("getWeather", "calculator", "getCurrentTime")
                    .user("문제: " + problem + "\n이전 피드백: " + feedback)
                    .call()
                    .content();

            feedback = client.prompt()
                    .system("제시된 답변의 정확성과 논리적 결함을 검토하세요. 완벽하면 'APPROVED'라고 답하세요.")
                    .user("검토 대상 답변: " + currentResponse)
                    .call()
                    .content();

            if (feedback.contains("APPROVED")) {
                log.info("답변 최종 승인됨");
                break;
            }
            log.warn("개선 필요 사항 발견: {}", feedback);
        }
        return currentResponse;
    }
}
```

---

## **2. 에이전트의 고도화 설계 패턴**

### **[패턴 1] 전략적 계획 및 단계별 실행 (Plan-and-Execute)**

```java
@Slf4j
@Service
@RequiredArgsConstructor
public class PlanningAgent {

    private final ChatClient chatClient;
    private final FunctionTools functionTools;

    private static final String PLANNER_SYSTEM_PROMPT = """
        당신은 효율적인 계획을 수립하는 전문가입니다. 목표 달성을 위해 구체적이고 실행 가능한 계획을 세우세요.
        계획 작성 형식:
        1. [단계명]: [작업 내용] - 도구: [도구명]
        2. [단계명]: [작업 내용] - 도구: [도구명]

        사용 가능 도구: getWeather, calculator, getCurrentTime
        각 단계는 이전 단계의 결과를 활용하도록 설계하세요.
        """;

    public String executeWithPlanning(String goal) {
        log.info("=== Basic Plan-and-Execute 시작: {} ===", goal);

        String plan = createPlan(goal);
        log.info("수립된 계획:\n{}", plan);

        String executionPrompt = """
            다음 계획을 단계별로 실행하고 최종 결과를 요약하세요.
            계획: %s
            원래 목표: %s
            """.formatted(plan, goal);

        return chatClient.build().prompt()
                .system("당신은 계획을 정확하게 실행하는 AI 에이전트입니다.")
                .tools("getWeather", "calculator", "getCurrentTime")
                .user(executionPrompt)
                .call()
                .content();
    }

    public ExecutionResult executeWithDetailedTracking(String goal) {
        log.info("=== Detailed Tracking Agent 시작 ===");

        String plan = createPlan(goal);
        List<String> steps = parseSteps(plan);
        List<StepResult> stepResults = new ArrayList<>();
        String context = "";

        for (int i = 0; i < steps.size(); i++) {
            String currentStep = steps.get(i);
            int stepNum = i + 1;
            log.info("단계 {}/{} 실행: {}", stepNum, steps.size(), currentStep);

            String stepResult = chatClient.build().prompt()
                    .system("당신은 주어진 단계를 실행하는 전문가입니다. 이전 문맥을 참고하세요.")
                    .tools("getWeather", "calculator", "getCurrentTime")
                    .user("전체목표: %s\n현재단계: %s\n이전까지의 문맥: %s".formatted(goal, currentStep, context))
                    .call()
                    .content();

            stepResults.add(new StepResult(stepNum, currentStep, stepResult));
            context += "\n[단계 " + stepNum + " 결과]: " + stepResult;
        }

        String finalSummary = summarizeResults(goal, stepResults);
        return new ExecutionResult(goal, plan, stepResults, finalSummary);
    }

    public String executeWithAdaptivePlanning(String goal, int maxReplanning) {
        log.info("=== Adaptive Planning Agent 시작 ===");

        String currentPlan = createPlan(goal);
        String lastResult = "";

        for (int i = 0; i <= maxReplanning; i++) {
            lastResult = executeWithPlanning(currentPlan);

            String validation = chatClient.build().prompt()
                    .system("결과가 목표를 달성했는지 평가하세요. 달성했다면 'SUCCESS', 아니면 'INCOMPLETE: 이유'라고 답하세요.")
                    .user("목표: %s\n결과: %s".formatted(goal, lastResult))
                    .call().content();

            if (validation.startsWith("SUCCESS")) {
                log.info("목표 달성 성공 (시도: {})", i + 1);
                return lastResult;
            }

            log.warn("계획 재수립 필요 (사유: {})", validation);
            currentPlan = chatClientBuilder.build().prompt()
                    .system("피드백을 바탕으로 계획을 수정하세요.")
                    .user("기존계획: %s\n실패결과: %s\n피드백: %s".formatted(currentPlan, lastResult, validation))
                    .call().content();
        }
        return lastResult;
    }
}
```

### **[패턴 2] 협업형 멀티 에이전트**

```java
@Slf4j
@Service
@RequiredArgsConstructor
public class MultiAgentSystem {

  private final ChatClient.Builder chatClientBuilder;
  private final FunctionTools functionTools;

  private static final String RESEARCHER_PROMPT = """
      당신은 정보 수집 전문 연구원입니다. getWeather, getCurrentTime 도구를 활용하여
      문제 해결에 필요한 팩트와 데이터를 체계적으로 수집하세요.
      """;

  private static final String ANALYST_PROMPT = """
      당신은 데이터 분석 전문가입니다. 수집된 정보를 바탕으로 인사이트를 도출하세요.
      수치 계산이 필요하면 calculator 도구를 사용하고, 논리적인 인과관계를 분석하세요.
      """;

  private static final String WRITER_PROMPT = """
      당신은 전문 리포트 작성자입니다. 분석 내용을 바탕으로 구조화된 보고서를 작성하세요.
      구성: 1.요약, 2.주요발견, 3.상세분석, 4.결론
      """;

  public MultiAgentResult solveSequential(String problem) {
    log.info("[Sequential] 시작: {}", problem);

    MultiAgentResult result = MultiAgentResult.builder().problem(problem).build();

    String research = executeResearcher(problem);
    result.addExecution(AgentExecution.builder()
        .agentName("Researcher")
        .taskDescription(problem)
        .output(research)
        .build());

    String analysis = executeAnalyst(research);
    result.addExecution(AgentExecution.builder()
        .agentName("Analyst")
        .taskDescription(research)
        .output(analysis)
        .build());

    String finalOutput = executeWriter(analysis);
    result.addExecution(AgentExecution.builder()
        .agentName("Writer")
        .taskDescription(analysis)
        .output(finalOutput)
        .build());

    return MultiAgentResult.builder()
        .problem(result.getProblem())
        .executions(result.getExecutions())
        .finalOutput(finalOutput)
        .build();
  }
}
```

---

## **3. 실습 : 지능형 고객 지원(CS) 에이전트 구축하기**

### CustomerSupportAgent

```java
@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerSupportAgent {

    private final ChatClient.Builder chatClientBuilder;
    private final CustomerSupportTools customerSupportTools;

    private static final String BASE_SYSTEM_PROMPT = """
            당신은 전문적이고 친절한 고객 지원 에이전트입니다.
            고객의 요청을 정확히 이해하고 도구(주문조회, 환불, FAQ, 추천, 배송추적)를 활용하여 문제를 해결하세요.
            """;

    // 1. 표준 요청 처리
    public String handleCustomerRequest(String customerId, String request) {
        log.info("[Standard Agent] 요청 처리 시작: {}", customerId);
        return getAgent(BASE_SYSTEM_PROMPT)
                .prompt()
                .user(formatUserMessage(customerId, request))
                .call()
                .content();
    }

    // 2. 우선순위 기반 응대
    public CustomerSupportResponse handlePrioritizedRequest(String customerId, String request, CustomerPriority priority) {
        log.info("[Priority Agent] 등급별 대응: {} (등급: {})", customerId, priority);

        String personaPrompt = switch (priority) {
            case VIP -> "당신은 VIP 전담 매니저입니다. 최상의 예우를 갖추고 전용 혜택을 강조하세요.";
            case URGENT -> "당신은 긴급 대응 전문가입니다. 신속하고 간결한 해결책 제시에 집중하세요.";
            case NORMAL -> BASE_SYSTEM_PROMPT;
        };

        String response = getAgent(personaPrompt)
                .prompt()
                .user(formatUserMessage(customerId, request))
                .call()
                .content();

        return CustomerSupportResponse.builder()
                .customerId(customerId)
                .request(request)
                .response(response)
                .priority(priority)
                .followUpAction(performFollowUp(customerId, priority))
                .build();
    }

    // 3. 감정 분석 기반 대응
    public String handleCustomerRequestWithSentiment(String customerId, String request) {
        CustomerSentiment sentiment = analyzeSentiment(request);
        log.info("[Sentiment Agent] 분석된 감정: {}", sentiment);

        String emotionalPrompt = switch (sentiment) {
            case ANGRY -> "고객이 매우 화가 났습니다. 진심 어린 사과를 우선시하고 즉각적인 보상안을 검토하세요.";
            case FRUSTRATED -> "고객이 불편을 겪고 있습니다. 깊은 공감을 표현하며 해결 과정을 친절히 안내하세요.";
            default -> BASE_SYSTEM_PROMPT;
        };

        String response = getAgent(emotionalPrompt)
                .prompt()
                .user(formatUserMessage(customerId, request))
                .call()
                .content();

        if (sentiment == CustomerSentiment.ANGRY) {
            escalateToSupervisor(customerId, request, response);
        }

        return response;
    }

    // 4. 다국어 지원
    public String handleMultilingualRequest(String customerId, String request, String language) {
        String langPrompt = "당신은 %s 전문 상담원입니다. 모든 답변은 반드시 %s로 작성하세요.".formatted(language, language);
        return getAgent(langPrompt)
                .prompt()
                .user(formatUserMessage(customerId, request))
                .call()
                .content();
    }

    private ChatClient getAgent(String systemPrompt) {
        return chatClientBuilder
                .defaultSystem(systemPrompt)
                .defaultTools(customerSupportTools)
                .build();
    }

    private String formatUserMessage(String id, String msg) {
        return "고객ID: %s\n요청내용: %s".formatted(id, msg);
    }

    private CustomerSentiment analyzeSentiment(String text) {
        String sentimentStr = chatClientBuilder.build().prompt()
                .system("고객 메시지를 HAPPY, NEUTRAL, FRUSTRATED, ANGRY 중 하나로 분류하세요. 단어만 응답하세요.")
                .user(text)
                .call().content().trim().toUpperCase();
        try {
            return CustomerSentiment.valueOf(sentimentStr);
        } catch (Exception e) {
            return CustomerSentiment.NEUTRAL;
        }
    }

    private String performFollowUp(String id, CustomerPriority priority) {
        return "시스템 기록 완료: [" + priority.getDescription() + "] 등급에 따른 프로토콜 적용";
    }

    private void escalateToSupervisor(String id, String req, String res) {
        log.error("🚨 [에스컬레이션] 상급자 개입 필요 - 고객: {}, 요청: {}", id, req);
    }
}
```