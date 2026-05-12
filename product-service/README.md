# product-service

상품 도메인 서비스 | 포트 **8081** | H2 인메모리 DB

> 루트(`msa-product-order`)의 서브모듈입니다.  
> 모든 명령은 **루트 디렉토리**에서 실행하세요.

## 실행

```bash
# 루트에서 실행
./gradlew :product-service:bootRun
```

## 빌드

```bash
./gradlew :product-service:build
```

## 주요 API

| 메서드 | URL | 설명 |
|---|---|---|
| GET | `/api/products/{id}` | 상품 조회 |
| PUT | `/api/products/{id}/decrease-stock?quantity={n}` | 재고 감소 (부족 시 409) |
| PUT | `/api/products/{id}/restore-stock?quantity={n}` | 재고 복구 |

## 초기 데이터

| ID | 상품명 | 재고 |
|---|---|---|
| 1 | 노트북 | 10 |
| 2 | 마우스 | 3 |
| 3 | 키보드 | 0 |

## H2 콘솔

http://localhost:8081/h2-console  
JDBC URL: `jdbc:h2:mem:productdb`

전체 보고서는 [루트 README.md](../README.md) 참고.
