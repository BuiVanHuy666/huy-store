# Huy Store

Dự án thương mại điện tử theo kiến trúc **Microservices** (Spring Boot + PostgreSQL, mô hình **Database per Service**).

## 1. Kiến trúc & danh sách service

Mỗi service sở hữu một instance PostgreSQL riêng (tách biệt container, volume, user và mật khẩu) và quản lý schema bằng **Flyway**.

```text
Client / Swagger UI
  ├──► product-service (:8081) ──► product-db (PostgreSQL :5433)
  └──► order-service   (:8082) ──► order-db   (PostgreSQL :5434)
             │
             └── HTTP GET /internal/products?id=... ──► product-service (:8081)
```

| Service | Port | Database (Host Port) | Swagger UI | Tài liệu chi tiết |
|---|---:|---|---|---|
| `product-service` | `8081` | `product_db` (`5433`) | http://localhost:8081/swagger-ui.html | [backend/product-service/README.md](backend/product-service/README.md) |
| `order-service` | `8082` | `order_db` (`5434`) | http://localhost:8082/swagger-ui.html | [backend/order-service/README.md](backend/order-service/README.md) |

## 2. Cấu trúc thư mục

```text
huy-store/
├── backend/
│   ├── docker-compose.yaml     # Khởi chạy PostgreSQL cho từng service
│   ├── product-service/        # CRUD danh mục sản phẩm & API nội bộ
│   └── order-service/          # Quản lý giỏ hàng (Cart) và đơn hàng (Order)
├── frontend/                   # (Chưa triển khai)
└── README.md
```

## 3. Công nghệ sử dụng

- **Java 25** · **Spring Boot 4.2.0** (Virtual Threads enabled)
- **Spring Web MVC** · **Spring Data JPA (Hibernate)** · **Bean Validation**
- **Spring RestClient / `@HttpExchange`** cho giao tiếp nội bộ giữa các service
- **PostgreSQL 18** · **Flyway** (`spring.jpa.hibernate.ddl-auto=validate`)
- **SpringDoc OpenAPI 3.2.0** (Swagger UI & `/v3/api-docs`)
- **RFC 9457 Problem Details** (`application/problem+json`) cho phản hồi lỗi

## 4. Yêu cầu môi trường

- JDK 25+
- Docker & Docker Compose
- IntelliJ IDEA (tuỳ chọn) hoặc Maven Wrapper (`./mvnw` có sẵn trong từng service)

## 5. Hướng dẫn chạy nhanh

### Bước 1: Khởi chạy PostgreSQL bằng Docker Compose

```bash
cd backend
docker compose up -d
```

Kiểm tra các container đã ở trạng thái `healthy`:

```bash
docker compose ps
```

### Bước 2: Khởi chạy các service

Chạy bằng terminal (mở 2 cửa sổ terminal):

```bash
# Terminal 1 - product-service (port 8081)
cd backend/product-service
./mvnw spring-boot:run
```

```bash
# Terminal 2 - order-service (port 8082)
cd backend/order-service
./mvnw spring-boot:run
```

Hoặc chạy trong **IntelliJ IDEA**:
1. Bấm **Maven → Reload All Maven Projects** (khi có thay đổi `pom.xml`).
2. Chạy run configuration `ProductServiceApplication` và `OrderServiceApplication`.

Khi khởi động, Flyway sẽ tự động tạo bảng và seed dữ liệu mẫu vào cả `product_db` và `order_db`.

### Bước 3: Mở Swagger UI để test API

- **Product Service:** http://localhost:8081/swagger-ui.html
- **Order Service:** http://localhost:8082/swagger-ui.html

Tất cả các endpoint trên Swagger đều đã điền sẵn UUID thật từ dữ liệu seed, có thể bấm **Try it out → Execute** ngay.

## 6. Dữ liệu seed mẫu (UUID chuẩn v4)

| Loại | Mô tả | UUID |
|---|---|---|
| User | Huy (có sẵn 2 sản phẩm trong giỏ & 3 đơn) | `e0000000-0000-4000-8000-000000000001` |
| User | An | `e0000000-0000-4000-8000-000000000002` |
| Product | Bàn phím cơ 87 phím (`KB-01`, 1.290.000đ) | `a0000000-0000-4000-8000-000000000001` |
| Product | Chuột không dây (`MS-01`, 450.000đ) | `a0000000-0000-4000-8000-000000000002` |
| Order | Đơn của Huy (`PENDING_PAYMENT`) | `b0000000-0000-4000-8000-000000000001` |
| Order | Đơn của Huy (`PAID`) | `b0000000-0000-4000-8000-000000000002` |

## 7. Chạy unit test

```bash
cd backend/product-service && ./mvnw test -Dtest='*ServiceImplTest'
cd backend/order-service   && ./mvnw test -Dtest='*ServiceImplTest'
```

## 8. Trạng thái hiện tại & kế hoạch tiếp theo

- **Xác thực tạm thời:** chưa có `auth-service` nên `order-service` tạm nhận `X-User-Id` / `X-Username` qua HTTP header; sau này sẽ thay bằng JWT (`oauth2-resource-server` / `oauth2-client`).
- **Thanh toán bất đồng bộ:** `POST /api/orders/{id}/payment` hiện chuyển trạng thái sang `PAYMENT_PROCESSING`; phần bắn sự kiện Kafka tới `payment-service` đã được đánh dấu `TODO`.
- **Frontend:** thư mục `frontend/` chưa triển khai.
