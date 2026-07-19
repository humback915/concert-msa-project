# 10. QueryDSL, 동적쿼리, 페이징, 프로젝션

---

## 1. QueryDSL: 문자열이 아닌 코드로 쿼리 작성하기 🧑‍💻

### 왜 QueryDSL이 필요한가? (기존 방식의 문제점)

JPA의 `JPQL`은 매우 강력하지만, 몇 가지 본질적인 한계를 가지고 있습니다.

- **문제점 1: 타입 불안정성 (Not Type-Safe)**
  JPQL은 결국 **문자열(String)**입니다. 따라서 컴파일 시점에는 쿼리의 문법적 오류나 오타를 전혀 잡을 수 없고, 애플리케이션을 실행하고 해당 쿼리가 호출된 후에야 런타임 에러를 마주하게 됩니다.

  ```java
  // "username"을 "usrname"으로 오타를 내도 컴파일은 성공한다.
  @Query("SELECT u FROM User u WHERE u.usrname = :name")
  List<User> findByName(String name);
  ```

- **문제점 2: 동적 쿼리의 고통**
  검색 조건이 다양해지는 '동적 쿼리'를 작성할 때, JPQL 문자열을 조건에 따라 `if`문으로 조합하는 방식은 코드를 매우 복잡하고 지저분하게 만듭니다.

  ```java
  // 이름과 가격으로 동적 검색 (가독성이 떨어지고 실수하기 쉬움)
  String jpql = "SELECT p FROM Product p WHERE";
  if (name != null) {
      jpql += " p.name = :name";
  }
  if (price != null) {
      jpql += " AND p.price > :price";
  }
  ```

---

### QueryDSL이란 무엇이며, 어떻게 문제를 해결하는가?

- **QueryDSL이란?**
  문자열이 아닌 **Java 코드를 통해 타입 안전(Type-Safe)한 쿼리를 작성**할 수 있도록 도와주는 프레임워크입니다. JPQL을 코드로 조립하는 '빌더(Builder)' 역할을 합니다.

- **해결책의 핵심: Q클래스**
  QueryDSL의 마법은 **Q클래스**에서 시작됩니다.
  1. **자동 생성**: `@Entity` 어노테이션으로 정의한 엔티티 클래스들(`User`, `Product` 등)을 기반으로,
  2. **컴파일 시점**에 QueryDSL이 해당 엔티티의 **메타데이터를 담은 Q클래스**(`QUser`, `QProduct` 등)를 자동으로 생성합니다.
  3. **타입 안전성 확보**: 이 Q클래스는 엔티티의 각 필드를 타입 안전한 객체로 가지고 있어, `"username"` 같은 문자열 대신 `QUser.user.username`과 같은 코드를 사용하여 쿼리를 작성합니다. 만약 `usrname`으로 오타를 내면, Java 컴파일러가 즉시 오류를 알려줍니다.

- **QueryDSL의 장점 요약**

  | 장점 | 설명 |
  |---|---|
  | **타입 안전성** | 컴파일 시점에 쿼리의 문법적 오류나 오타를 모두 잡을 수 있습니다 |
  | **직관적인 동적 쿼리** | 메서드 체이닝 방식으로 쿼리를 조립하므로 코드가 깔끔합니다 |
  | **IDE 지원** | 자동 완성(Auto-completion) 기능을 100% 활용할 수 있습니다 |

---

### QueryDSL 기본 설정 (`build.gradle`)

**1단계: 의존성 추가**

```groovy
// build.gradle
dependencies {
    // QueryDSL JPA 라이브러리
    implementation 'com.querydsl:querydsl-jpa:5.0.0:jakarta'

    // QueryDSL 어노테이션 프로세서 (Q클래스 생성)
    annotationProcessor "com.querydsl:querydsl-apt:5.0.0:jakarta"
    annotationProcessor "jakarta.annotation:jakarta.annotation-api"
    annotationProcessor "jakarta.persistence:jakarta.persistence-api"
}
```

**2단계: Q클래스 생성을 위한 Gradle 설정**

```groovy
def querydslDir = layout.buildDirectory.dir("generated/querydsl").get().asFile

tasks.withType(JavaCompile).configureEach {
    options.getGeneratedSourceOutputDirectory().set(file(querydslDir))
}

clean {
    delete querydslDir
}
```

> **Q클래스 생성 확인**: 프로젝트를 빌드하거나 Gradle의 `compileJava` 태스크를 실행하면, `build/generated/querydsl` 디렉토리 아래에 `QUser.java`, `QProduct.java` 등의 파일이 자동으로 생성됩니다.

---

## 2. QueryDSL을 활용한 동적 쿼리 작성법 🛠️

동적 쿼리는 검색 조건의 유무에 따라 실행되는 쿼리가 동적으로 변경되는 것을 의미합니다.

### 준비 단계: `JPAQueryFactory` Bean 등록

QueryDSL 쿼리를 작성하려면 먼저 `JPAQueryFactory` 객체가 필요합니다. Spring Bean으로 등록해두면 의존성 주입(DI)으로 편리하게 사용할 수 있습니다.

```java
@Configuration
public class QueryDslConfig {

    @PersistenceContext
    private EntityManager entityManager;

    @Bean
    public JPAQueryFactory jpaQueryFactory() {
        return new JPAQueryFactory(entityManager);
    }
}
```

---

### 동적 쿼리 작성의 세 가지 방법

**방법 1: `where`절에 쉼표(`,`) 사용하기**

`where()` 메서드는 `null` 값을 가진 조건을 자동으로 무시합니다.

```java
import static com.concert.msa.lesson.domain.product.entity.QProduct.product;

@Repository
@RequiredArgsConstructor
public class ProductQueryRepository {

    private final JPAQueryFactory queryFactory;

    public List<Product> findProducts(String name, Double minPrice, Double maxPrice) {
        return queryFactory
            .selectFrom(product)
            .where(
                name != null ? product.name.contains(name) : null,
                minPrice != null ? product.price.goe(minPrice) : null, // goe: >=
                maxPrice != null ? product.price.loe(maxPrice) : null  // loe: <=
            )
            .fetch();
    }
}
```

- **장점**: 간단한 쿼리의 경우 코드가 가장 간결합니다.
- **단점**: 조건이 복잡해지면 `where` 절이 너무 길어져 가독성이 떨어집니다.

---

**방법 2: `BooleanBuilder` 사용하기**

`BooleanBuilder`는 조건을 동적으로 쌓아가는 빌더 패턴입니다.

```java
public List<Product> findProducts(String name, Double minPrice, Double maxPrice) {
    BooleanBuilder builder = new BooleanBuilder();

    if (name != null) {
        builder.and(product.name.contains(name));
    }
    if (minPrice != null) {
        builder.and(product.price.goe(minPrice));
    }
    if (maxPrice != null) {
        builder.and(product.price.loe(maxPrice));
    }

    return queryFactory
        .selectFrom(product)
        .where(builder)
        .fetch();
}
```

- **장점**: `if`문을 사용하므로 로직이 명확하고 직관적입니다.
- **단점**: `BooleanBuilder` 객체를 생성해야 하며, 조건 메서드 분리가 어렵습니다.

---

**방법 3: `BooleanExpression` 활용하기 (⭐ 가장 권장되는 방식)**

조건들을 별도의 메서드로 분리하여 재사용성과 가독성을 극대화하는 방식입니다. 각 메서드는 `BooleanExpression`을 반환하며, `null`을 반환하면 조건에서 제외됩니다.

```java
public List<Product> findProducts(String name, Double minPrice, Double maxPrice) {
    return queryFactory
        .selectFrom(product)
        .where(
            nameContains(name),
            priceGoe(minPrice),
            priceLoe(maxPrice)
        )
        .fetch();
}

// 조건들을 메서드로 분리 → 다른 쿼리에서 재사용 가능
private BooleanExpression nameContains(String name) {
    return name != null ? product.name.contains(name) : null;
}

private BooleanExpression priceGoe(Double minPrice) {
    return minPrice != null ? product.price.goe(minPrice) : null;
}

private BooleanExpression priceLoe(Double maxPrice) {
    return maxPrice != null ? product.price.loe(maxPrice) : null;
}

// 조건 조합 예시: 두 조건을 and로 묶어 새로운 조건 생성
private BooleanExpression priceBetween(Double minPrice, Double maxPrice) {
    return priceGoe(minPrice).and(priceLoe(maxPrice));
}
```

- **장점**:
  - **재사용성**: `nameContains` 같은 조건 메서드는 다른 쿼리에서도 재사용할 수 있습니다.
  - **가독성**: `where` 절이 비즈니스 요구사항처럼 읽혀 매우 깔끔합니다.
  - **조합 가능**: `.and()`, `.or()`로 조건들을 자유롭게 조합하여 새로운 조건을 만들 수 있습니다.

> **결론**: 간단한 경우는 방법 1도 좋지만, 실무에서는 코드의 재사용성과 가독성, 조합 가능성 때문에 방법 3 `BooleanExpression` 방식이 가장 선호됩니다.

---

## 3. QueryDSL 심화: Join, 페이징 처리 🚀

### 연관된 데이터 함께 가져오기: Join

**Join 기본 문법**

- `join(대상 Q클래스).on(조건)`: 표준 Inner Join 수행 (`leftJoin`, `rightJoin`도 동일)
- JPA 엔티티 간 연관관계가 매핑되어 있다면 `.on()` 없이도 FK 기준으로 자동 Join

```java
public List<Product> findProductsByParentCategory(Long parentCategoryId) {
    return queryFactory
        .selectFrom(product)
        .join(product.category, category)
        .where(category.parent.id.eq(parentCategoryId))
        .fetch();
}
```

**fetchJoin — N+1 문제 해결**

LAZY 로딩으로 설정된 연관 엔티티를 한 번의 쿼리로 모두 가져오기 위해 `fetchJoin()`을 사용합니다.

```java
// ❌ N+1 문제 발생: product 목록 조회 후 각 product마다 category 조회 쿼리 발생
List<Product> products = queryFactory
    .selectFrom(product)
    .fetch();

// ✅ fetchJoin 사용: product와 category를 단일 쿼리로 한 번에 조회
List<Product> products = queryFactory
    .selectFrom(product)
    .join(product.category, category).fetchJoin()
    .fetch();
```

> **주의**: `fetchJoin()`은 `@QueryProjection`이나 `Projections`와 함께 사용할 수 없습니다. 엔티티 전체를 조회할 때만 사용해야 합니다.

---

### 대용량 데이터 효율적으로 다루기: 페이징 처리

> **중요: `fetchResults()`의 Deprecation**
> `fetchResults()`는 복잡한 쿼리에서 count 쿼리가 정확하지 않은 문제를 야기하여 **QueryDSL 5.0부터 사용이 중단(Deprecated)**되었습니다.

**최신 페이징 처리 방법 (권장) — 콘텐츠 쿼리와 count 쿼리 분리**

```java
public Page<Product> findPagedProducts(String name, Pageable pageable) {
    // 1. 콘텐츠 조회 쿼리 (페이징 적용)
    List<Product> content = queryFactory
        .selectFrom(product)
        .where(nameContains(name))
        .offset(pageable.getOffset())
        .limit(pageable.getPageSize())
        .orderBy(product.createdAt.desc())
        .fetch();

    // 2. 전체 개수 조회 쿼리 (조건은 동일하게, 페이징은 제외)
    Long total = queryFactory
        .select(product.count())
        .from(product)
        .where(nameContains(name))
        .fetchOne();

    // 3. PageImpl 객체로 조립하여 반환
    return new PageImpl<>(content, pageable, total);
}
```

**페이징 최적화 팁**

마지막 페이지처럼 count 쿼리가 불필요한 경우 `PageableExecutionUtils`를 활용하면 성능을 개선할 수 있습니다.

```java
import org.springframework.data.support.PageableExecutionUtils;

public Page<Product> findPagedProducts(String name, Pageable pageable) {
    List<Product> content = queryFactory
        .selectFrom(product)
        .where(nameContains(name))
        .offset(pageable.getOffset())
        .limit(pageable.getPageSize())
        .fetch();

    // count 쿼리를 Supplier로 전달 → 필요할 때만 실행
    JPAQuery<Long> countQuery = queryFactory
        .select(product.count())
        .from(product)
        .where(nameContains(name));

    return PageableExecutionUtils.getPage(content, pageable, countQuery::fetchOne);
}
```

---

### 정렬 (OrderBy)

```java
// 단일 정렬
.orderBy(product.createdAt.desc())

// 다중 정렬 (가격 내림차순, 이름 오름차순)
.orderBy(product.price.desc(), product.name.asc())

// 동적 정렬 (Pageable의 Sort 활용)
import com.querydsl.core.types.Order;
import com.querydsl.core.types.OrderSpecifier;

private OrderSpecifier<?> toOrderSpecifier(Sort.Order order) {
    PathBuilder<Product> entityPath = new PathBuilder<>(Product.class, "product");
    return new OrderSpecifier(
        order.isAscending() ? Order.ASC : Order.DESC,
        entityPath.get(order.getProperty())
    );
}
```

---

### 서브쿼리 (Subquery) — `JPAExpressions` 활용

QueryDSL에서 서브쿼리는 `JPAExpressions`를 사용하여 작성합니다.

```java
import com.querydsl.jpa.JPAExpressions;

// 평균 가격보다 비싼 상품 조회
public List<Product> findExpensiveProducts() {
    return queryFactory
        .selectFrom(product)
        .where(product.price.gt(
            JPAExpressions
                .select(product.price.avg())
                .from(product)
        ))
        .fetch();
}

// 특정 카테고리의 상품 중 최대 재고를 가진 상품 조회
public List<Product> findMaxStockProduct(Long categoryId) {
    QProduct subProduct = new QProduct("subProduct");

    return queryFactory
        .selectFrom(product)
        .where(
            product.category.id.eq(categoryId),
            product.stock.eq(
                JPAExpressions
                    .select(subProduct.stock.max())
                    .from(subProduct)
                    .where(subProduct.category.id.eq(categoryId))
            )
        )
        .fetch();
}
```

> **주의**: JPQL의 한계로 인해 **from 절의 서브쿼리(인라인 뷰)는 지원하지 않습니다**. 이 경우 네이티브 쿼리 사용이나 애플리케이션 레벨에서 조합하는 방식으로 우회해야 합니다.

---

## 4. QueryDSL 프로젝션으로 DTO 깔끔하게 조회하기 ✨

### 왜 DTO로 직접 조회해야 할까?

**프로젝션(Projection)**이란 필요한 컬럼들만 선별하여 처음부터 DTO에 담아 조회하는 기술입니다. 엔티티 전체 조회 시 불필요한 데이터까지 가져오는 비효율을 줄여 성능을 최적화합니다.

---

### 프로젝션 방법 비교

QueryDSL은 DTO 조회를 위한 세 가지 방법을 제공합니다.

| 방법 | 타입 안전성 | 간결성 | QueryDSL 의존성 |
|---|---|---|---|
| `Projections.bean()` | ❌ | ✅ | ❌ |
| `Projections.constructor()` | ❌ | ✅ | ❌ |
| `@QueryProjection` | ✅ | ✅ | ⚠️ DTO가 의존 |

---

### 방법 1: `Projections.bean()` — Setter 기반

DTO에 기본 생성자와 Setter가 있어야 합니다.

```java
public List<ProductDTO> findProductDTOs() {
    return queryFactory
        .select(Projections.bean(ProductDTO.class,
            product.name,
            product.price,
            product.stock
        ))
        .from(product)
        .fetch();
}
```

---

### 방법 2: `Projections.constructor()` — 생성자 기반

생성자 파라미터 타입이 일치해야 합니다. 타입이 맞지 않으면 **런타임** 오류가 발생합니다.

```java
public List<ProductDTO> findProductDTOs() {
    return queryFactory
        .select(Projections.constructor(ProductDTO.class,
            product.name,
            product.price,
            product.stock
        ))
        .from(product)
        .fetch();
}
```

---

### 방법 3: `@QueryProjection` — Q-DTO 기반 (⭐ 가장 권장)

**1단계: DTO 생성 및 생성자에 `@QueryProjection` 추가**

```java
import com.querydsl.core.annotations.QueryProjection;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ProductDTO {

    String name;
    BigDecimal price;
    Integer stock;

    @QueryProjection // QueryDSL은 이 생성자를 보고 QProductDTO를 생성합니다.
    public ProductDTO(String name, BigDecimal price, Integer stock) {
        this.name = name;
        this.price = price;
        this.stock = stock;
    }
}
```

**2단계: 프로젝트 빌드 후 Repository에서 사용**

```java
public List<ProductDTO> findProductDTOs(Double minPrice) {
    return queryFactory
        .select(new QProductDTO(  // 컴파일 시점에 타입 검증
            product.name,
            product.price,
            product.stock
        ))
        .from(product)
        .where(product.price.goe(minPrice))
        .fetch();
}
```

**`@QueryProjection`의 장단점**

- **✅ 장점**: `select` 절에 들어가는 파라미터의 타입이나 개수가 DTO 생성자와 다르면 **컴파일 시점에 오류**를 잡아냅니다.
- **⚠️ 단점**: DTO가 **QueryDSL 라이브러리에 의존성**을 갖게 됩니다. 순수한 데이터 객체 원칙에 위배되는 아키텍처 트레이드오프가 있습니다.

---

## 5. QueryDSL 실습: Join, 집계, 동적 쿼리 구현하기 🧪

**실습 목표**

1. `Join`과 `@QueryProjection`을 함께 사용하여 여러 테이블의 데이터를 DTO로 직접 조회할 수 있다.
2. `groupBy`와 집계 함수(`count`, `sum` 등)를 활용하여 통계성 데이터를 조회하는 쿼리를 작성할 수 있다.
3. `BooleanExpression`을 사용하여 재사용 가능하고 가독성 높은 동적 검색 쿼리를 구현할 수 있다.

---

### 실습 1: Join + `@QueryProjection` — 카테고리별 상품 검색

```java
// CategoryProductDTO.java
@Getter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CategoryProductDTO {

    String categoryName;
    String productName;
    BigDecimal price;
    Integer stock;

    @QueryProjection
    public CategoryProductDTO(String categoryName, String productName,
                               BigDecimal price, Integer stock) {
        this.categoryName = categoryName;
        this.productName = productName;
        this.price = price;
        this.stock = stock;
    }
}
```

```java
// ProductQueryRepository.java
import static com.example.project.domain.QCategory.category;
import static com.example.project.domain.QProduct.product;

@Repository
@RequiredArgsConstructor
public class ProductQueryRepository {

    private final JPAQueryFactory queryFactory;

    public List<CategoryProductDTO> findCategoryProducts(String categoryName) {
        return queryFactory
            .select(new QCategoryProductDTO(
                category.name,
                product.name,
                product.price,
                product.stock
            ))
            .from(product)
            .join(product.category, category)
            .where(category.name.eq(categoryName))
            .fetch();
    }
}
```

---

### 실습 2: `groupBy` + 집계 함수 — 카테고리별 상품 개수 조회

```java
// CategoryProductCountDTO.java
@Getter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CategoryProductCountDTO {

    String categoryName;
    Long productCount;

    @QueryProjection
    public CategoryProductCountDTO(String categoryName, Long productCount) {
        this.categoryName = categoryName;
        this.productCount = productCount;
    }
}
```

```java
public List<CategoryProductCountDTO> findCategoryProductCounts() {
    return queryFactory
        .select(new QCategoryProductCountDTO(
            product.category.name,
            product.id.count()
        ))
        .from(product)
        .join(product.category, category)
        .groupBy(product.category.name)
        .orderBy(product.id.count().desc())
        .fetch();
}
```

**`having` 절 활용 — 집계 조건 필터링**

```java
// 상품이 5개 이상인 카테고리만 조회
public List<CategoryProductCountDTO> findPopularCategories() {
    return queryFactory
        .select(new QCategoryProductCountDTO(
            product.category.name,
            product.id.count()
        ))
        .from(product)
        .join(product.category, category)
        .groupBy(product.category.name)
        .having(product.id.count().goe(5))  // HAVING COUNT(*) >= 5
        .orderBy(product.id.count().desc())
        .fetch();
}
```

---

### Spring Data JPA와의 통합 패턴

실무에서는 QueryDSL 전용 Repository를 기존 Spring Data JPA Repository와 통합하여 사용합니다.

```java
// 1. 커스텀 인터페이스 정의
public interface ProductRepositoryCustom {
    List<Product> findProducts(String name, Double minPrice, Double maxPrice);
    Page<Product> findPagedProducts(String name, Pageable pageable);
}

// 2. 구현체 작성 (반드시 인터페이스명 + "Impl" 네이밍)
@RequiredArgsConstructor
public class ProductRepositoryCustomImpl implements ProductRepositoryCustom {

    private final JPAQueryFactory queryFactory;

    @Override
    public List<Product> findProducts(String name, Double minPrice, Double maxPrice) {
        return queryFactory
            .selectFrom(product)
            .where(nameContains(name), priceGoe(minPrice), priceLoe(maxPrice))
            .fetch();
    }

    private BooleanExpression nameContains(String name) {
        return name != null ? product.name.contains(name) : null;
    }

    private BooleanExpression priceGoe(Double minPrice) {
        return minPrice != null ? product.price.goe(minPrice) : null;
    }

    private BooleanExpression priceLoe(Double maxPrice) {
        return maxPrice != null ? product.price.loe(maxPrice) : null;
    }
}

// 3. JPA Repository에 커스텀 인터페이스 상속
public interface ProductRepository
    extends JpaRepository<Product, Long>, ProductRepositoryCustom {
    // Spring Data JPA 메서드와 QueryDSL 메서드를 함께 사용 가능
}
```

---

## 6. 오늘의 핵심 정리 📌

| 개념 | 핵심 요약 |
|---|---|
| **QueryDSL** | 문자열이 아닌 Java 코드로 타입 안전한 JPQL을 작성하는 프레임워크 |
| **Q클래스** | `@Entity` 기반으로 컴파일 시 자동 생성되는 메타데이터 클래스. 타입 안전성의 핵심 |
| **JPAQueryFactory** | QueryDSL 쿼리의 시작점. Bean으로 등록하여 DI로 사용 |
| **동적 쿼리 방법** | `where + 쉼표` → `BooleanBuilder` → `BooleanExpression 메서드 분리` (권장 순) |
| **BooleanExpression** | `null` 반환 시 조건 자동 제외. 메서드 분리로 재사용·조합 가능 |
| **fetchJoin** | LAZY 연관 엔티티를 단일 쿼리로 조회하여 N+1 문제 해결 |
| **페이징** | `fetchResults()` 사용 중단 → 콘텐츠 쿼리 + count 쿼리 분리 방식 권장 |
| **서브쿼리** | `JPAExpressions` 사용. from 절 서브쿼리(인라인 뷰)는 미지원 |
| **프로젝션** | `Projections.constructor()` (타입 불안전) vs `@QueryProjection` (타입 안전, DTO 의존) |
| **Custom Repository** | `인터페이스 + Impl` 네이밍 패턴으로 Spring Data JPA와 통합 |