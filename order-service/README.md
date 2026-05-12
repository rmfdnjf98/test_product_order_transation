# order-service

구매 도메인 서비스 | 포트 **8082** | H2 인메모리 DB

> 루트(`msa-product-order`)의 서브모듈입니다.  
> 모든 명령은 **루트 디렉토리**에서 실행하세요.  
> product-service(8081)가 먼저 기동되어 있어야 합니다.

## 실행

```bash
# 루트에서 실행 (product-service 먼저 기동 후)
./gradlew :order-service:bootRun
```

## 테스트

```bash
# order-service 단위 테스트
./gradlew :order-service:test

# 결과 리포트
# order-service/build/reports/tests/test/index.html
```

## 주요 API

| 메서드 | URL | Body | 설명 |
|---|---|---|---|
| POST | `/api/orders` | `{"productId":1,"quantity":2}` | 구매 요청 |

## Order 상태

| 상태 | 의미 |
|---|---|
| PENDING | 처리 중 |
| SUCCESS | 구매 성공 (재고 감소 완료) |
| FAILED | 구매 실패 (보상 트랜잭션 실행됨) |

## H2 콘솔

http://localhost:8082/h2-console  
JDBC URL: `jdbc:h2:mem:orderdb`

전체 보고서는 [루트 README.md](../README.md) 참고.
