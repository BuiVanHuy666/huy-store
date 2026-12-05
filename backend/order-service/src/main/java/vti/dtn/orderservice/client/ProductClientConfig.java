package vti.dtn.orderservice.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import java.time.Duration;

/**
 * Cấu hình HTTP client ({@link ProductClient}) kết nối sang {@code product-service}.
 */
@Configuration
public class ProductClientConfig {

    /**
     * Khởi tạo proxy {@link ProductClient} sử dụng {@link RestClient} với read timeout 3 giây
     * để tránh treo luồng nếu {@code product-service} phản hồi chậm.
     *
     * @param builder           builder tạo {@link RestClient}
     * @param productServiceUrl URL gốc của {@code product-service} (cấu hình tại {@code huy-store.product-service-url})
     * @return proxy triển khai {@link ProductClient}
     */
    /*
     * TODO: khi co auth-service, them OAuth2ClientHttpRequestInterceptor (client credentials)
     *  de order-service tu lay token khi goi product-service.
     */
    @Bean
    ProductClient productClient(RestClient.Builder builder,
                                @Value("${huy-store.product-service-url}") String productServiceUrl) {
        // Luon dat timeout khi goi qua mang: product-service cham thi order-service khong bi treo theo.
        var requestFactory = new JdkClientHttpRequestFactory();
        requestFactory.setReadTimeout(Duration.ofSeconds(3));

        RestClient restClient = builder
                .baseUrl(productServiceUrl)              // Docker DNS: http://product-service:8081
                .requestFactory(requestFactory)
                .build();
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient)).build()
                .createClient(ProductClient.class);
    }
}
