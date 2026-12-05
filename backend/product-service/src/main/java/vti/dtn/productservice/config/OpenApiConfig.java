package vti.dtn.productservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Cấu hình OpenAPI / Swagger UI cho product-service.
 * <ul>
 *     <li>Swagger UI: {@code http://localhost:8081/swagger-ui.html}</li>
 *     <li>OpenAPI JSON: {@code http://localhost:8081/v3/api-docs}</li>
 * </ul>
 */
@Configuration
public class OpenApiConfig {

    /**
     * Khởi tạo metadata OpenAPI hiển thị trên đầu trang Swagger UI.
     *
     * @return đối tượng {@link OpenAPI} chứa tiêu đề, phiên bản và hướng dẫn ID mẫu
     */
    @Bean
    OpenAPI productServiceOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Huy Store - Product Service API")
                .version("v1")
                .description("""
                        Quản lý danh mục sản phẩm (CRUD) và API nội bộ cho các service khác tra cứu theo danh sách ID.

                        **ID sản phẩm seed sẵn (chạy thử được ngay):**
                        - `a0000000-0000-4000-8000-000000000001` — Bàn phím cơ 87 phím (`KB-01`, 1.290.000đ)
                        - `a0000000-0000-4000-8000-000000000002` — Chuột không dây (`MS-01`, 450.000đ)
                        - `a0000000-0000-4000-8000-000000000003` — Tai nghe chống ồn (`HP-01`, 2.990.000đ)
                        - `a0000000-0000-4000-8000-000000000004` — Màn hình 27 inch 4K (`MN-01`, 7.490.000đ)
                        - `a0000000-0000-4000-8000-000000000005` — Laptop lập trình 16GB (`LP-01`, 25.990.000đ)
                        - `a0000000-0000-4000-8000-000000000006` — Sách: Building Microservices (`BK-01`, 650.000đ)
                        - `a0000000-0000-4000-8000-000000000007` — Sách: Designing Data-Intensive Applications (`BK-02`, 790.000đ)
                        - `a0000000-0000-4000-8000-000000000008` — Webcam Full HD (`WC-01`, 890.000đ)
                        """)
                .contact(new Contact().name("Huy Store")));
    }
}
