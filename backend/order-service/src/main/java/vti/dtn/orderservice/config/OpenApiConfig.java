package vti.dtn.orderservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Cấu hình OpenAPI / Swagger UI cho order-service.
 * <ul>
 *     <li>Swagger UI: {@code http://localhost:8082/swagger-ui.html}</li>
 *     <li>OpenAPI JSON: {@code http://localhost:8082/v3/api-docs}</li>
 * </ul>
 */
@Configuration
public class OpenApiConfig {

    /**
     * Khởi tạo metadata OpenAPI hiển thị trên đầu trang Swagger UI kèm danh sách ID seed mẫu.
     *
     * @return đối tượng {@link OpenAPI} chứa thông tin dịch vụ và dữ liệu chạy thử
     */
    @Bean
    OpenAPI orderServiceOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Huy Store - Order Service API")
                .version("v1")
                .description("""
                        Quản lý giỏ hàng (Cart), đặt hàng và thanh toán đơn hàng (Order).

                        **Luồng đặt hàng:** thêm sản phẩm vào `/api/cart/items` → đặt hàng qua `POST /api/orders` \
                        (checkout giỏ hàng sang `PENDING_PAYMENT`) → yêu cầu thanh toán qua `POST /api/orders/{id}/payment`.

                        **Xác thực tạm thời:** chưa có auth-service nên user hiện tại được xác định qua header \
                        `X-User-Id` (bắt buộc) và `X-Username` (tuỳ chọn). Sau này sẽ thay bằng JWT.

                        **ID seed sẵn (chạy thử được ngay):**
                        - **User Huy:** `e0000000-0000-4000-8000-000000000001` (có sẵn 2 sản phẩm trong giỏ & 3 đơn)
                        - **User An:** `e0000000-0000-4000-8000-000000000002`
                        - **Sản phẩm (trong giỏ Huy):** `a0000000-0000-4000-8000-000000000001` (Bàn phím), `a0000000-0000-4000-8000-000000000006` (Sách)
                        - **Sản phẩm khác (để test thêm giỏ):** `a0000000-0000-4000-8000-000000000002` (Chuột không dây)
                        - **Đơn hàng Huy:** `b0000000-0000-4000-8000-000000000001` (`PENDING_PAYMENT`), \
                        `b0000000-0000-4000-8000-000000000002` (`PAID`), \
                        `b0000000-0000-4000-8000-000000000003` (`PAYMENT_FAILED`)
                        """)
                .contact(new Contact().name("Huy Store")));
    }
}
