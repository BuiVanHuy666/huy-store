# Order Service

Dịch vụ quản lý **giỏ hàng (Cart)**, **đặt hàng (Checkout)** và **theo dõi/thanh toán đơn hàng (Order)**.

## 1. Thông tin cơ bản

- **Port:** `8082`
- **Database:** PostgreSQL `order_db` (mặc định `localhost:5434`, user `order_svc`, password `order_pwd`)
- **Phụ thuộc:** `product-service` (`http://localhost:8081`) để tra cứu tên, giá và trạng thái còn bán của sản phẩm
- **Swagger UI:** http://localhost:8082/swagger-ui.html
- **OpenAPI JSON:** http://localhost:8082/v3/api-docs

### Biến môi trường hỗ trợ

| Biến môi trường | Mặc định | Mô tả |
|---|---|---|
| `DB_HOST` | `localhost` | Host PostgreSQL |
| `DB_PORT` | `5434` | Port PostgreSQL |
| `DB_USER` | `order_svc` | Username DB |
| `DB_PASSWORD` | `order_pwd` | Password DB |
| `PRODUCT_SERVICE_URL` | `http://localhost:8081` | Base URL của `product-service` |

## 2. Thiết kế chính

- **Không lưu tên/giá trong giỏ hàng (`cart_item`):** khi xem giỏ, `order-service` gọi `GET /internal/products?id=...` sang `product-service` để lấy tên/giá mới nhất. Sản phẩm đã ngừng bán hoặc bị xoá vẫn hiển thị với `available: false` và không cộng vào tổng tiền.
- **Lưu snapshot trong đơn hàng (`order_item`):** lúc checkout (`POST /api/orders`), tên và đơn giá tại thời điểm đặt được lưu cứng vào `order_item` để đơn cũ không bị thay đổi nếu `product-service` đổi giá sau này. Do đó các API đọc đơn (`GET /api/orders...`) không cần gọi sang `product-service`.
- **Checkout atomic:** tạo `orders`/`order_item` và xoá `cart_item` diễn ra trong cùng một `@Transactional`.
- **Optimistic locking:** `Order` dùng `@Version` để tránh ghi đè âm thầm khi có nhiều request/event cập nhật cùng 1 đơn.
- **Vòng đời trạng thái (`OrderStatus`):**

```text
POST /api/orders            POST /api/orders/{id}/payment         Kafka: PaymentSucceeded
----------------► PENDING_PAYMENT -----------► PAYMENT_PROCESSING -----------► PAID
                                                     │   ▲
                              Kafka: PaymentFailed   ▼   │  thanh toán lại
                                                PAYMENT_FAILED
```

- **Xác thực tạm thời:** chưa có `auth-service`, user hiện tại được truyền qua header `X-User-Id` (bắt buộc) và `X-Username` (tuỳ chọn, mặc định lấy `X-User-Id`). Sau này sẽ chuyển sang JWT (`oauth2-resource-server` / `oauth2-client`).

## 3. Cấu trúc thư mục

```text
src/main/
├── java/vti/dtn/orderservice/
│   ├── client/
│   │   ├── ProductClient.java                   # @HttpExchange("/internal/products")
│   │   └── ProductClientConfig.java             # RestClient (read timeout 3s)
│   ├── config/OpenApiConfig.java                # Cấu hình Swagger / OpenAPI
│   ├── controllers/
│   │   ├── CartController.java                  # /api/cart
│   │   ├── OrderController.java                 # /api/orders & /api/admin/orders
│   │   └── UserHeaders.java                     # Hằng số header X-User-Id / X-Username
│   ├── dtos/
│   │   ├── requests/ (CartItemRequest, CartQuantityRequest)
│   │   └── responses/ (CartItemResponse, CartResponse, OrderItemResponse, OrderResponse)
│   ├── entities/
│   │   ├── cart/CartItem.java
│   │   └── order/ (Order, OrderItem, OrderStatus)
│   ├── repositories/ (CartItemRepository, OrderRepository)
│   └── services/
│       ├── CartService.java / impl/CartServiceImpl.java
│       └── OrderService.java / impl/OrderServiceImpl.java
└── resources/
    ├── application.yaml
    └── db/migration/
        ├── V1__create_order_and_cart.sql        # Tạo bảng orders, order_item, cart_item
        ├── V2__seed_order_and_cart.sql          # Dữ liệu mẫu
        └── V3__standardize_seed_uuids.sql       # Chuẩn hoá UUID seed & user_id sang RFC 4122 v4
```

## 4. Danh sách API

> Các API thuộc nhóm **Cart** và **Order** yêu cầu header `X-User-Id`.

### Cart (`/api/cart`)

| Method | Endpoint | Mô tả | Mã HTTP |
|---|---|---|---|
| `GET` | `/api/cart` | Xem giỏ hàng (kèm tên/giá mới nhất từ `product-service`) | `200` |
| `POST` | `/api/cart/items` | Thêm sản phẩm vào giỏ (đã có thì cộng dồn, tối đa 99/sp) | `200`, `400`, `404`, `409` |
| `PUT` | `/api/cart/items/{productId}` | Cập nhật số lượng sản phẩm trong giỏ (1–99) | `200`, `400`, `404` |
| `DELETE` | `/api/cart/items/{productId}` | Xoá 1 sản phẩm khỏi giỏ | `200`, `404` |
| `DELETE` | `/api/cart` | Xoá toàn bộ giỏ hàng | `204` |

### Order (`/api/orders`)

| Method | Endpoint | Mô tả | Mã HTTP |
|---|---|---|---|
| `POST` | `/api/orders` | Checkout toàn bộ giỏ hàng thành đơn `PENDING_PAYMENT` rồi xoá giỏ | `201`, `400`, `404`, `409` |
| `GET` | `/api/orders` | 50 đơn hàng mới nhất của user hiện tại | `200` |
| `GET` | `/api/orders/{id}` | Chi tiết 1 đơn của mình (đơn của người khác trả `404`) | `200`, `404` |
| `POST` | `/api/orders/{id}/payment` | Yêu cầu thanh toán (`PENDING_PAYMENT` / `PAYMENT_FAILED` → `PAYMENT_PROCESSING`) | `202`, `404`, `409` |

### Admin - Order (`/api/admin/orders`)

| Method | Endpoint | Mô tả | Mã HTTP |
|---|---|---|---|
| `GET` | `/api/admin/orders` | 100 đơn hàng mới nhất của tất cả user (`TODO: hasRole('ADMIN')`) | `200` |

## 5. Dữ liệu seed sẵn

- **Users:**
  - Huy: `e0000000-0000-4000-8000-000000000001`
  - An: `e0000000-0000-4000-8000-000000000002`
- **Giỏ hàng (`cart_item`):**
  - Huy có sẵn `a0000000-0000-4000-8000-000000000001` (SL 1) và `a0000000-0000-4000-8000-000000000006` (SL 2).
  - An có sẵn `a0000000-0000-4000-8000-000000000007` (SL 1).
- **Đơn hàng (`orders`):**
  - `b0000000-0000-4000-8000-000000000001` — Huy (`PENDING_PAYMENT`, 2.190.000đ)
  - `b0000000-0000-4000-8000-000000000002` — Huy (`PAID`, 7.490.000đ)
  - `b0000000-0000-4000-8000-000000000003` — Huy (`PAYMENT_FAILED`, 3.880.000đ)
  - `b0000000-0000-4000-8000-000000000004` — An (`PAYMENT_PROCESSING`, 25.990.000đ)

## 6. Cách chạy & kiểm thử

### Khởi chạy

```bash
# 1. Khởi chạy PostgreSQL
cd .. && docker compose up -d product-db order-db

# 2. Đảm bảo product-service đang chạy ở port 8081, sau đó chạy order-service
cd order-service
./mvnw spring-boot:run
```

### Ví dụ gọi nhanh bằng `curl`

```bash
USER_ID="e0000000-0000-4000-8000-000000000001"

# Xem giỏ hàng của Huy
curl -H "X-User-Id: $USER_ID" http://localhost:8082/api/cart

# Thêm sản phẩm vào giỏ
curl -X POST http://localhost:8082/api/cart/items \
  -H "X-User-Id: $USER_ID" \
  -H "Content-Type: application/json" \
  -d '{"productId":"a0000000-0000-4000-8000-000000000002","quantity":1}'

# Checkout giỏ hàng -> tạo đơn mới
curl -X POST http://localhost:8082/api/orders \
  -H "X-User-Id: $USER_ID" \
  -H "X-Username: Huy"

# Xem danh sách đơn của Huy
curl -H "X-User-Id: $USER_ID" http://localhost:8082/api/orders

# Yêu cầu thanh toán đơn đang PENDING_PAYMENT
curl -X POST http://localhost:8082/api/orders/b0000000-0000-4000-8000-000000000001/payment \
  -H "X-User-Id: $USER_ID"

# Admin xem 100 đơn mới nhất
curl http://localhost:8082/api/admin/orders
```

### Chạy unit test

```bash
./mvnw test -Dtest='*ServiceImplTest'
```
