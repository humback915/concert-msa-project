# 11. Spring AI, LLM통합, 멀티모달

---

## 목차

1. [AI & LLM 개요](#1-ai--llm-개요)
2. [Spring AI 시작하기](#2-spring-ai-시작하기)
3. [프로젝트 설정](#3-프로젝트-설정)
4. [Spring AI 기본 사용법](#4-spring-ai-기본-사용법)
5. [LLM 대화 메시지 타입](#5-llm-대화-메시지-타입)
6. [LLM 컨텍스트 관리](#6-llm-컨텍스트-관리)
7. [토큰 비용 관리 및 최적화](#7-토큰-비용-관리-및-최적화)
8. [DB 기반 영속성 채팅 구현](#8-db-기반-영속성-채팅-구현)
9. [대화 요약 및 컨텍스트 압축](#9-대화-요약-및-컨텍스트-압축)
10. [감정 분석 API 구현](#10-감정-분석-api-구현)
11. [Ollama 로컬 LLM 연동](#11-ollama-로컬-llm-연동)
12. [구현된 API 전체 목록](#12-구현된-api-전체-목록)
13. [트러블슈팅 & 실무 팁](#13-트러블슈팅--실무-팁)
14. [멀티모달 (Multimodal)](#14-멀티모달-multimodal)
15. [Spring AI 멀티모달 구현](#15-spring-ai-멀티모달-구현)

---

## 1. AI & LLM 개요

### 1.1 AI 기술 계층 구조

```
인공지능 (AI)
└── 머신러닝 (ML)
    └── 딥러닝 (DL)
        └── LLM (Large Language Model)
            └── Spring AI로 통합
```

| 구분 | 개념 | 예시 |
|------|------|------|
| **AI** | 지능적인 기계를 만드는 과학 | 자율주행, 체스 프로그램 |
| **ML** | 데이터를 통한 학습 알고리즘 | 스팸 필터, 추천 알고리즘 |
| **DL** | 인공 신경망 기반 고도화된 학습 | 생성형 AI, 실시간 통역 |

### 1.2 LLM이란?

LLM은 **트랜스포머(Transformer)** 아키텍처를 기반으로 하며, 세 가지 '거대함'을 특징으로 합니다.

- **거대한 데이터**: 페타바이트(PB) 단위의 텍스트 학습
- **거대한 파라미터**: 수천억 개의 매개변수 (예: Google PaLM: 5,400억 개)
- **범용성**: 번역, 요약, 코딩, 창의적 글쓰기 등 다목적 수행

### 1.3 LLM 작동 원리 (텍스트 생성 6단계)

```
질문 입력 → 토큰화 → 임베딩 → 트랜스포머 처리 → 다음 토큰 예측 → 반복 생성
```

**① 토큰화 (Tokenization)**
```
"Spring Boot란 무엇인가?" → ["Spring", "Boot", "란", "무엇", "인가", "?"]
```
- 영어: 약 4글자 = 1토큰
- 한글: 약 1.5~2글자 = 1토큰 (영어보다 1.5~2배 더 소모)

**② 임베딩 (Embedding)**
```
"강아지" → [0.8, 0.2, 0.9, 0.1, ...]
"개"     → [0.78, 0.22, 0.88, 0.12, ...]  ← 가까운 벡터 (유사)
"자동차" → [0.1, 0.9, 0.2, 0.8, ...]      ← 먼 벡터 (비유사)
```

**③ 셀프 어텐션 (Self-Attention)**

문장 내 단어들의 관계를 수학적으로 파악합니다.
- "Spring Boot는 Java 기반인가요?" → Spring = 프레임워크 (90%)
- "Spring 계절에 피는 꽃은?" → Spring = 계절 (85%)

**④ 다음 토큰 예측 (Auto-regressive)**
```
Step 1: "Spring Boot는" → "Java"(60%), "프레임워크"(25%) → "Java" 선택
Step 2: "Spring Boot는 Java" → "기반의"(70%) → "기반의" 선택
Step 3: "Spring Boot는 Java 기반의" → "프레임워크"(80%) → 선택
... <EOS> 토큰까지 반복
```

### 1.4 주요 LLM 모델 비교

| 모델 | 개발사 | 주요 강점 |
|------|--------|-----------|
| **GPT-4 / 4o** | OpenAI | 범용성, 멀티모달(옴니) |
| **Claude** | Anthropic | 안전성, 가독성, Constitutional AI |
| **Gemini** | Google | 멀티모달, 구글 생태계 연동 |
| **Llama** | Meta | 오픈소스, 자체 보안 AI 구축 |
| **Qwen** | Alibaba | 한국어 특화, 로컬 실행 최적화 |

---

## 2. Spring AI 시작하기

### 2.1 Spring AI란?

> "Java 개발자가 Python 없이, 익숙한 Spring Boot 환경에서 엔터프라이즈급 AI 서비스를 구축할 수 있게 해주는 프레임워크"

**핵심 특징:**

| 구분 | 도입 전 | 도입 후 |
|------|---------|---------|
| **코드 가독성** | HTTP 클라이언트로 복잡한 JSON 처리 | `ChatClient` 인터페이스 호출 |
| **모델 교체** | 대대적인 코드 수정 필요 | 설정값(Model Name) 변경만으로 완료 |
| **데이터 연동** | 벡터 DB 연동 로직 직접 구현 | 표준 인터페이스(`VectorStore`) 사용 |

### 2.2 왜 백엔드에서 AI를 통합해야 하는가?

**프론트엔드 직접 호출 방식의 문제점 (안티 패턴):**

```
❌ 브라우저 → API Key 포함 → OpenAI API
   문제 1: 개발자 도구로 API Key 즉시 노출
   문제 2: 악의적 사용자의 무제한 호출 가능
   문제 3: DB 연동 및 비즈니스 로직 처리 불가
   문제 4: CORS 제한 발생
```

**백엔드 통합 방식 (권장):**

```
✅ 브라우저 → Spring Boot (인증/검증/제한) → AI API
   장점 1: API Key 서버 내부 보관 (환경변수)
   장점 2: 사용량 제한 (Rate Limiting)
   장점 3: DB 연동으로 개인화된 답변
   장점 4: 프롬프트 엔지니어링 캡슐화
   장점 5: 캐싱으로 비용 절감
```

---

## 3. 프로젝트 설정

### 3.1 build.gradle

```groovy
dependencyManagement {
    imports {
        mavenBom "org.springframework.cloud:spring-cloud-dependencies:2023.0.2"
        mavenBom "org.springframework.ai:spring-ai-bom:1.0.0-M6"  // BOM으로 버전 통합 관리
    }
}

dependencies {
    // Gemini (OpenAI 호환 인터페이스 사용)
    // implementation 'org.springframework.ai:spring-ai-openai-spring-boot-starter'

    // Ollama (로컬 LLM)
    implementation 'org.springframework.ai:spring-ai-ollama-spring-boot-starter'
}
```

> 현재 프로젝트는 Ollama 스타터를 메인으로 사용 중이며, Gemini는 OpenAI 호환 방식으로 연결합니다.

### 3.2 application.yml

```yaml
spring:
  ai:
    # Google Gemini (OpenAI 호환 API)
    openai:
      api-key: ${GOOGLE_AI_GEMINI_API_KEY}
      chat:
        base-url: "https://generativelanguage.googleapis.com/v1beta/openai/"
        options:
          model: "gemini-2.5-flash-lite"
          temperature: 0.7
          max-tokens: 4096
        completions-path: "/chat/completions"

    # Ollama (로컬 LLM)
    ollama:
      base-url: http://localhost:11434
      chat:
        options:
          model: qwen2.5:3b
          temperature: 0.7
          top-k: 40        # 확률 상위 40개 후보만 유지
          top-p: 0.9       # 누적 확률 90% 이내 단어 선택
          num-predict: 10000
          repeat-penalty: 1.1
```

### 3.3 Google AI Studio API Key 발급

1. [Google AI Studio](https://aistudio.google.com/app/api-keys) 접속
2. 좌측 **[Get API key]** 메뉴 클릭
3. **[Create API key]** 버튼 클릭
4. 생성된 `AIzaSy...` 형태의 키를 즉시 안전한 곳에 저장

---

## 4. Spring AI 기본 사용법

### 4.1 ChatClient 기본 대화

```java
// AiChatController.java - 가장 기본적인 형태
@PostMapping("/chat")
public ApiResponse<String> getAiChat(@RequestBody String message) {
    String response = chatClient.build()
        .prompt()
        .user(message)
        .call()
        .content();  // String으로 결과 반환

    return ApiResponse.ok(response);
}
```

**ChatClient 핵심 메서드 체인:**
```
chatClient.build()  → ChatClient 인스턴스 생성
  .prompt()         → 대화 시작
  .system("...")    → AI 페르소나 설정 (System Message)
  .user(message)    → 사용자 입력 설정
  .call()           → AI 모델 호출
  .content()        → String으로 응답 추출
  .chatResponse()   → ChatResponse 객체로 추출 (토큰 정보 포함)
  .entity(Cls)      → 지정 클래스로 자동 역직렬화
```

### 4.2 Prompt Template

```java
@GetMapping("/marketing")
public ApiResponse<String> getAiMarketing(
    @RequestParam String productName,
    @RequestParam String features) {

    String template = """
        제품명 {productName}의 마케팅 문구를 작성하세요.
        주요 특징: {features}
        조건: 감성적이고 100자 이내로 작성할 것.
        """;

    String response = chatClient.build()
        .prompt()
        .user(u -> u.text(template)
            .param("productName", productName)  // {productName} 치환
            .param("features", features))        // {features} 치환
        .call()
        .content();

    return ApiResponse.ok(response);
}
```

### 4.3 System Message + Prompt Template 조합

```java
@GetMapping("/translate")
public String translate(
    @RequestParam String text,
    @RequestParam(defaultValue = "영어") String targetLanguage) {

    return chatClient.build()
        .prompt()
        // System Message: AI 페르소나 고정 (전역 규칙)
        .system("당신은 {lang} 전문 번역가입니다. 문맥에 맞게 자연스럽게 번역해주세요.")
        // Prompt Template: 동적 데이터 삽입
        .user(u -> u.text("다음 텍스트를 {lang}로 번역해주세요: {text}")
            .param("lang", targetLanguage)
            .param("text", text))
        .call()
        .content();
}
```

| 구분 | System Message | Prompt Template |
|------|---------------|-----------------|
| **역할** | 페르소나 부여 (Who) | 구조 정의 (What) |
| **변화 빈도** | 고정적 | 유동적 |
| **비유** | 배우의 배역 | 대본의 빈칸 |
| **메서드** | `.system("...")` | `.user(u -> u.text("...").param(...))` |

### 4.4 Structured Output (구조화된 응답)

**일반 응답의 문제점:**
```
문자열 응답: "이 리뷰는 긍정적입니다. 점수는 8점이고, 품질이 우수합니다."
→ 파싱 로직 복잡 + 형식 불일치 위험 + 타입 안전성 없음
```

**구조화된 응답 (권장):**

```java
// ProductAnalysisResponse.java
@Getter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ProductAnalysisResponse {

    @JsonProperty("sentiment")
    String sentiment;  // positive / neutral / negative

    @JsonProperty("score")
    int score;         // 1~10점

    @JsonProperty("summary")
    String summary;
}
```

```java
@GetMapping("/analyze")
public ApiResponse<ProductAnalysisResponse> analyzeReview(@RequestParam String review) {

    String promptText = """
        다음 제품 리뷰를 분석해주세요:
        리뷰 내용: {review}

        요구사항:
        1. sentiment는 positive, neutral, negative 중 하나로 응답하세요.
        2. score는 1점에서 10점 사이의 정수로 응답하세요.
        3. summary는 분석 내용을 한 문장으로 요약하세요.
        """;

    ProductAnalysisResponse response = chatClient.build()
        .prompt()
        .user(u -> u.text(promptText).param("review", review))
        .call()
        .entity(ProductAnalysisResponse.class);  // JSON 파싱 자동화

    return ApiResponse.ok(response);
}
```

**동작 원리:** Spring AI가 `ProductAnalysisResponse`의 구조를 **JSON Schema**로 변환하여 프롬프트 뒤에 자동으로 추가함으로써 LLM이 규격에 맞는 JSON을 반환하도록 유도합니다.

### 4.5 ChatOptions로 세부 설정

```java
// 창의적 글쓰기 (높은 Temperature)
@GetMapping("/story")
public String generateStory(@RequestParam String topic) {
    return chatClient.build()
        .prompt()
        .user("다음 주제로 창의적인 이야기를 작성해주세요: " + topic)
        .options(ChatOptions.builder()
            .temperature(0.9)   // 창의적, 다양한 답변
            .maxTokens(500)
            .build())
        .call()
        .content();
}

// 사실적 요약 (낮은 Temperature)
@GetMapping("/summary")
public String generateSummary(@RequestParam String text) {
    return chatClient.build()
        .prompt()
        .user("다음 텍스트를 핵심 위주로 요약해주세요: " + text)
        .options(ChatOptions.builder()
            .temperature(0.1)   // 일관적, 사실적 답변
            .maxTokens(200)
            .build())
        .call()
        .content();
}
```

| Temperature | 특성 | 추천 분야 |
|-------------|------|-----------|
| 0.0 ~ 0.3 | 일관되고 사실적 | 데이터 분석, 요약, 번역 |
| 0.7 | 균형 (기본값) | 일반 대화, 챗봇 |
| 0.9 ~ 1.0 | 창의적, 다양함 | 소설 쓰기, 아이디어 구상 |

---

## 5. LLM 대화 메시지 타입

### 5.1 3가지 메시지 역할

```java
// System: AI 페르소나 정의 (사용자에게 숨겨짐)
Message systemMessage = new SystemMessage("당신은 요리 전문가입니다.");

// User: 사용자의 실제 질문
Message userMessage1 = new UserMessage("김치찌개 맛있게 만드는 비법이 뭐야?");

// Assistant: AI의 이전 응답 (맥락 기억을 위한 기록)
Message assistantMessage = new AssistantMessage("비법은 충분히 볶은 김치와 쌀뜨물입니다.");
```

| 구분 | System | User | Assistant |
|------|--------|------|-----------|
| **목적** | 행동 규칙 | 질문 | 답변 + 맥락 |
| **가시성** | 숨겨짐 | 보임 | 보임 |
| **강제성** | 매우 높음 | 중간 | 중간 |
| **토큰 비용** | 매 요청 포함 | 매 요청 포함 | 히스토리로 누적 |

### 5.2 대화 히스토리의 눈덩이 구조

```
1회차: [System] + [User 1] → [Assistant 1]
2회차: [System] + [User 1] + [Assistant 1] + [User 2] → [Assistant 2]
3회차: [System] + [User 1] + [Assistant 1] + [User 2] + [Assistant 2] + [User 3]
```

대화가 길어질수록 매 요청에 포함되는 토큰이 기하급수적으로 증가합니다.

### 5.3 실제 구현의 추가 타입: SUMMARY

실제 코드에서는 표준 3가지 외에 `SUMMARY` 타입을 추가로 정의했습니다.

```java
// ChatMessageType.java
public enum ChatMessageType {
    USER,       // 사용자 메시지
    ASSISTANT,  // AI 응답
    SYSTEM,     // 시스템 프롬프트
    SUMMARY     // 압축된 이전 대화 요약본 (토큰 절감용)
}
```

```java
// PersistenceChatService.java - SUMMARY를 SystemMessage로 처리
private Message mapToSpringAiMessage(ChatMessage entity) {
    return switch (entity.getType()) {
        case USER      -> new UserMessage(entity.getMessage());
        case ASSISTANT -> new AssistantMessage(entity.getMessage());
        case SYSTEM,
             SUMMARY   -> new SystemMessage(entity.getMessage());  // 요약도 시스템 메시지로
        default        -> throw new DomainException(DomainExceptionCode.AI_RESPONSE_ERROR);
    };
}
```

---

## 6. LLM 컨텍스트 관리

### 6.1 Context의 3가지 핵심 역할

**① 대화의 연속성 유지 (Conversation History)**

AI는 이전 대화 내용을 Context에 포함하여 전달받기 때문에 "내 이름이 뭐였지?" 같은 대명사나 생략된 질문을 이해할 수 있습니다.

```java
List<Message> conversationHistory = List.of(
    new UserMessage("안녕, 내 이름은 유진호라고 해."),    // 100 토큰
    new AssistantMessage("안녕하세요 유진호님!"),        // 50 토큰
    new UserMessage("내가 좋아하는 음식은 TACO야"),       // 80 토큰
    new AssistantMessage("TACO를 좋아하시는군요!"),      // 60 토큰
    new UserMessage("내 이름이 뭐였지?")                 // 50 토큰
);
// 총 Context 사용량: 340 토큰 → AI는 "유진호님입니다"라고 답변 가능
```

**② 외부 지식 참조 (RAG 패턴)**

AI가 학습하지 않은 최신 정보나 특정 문서를 Context에 넣어주면, AI는 이를 '참고 자료'로 활용해 답변합니다.

```java
// Context 구성 = 문서(5,000) + 질문(20) = 5,020 토큰
// AI는 학습 데이터에 없는 내용도 문서 전체를 참조하여 정확히 답변합니다.

@GetMapping("/ask")
public String askWithDocument() {
    String document = "Spring AI는 Spring 생태계의 AI 통합 프레임워크입니다. " +
                      "주요 기능으로는 ChatClient, Vector Database 통합 등이 있습니다.";
    String userQuestion = "Spring AI의 핵심 기능은?";

    // 프롬프트 템플릿: 문서와 질문을 결합하여 AI에 전달
    String combinedPrompt = String.format(
        "아래 제공된 [문서] 내용을 바탕으로 질문에 답하세요.\n\n" +
        "[문서]\n%s\n\n" +
        "[질문]\n%s",
        document, userQuestion
    );

    return chatClient.prompt()
            .user(combinedPrompt)
            .call()
            .content();
}
```

**③ 예시를 통한 학습 (Few-Shot Learning)**

질문을 던지기 전에 "질문-답변" 예시를 몇 가지 Context에 넣어주면, AI는 그 패턴을 복사하여 훨씬 더 정확한 형식으로 답변합니다.

```java
public String askWithFewShot() {
    // 1. AI에게 학습시킬 '예시(Shot)'들을 구성
    String fewShotExamples = """
        질문: '사과'를 영어로 번역하고 짧은 예문을 만들어줘.
        답변: Apple (I like to eat a fresh apple in the morning.)

        질문: '바나나'를 영어로 번역하고 짧은 예문을 만들어줘.
        답변: Banana (Monkey is eating a yellow banana.)
        """;

    // 2. 예시 + 실제 질문을 합쳐서 전달 (AI는 앞선 패턴을 그대로 복제)
    String userQuestion = "'수박'을 영어로 번역하고 짧은 예문을 만들어줘.";
    String combinedPrompt = fewShotExamples + "\n질문: " + userQuestion + "\n답변:";

    return chatClient.prompt()
            .user(combinedPrompt)
            .call()
            .content();
    // 예상 답변: Watermelon (We enjoyed a sweet watermelon at the beach.)
}
```

| 기술 | 핵심 아이디어 | 사용 목적 |
|------|--------------|-----------|
| **RAG / CAG / TAG** | "이 **정보**를 읽고 답변해줘" | 지식(Knowledge) 보완 |
| **Few-Shot** | "이 **형식**대로 답변해줘" | 스타일/형식(Pattern) 보완 |

### 6.2 Context Window 크기가 커지면?

Context Window(그릇)가 커지면(예: Gemini 1.5 Pro의 2M 토큰) 대화가 아주 길어져도 내용이 잘리지 않습니다.

- **해소되는 점:** 1회차에 "내 이름은 유진호야"라고 했다면, 100회차 대화에서도 여전히 기억 가능
- **변하지 않는 점:** 메시지가 눈덩이처럼 불어나는 구조 자체는 그대로 — 오히려 더 큰 눈덩이를 담을 수 있게 된 것뿐

**여전히 남는 3가지 실무 문제**

**① 기하급수적인 비용 상승**

LLM API는 '누적된 전체 토큰'에 과금합니다.

```
1회차:  100 토큰 비용
2회차:  100(과거) + 100(신규) = 200 토큰 비용
10회차: 1,000 토큰 비용
→ 대화가 길어질수록 동일한 질문도 비용이 10배, 100배로 증가
```

**② 응답 속도 저하 (Latency)**

AI가 읽어야 할 눈덩이가 커질수록 전체 문맥을 파악하고 답변을 생성하는 시간이 길어집니다. 실시간 챗봇에서 사용자 경험을 해치는 주요 요인입니다.

**③ 주의력 분산 (Lost in the Middle)**

Context Window가 너무 크면 AI가 **중간에 있는 정보를 무시하거나 집중하지 못하는** 경향이 발생합니다. 데이터가 너무 많으면 오히려 답변의 정확도가 떨어질 수 있습니다.

**해결책:**
- **슬라이딩 윈도우:** 눈덩이가 너무 커지면 오래된 것을 떼어내 크기를 일정하게 유지
- **요약(Summarization):** 커다란 눈덩이를 압축하여 작은 얼음덩어리(요약본)로 만든 뒤 그 위에 새 눈을 쌓음

### 6.3 컨텍스트 3계층 전략

LLM은 자체적으로 과거를 기억하지 못하는 **Stateless** 특성을 가집니다. 따라서 메모리를 속도·영속성·용량에 따라 세 가지 레이어로 분리하여 최적의 컨텍스트를 구성합니다.

#### Layer 1: Volatile Memory (휘발성 메모리)

- **저장소:** In-Memory (Redis, ConcurrentHashMap, Caffeine Cache)
- **역할:** 현재 진행 중인 '활성 세션'의 실시간 대화 보존
- **특징:** 1ms 미만의 초고속 접근 / TTL(Time-To-Live) 설정으로 관리 / 휘발성(영속성 없음)

```java
// 세션별 최근 대화 5~10개를 캐싱하여 DB 부하 감소
@Cacheable(value = "activeContext", key = "#sessionId")
public List<Message> getRecentContext(String sessionId) { ... }
```

#### Layer 2: Non-volatile Memory (비휘발성 메모리)

- **저장소:** RDBMS (PostgreSQL, MySQL)
- **역할:** 서비스 전체 대화 이력의 영구 저장 및 관리
- **특징:** 서버 재시작·세션 만료 후에도 맥락 복원 / 토큰 사용량 등 메타데이터 함께 저장

**비교 시나리오 (전자상거래 쇼핑 어시스턴트):**
```
In-Memory만 사용:
  사용자: "이 청바지 장바구니에 담아줘" → AI: "담았습니다" ✅
  [30분 후, 서버 재시작]
  사용자: "아까 담은 상품 주문할게" → AI: "장바구니가 비어있습니다" ❌

Database 사용:
  사용자: "이 청바지 장바구니에 담아줘" → AI: "담았습니다" ✅ → DB에 영구 저장
  [30분 후, 서버 재시작]
  사용자: "아까 담은 상품 주문할게" → AI: "청바지 1개가 장바구니에 있습니다" ✅ → DB에서 복원
```

#### Layer 3: Semantic Memory (의미적 검색 메모리)

- **저장소:** Vector Database (Pinecone, Milvus, pgvector)
- **역할:** 수만 개의 과거 대화 중 '현재 질문과 의미적으로 유사한' 내용만 추출
- **특징:** RAG(Retrieval-Augmented Generation) 기반 / PB 단위 데이터에서도 유사도 검색 가능

| 전략 | 주요 저장소 | 접근 속도 | 영속성 | 핵심 활용처 |
|------|------------|-----------|--------|------------|
| **In-Memory** | Redis, RAM | 최상 (<1ms) | X | 실시간 스트리밍 대화, 일회성 Q&A |
| **Database** | PostgreSQL | 중 (10~100ms) | O | 사용자 프로필 기반 맞춤형 추천 |
| **Vector Store** | Milvus | 하 (100ms+) | O | 매뉴얼 기반 상담, 장기 프로젝트 히스토리 |
| **Hybrid** | 혼합 사용 | 최적화됨 | O | **엔터프라이즈급 AI 비서, 상용 챗봇** |

**하이브리드 컨텍스트 관리 프로세스 (실무 권장):**

1. **L1 캐시 확인** → 현재 세션의 최신 메시지가 캐시에 있으면 즉시 프롬프트 구성
2. **L2 DB 복원** → 캐시가 비어있으면 DB에서 최근 N개 메시지 로드
3. **L3 시맨틱 검색** → "예전 프로젝트에서 뭐라고 했지?" 같은 과거 지향 질문 시 Vector DB 검색
4. **컨텍스트 최적화** → Sliding Window + Summarization으로 토큰 절약

### 6.4 In-Memory 방식 (GeminiChatService)

```java
@Service
@RequiredArgsConstructor
public class GeminiChatService {

    private final ChatClient chatClient;

    // 멀티 스레드 안전을 위한 ConcurrentHashMap
    private Map<String, List<Message>> conversationMap = new ConcurrentHashMap<>();

    public ContextChatResponse chatWithContext(String question, String conversationId) {

        // 1. 새 대화면 UUID 생성
        if (!StringUtils.hasText(conversationId)) {
            conversationId = UUID.randomUUID().toString();
        }

        // 2. 이전 대화 이력 가져오기
        List<Message> history = conversationMap.getOrDefault(conversationId, new ArrayList<>());

        // 3. 사용자 메시지 추가
        history.add(new UserMessage(question));

        // 4. 전체 히스토리 + 현재 질문을 AI에게 전달
        ChatResponse chatResponse = chatClient.prompt()
            .user(question)
            .messages(history)
            .call()
            .chatResponse();

        String assistantResponse = chatResponse.getResult().getOutput().getText();

        // 5. AI 응답도 히스토리에 추가
        history.add(new AssistantMessage(assistantResponse));
        conversationMap.put(conversationId, history);

        // 6. 토큰 사용량 추출
        var usage = chatResponse.getMetadata().getUsage();
        return ContextChatResponse.builder()
            .message(assistantResponse)
            .conversationId(conversationId)
            .timestamp(LocalDateTime.now())
            .tokenUsage(ContextChatResponse.TokenUsage.builder()
                .promptTokens(usage.getPromptTokens())
                .completionTokens(usage.getCompletionTokens())
                .totalTokens(usage.getTotalTokens())
                .build())
            .build();
    }
}
```

**In-Memory 방식의 한계:**
- 서버 재시작 시 모든 대화 이력 소실
- 메모리 용량 한계 (트래픽 증가 시 OOM 위험)
- 다중 서버(클러스터) 환경에서 세션 공유 불가

### 6.5 스트리밍 응답

```java
// GeminiChatService.java
public Flux<String> chatStreamWithoutContext(String question) {
    return chatClient.prompt()
        .user(question)
        .stream()      // stream() 호출로 스트리밍 모드 전환
        .content();    // Flux<String> 반환
}
```

```java
// GeminiController.java
@PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
public Flux<String> chatStreamWithoutContext(String question) {
    return geminiChatService.chatStreamWithoutContext(question);
}
```

SSE(Server-Sent Events)로 AI 응답이 생성되는 즉시 한 조각씩 클라이언트에 전달하여 체감 대기 시간을 줄입니다.

---

## 7. 토큰 비용 관리 및 최적화

### 7.1 토큰 3가지 종류

#### ① Prompt Tokens (입력 토큰)

AI가 답변을 생성하기 위해 읽어 들이는 **모든 입력 데이터의 총합**입니다.

```
Prompt Tokens = System Message + 이전 대화 히스토리 + 현재 질문
```

| 구분 | 대화 내용 | 계산식 | 결과 |
|------|-----------|--------|------|
| 첫 번째 대화 | Sys: "친절한 AI입니다" (10) + User: "안녕하세요" (3) | 10 + 3 | 13 tokens |
| 두 번째 대화 | Sys (10) + User_이전 (3) + Asst_이전 (12) + User_현재 (4) | 10+3+12+4 | 29 tokens |

- **비용의 주범:** 대화가 길어질수록 과거 내역이 누적되어 비용이 기하급수적으로 증가
- **컨텍스트 제한:** Context Window를 초과하면 가장 오래된 기억부터 삭제되거나 오류 발생
- **성능 영향:** 입력 데이터가 너무 방대하면 AI가 핵심 질문을 놓치거나 응답 속도 저하

```java
ChatResponse response = chatClient.prompt()
    .user("안녕, 반가워!")
    .call()
    .chatResponse();

// 입력 토큰 수 조회
Integer promptTokens = response.getMetadata().getUsage().getPromptTokens();
log.info("입력 토큰 수: {}", promptTokens);
```

#### ② Generation Tokens (출력 토큰)

LLM이 **새롭게 생성해낸 답변(Output)의 총량**입니다. API 문서에 따라 `Completion Tokens`라고도 부릅니다.

```
Generation Tokens = 현재 생성된 Assistant 응답의 토큰 수
```

- **길이에 비례하는 비용:** 답변이 상세하고 길어질수록 출력 토큰이 늘어나며, **입력 토큰보다 단가가 비쌈**
- **`maxTokens`로 제어 가능:** 응답이 너무 길어져 비용이 폭주하거나 타임아웃이 발생하는 것을 방지
- **스트리밍 시 실시간 증가:** 한 글자씩 생성될 때마다 수치가 실시간으로 합산

```java
ChatResponse response = chatClient.prompt()
    .user("안녕, 반가워!")
    .call()
    .chatResponse();

// 출력 토큰 수 조회
Integer generationTokens = response.getMetadata().getUsage().getGenerationTokens();
log.info("AI가 생성한 토큰 수: {} tokens", generationTokens);

// maxTokens 제한에 걸려 답변이 잘렸는지 확인
String finishReason = response.getResult().getMetadata().getFinishReason();
if ("LENGTH".equals(finishReason)) {
    log.warn("답변이 너무 길어 maxTokens 제한에 의해 끊겼습니다.");
}
```

#### ③ Total Tokens (전체 토큰)

단일 API 호출에서 소모된 **입력과 출력 토큰의 합산**으로, 서비스 제공업체가 과금을 산정하는 **최종 결제 기준**입니다.

```
Total Tokens = Prompt Tokens + Generation Tokens
```

**비용 산정 공식:**
```
Total Cost = (Prompt Tokens × 입력 단가) + (Generation Tokens × 출력 단가)
```

> 출력(Generation) 단가가 입력(Prompt) 단가보다 **약 3~5배 비쌉니다.**
> Spring AI에서 `getTotalTokens()`는 수치가 커질 수 있어 **Long 타입**으로 반환됩니다.

### 7.2 토큰 사용량 조회

```java
ChatResponse response = chatClient.prompt()
    .user("안녕, 반가워!")
    .call()
    .chatResponse();

var usage = response.getMetadata().getUsage();
log.info("입력 토큰: {}", usage.getPromptTokens());
log.info("출력 토큰: {}", usage.getGenerationTokens());  // Generation Tokens
log.info("총 토큰: {}",  usage.getTotalTokens());
```

실제 응답 예시 (Gemini):
```json
{
  "tokenUsage": {
    "promptTokens": 1049,
    "generationTokens": 33,
    "totalTokens": 1082
  }
}
```

### 7.3 토큰 최적화 전략

#### ① System Message 최적화

System Message는 모든 API 호출마다 포함되므로, 단 몇 줄을 줄이는 것만으로도 누적 절감 효과가 큽니다.

```java
// ❌ 비효율 (약 150 tokens)
String systemMessage = """
    당신은 매우 친절하고 상냥하며 사용자를 배려하는 AI 어시스턴트입니다.
    사용자의 질문에 항상 정중하고 예의바르게 답변해야 하며,
    사용자가 이해하기 쉽도록 명확하고 간결하게 설명해주세요.
    또한 사용자의 감정을 고려하여 공감하는 태도를 보여주세요.
    전문적이면서도 친근한 톤을 유지하며,
    필요한 경우 예시를 들어 설명해주세요.
    """;

// ✅ 효율 (약 15 tokens, 90% 절감)
String systemMessage = """
    친절한 AI 어시스턴트. 명확하고 간결하게 답변.
    """;
```

| 구분 | 긴 System Message | 짧은 System Message | 절약 효과 |
|------|------------------|---------------------|-----------|
| 토큰/요청 | 150 tokens | 15 tokens | 135 tokens |
| 1,000회 호출 | 150,000 tokens | 15,000 tokens | 135,000 tokens |
| 비용 (Claude Sonnet 4.5) | $0.45 | $0.045 | **$0.405 절약** |

#### ② 대화 히스토리 관리 전략 3가지

**전략 A: 슬라이딩 윈도우 (Sliding Window)**

전체 대화 내용은 DB에 저장하되, AI에게는 **최근 N개**의 메시지만 전달하여 토큰 소모를 일정하게 유지합니다.

```java
// 프로젝트 실제 구현 - PersistenceChatService.java
private static final int MAX_HISTORY_MESSAGES = 5;

private List<Message> convertToMessages(List<ChatMessage> messages) {
    int start = Math.max(0, messages.size() - MAX_HISTORY_MESSAGES);
    List<ChatMessage> limitedMessages = messages.subList(start, messages.size());

    return limitedMessages.stream()
        .map(this::mapToSpringAiMessage)
        .toList();
}
```

| 대화 턴 수 | 전체 히스토리 사용 | 최근 20개만 사용 | 절약 효과 |
|------------|------------------|-----------------|-----------|
| 100턴 | 5,000 tokens | 1,000 tokens | 4,000 tokens/요청 |
| 200턴 | 10,000 tokens | 1,000 tokens | 9,000 tokens/요청 |

**전략 B: 요약 기반 압축 (Summarization)**

오래된 대화들을 AI를 통해 짧게 요약하여 단일 System Message로 변환하고, 최근 대화만 원본으로 유지합니다.

```java
// 프로젝트 실제 구현 - PersistenceChatService.java
private List<Message> convertToMessages(List<ChatMessage> messages, ChatConversation conversation) {
    int start = Math.max(0, messages.size() - MAX_HISTORY_MESSAGES);

    if (start > 0) {
        List<ChatMessage> oldMessages = messages.subList(0, start);
        List<ChatMessage> recentMessages = messages.subList(start, messages.size());

        // 오래된 메시지를 AI로 요약
        String summary = generateSummary(oldMessages);

        // 기존 ACTIVE 메시지 → INACTIVE 처리 후 SUMMARY 타입으로 저장
        messages.forEach(m -> m.setStatus(StatusType.INACTIVE));
        chatMessageRepository.saveAll(messages);
        ChatMessage summaryMessage = saveSummaryMessage(conversation, summary);

        // [요약본 + 최근 메시지] 구조로 조합
        List<ChatMessage> result = new ArrayList<>();
        result.add(summaryMessage);
        result.addAll(recentMessages);
        return result.stream().map(this::mapToSpringAiMessage).toList();
    }

    return messages.stream().map(this::mapToSpringAiMessage).toList();
}
```

| 대화 턴 수 | 전체 히스토리 | 요약 + 최근 N개 | 절약 비율 |
|------------|-------------|----------------|-----------|
| 50턴 | 2,500 tokens | 1,700 tokens | 32% 절약 |
| 100턴 | 5,000 tokens | 1,900 tokens | **62% 절약** |

**전략 C: 중요도 기반 필터링 (Smart Filtering)**

단순히 순서대로 자르는 것이 아니라, 비즈니스적으로 중요한 키워드(결제, 주소, 개인정보 등)가 포함된 메시지를 우선 선별합니다.

```java
@Service
public class SmartHistoryService {

    public List<Message> filterHistory(List<Message> history) {
        List<Message> important = history.stream()
            .filter(this::isImportant)
            .collect(Collectors.toList());

        // 최소한의 최근 메시지(10개)는 강제로 포함하여 문맥 유지
        if (important.size() < 10) {
            important.addAll(getRecentMessages(history, 10));
        }
        return important.stream().distinct().toList();
    }

    private boolean isImportant(Message msg) {
        String content = msg.getText().toLowerCase();
        return content.contains("결제") || content.contains("주소") || content.length() > 100;
    }
}
```

**필터링 우선순위:**
- 중요 키워드: "결제", "배송", "반드시"
- 데이터 타입: 이름, 전화번호, 이메일 등
- 분량: 상세 설명이 담긴 긴 메시지 (100자 이상)

#### ③ maxTokens 동적 설정 전략

질문의 의도(Intent)를 파악하여 응답 길이를 조절합니다. 모든 질문에 큰 `maxTokens`를 할당하면 비용과 자원이 낭비됩니다.

| 질문 유형 | 의도 파악 키워드 | 권장 maxTokens |
|-----------|----------------|----------------|
| **단답형** | 맞아, 인가요, 언제, 어디 | 100 |
| **설명 요청** | 설명, 알려줘, 뭐야 | 500 |
| **코드 생성** | 코드, 구현, 작성, 프로그램 | 2,000 |
| **긴 글 작성** | 에세이, 보고서, 써줘 | 3,000 |
| **기본값** | 기타 일반 질문 | 1,000 |

```java
@Service
public class DynamicTokenService {

    private final ChatClient chatClient;

    public ChatResponse chatWithDynamicTokens(String question) {
        int maxTokens = determineMaxTokens(question);

        return chatClient.prompt()
            .user(question)
            .options(ChatOptions.builder()
                .maxTokens(maxTokens)
                .build())
            .call()
            .chatResponse();
    }

    private int determineMaxTokens(String question) {
        String lowerQ = question.toLowerCase();

        if (lowerQ.matches(".*(맞아|인가요|언제|어디|몇).*") && question.length() < 30) {
            return 100;   // 단답형
        }
        if (lowerQ.contains("코드") || lowerQ.contains("구현")) {
            return 2000;  // 코드 생성
        }
        if (lowerQ.contains("보고서") || lowerQ.contains("에세이")) {
            return 3000;  // 긴 글
        }
        if (lowerQ.contains("설명") || lowerQ.contains("알려줘")) {
            return 500;   // 설명 요청
        }
        return 1000;      // 기본값
    }
}
```

**절약 효과:** 단답형 질문 100개 처리 기준
- 고정 방식 (maxTokens=2,000): 예상 비용 **$2.85**
- 동적 방식 (maxTokens=100): 예상 비용 **$0.15** → **약 95% 절감**

> **주의:** 너무 낮게 설정하면 답변이 중간에 잘립니다 (`FinishReason: LENGTH`). 서비스 성격에 따라 10~20% 여유 있게 설정하는 것이 좋습니다.

#### ④ 출력 형식 지정

```
"답변은 불필요한 인사말 없이 불렛 포인트로만 작성해줘."
"핵심 내용만 3문장 이내로 요약해줘."
```

---

## 8. DB 기반 영속성 채팅 구현

### 8.1 데이터베이스 스키마

**V4 - chat_conversations 테이블:**
```sql
CREATE TABLE chat_conversations
(
    id         UUID PRIMARY KEY      DEFAULT gen_random_uuid(),
    title      VARCHAR(255) NOT NULL,
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```

**V5 - chat_messages 테이블:**
```sql
CREATE TABLE chat_messages
(
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    conversation_id   UUID        NOT NULL,
    type              VARCHAR(20) NOT NULL, -- USER, ASSISTANT, SYSTEM, SUMMARY
    status            VARCHAR(20) NOT NULL, -- ACTIVE, INACTIVE, DELETED
    message           TEXT        NOT NULL,
    prompt_tokens     INT,
    completion_tokens INT,
    total_tokens      INT,
    created_at        TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```

### 8.2 Entity 설계

```java
// ChatConversation.java - 대화 세션 단위
@Entity
@Table(name = "chat_conversations")
public class ChatConversation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(nullable = false)
    String title;  // 첫 메시지에서 최대 50자로 자동 생성

    @CreationTimestamp LocalDateTime createdAt;
    @UpdateTimestamp   LocalDateTime updatedAt;
}
```

```java
// ChatMessage.java - 개별 메시지
@Entity
@Table(name = "chat_messages")
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conversation_id", nullable = false)
    ChatConversation conversation;

    @Enumerated(EnumType.STRING)
    ChatMessageType type;   // USER / ASSISTANT / SYSTEM / SUMMARY

    @Setter
    @Enumerated(EnumType.STRING)
    StatusType status;      // ACTIVE / INACTIVE / DELETED

    String message;

    // 토큰 사용량 추적 (비용 모니터링)
    Integer promptTokens;
    Integer completionTokens;
    Integer totalTokens;
}
```

### 8.3 Repository 쿼리

```java
// ChatMessageRepository.java
@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, UUID> {

    // 특정 대화의 활성 메시지만 조회 (INACTIVE/DELETED 제외)
    List<ChatMessage> findByConversation_IdAndStatus(UUID conversationId, StatusType status);
}
```

### 8.4 PersistenceChatService 핵심 흐름

```java
@Transactional
public ContextChatResponse chat(String conversationId, String question) {

    // 1. 대화 세션 조회 또는 신규 생성
    ChatConversation conversation;
    if (!StringUtils.hasText(conversationId)) {
        conversation = saveConversation(question);  // 첫 50자를 제목으로
    } else {
        conversation = chatConversationRepository.findById(UUID.fromString(conversationId))
            .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_CONVERSATION));
    }

    // 2. 사용자 메시지 DB 저장 (토큰 0으로 초기화)
    saveMessage(conversation, question, ChatMessageType.USER, null);

    // 3. DB에서 ACTIVE 메시지 조회
    List<ChatMessage> persistentMessage = chatMessageRepository
        .findByConversation_IdAndStatus(conversation.getId(), StatusType.ACTIVE);

    // 4. 슬라이딩 윈도우 적용 (최근 MAX_HISTORY_MESSAGES개만)
    List<Message> recentMessages = convertToMessages(persistentMessage);

    // 5. AI 호출
    ChatResponse response = chatClient.prompt()
        .messages(recentMessages)
        .call()
        .chatResponse();

    // 6. AI 응답 DB 저장 (토큰 정보 포함)
    String assistantResponse = response.getResult().getOutput().getText();
    Usage usage = response.getMetadata().getUsage();
    saveMessage(conversation, assistantResponse, ChatMessageType.ASSISTANT, usage);

    // 7. 응답 반환
    return ContextChatResponse.builder()
        .message(assistantResponse)
        .conversationId(conversation.getId().toString())
        .timestamp(LocalDateTime.now())
        .tokenUsage(ContextChatResponse.TokenUsage.builder()
            .promptTokens(usage.getPromptTokens())
            .completionTokens(usage.getCompletionTokens())
            .totalTokens(usage.getTotalTokens())
            .build())
        .build();
}
```

### 8.5 ChatConfig - 전역 ChatClient 빈 설정

```java
@Configuration
public class ChatConfig {

    // 일반 대화용 ChatClient
    @Bean
    public ChatClient chatClient(ChatClient.Builder builder) {
        return builder
            .defaultSystem("""
                당신은 친절하고 도움이 되는 AI 어시스턴트입니다.
                사용자의 질문에 정확하고 이해하기 쉽게 답변해주세요.
                """)
            .build();
    }

    // 감정 분석 전용 ChatClient (엄격한 JSON 포맷 강제)
    @Bean
    public ChatClient chatEmotionClient(ChatClient.Builder builder) {
        return builder
            .defaultSystem("""
                당신은 텍스트 감정 분석 전문가입니다.
                반드시 아래 JSON 형식으로만 응답하세요. 다른 텍스트는 절대 포함하지 마세요.

                {"sentiment": "positive 또는 negative 또는 neutral", "confidence": 0.00~1.00}
                """)
            .build();
    }
}
```

> 두 개의 `ChatClient` 빈이 필요한 경우, 빈 이름(`chatClient`, `chatEmotionClient`)으로 구분하여 주입받습니다.

---

## 9. 대화 요약 및 컨텍스트 압축

### 9.1 왜 요약이 필요한가?

대화가 길어질수록 매 요청마다 이전 대화 이력을 모두 포함해야 하므로, 턴이 거듭될수록 토큰 사용량이 기하급수적으로 증가합니다.

```
대화 턴이 증가할수록 Context 사용량 폭증:

  턴  1:      200 토큰
  턴 10:    2,000 토큰
  턴 50:   25,000 토큰
  턴 100: 100,000 토큰 (비용 급증!)
```

**3가지 핵심 문제:**
- **비용 폭증:** 같은 질문을 하더라도 대화 후반부에는 수십 배 많은 비용 발생
- **성능 저하 (Lost in the Middle):** 컨텍스트가 너무 길어지면 LLM이 중간 정보를 놓치는 현상 발생
- **입력 제한:** 최대 토큰(예: 128k)을 초과하면 과거 대화가 잘려 맥락 상실

**해결책 - 요약 + 슬라이딩 윈도우:**
```
오래된 대화를 요약하여 Context 절약:

  턴 1-40: → 요약본 (500 토큰)
  턴 41-50: 원본 유지 (5,000 토큰)
  총: 5,500 토큰 (78% 절감!)
```

```
대화 100턴 기준:
  요약 없음 → 5,000 tokens/요청
  요약 적용 → 1,900 tokens/요청 (62% 절감)
```

### 9.2 chatWithSummary 구현

```java
// PersistenceChatService.java - 요약 포함 버전
private List<Message> convertToMessages(List<ChatMessage> messages, ChatConversation conversation) {
    if (messages == null || messages.isEmpty()) return List.of();

    int start = Math.max(0, messages.size() - MAX_HISTORY_MESSAGES);

    if (start > 0) {
        // 오래된 메시지(0~start)를 AI로 요약
        List<ChatMessage> oldMessages = messages.subList(0, start);
        List<ChatMessage> recentMessages = messages.subList(start, messages.size());
        String summary = generateSummary(oldMessages);

        // 기존 ACTIVE 메시지를 INACTIVE로 비활성화
        messages.forEach(m -> m.setStatus(StatusType.INACTIVE));
        chatMessageRepository.saveAll(messages);

        // 요약본을 SUMMARY 타입으로 DB에 저장
        ChatMessage summaryMessage = saveSummaryMessage(conversation, summary);

        // [요약본 + 최근 메시지] 구조로 프롬프트 구성
        List<ChatMessage> result = new ArrayList<>();
        result.add(summaryMessage);
        result.addAll(recentMessages);

        return result.stream().map(this::mapToSpringAiMessage).toList();
    }

    return messages.stream().map(this::mapToSpringAiMessage).toList();
}
```

### 9.3 generateSummary 구현

```java
private String generateSummary(List<ChatMessage> messages) {
    // 대화 내용을 텍스트로 변환
    String conversationText = messages.stream()
        .map(m -> m.getType().name() + ": " + m.getMessage())
        .collect(Collectors.joining("\n"));

    String prompt = """
        다음 대화 내용을 핵심 정보 위주로 간결하게 요약해줘.
        요약은 향후 대화의 맥락으로 사용될 거야.

        대화 내용:
        %s
        """.formatted(conversationText);

    return chatClient.prompt()
        .user(prompt)
        .call()
        .content();
}
```

### 9.4 요약 전후 DB 상태 변화

```
요약 트리거 전 (ACTIVE):
  message_1 (USER,      ACTIVE)
  message_2 (ASSISTANT, ACTIVE)
  message_3 (USER,      ACTIVE)
  message_4 (ASSISTANT, ACTIVE)
  message_5 (USER,      ACTIVE)  ← MAX_HISTORY_MESSAGES = 5 초과
  message_6 (ASSISTANT, ACTIVE)

요약 트리거 후:
  message_1 (USER,      INACTIVE) ← 비활성화
  message_2 (ASSISTANT, INACTIVE) ← 비활성화
  message_3 (USER,      INACTIVE) ← 비활성화
  message_4 (ASSISTANT, INACTIVE) ← 비활성화
  message_5 (USER,      INACTIVE) ← 비활성화
  message_6 (ASSISTANT, INACTIVE) ← 비활성화
  message_7 (SUMMARY,   ACTIVE)   ← 새로 생성된 요약본
```

---

## 10. 감정 분석 API 구현

### 10.1 ChatEmotionResponse DTO

```java
@Getter
@Setter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ChatEmotionResponse {

    @JsonProperty("sentiment")
    String sentiment;    // positive / negative / neutral

    @JsonProperty("confidence")
    Double confidence;   // 0.00 ~ 1.00

    LocalDateTime detectedAt;  // 서버에서 직접 주입 (AI 응답 아님)
}
```

### 10.2 감정 분석 전용 ChatClient 빈

감정 분석은 반드시 정형화된 JSON만 반환해야 합니다. 이를 위해 **별도의 ChatClient 빈**을 만들어 시스템 프롬프트로 JSON 포맷을 강제합니다.

```java
// ChatConfig.java
@Bean
public ChatClient chatEmotionClient(ChatClient.Builder builder) {
    return builder.defaultSystem("""
        당신은 텍스트 감정 분석 전문가입니다.
        반드시 아래 JSON 형식으로만 응답하세요. 다른 텍스트는 절대 포함하지 마세요.

        {"sentiment": "positive 또는 negative 또는 neutral", "confidence": 0.00~1.00}

        규칙:
        - sentiment는 반드시 positive, negative, neutral 중 하나만 사용합니다.
        - confidence는 0.00에서 1.00 사이의 숫자입니다.
        - JSON 외의 텍스트(설명, 마크다운 코드블록 등)는 절대 포함하지 마세요.
        """).build();
}
```

### 10.3 서비스 구현

```java
// GeminiChatService.java
public ChatEmotionResponse sentiment(String text) {
    try {
        // .entity()로 JSON → 객체 자동 변환
        ChatEmotionResponse response = chatEmotionClient.prompt()
            .user(text)
            .call()
            .entity(ChatEmotionResponse.class);

        if (response == null) {
            throw new DomainException(DomainExceptionCode.AI_RESPONSE_PARSE_ERROR);
        }

        // detectedAt은 AI 응답이 아닌 서버 시간으로 주입
        response.setDetectedAt(LocalDateTime.now());
        return response;

    } catch (Exception e) {
        log.warn("감정 분석 응답 파싱 실패: {}", e.getMessage());
        throw new DomainException(DomainExceptionCode.AI_RESPONSE_PARSE_ERROR);
    }
}
```

### 10.4 API 테스트

```http
POST /api/chat/gemini/sentiment
Content-Type: application/json

{"message": "오늘 프로젝트가 성공적으로 끝나서 너무 기뻐요!"}
```

```json
{
  "data": {
    "sentiment": "positive",
    "confidence": 0.95,
    "detectedAt": "2026-03-24T16:26:13"
  }
}
```

---

## 11. Ollama 로컬 LLM 연동

### 11.1 클라우드 API vs 로컬 모델 비교

| 비교 항목 | 클라우드 API | 로컬 Ollama |
|-----------|-------------|-------------|
| **비용** | 토큰당 과금 (가변) | 무료 (초기 하드웨어만) |
| **데이터 보안** | 외부 서버 전송 | 로컬 저장 (보안 우수) |
| **인터넷** | 필수 | 불필요 (오프라인 가능) |
| **응답 속도** | ~300ms (네트워크 지연) | ~50~100ms (로컬 통신) |
| **모델 성능** | 최상 (GPT-4, Claude 등) | 중상 (파라미터 제한) |
| **하드웨어** | 저사양도 가능 | RAM 8GB 이상 권장 |

**로컬 모델 권장 시나리오:**
- 민감한 데이터 처리 (의료, 금융, 기밀 문서)
- 오프라인/폐쇄망 환경
- 고빈도 요청으로 API 비용 과다 발생 시
- 프로토타입 개발 단계에서 무제한 테스트

### 11.2 Docker로 Ollama 설치

```bash
# Ollama 컨테이너 실행
docker run -d \
  -v ollama:/root/.ollama \    # 모델 파일 볼륨 마운트 (영속성)
  -p 11434:11434 \              # 포트 포워딩
  --name ollama \
  ollama/ollama

# Qwen2.5 3b 모델 다운로드 및 실행
docker exec -it ollama ollama run qwen2.5:3b

# 서버 상태 확인
curl http://localhost:11434   # → "Ollama is running"
```

### 11.3 Spring AI Ollama 설정

```yaml
# application.yml
spring:
  ai:
    ollama:
      base-url: http://localhost:11434
      chat:
        options:
          model: qwen2.5:3b
          temperature: 0.7
          top-k: 40        # 확률 상위 40개 후보로 제한
          top-p: 0.9       # 누적 확률 90% 이내 단어 선택
          num-predict: 10000
          repeat-penalty: 1.1
```

**Top-K / Top-P 설명:**
- **Top-K**: 확률 상위 K개 토큰만 후보로 유지 → 터무니없는 답변 방지
- **Top-P**: 누적 확률이 P에 도달하는 토큰까지만 유지 (Nucleus Sampling) → 문맥에 따라 동적 조절

### 11.4 OllamaService 구현

```java
@Service
@RequiredArgsConstructor
public class OllamaService {

    private final ChatClient chatClient;

    // 기본 채팅
    public String chat(String message) {
        return chatClient.prompt()
            .user(message)
            .call()
            .content();
    }

    // 시스템 프롬프트 + 온도 조정
    public String chatWithOptions(String systemPrompt, String message, Double temperature) {
        return chatClient.prompt()
            .system(systemPrompt)
            .user(message)
            .options(OllamaOptions.builder()
                .temperature(temperature)
                .build())
            .call()
            .content();
    }
}
```

### 11.5 Qwen2.5 모델 선택 가이드

| 모델 태그 | RAM 요구량 | 속도 | 품질 | 추천 용도 |
|-----------|-----------|------|------|-----------|
| `qwen2.5:0.5b` | 2GB | 매우 빠름 | 낮음 | 단순 분류, 테스트 |
| `qwen2.5:1.5b` | 4GB | 빠름 | 보통 | 가벼운 챗봇 |
| **`qwen2.5:3b`** | **8GB** | **빠름** | **좋음** | **균형 (현재 프로젝트)** |
| `qwen2.5:7b` | 16GB | 중간 | 매우 좋음 | RAG, 복잡한 로직 |
| `qwen2.5:14b` | 32GB | 느림 | 최상 | 전문 지식 분석 |

### 11.6 Ollama 주요 관리 명령어

```bash
# 모델 관리
docker exec -it ollama ollama list          # 설치된 모델 목록
docker exec -it ollama ollama pull qwen2.5:7b   # 모델 다운로드
docker exec -it ollama ollama rm qwen2.5:3b    # 모델 삭제

# 서버 관리
docker exec -it ollama ollama ps            # 실행 중인 모델 확인

# 대화 모드
docker exec -it ollama ollama run qwen2.5:3b  # 대화형 CLI 모드
```

---

## 12. 구현된 API 전체 목록

### 12.1 기본 AI Chat (`/api/ai`)

| Method | Endpoint | 설명 |
|--------|----------|------|
| POST | `/api/ai/chat` | 기본 단발성 채팅 |
| GET | `/api/ai/marketing` | 마케팅 문구 생성 (Prompt Template) |
| GET | `/api/ai/translate` | 텍스트 번역 (System + Template) |
| GET | `/api/ai/analyze` | 상품 리뷰 분석 (Structured Output) |
| GET | `/api/ai/story` | 창의적 이야기 생성 (Temperature 0.9) |
| GET | `/api/ai/summary` | 텍스트 요약 (Temperature 0.1) |

### 12.2 Gemini 멀티턴 채팅 (`/api/chat/gemini`)

| Method | Endpoint | 설명 |
|--------|----------|------|
| POST | `/api/chat/gemini/simple` | 단발성 채팅 (히스토리 없음) |
| POST | `/api/chat/gemini/context` | 인메모리 히스토리 유지 채팅 |
| POST | `/api/chat/gemini/stream` | SSE 스트리밍 채팅 |
| POST | `/api/chat/gemini/persistent` | DB 영속성 채팅 (슬라이딩 윈도우) |
| POST | `/api/chat/gemini/persistent/summary` | DB 영속성 + 자동 요약 채팅 |
| POST | `/api/chat/gemini/sentiment` | 감정 분석 (Structured Output) |

### 12.3 Ollama 로컬 LLM (`/api/ai/ollama`)

| Method | Endpoint | 설명 |
|--------|----------|------|
| POST | `/api/ai/ollama/chat` | Ollama 기본 채팅 |
| POST | `/api/ai/ollama/chat/options` | 시스템 프롬프트 + 온도 조정 채팅 |

### 12.4 Request / Response 예시

**영속성 채팅 - 첫 번째 요청:**
```json
// Request
POST /api/chat/gemini/persistent
{"message": "Spring AI에 대해 설명해줘", "conversationId": null}

// Response
{
  "data": {
    "message": "Spring AI는 ...",
    "conversationId": "67cdbe2d-3b54-43ad-af5b-5a0008a56154",
    "timestamp": "2026-03-24 16:26:13",
    "tokenUsage": {
      "promptTokens": 39,
      "generationTokens": 996,
      "totalTokens": 1035
    }
  }
}
```

**영속성 채팅 - 맥락 이어가기:**
```json
// Request (이전 conversationId 전달)
POST /api/chat/gemini/persistent
{
  "message": "방금 설명한 내용을 한줄로 요약해줘",
  "conversationId": "67cdbe2d-3b54-43ad-af5b-5a0008a56154"
}

// Response (promptTokens가 크게 증가 → 히스토리 포함 증거)
{
  "data": {
    "tokenUsage": {
      "promptTokens": 1049,   ← 이전 대화 이력이 포함된 비용
      "generationTokens": 33,
      "totalTokens": 1082
    }
  }
}
```

---

## 13. 트러블슈팅 & 실무 팁

### 13.1 두 개의 ChatClient 빈 충돌 해결

동일 타입의 빈이 두 개 이상 있으면 스프링이 어느 것을 주입할지 알 수 없습니다.

```java
// ❌ 문제: 어느 ChatClient를 주입해야 할지 스프링이 모름
@Autowired
private ChatClient chatClient;  // chatClient? chatEmotionClient?

// ✅ 해결: @Qualifier 또는 빈 이름으로 명시
@Qualifier("chatClient")
private ChatClient chatClient;

@Qualifier("chatEmotionClient")
private ChatClient chatEmotionClient;

// 또는 생성자 주입 시 파라미터 이름으로 구분
public GeminiChatService(ChatClient chatClient, ChatClient chatEmotionClient) { ... }
```

### 13.2 Structured Output 파싱 실패 시

`.entity()` 사용 시 AI가 JSON 형식을 어기면 파싱 실패합니다.

```java
// ✅ 별도 에러 코드로 구분하여 처리
AI_RESPONSE_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "AI 응답 처리 중 오류가 발생했습니다."),
AI_RESPONSE_PARSE_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "AI 응답 형식이 올바르지 않습니다."),

// ✅ System Prompt에서 JSON 형식을 더 강하게 강제
"반드시 아래 JSON 형식으로만 응답하세요. 마크다운 코드블록 포함 금지."
```

### 13.3 Ollama 응답이 너무 느릴 때

```yaml
# application.yml에서 경량 모델로 교체
spring:
  ai:
    ollama:
      chat:
        options:
          model: qwen2.5:1.5b   # 3b → 1.5b로 교체
          num-predict: 2000      # 최대 출력 길이 축소
```

### 13.4 Ollama 연결 실패 (`Connection Refused`)

```bash
# 1. Docker 컨테이너 상태 확인
docker ps | grep ollama

# 2. 포트 개방 확인
curl http://localhost:11434  # "Ollama is running" 응답 확인

# 3. Spring Boot 에러 발생 시 application.yml base-url 확인
spring.ai.ollama.base-url: http://localhost:11434
```

### 13.5 대화 히스토리 요약 미작동 시

```java
// MAX_HISTORY_MESSAGES = 5 기준, 6개 이상 메시지가 ACTIVE로 쌓여야 요약 트리거
// DB에서 직접 확인:
SELECT type, status, message FROM chat_messages
WHERE conversation_id = '...'
ORDER BY created_at;
```

### 13.6 ChatMessage.type vs lesson의 role 필드명 차이

수업 자료에서는 `role`로 표기했지만 실제 구현에서는 `type`으로 구현했습니다.

```java
// 실제 Entity
ChatMessageType type;  // 필드명: type

// 실제 Repository 쿼리
findByConversation_IdAndStatus(UUID conversationId, StatusType status);
// type 기준 조회가 필요하다면 아래 추가 가능:
// List<ChatMessage> findByConversation_IdAndTypeIn(UUID id, List<ChatMessageType> types);
```

---

## 부록: 핵심 아키텍처 다이어그램

### 전체 AI 도메인 구조

```
Request
  │
  ├─ POST /api/ai/*          AiChatController
  │                               │
  │                          ChatService (ChatClient.Builder 직접 사용)
  │                               │
  ├─ POST /api/chat/gemini/* GeminiController
  │                               │
  │                    ┌──────────┴──────────────┐
  │                    │                         │
  │             GeminiChatService          PersistenceChatService
  │          (In-Memory, ConcurrentHashMap)  (DB, Flyway)
  │                    │                         │
  │             ChatClient (chatClient)    ChatClient (chatClient)
  │          ChatClient (chatEmotionClient)       │
  │                                    ChatConversationRepository
  │                                    ChatMessageRepository
  │
  └─ POST /api/ai/ollama/*   OllamaController
                                  │
                             OllamaService
                                  │
                             ChatClient (chatClient, Ollama)
```

### 컨텍스트 관리 전략

```
사용자 요청
    │
    ▼
[conversationId 있음?]
    │ 없음                 │ 있음
    ▼                      ▼
새 UUID 생성         DB에서 Conversation 조회
    │                      │
    └──────────┬────────────┘
               │
               ▼
        User 메시지 DB 저장
               │
               ▼
    [ACTIVE 메시지 조회]
               │
               ▼
    [messages.size() > MAX?]
    │ 아니오               │ 예 (요약 모드만)
    ▼                      ▼
  최근 N개 사용       오래된 메시지 → AI 요약
                      → SUMMARY 저장
                      → 기존 메시지 INACTIVE 처리
                      → [요약본 + 최근 N개] 사용
               │
               ▼
        AI 호출 (messages 전달)
               │
               ▼
     Assistant 응답 DB 저장 (토큰 포함)
               │
               ▼
        ContextChatResponse 반환
```

---

## 14. 멀티모달 (Multimodal)

### 14.1 멀티모달이란?

멀티모달(Multimodal)은 텍스트, 이미지, 오디오, 비디오 등 **서로 다른 형태의 데이터를 동시에 입력받아** 관계를 이해하고 추론하는 AI 기능입니다.

- **전통적인 AI (Single-modal):** 텍스트 입력 → 텍스트 출력
- **멀티모달 (Native Multimodal):** 텍스트 + 이미지 + 오디오 + 비디오 + 코드 등 복합 입력 → 다양한 결과 도출

**Gemini 멀티모달 주요 기능:**
- ✅ **고성능 이미지 분석:** 복잡한 사진 속 상황을 맥락적으로 설명
- ✅ **Native OCR:** 수식, 손글씨, 표 구조까지 완벽하게 재구성
- ✅ **시각적 추론:** 차트·그래프의 수치 정보를 추출하여 계산·예측
- ✅ **오디오/비디오 직접 이해:** 별도 STT 변환 없이 음성·영상 파일 자체를 분석
- ✅ **공간 지능 (Spatial Understanding):** 이미지 내 물체의 위치(Bounding Box)를 좌표로 인식

### 14.2 지원 사양 및 제한사항

- **지원 파일 형식:** 이미지(PNG, JPEG, WEBP, HEIC), 비디오(MP4, MOV, AVI), 오디오(MP3, WAV, AAC), 문서(PDF)
- **최대 입력 용량:** API 기준 파일당 최대 **20MB**

| 구분 | 무료 계정 | 유료 계정 (Pro) |
|------|-----------|----------------|
| 사용 모델 | Gemini Flash | Gemini Pro |
| 파일 업로드 | 최대 10개 | 더 많은 개수·대용량 |
| 비디오 분석 | 약 5분 | 수 시간 |
| 오디오 분석 | 약 10분 | 매우 긴 파일 |
| 컨텍스트 창 | ~32,000 토큰 | 최대 **200만 토큰** |

---

## 15. Spring AI 멀티모달 구현

### 15.1 DTO 정의

```java
// ImageAnalysisRequest.java
@Getter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ImageAnalysisRequest {

    String message;

    MultipartFile image;
}
```

```java
// ImageAnalysisResponse.java
@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ImageAnalysisResponse {

    String analysis;

    String imageType;

    Long imageSize;

    TokenUsage tokenUsage;

    @Getter
    @Builder
    @FieldDefaults(level = AccessLevel.PRIVATE)
    public static class TokenUsage {

        Integer promptTokens;

        Integer generationTokens;

        Integer totalTokens;
    }
}
```

### 15.2 VisionChatService 구현

**핵심 포인트:**
- **Media 객체 생성:** 이미지의 MIME 타입과 바이트 데이터를 `Media` 클래스로 결합
- **UserMessage 구성:** 텍스트 프롬프트 + `Media` 객체를 함께 `u.media()`로 전달

```java
@Slf4j
@Service
@RequiredArgsConstructor
public class VisionChatService {

    private final ChatClient chatClient;

    @Transactional
    public ImageAnalysisResponse analyzeImage(String message, MultipartFile image)
            throws IOException {

        String contentType = image.getContentType();
        if (contentType == null) {
            contentType = "image/jpeg";
        }

        try {
            String finalContentType = contentType;
            var response = chatClient.prompt()
                .user(u -> u
                    .text(message)
                    .media(MimeTypeUtils.parseMimeType(finalContentType), image.getResource())
                )
                .call()
                .chatResponse();

            String analysis = response.getResult().getOutput().getText();
            Usage usage = response.getMetadata().getUsage();

            ImageAnalysisResponse.TokenUsage tokenUsage = null;
            if (usage != null) {
                tokenUsage = ImageAnalysisResponse.TokenUsage.builder()
                    .promptTokens(usage.getPromptTokens())
                    .generationTokens(usage.getGenerationTokens())
                    .totalTokens(usage.getTotalTokens())
                    .build();
            }

            return ImageAnalysisResponse.builder()
                .analysis(analysis)
                .imageType(contentType)
                .imageSize(image.getSize())
                .tokenUsage(tokenUsage)
                .build();

        } catch (Exception e) {
            log.error("Gemini 이미지 분석 처리 중 오류 발생: {}", e.getMessage());
            throw new DomainException(DomainExceptionCode.AI_RESPONSE_ERROR);
        }
    }

    // OCR: 이미지 내 텍스트 추출 전용
    @Transactional
    public ImageAnalysisResponse extractText(MultipartFile imageFile) throws IOException {
        String prompt = "이미지에 있는 모든 텍스트를 정확하게 추출해주세요. 텍스트만 출력하세요.";
        return analyzeImage(prompt, imageFile);
    }
}
```

### 15.3 Controller 구현

이미지 전송을 위해 `MULTIPART_FORM_DATA_VALUE` 타입을 소비(consumes)하도록 설정합니다.

```java
@PostMapping(value = "/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
public ApiResponse<ImageAnalysisResponse> analyzeImage(
        @RequestParam String message,
        @RequestParam MultipartFile image) throws IOException {
    return ApiResponse.ok(visionChatService.analyzeImage(message, image));
}
```

### 15.4 Swagger 테스트

```bash
curl -X 'POST' \
  'http://localhost:8080/api/chat/gemini/analyze?message=이미지에 있는 모든 텍스트를 추출해주세요.' \
  -H 'Content-Type: multipart/form-data' \
  -F 'image=@screenshot.png;type=image/png'
```

```json
{
  "data": {
    "analysis": "3일차. Advisor와 FunctionCall...",
    "imageType": "image/png",
    "imageSize": 53188,
    "tokenUsage": {
      "promptTokens": 310,
      "generationTokens": 140,
      "totalTokens": 450
    }
  }
}
```

### 15.5 활용 예시: 구조화된 데이터 추출

이미지 분석 결과를 AI가 곧바로 사용 가능한 구조화된 데이터로 변환하는 패턴입니다.

**① 영수증 정보 추출 (Structured Output)**

```java
public ReceiptData extractReceipt(MultipartFile receiptImage) {
    String prompt = """
        영수증 이미지에서 다음 정보를 추출하여 JSON 형식으로만 응답하세요.
        다른 설명 없이 오직 JSON 데이터만 출력하세요.

        {
          "storeName": "가게명",
          "date": "결제 날짜 (YYYY-MM-DD)",
          "totalAmount": 결제금액(숫자),
          "items": [{"name": "상품명", "price": 가격(숫자)}]
        }
        """;
    // AI에게 JSON 형식 강제 → ObjectMapper로 ReceiptData 파싱
    // 활용: 비용 정산 시스템, 가계부 앱, 세무 처리 자동화
}
```

**② 명함 정보 추출 (Entity Extraction)**

```java
public BusinessCard extractBusinessCard(MultipartFile cardImage) {
    String prompt = """
        명함 이미지에서 연락처 정보를 추출해주세요.
        정보가 식별되지 않는 항목은 null로 표시하세요.
        형식: 이름 / 회사명 / 직책 / 전화번호 / 이메일 / 주소
        """;
    // AI가 스스로 "010-..."은 전화번호, "@..."은 이메일로 분류
    // 활용: CRM 입력 자동화, 인맥 관리 서비스
}
```

**③ 제품 결함 검사 (Visual Quality Inspection)**

```java
public DefectReport inspectProduct(MultipartFile productImage) {
    String prompt = """
        제조 공정의 품질 검사관 역할을 수행하세요.
        이미지를 정밀 분석하여 다음 항목에 대한 보고서를 작성하세요:
        1. 육안으로 보이는 결함 유무 및 위치
        2. 표면 손상(긁힘, 찌그러짐) 상세 설명
        3. 색상 일관성 및 이상 여부
        4. 전체 품질 점수 (1: 폐기, 10: 완벽)
        """;
    // 활용: 제조 공정 자동 검수, 중고 거래 물품 상태 확인
}
```

| 활용 사례 | 핵심 AI 능력 | 활용 분야 |
|-----------|------------|-----------|
| 영수증 추출 | Structured Output (JSON 강제) | 비용 정산, 세무 자동화 |
| 명함 추출 | Named Entity Recognition | CRM 입력, 인맥 관리 |
| 결함 검사 | Visual Reasoning (시각적 추론) | 제조 품질 검수, 중고 거래 |