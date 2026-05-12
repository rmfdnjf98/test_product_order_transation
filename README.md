# MSA 보상 트랜잭션 구현 보고서

> Spring Boot Gradle 멀티모듈 프로젝트로, Product / Order 두 도메인 서비스를  
> RestTemplate 동기 호출 + 보상 트랜잭션 패턴으로 연동한 MSA 실습 프로젝트입니다.

---

## 목차

1. [프로젝트 구조](#1-프로젝트-구조)
2. [문제 1 — 상품(Product) 도메인 서비스 구현](#2-문제-1--상품product-도메인-서비스-구현-25점)
3. [문제 2 — 구매(Order) 도메인 서비스 구현](#3-문제-2--구매order-도메인-서비스-구현-25점)
4. [문제 3 — 보상 트랜잭션 구현](#4-문제-3--보상-트랜잭션-구현-25점)
5. [문제 4 — 전체 시스템 통합 및 테스트](#5-문제-4--전체-시스템-통합-및-테스트-25점)
6. [실행 방법](#6-실행-방법)
7. [API 명세](#7-api-명세)

---

## 1. 프로젝트 구조

Gradle 멀티모듈 프로젝트로, 루트 하나에서 두 서비스를 모두 관리합니다.

```
msa-product-order/                            ← 루트 프로젝트 (gradlew 1개)
├── build.gradle                              ← 공통 설정 (subprojects 블록)
├── settings.gradle                           ← include 'product-service', 'order-service'
├── gradlew / gradlew.bat
│
├── product-service/                          ← 서브모듈 1 (포트 8081)
│   ├── build.gradle                          ← 모듈 전용 의존성 추가 시 사용
│   └── src/main/java/com/metacoding/product/
│       ├── ProductApplication.java
│       ├── domain/
│       │   └── Product.java
│       ├── repository/
│       │   └── ProductRepository.java
│       ├── exception/
│       │   └── InsufficientStockException.java
│       ├── service/
│       │   └── ProductService.java
│       ├── web/
│       │   └── ProductController.java
│       └── config/
│           └── DataInitializer.java
│
└── order-service/                            ← 서브모듈 2 (포트 8082)
    ├── build.gradle
    └── src/main/java/com/metacoding/order/
        ├── OrderApplication.java
        ├── domain/
        │   ├── Order.java
        │   └── OrderStatus.java
        ├── repository/
        │   └── OrderRepository.java
        ├── dto/
        │   └── OrderRequest.java
        ├── client/
        │   └── ProductClient.java
        ├── service/
        │   └── OrderService.java
        ├── web/
        │   └── OrderController.java
        └── config/
            └── AppConfig.java
```

### 멀티모듈 핵심 파일

**`settings.gradle`** — 서브모듈 등록
```groovy
rootProject.name = 'msa-product-order'

include 'product-service'
include 'order-service'
```

**`build.gradle`** — 공통 설정 (Spring Boot, Lombok, H2, JUnit 5)
```groovy
plugins {
    id 'org.springframework.boot' version '4.0.6' apply false
    id 'io.spring.dependency-management' version '1.1.7' apply false
}

subprojects {
    apply plugin: 'java'
    apply plugin: 'org.springframework.boot'
    apply plugin: 'io.spring.dependency-management'
    // 공통 의존성 (web, jpa, lombok, h2, test) ...
}
```

### 기술 스택

| 항목 | 선택 |
|---|---|
| Framework | Spring Boot 4.0.6 |
| Build | Gradle 9.4.1 멀티모듈 |
| Java | 21 |
| DB | H2 In-Memory (서비스별 독립) |
| 서비스 간 통신 | RestTemplate (동기 HTTP) |
| 테스트 | JUnit 5 + Mockito |
| 패키지 규칙 | `com.metacoding.{service}` |

---

## 2. 문제 1 — 상품(Product) 도메인 서비스 구현 (25점)

### 구현 설명

상품 정보(ID, 이름, 재고)를 H2 인메모리 DB로 관리하고, RESTful API를 통해 재고 감소/복구/조회를 제공합니다.

#### Entity — `domain/Product.java`

```java
@Entity
@Table(name = "product_tb")
public class Product {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private String name;
    private Integer stock;
}
```

#### 재고 감소 로직 — `service/ProductService.java`

```java
@Transactional
public Product decreaseStock(Integer id, int quantity) {
    Product product = productRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("상품을 찾을 수 없습니다: " + id));

    if (product.getStock() < quantity) {               // ← 재고 부족 검사
        throw new InsufficientStockException(
            "재고 부족 - 상품: " + product.getName()
            + ", 현재 재고: " + product.getStock()
            + ", 요청 수량: " + quantity
        );
    }
    product.setStock(product.getStock() - quantity);
    return productRepository.save(product);
}
```

#### API 엔드포인트 — `web/ProductController.java`

| 메서드 | URL | 설명 | 재고 부족 응답 |
|---|---|---|---|
| `PUT` | `/api/products/{id}/decrease-stock?quantity={n}` | 재고 감소 | **409 Conflict** |
| `PUT` | `/api/products/{id}/restore-stock?quantity={n}` | 재고 복구 (보상용) | - |
| `GET` | `/api/products/{id}` | 상품 조회 | - |

```java
@PutMapping("/{id}/decrease-stock")
public ResponseEntity<?> decreaseStock(@PathVariable Integer id, @RequestParam int quantity) {
    try {
        return ResponseEntity.ok(productService.decreaseStock(id, quantity));
    } catch (InsufficientStockException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage()); // 409
    }
}
```

#### 초기 데이터 — `config/DataInitializer.java` (CommandLineRunner)

| ID | 상품명 | 재고 |
|---|---|---|
| 1 | 노트북 | 10 |
| 2 | 마우스 | 3 |
| 3 | 키보드 | 0 |

### 설계 결정 사항

- **재고 부족 → 409 Conflict**: 클라이언트가 상태 코드로 실패 원인을 명확히 구분할 수 있도록 400이 아닌 409 사용
- **`@Transactional`**: 재고 변경은 원자적으로 처리, 동시 요청 시 데이터 정합성 보장
- **`InsufficientStockException`**: 도메인 전용 예외로 분리하여 컨트롤러에서 명시적 핸들링

### 검증 방법

```bash
# 상품 조회
curl http://localhost:8081/api/products/1
# → {"id":1,"name":"노트북","stock":10}

# 재고 감소 (정상)
curl -X PUT "http://localhost:8081/api/products/1/decrease-stock?quantity=2"
# → {"id":1,"name":"노트북","stock":8}

# 재고 감소 (부족 → 409)
curl -X PUT "http://localhost:8081/api/products/3/decrease-stock?quantity=1"
# → 409 Conflict: "재고 부족 - 상품: 키보드, 현재 재고: 0, 요청 수량: 1"
```

---

## 3. 문제 2 — 구매(Order) 도메인 서비스 구현 (25점)

### 구현 설명

사용자로부터 `productId`와 `quantity`를 받아 구매 요청을 생성하고, `ProductClient`(RestTemplate)를 통해 product-service의 재고 감소 API를 호출합니다.

#### Entity — `domain/Order.java`

```java
@Entity
@Table(name = "order_tb")
public class Order {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private Integer productId;
    private Integer quantity;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;   // PENDING / SUCCESS / FAILED

    private String failReason;
}
```

#### REST Client — `client/ProductClient.java`

```java
@Component
public class ProductClient {
    private final RestTemplate restTemplate;
    private final String productServiceUrl;  // application.properties에서 주입

    public void decreaseStock(Integer productId, int quantity) {
        String url = productServiceUrl + "/api/products/" + productId
                   + "/decrease-stock?quantity=" + quantity;
        restTemplate.put(url, null);  // 409 → HttpClientErrorException → RestClientException
    }
}
```

`RestTemplate`은 `AppConfig`에서 `@Bean`으로 등록하여 의존성 주입.

#### 구매 처리 흐름

```
POST /api/orders
   │
   ├─ Order 생성 (status=PENDING) → DB 저장
   │
   ├─ ProductClient.decreaseStock() 호출
   │   ├─ 성공 → status=SUCCESS → DB 저장 → 응답
   │   └─ 실패(RestClientException) → compensate() → status=FAILED → DB 저장 → 응답
```

### 설계 결정 사항

- **PENDING 상태로 먼저 저장**: 재고 감소 호출 전에 주문 레코드를 생성하여 요청 추적 가능
- **RestTemplate 사용**: Spring이 기본 제공하는 동기 HTTP 클라이언트, 4xx/5xx 응답 시 자동으로 `RestClientException` 발생

### 검증 방법

```bash
# 정상 구매 요청
curl -X POST http://localhost:8082/api/orders \
  -H "Content-Type: application/json" \
  -d '{"productId":1, "quantity":2}'
# → {"id":1,"productId":1,"quantity":2,"status":"SUCCESS","failReason":null}
```

---

## 4. 문제 3 — 보상 트랜잭션 구현 (25점)

### 구현 설명

`ProductClient.decreaseStock()` 호출 실패 시 `compensate()` 메서드를 호출하여 주문 상태를 `FAILED`로 변경하고 실패 사유를 저장합니다.

#### `service/OrderService.java`

```java
public Order createOrder(OrderRequest request) {
    Order order = new Order();
    order.setProductId(request.getProductId());
    order.setQuantity(request.getQuantity());
    order.setStatus(OrderStatus.PENDING);
    orderRepository.save(order);                          // 1. PENDING으로 저장

    try {
        productClient.decreaseStock(request.getProductId(), request.getQuantity());
        order.setStatus(OrderStatus.SUCCESS);             // 2. 성공 시 SUCCESS
    } catch (RestClientException e) {
        compensate(order, e.getMessage());                // 3. 실패 시 보상 트랜잭션
    }

    return orderRepository.save(order);
}

private void compensate(Order order, String reason) {
    log.warn("[COMPENSATE] 보상 트랜잭션 실행");          // 콘솔 로그
    order.setStatus(OrderStatus.FAILED);                  // 상태 → FAILED
    order.setFailReason(reason);                          // 실패 사유 저장
}
```

#### 보상 트랜잭션 동작 원리

| 단계 | 상태 | 설명 |
|---|---|---|
| 1 | `PENDING` | 구매 요청 접수, DB 저장 |
| 2a | `SUCCESS` | 재고 감소 성공 |
| 2b | `FAILED` | 재고 감소 실패 → `compensate()` 호출 |

- **재고 복구 불필요**: 재고 감소 API가 409를 반환한 경우 실제 재고 차감이 발생하지 않았으므로 별도 복구 불필요
- **`failReason`**: product-service가 반환한 오류 메시지를 그대로 저장하여 디버깅 용이

#### 콘솔 로그 출력 예시

```
WARN  c.m.order.service.OrderService - [COMPENSATE] 보상 트랜잭션 실행
```

### 설계 결정 사항

- **`compensate()` 메서드 분리**: 보상 로직을 독립 메서드로 캡슐화하여 단일 책임 원칙 준수 및 테스트 용이
- **`RestClientException` 포괄 처리**: `HttpClientErrorException`(4xx), `HttpServerErrorException`(5xx) 모두 이 예외의 하위 클래스이므로 단일 catch 블록으로 커버
- **주문 기록 보존**: 실패한 구매도 `FAILED` 상태로 DB에 보존하여 감사(Audit) 추적 가능

---

## 5. 문제 4 — 전체 시스템 통합 및 테스트 (25점)

### 5-1. 단위 테스트 (Mockito) — `OrderServiceTest.java`

Mockito로 `OrderRepository`와 `ProductClient`를 Mock 처리하여 외부 의존성 없이 `OrderService` 로직만 검증합니다.

```java
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock  private OrderRepository orderRepository;
    @Mock  private ProductClient productClient;
    @InjectMocks private OrderService orderService;

    @Test
    void 정상_구매_시_SUCCESS_상태() {
        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        doNothing().when(productClient).decreaseStock(anyInt(), anyInt());

        Order result = orderService.createOrder(request(1, 2));

        assertThat(result.getStatus()).isEqualTo(OrderStatus.SUCCESS);
        verify(productClient).decreaseStock(1, 2);
    }

    @Test
    void 재고_부족_시_FAILED_상태() {
        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        doThrow(new RestClientException("재고 부족"))
                .when(productClient).decreaseStock(anyInt(), anyInt());

        Order result = orderService.createOrder(request(3, 1));

        assertThat(result.getStatus()).isEqualTo(OrderStatus.FAILED);
        assertThat(result.getFailReason()).contains("재고 부족");
    }
}
```

#### 단위 테스트 실행 결과

```
BUILD SUCCESSFUL

com.metacoding.order.service.OrderServiceTest
  ✅ 정상_구매_시_SUCCESS_상태()     PASSED  (0.8s)
  ✅ 재고_부족_시_FAILED_상태()      PASSED  (0.1s)

Tests run: 2, Failures: 0, Errors: 0, Skipped: 0
Total time: 1.085s
```

---

### 5-2. 통합 테스트 (두 서비스 동시 기동)

#### 시나리오 1 — 정상 구매 (노트북, 재고 10개 → 2개 구매)

**요청**
```bash
curl -X POST http://localhost:8082/api/orders \
  -H "Content-Type: application/json" \
  -d '{"productId":1, "quantity":2}'
```

**응답**
```json
{
  "id": 1,
  "productId": 1,
  "quantity": 2,
  "status": "SUCCESS",
  "failReason": null
}
```

**재고 확인**
```bash
curl http://localhost:8081/api/products/1
# → {"id":1,"name":"노트북","stock":8}   ← 10 - 2 = 8 ✅
```

---

#### 시나리오 2 — 재고 부족 (키보드, 재고 0개 → 1개 구매 시도)

**요청**
```bash
curl -X POST http://localhost:8082/api/orders \
  -H "Content-Type: application/json" \
  -d '{"productId":3, "quantity":1}'
```

**응답**
```json
{
  "id": 2,
  "productId": 3,
  "quantity": 1,
  "status": "FAILED",
  "failReason": "409 on PUT request for \".../decrease-stock\": \"재고 부족 - 상품: 키보드, 현재 재고: 0, 요청 수량: 1\""
}
```

**보상 트랜잭션 콘솔 로그 (order-service)**
```
WARN  c.m.order.service.OrderService - [COMPENSATE] 보상 트랜잭션 실행
```

**재고 확인 (키보드 재고 불변)**
```bash
curl http://localhost:8081/api/products/3
# → {"id":3,"name":"키보드","stock":0}   ← 변화 없음 ✅
```

---

#### 시나리오 3 — 재고 초과 구매 (마우스, 재고 3개 → 5개 구매 시도)

**요청**
```bash
curl -X POST http://localhost:8082/api/orders \
  -H "Content-Type: application/json" \
  -d '{"productId":2, "quantity":5}'
```

**응답**
```json
{
  "id": 3,
  "productId": 2,
  "quantity": 5,
  "status": "FAILED",
  "failReason": "409 on PUT request for \".../decrease-stock\": \"재고 부족 - 상품: 마우스, 현재 재고: 3, 요청 수량: 5\""
}
```

---

### 5-3. 통합 테스트 결과 요약

| 시나리오 | 요청 | 기대 결과 | 실제 결과 | 판정 |
|---|---|---|---|---|
| 정상 구매 | productId=1, quantity=2 | status=SUCCESS, 재고 감소 | SUCCESS, 재고 10→8 | ✅ |
| 재고 0 구매 | productId=3, quantity=1 | status=FAILED, 보상 실행 | FAILED, 콘솔 로그 출력 | ✅ |
| 재고 초과 구매 | productId=2, quantity=5 | status=FAILED, 보상 실행 | FAILED, 콘솔 로그 출력 | ✅ |

---

## 6. 실행 방법

### 사전 조건

- Java 21
- 별도 Gradle 설치 불필요 (루트의 `gradlew` 사용)

### 루트에서 전체 빌드

```bash
./gradlew build
```

### 서비스 기동 (터미널 2개)

```bash
# 터미널 1 — product-service (8081) 먼저 기동
./gradlew :product-service:bootRun

# 터미널 2 — order-service (8082)
./gradlew :order-service:bootRun
```

### 테스트 실행

```bash
# 전체 테스트
./gradlew test

# order-service 단위 테스트만
./gradlew :order-service:test

# 리포트 확인
# order-service/build/reports/tests/test/index.html
```

### H2 콘솔 (브라우저 DB 확인)

| 서비스 | URL | JDBC URL |
|---|---|---|
| product-service | http://localhost:8081/h2-console | `jdbc:h2:mem:productdb` |
| order-service | http://localhost:8082/h2-console | `jdbc:h2:mem:orderdb` |

---

## 7. API 명세

### product-service (8081)

| 메서드 | URL | 파라미터 | 응답 코드 | 설명 |
|---|---|---|---|---|
| GET | `/api/products/{id}` | - | 200 | 상품 조회 |
| PUT | `/api/products/{id}/decrease-stock` | `?quantity={n}` | 200 / **409** | 재고 감소 |
| PUT | `/api/products/{id}/restore-stock` | `?quantity={n}` | 200 | 재고 복구 |

### order-service (8082)

| 메서드 | URL | Body | 응답 코드 | 설명 |
|---|---|---|---|---|
| POST | `/api/orders` | `{"productId":1, "quantity":2}` | 200 | 구매 요청 |

### Order 응답 필드

```json
{
  "id": 1,
  "productId": 1,
  "quantity": 2,
  "status": "SUCCESS",    // PENDING | SUCCESS | FAILED
  "failReason": null      // 실패 시 원인 메시지
}
```
