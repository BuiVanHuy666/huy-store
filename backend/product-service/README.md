# Product Service

Dịch vụ quản lý danh mục sản phẩm (CRUD) và cung cấp API nội bộ cho các service khác (như `order-service`) tra cứu thông tin sản phẩm.

## 1. Thông tin cơ bản

- **Port:** `8081`
- **Database:** PostgreSQL `product_db` (mặc định `localhost:5433`, user `product_svc`, password `product_pwd`)
- **Swagger UI:** http://localhost:8081/swagger-ui.html
- **OpenAPI JSON:** http://localhost:8081/v3/api-docs

### Biến môi trường hỗ trợ

| Biến môi trường | Mặc định | Mô tả |
|---|---|---|
| `DB_HOST` | `localhost` | Host PostgreSQL |
| `DB_PORT` | `5433` | Port PostgreSQL |
| `DB_USER` | `product_svc` | Username DB |
| `DB_PASSWORD` | `product_pwd` | Password DB |
| `LOG_FORMAT` | *(rỗng)* | Đặt `ecs` để xuất log JSON cho ELK |

## 2. Cấu trúc thư mục

```text
src/main/
├── java/vti/dtn/productservice/
│   ├── config/OpenApiConfig.java                 # Cấu hình Swagger / OpenAPI
│   ├── controllers/
│   │   ├── ProductController.java                # Public CRUD API (/api/products)
│   │   └── InternalProductController.java        # API nội bộ (/internal/products)
│   ├── dtos/
│   │   ├── requests/ProductRequest.java
│   │   └── responses/ProductResponse.java
│   ├── entities/Product.java
│   ├── repositories/ProductRepository.java
│   └── services/
│       ├── ProductService.java
│       └── impl/ProductServiceImpl.java
└── resources/
    ├── application.yml
    └── db/migration/
        ├── V1__create_product.sql                # Tạo bảng product & seed 8 sản phẩm
        └── V2__standardize_product_uuids.sql     # Chuẩn hoá UUID seed sang RFC 4122 v4
```

## 3. Danh sách API

### Public API (`/api/products`)

| Method | Endpoint | Mô tả | Mã HTTP |
|---|---|---|---|
| `GET` | `/api/products` | Lấy toàn bộ sản phẩm | `200` |
| `GET` | `/api/products/{id}` | Chi tiết 1 sản phẩm theo ID | `200`, `404` |
| `POST` | `/api/products` | Tạo mới sản phẩm (kiểm tra trùng `sku`) | `201`, `400`, `409` |
| `PUT` | `/api/products/{id}` | Cập nhật toàn bộ thông tin sản phẩm | `200`, `400`, `404`, `409` |
| `DELETE` | `/api/products/{id}` | Xoá sản phẩm | `204`, `404` |

### Internal API (`/internal/products`)

> Chỉ dùng cho giao tiếp nội bộ giữa các microservice (không public ra ngoài qua gateway).

| Method | Endpoint | Mô tả | Mã HTTP |
|---|---|---|---|
| `GET` | `/internal/products?id={uuid1}&id={uuid2}` | Tra cứu nhiều sản phẩm trong 1 lần gọi (ID không tồn tại bị bỏ qua) | `200` |

## 4. Dữ liệu seed sẵn

Flyway tự động tạo bảng `product` và nạp 8 sản phẩm mẫu (đơn vị giá: VND, số nguyên không âm):

| ID | SKU | Tên sản phẩm | Giá (VND) | Danh mục |
|---|---|---|---:|---|
| `a0000000-0000-4000-8000-000000000001` | `KB-01` | Bàn phím cơ 87 phím | 1.290.000 | Phụ kiện |
| `a0000000-0000-4000-8000-000000000002` | `MS-01` | Chuột không dây | 450.000 | Phụ kiện |
| `a0000000-0000-4000-8000-000000000003` | `HP-01` | Tai nghe chống ồn | 2.990.000 | Âm thanh |
| `a0000000-0000-4000-8000-000000000004` | `MN-01` | Màn hình 27 inch 4K | 7.490.000 | Màn hình |
| `a0000000-0000-4000-8000-000000000005` | `LP-01` | Laptop lập trình 16GB | 25.990.000 | Laptop |
| `a0000000-0000-4000-8000-000000000006` | `BK-01` | Sách: Building Microservices | 650.000 | Sách |
| `a0000000-0000-4000-8000-000000000007` | `BK-02` | Sách: Designing Data-Intensive Applications | 790.000 | Sách |
| `a0000000-0000-4000-8000-000000000008` | `WC-01` | Webcam Full HD | 890.000 | Phụ kiện |

## 5. Cách chạy & kiểm thử

### Khởi chạy

```bash
# Đảm bảo PostgreSQL product-db đang chạy
cd .. && docker compose up -d product-db

# Chạy product-service
cd product-service
./mvnw spring-boot:run
```

### Ví dụ gọi nhanh bằng `curl`

```bash
# Lấy danh sách sản phẩm
curl http://localhost:8081/api/products

# Lấy chi tiết 1 sản phẩm
curl http://localhost:8081/api/products/a0000000-0000-4000-8000-000000000001

# Tạo sản phẩm mới
curl -X POST http://localhost:8081/api/products \
  -H "Content-Type: application/json" \
  -d '{
    "sku": "KB-99",
    "name": "Bàn phím cơ không dây 75%",
    "description": "Hot-swap, 3 chế độ kết nối",
    "price": 1590000,
    "category": "Phụ kiện",
    "active": true
  }'

# API nội bộ tra cứu nhiều sản phẩm
curl "http://localhost:8081/internal/products?id=a0000000-0000-4000-8000-000000000001&id=a0000000-0000-4000-8000-000000000002"
```

### Chạy unit test

```bash
./mvnw test -Dtest='*ServiceImplTest'
```
