# 06. IoC, DI, CRUD, RESTful API설계

---

## 들어가기 전에: Spring 생태계 이해하기 🌱

Spring은 단일 기술이 아니라, 여러 프레임워크와 모듈로 구성된 하나의 생태계입니다.

| 기술 | 설명 |
| --- | --- |
| **Spring Framework** | 자바 엔터프라이즈 애플리케이션 개발을 위한 핵심 오픈소스 프레임워크. IoC, DI, AOP 등 핵심 기능을 제공합니다. |
| **Spring Boot** | Spring Framework를 더 쉽게 사용할 수 있도록 자동 설정(Auto Configuration), 내장 서버(Tomcat), 의존성 관리를 제공하는 도구입니다. 별도의 복잡한 XML 설정 없이 빠르게 Spring 애플리케이션을 시작할 수 있습니다. |
| **Spring MVC** | HTTP 요청을 처리하는 동기(Synchronous) 방식의 웹 프레임워크입니다. 서블릿(Servlet) 기반으로 동작하며, 우리가 일반적으로 사용하는 REST API 개발에 사용됩니다. |
| **Spring WebFlux** | 비동기(Asynchronous), 논블로킹(Non-blocking) 방식의 반응형(Reactive) 웹 프레임워크입니다. 대규모 동시 요청 처리에 유리합니다. |

### 왜 DI와 IoC가 탄생했는가?

자바 언어에서는 클래스를 **인스턴스화**하여 객체로 사용합니다. 전통적인 방식(`new`)으로 객체를 생성하면 다음과 같은 문제가 발생합니다.

- `new`로 생성된 객체는 힙(Heap) 메모리를 점유하며, 사용이 끝나면 가비지 컬렉터(GC)가 수거합니다.
- 요청마다 객체를 새로 생성하고 소멸시키는 과정은 **메모리 낭비와 성능 저하**를 야기합니다.
- 이를 해결하기 위해 **싱글톤(Singleton)** 패턴이 등장했고, Spring은 이를 더 체계적으로 관리하기 위해 **IoC 컨테이너**를 도입했습니다.

> Spring 컨테이너는 서버 부팅 시점에 Bean 객체를 미리 생성(인스턴스화)하여 관리합니다. 개발자는 필요할 때 컨테이너에서 꺼내 쓰기만 하면 됩니다. 이것이 **인스턴스 풀링(Instance Pooling)**의 개념과도 연결됩니다.

---

## 1. IoC, DI, 그리고 Spring Bean: Spring의 핵심 원리 이해하기 ⚙️

과거의 Java 애플리케이션, 특히 대규모 시스템에서는 **'강한 결합(Tight Coupling)'** 이라는 큰 문제점이 있었습니다.

- **강한 결합이란?**
한 클래스가 다른 클래스를 사용할 때, 코드 내에서 직접 `new` 키워드를 사용해 객체를 생성하는 것을 의미합니다.

    ```java
    // 강한 결합의 예시
    public class UserController {
        // UserService가 UserRepository의 존재를 직접 알고, 직접 생성함
        private final UserService userService = new UserServiceImpl();

        public void save() {
            userService.save();
        }
    }
    ```

- **문제점**: 위 코드에서 만약 `UserServiceImpl`를 `NewUserServiceImpl`로 변경해야 한다면, `UserController` 클래스의 코드를 직접 수정해야 합니다. 이처럼 하나의 변경이 다른 코드의 변경을 유발하는 구조는 **유지보수가 어렵고, 테스트가 힘들며, 유연성이 떨어지는** 심각한 단점을 가집니다.

### 해결책의 등장: Spring IoC 컨테이너와 IoC

이러한 '강한 결합' 문제를 해결하기 위해 Spring은 **IoC 컨테이너**라는 핵심적인 엔진을 제공합니다.

- **Spring IoC 컨테이너란?**
    - 애플리케이션을 구성하는 **객체(Bean)들의 생성, 관리, 연결을 총괄하는 책임자**입니다. '객체 공장(Object Factory)'이라고도 불립니다.
    - **역할**:
        1. **객체 생성 및 관리**: 설정 정보(e.g., `@Component` 어노테이션)를 읽어 객체(Bean)를 만들고, 소멸까지의 생명주기를 관리합니다.
        2. **의존성 연결**: 객체들이 서로 필요로 하는 관계(의존성)를 파악하고, 알맞게 연결(주입)해줍니다.

- **IoC (Inversion of Control) - "제어의 역전"**
    - IoC는 Spring 컨테이너가 동작하는 **핵심 원리(Philosophy)**입니다.
    - 과거에는 개발자가 직접 객체를 생성하고 제어했지만, 이제는 그 '제어권'을 Spring 컨테이너에게 **역전(Inversion)**시켰다는 의미입니다. 개발자는 더 이상 객체 생성에 관여하지 않고, 컨테이너가 만들어준 객체를 가져다 사용하기만 하면 됩니다.
    - 예를 들면, 내가 직접 레스토랑의 주방장이 되어 재료를 사고(객체 생성), 요리(로직 실행)까지 다 하는 것이 아니라, 총괄 셰프(Spring 컨테이너)에게 "파스타 하나 만들어줘"라고 주문만 하면, 총괄 셰프가 알아서 재료를 준비하고 요리해서 나에게 가져다주는 것과 같습니다.

### Spring Bean - "컨테이너가 관리하는 객체의 단위"

- **Spring IoC 컨테이너가 직접 생성하고, 의존관계를 설정해주며, 생명주기까지 관리하는 객체**를 'Spring Bean' 또는 간단히 'Bean'이라고 부릅니다.
- **생성 방법**: 클래스에 `@Component`, `@Service`, `@Repository`, `@Controller` 등의 어노테이션을 붙여주면, Spring이 애플리케이션 시작 시 해당 클래스를 스캔하여 IoC 컨테이너에 Bean으로 등록(생성)합니다. `@Component`가 가장 기본적인 어노테이션이며, 나머지는 특정 목적을 가진 특화된 형태입니다.

| 어노테이션 | 계층 | 설명 |
| --- | --- | --- |
| `@Component` | 범용 | Bean 등록의 가장 기본 어노테이션 |
| `@Controller` | Presentation | HTTP 요청을 처리하는 컨트롤러 |
| `@Service` | Business | 비즈니스 로직을 처리하는 서비스 |
| `@Repository` | Data Access | DB 접근을 담당하는 레포지토리 |

### DI (Dependency Injection) - "IoC를 구현하는 기술"

DI는 IoC라는 철학을 실제로 **구현하는 핵심 기술**입니다. 클래스가 필요로 하는 의존 객체(Dependency)를 Spring 컨테이너가 **자동으로 찾아서 연결(주입, Injection)**해주는 행위를 말합니다.

- **느슨한 결합(Loose Coupling)의 실현**: DI를 통해, 클래스는 더 이상 구체적인 구현 클래스(`UserServiceImpl`)에 의존하지 않고, **추상적인 인터페이스(`UserService`)에만 의존**하게 됩니다.

    ```java
    // DI를 통해 느슨한 결합이 구현된 예시
    public class UserController {

        // '어떤' Service인지는 모르지만, UserService 타입의 Bean이 필요하다고 선언만 함
        private final UserService userService;

        // 생성자를 통해 Spring 컨테이너가 알아서 적절한 Bean을 '주입'해준다.
        public UserController(UserService userService) {
            this.userService = userService;
        }
    }

    // 스프링 컨테이너 빈 등록
    @Configuration
    public class BeanConfig {

        @Bean
        public UserService userService() {
            return new UserServiceImpl();
        }
    }
    ```

    이제 `UserServiceImpl`를 `NewUserServiceImpl`로 바꾸고 싶어도, `UserController`의 코드는 단 한 줄도 수정할 필요가 없어집니다. 이것이 바로 IoC와 DI가 제공하는 **느슨한 결합**의 강력함입니다.

---

## 2. 의존성 주입(DI)의 3가지 방식 🗄️

Spring에서 의존성을 주입하는 대표적인 세 가지 방법입니다.

### 생성자 주입 (Constructor Injection)

생성자를 통해 의존성을 주입받는 방식입니다. Spring 4.3 이후로는 생성자가 단 하나일 경우 `@Autowired`를 생략할 수 있습니다.

```java
@Service
public class ProductService {
    private final ProductRepository productRepository;

    // 생성자가 호출되는 시점에 의존성이 주입된다.
    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }
}

@Service
@RequiredArgsConstructor // Lombok이 final 필드를 대상으로 생성자를 자동 생성해줌
public class ProductService {
    private final ProductRepository productRepository;
}
```

- **장점**:
    - **불변성(Immutability)**: `final` 키워드를 사용하여 의존성을 변경 불가능하게 만들 수 있습니다.
    - **의존성 명확성**: 생성자 시그니처에 필요한 의존성이 명확히 드러나, 객체가 생성될 때 모든 의존성이 주입됨을 보장합니다.
    - **순환 참조 방지**: 순환 참조 발생 시 애플리케이션 시작 시점에 오류를 발생시켜 문제를 조기에 발견할 수 있습니다.
    - **테스트 용이성**: 순수 Java 코드로 테스트할 때 의존성을 주입하기 매우 편리합니다.

### 수정자 주입 (Setter Injection)

`setter` 메서드를 통해 의존성을 주입받는 방식입니다. **생성자 주입과의 차이점은 주입 시점**입니다. 생성자 주입은 객체 생성 시점에 주입되지만, 수정자 주입은 객체 생성 후 별도의 setter 호출 시점에 주입됩니다.

```java
@Service
public class ProductService {
    private ProductRepository productRepository;

    @Autowired // setter 메서드에 @Autowired를 붙인다.
    public void setProductRepository(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }
}
```

- **장점**: 의존성을 선택적으로, 또는 런타임에 변경해야 할 때 유연하게 사용할 수 있습니다.
- **단점**: 객체가 생성된 이후에도 외부에서 의존성을 변경할 수 있어 객체의 일관성이 깨질 수 있고, `final` 선언이 불가능합니다.

### 필드 주입 (Field Injection)

필드에 직접 `@Autowired`를 붙여 의존성을 주입받는 방식입니다.

```java
@Service
public class ProductService {
    @Autowired // 필드에 직접 주입한다.
    private ProductRepository productRepository;
}
```

- **장점**: 코드가 가장 간결합니다.
- **단점**:
    - **테스트의 어려움**: 순수 Java 코드로 단위 테스트를 할 때 의존성을 주입할 방법이 마땅치 않아 테스트 작성이 매우 어렵습니다.
    - **의존성 숨김**: 의존 관계가 외부로 드러나지 않아, 해당 클래스가 어떤 의존성을 가졌는지 파악하기 어렵습니다.
    - **최근에는 거의 사용하지 않으며, 테스트 코드나 일부 특수한 경우를 제외하고는 지양하는 방식입니다.**

### 요약 및 최종 권장

| 주입 방식 | **추천 여부** | **불변성** | **테스트 용이성** | **순환 참조** | **코드 간결성** |
| --- | --- | --- | --- | --- | --- |
| **생성자 주입** | **강력 추천** ✅ | 보장 (final) | 매우 높음 | 감지 가능 | 보통 |
| **수정자 주입** | 선택적 사용 | 보장 안됨 | 보통 | 감지 어려움 | 김 |
| **필드 주입** | **비추천** ⚠️ | 보장 안됨 | 매우 낮음 | 감지 어려움 | 매우 높음 |

**결론적으로, 불변성을 보장하고 테스트에 용이하며 의존관계를 명확하게 만들어주는 `생성자 주입` 방식을 항상 기본으로 사용하는 것이 가장 좋습니다.** Lombok의 `@RequiredArgsConstructor`를 함께 사용하면 코드를 더 간결하게 만들 수 있습니다.

---

## 3. Spring MVC로 CRUD API 만들기 🏊

Spring MVC의 핵심 구성 요소인 **Controller, Service, Repository**의 역할을 이해하고, 이를 바탕으로 데이터의 생성(Create), 조회(Read), 수정(Update), 삭제(Delete) 기능을 수행하는 기본적인 **CRUD API**를 직접 만들어 봅니다.

### 계층형 아키텍처 (Layered Architecture)

Spring 애플리케이션은 각자의 역할과 책임이 명확히 구분된 여러 계층으로 구성됩니다.

`Client ↔ Controller ↔ Service ↔ Repository ↔ DB`

- **Controller**: 클라이언트의 HTTP 요청을 가장 먼저 받는 '**진입점**'입니다. 요청을 분석하여 적절한 서비스 계층의 메서드를 호출하고, 그 결과를 클라이언트에게 응답하는 역할을 합니다.
- **Service**: 애플리케이션의 핵심 '**비즈니스 로직**'을 처리합니다. 데이터 가공, 트랜잭션 관리 등 실제 업무 규칙이 구현되는 곳입니다.
- **Repository**: 데이터베이스와 직접 통신하는 '**데이터 접근 계층**'입니다. JPA의 `JpaRepository`를 상속받아 데이터의 저장, 조회, 수정, 삭제를 담당합니다.

### CRUD API 구현하기

상품(`Product`) 데이터를 관리하는 API를 직접 만들어보겠습니다.

**1. Controller 기본 구조**

`@RestController`는 이 클래스가 REST API를 위한 컨트롤러임을 나타냅니다. `@RequestMapping`은 이 컨트롤러의 모든 메서드에 대한 공통적인 상위 경로를 지정합니다.

```java
@RestController
@RequiredArgsConstructor // 생성자 주입을 위한 Lombok 어노테이션
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService; // Service 계층의 의존성을 주입받음

    // 여기에 각 CRUD 메서드가 추가됩니다.
}
```

**2. 생성 (Create) - `POST`**

새로운 리소스를 생성할 때는 `POST` 메서드를 사용합니다. 클라이언트가 보낸 JSON 데이터는 `@RequestBody`를 통해 자바 객체로 변환됩니다.

```java
@PostMapping
@ResponseStatus(HttpStatus.CREATED)
public ProductResponse create(@RequestBody ProductRequest request) {
    return productService.create(request);
}
```

**3. 조회 (Read) - `GET`**

- **전체 목록 조회**: `/api/products` 경로로 `GET` 요청이 오면 모든 상품 목록을 반환합니다.

    ```java
    @GetMapping
    public List<ProductResponse> getAllProducts() {
        return productService.getAllProducts();
    }
    ```

- **단일 항목 조회**: `/api/products/{id}`처럼 경로에 포함된 값을 받아 특정 상품 하나를 조회합니다. 이때 `@PathVariable`을 사용합니다.

    ```java
    @GetMapping("/{id}")
    public ProductResponse getProductById(@PathVariable Long id) {
        return productService.getProductById(id);
    }
    ```

**4. 수정 (Update) - `PUT`**

기존 리소스를 수정할 때는 `PUT` 메서드를 사용합니다. 어떤 상품을 수정할지(`@PathVariable`)와 어떤 내용으로 수정할지(`@RequestBody`) 두 가지 정보가 모두 필요합니다.

```java
@PutMapping("/{id}")
public ProductResponse update(@PathVariable Long id, @RequestBody ProductRequest request) {
    return productService.update(id, request);
}
```

**5. 삭제 (Delete) - `DELETE`**

리소스를 삭제할 때는 `DELETE` 메서드와 `@PathVariable`을 사용합니다.

```java
@DeleteMapping("/{id}")
@ResponseStatus(HttpStatus.NO_CONTENT)
public void delete(@PathVariable Long id) {
    productService.deleteById(id);
}
```

이처럼 각 HTTP 메서드에 맞는 Spring 어노테이션을 활용하면, 매우 직관적이고 간단하게 기본적인 CRUD API의 뼈대를 완성할 수 있습니다. 다음 단계에서는 이 기본 구조를 바탕으로 '**어떻게 하면 더 잘 설계할 수 있는지**'에 대해 배우게 됩니다.

---

## 4. RESTful API 설계: 원칙과 Best Practice 📝

### REST의 등장 배경: 복잡한 웹 서비스의 시대

REST가 등장하기 전, 웹 서비스들은 주로 **RPC(Remote Procedure Call)** 스타일이나 **SOAP(Simple Object Access Protocol)** 같은 방식으로 통신했습니다.

- **RPC 스타일**: `/getUser`, `/deleteProduct`처럼 URI에 행위(동사)가 포함된 방식입니다. 이는 서버의 특정 함수를 그대로 호출하는 것과 같아, 클라이언트와 서버가 서로의 내부 구현에 강하게 결합(Tight Coupling)되는 문제가 있었습니다.
- **SOAP 프로토콜**: XML을 기반으로 한 매우 복잡하고 무거운 프로토콜이었습니다. 규칙이 엄격하고, 메시지 구조가 방대하여 배우기 어렵고 오버헤드가 컸습니다.

이러한 복잡성을 해결하고, **HTTP라는 웹의 기본 프로토콜을 가장 잘 활용**하자는 아이디어에서 출발한 것이 바로 **REST(REpresentational State Transfer)**입니다. REST는 특정 기술이나 프로토콜이 아닌, 웹을 잘 설계하기 위한 일종의 '**아키텍처 스타일(원칙들의 집합)**'입니다.

### RESTful API의 핵심 원칙

REST 원칙을 잘 따르는 API를 '**RESTful API**'라고 부릅니다.

#### 자원(Resource)과 URI

- **핵심**: URI는 '자원(Resource)', 즉 정보의 대상을 **명사**로 표현해야 합니다.
- 자원은 DB의 데이터뿐만 아니라, 이미지, 문서 등 모든 것이 될 수 있습니다.
- **URI 설계 예시**:
    - `GET /users` (모든 사용자)
    - `GET /users/123` (ID가 123인 사용자)
    - `GET /users/123/purchases` (123번 사용자의 모든 구매 내역)

#### 행위(Verb)와 HTTP 메서드

- **핵심**: 자원에 대한 행위(CRUD)는 **HTTP 메서드**(`GET`, `POST`, `PUT`, `PATCH`, `DELETE`)로 표현합니다.

| HTTP 메서드 | 주요 역할 | 멱등성(Idempotent) | 안전성(Safe) |
| --- | --- | --- | --- |
| **GET** | 자원 **조회** | O | O |
| **POST** | 자원 **생성** | X | X |
| **PUT** | 자원 **전체 교체(수정)** | O | X |
| **PATCH** | 자원 **부분 수정** | X | X |
| **DELETE** | 자원 **삭제** | O | X |

> **멱등성(Idempotent)**: 여러 번 수행해도 결과가 같은 성질. DELETE는 이미 삭제된 것을 또 삭제해도 '삭제된 상태'는 변하지 않으므로 멱등합니다.
>
> **안전성(Safe)**: 연산을 수행해도 서버의 상태가 변하지 않는 성질. GET이 유일합니다.

#### 무상태성 (Stateless)

- 서버는 클라이언트의 이전 상태를 저장하거나 기억하지 않습니다. 모든 요청은 그 자체로 완결되어야 합니다.
- 서버가 클라이언트의 세션 상태를 관리할 필요가 없으므로, 어떤 서버 인스턴스가 요청을 처리하든 상관없어집니다. 이는 **시스템의 확장성(Scalability)을 확보**하는 데 매우 중요합니다.

### 엔드포인트 설계 Best Practice

- **URI는 소문자를 사용하고, 단어 사이는 하이픈(`-`)으로 구분합니다.**
    - (Good) `/purchase-items` / (Bad) `/purchase_items`, `/purchaseItems`
- **컬렉션(목록)은 복수형 명사를 사용합니다.**
    - (Good) `/users`, `/products` / (Bad) `/user`, `/product`
- **필터링, 정렬, 페이징은 Query Parameter를 활용합니다.**
    - `GET /products?category=electronics&page=2&size=10&sort=price,desc`
- **행동(Action)을 표현해야 할 때**: CRUD로 표현하기 어려운 '동작'(예: 환불, 승인)은 예외적으로 동사를 사용하되, **자원의 하위 리소스**처럼 표현하는 것이 좋습니다.
    - `POST /purchases/123/refund` (123번 구매에 대한 환불을 요청)
    - `POST /users/456/approve` (456번 사용자를 승인)

---

## 5. RESTful API 설계하기 🔧

앞서 우리는 Spring MVC를 통해 기본적인 CRUD API를 만들어보았습니다. 이제 이 API를 더 'API답게', 즉 **RESTful 원칙**에 따라 설계하여 명확하고, 일관성 있으며, 확장하기 쉬운 구조로 개선하는 방법을 알아봅니다.

### URI는 '자원(Resource)'을, 행위는 'HTTP 메서드'로 표현하라

가장 중요한 원칙입니다. API의 URI 주소는 **'행위(Action)'가 아닌 '자원(Resource)'의 이름**을 나타내야 합니다. 자원에 대한 '행위'는 `GET`, `POST`, `PUT`, `DELETE` 같은 HTTP 메서드로 표현합니다.

- **잘못된 예 (X)**: URI에 행위가 포함됨
    - `/getProducts`
    - `/createProduct`
    - `/deleteProductById/1`
- **올바른 예 (O)**: URI는 자원을, HTTP 메서드는 행위를 표현
    - `GET /api/products` : 모든 상품을 조회
    - `GET /api/products/1` : 1번 상품을 조회
    - `POST /api/products` : 새로운 상품을 생성
    - `PUT /api/products/1` : 1번 상품을 수정
    - `DELETE /api/products/1` : 1번 상품을 삭제

### 응답은 'HTTP 상태 코드'로 말하라

클라이언트에게 작업의 성공 여부나 결과의 상태를 명확하게 전달하기 위해 HTTP 상태 코드를 적극적으로 활용해야 합니다. 모든 응답을 `200 OK`로만 처리하는 것은 좋은 방법이 아닙니다.

| 상태 코드 | 의미 | 주요 사용 시점 |
| --- | --- | --- |
| **200 OK** | 요청 성공 | `GET`, `PUT` 성공 응답 |
| **201 Created** | 리소스 생성 성공 | `POST` 성공 응답 |
| **204 No Content** | 성공했지만 반환할 데이터 없음 | `DELETE` 성공 응답 |
| **400 Bad Request** | 클라이언트 요청 오류 | 유효성 검증 실패 |
| **404 Not Found** | 리소스 없음 | 존재하지 않는 데이터 요청 |
| **500 Internal Server Error** | 서버 내부 오류 | 예상치 못한 서버 에러 |

- **`201 Created`**: `POST` 응답 시, 응답 헤더의 `Location`에 생성된 리소스의 URI를 포함해주는 것이 좋습니다.
- **`204 No Content`**: `DELETE` 성공 시, 응답 본문 없이 상태 코드만 반환합니다.

### RESTful API 설계 시 주의점

**1. 명확하고 일관된 URI 설계**

- URI는 자원의 구조를 명확히 나타내야 합니다.
    - `/products` (제품 목록)
    - `/products/{id}/reviews` (특정 제품의 리뷰 목록)
- 자원 간 계층 관계를 URI 경로로 표현합니다.
    - `/users/{userId}/purchases/{purchaseId}` (특정 유저의 특정 구매 내역)

**2. 필터링, 정렬, 페이징**

특정 조건에 맞는 데이터를 조회할 때는 **Query Parameter**를 활용하는 것이 표준적인 방법입니다.

- `GET /products?category=electronics&page=2&size=10&sort=price,desc`
    - **필터링**: `category=electronics`
    - **페이징**: `page=2&size=10`
    - **정렬**: `sort=price,desc` (가격을 기준으로 내림차순 정렬)

**3. 행동(Action) 표현하기**

REST 원칙상 URI에 동사를 포함하지 않는 것이 좋지만, CRUD로 표현하기 어려운 '동작'(예: 환불, 승인)을 표현해야 할 때가 있습니다. 이때는 해당 **행동을 자원의 하위 리소스(sub-resource)로 취급**하여 `POST` 메서드로 처리하는 것이 좋은 방법입니다.

- `POST /purchases/{purchaseId}/refund`: 특정 구매에 대한 '환불'이라는 리소스를 **생성(요청)**
- `POST /users/{userId}/approve`: 특정 사용자에 대한 '승인' 상태를 **생성**

---
