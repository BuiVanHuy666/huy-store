package vti.dtn.gatewayservice.controllers;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
public class GatewayController {

    private final String frontendUrl;

    public GatewayController(@Value("${huy-store.frontend.url:http://localhost:5173}") String frontendUrl) {
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
    }

    /**
     * Sau khi login/logout, gateway redirect ve "/".
     * - Neu da build frontend vao static/index.html thi phuc vu truc tiep.
     * - Neu dang chay dev bang Vite (:5173) thi chuyen huong ve frontendUrl (giu nguyen query nhu ?loginError).
     */
    @GetMapping("/")
    ResponseEntity<Resource> index(ServerHttpRequest request) {
        ClassPathResource indexHtml = new ClassPathResource("static/index.html");
        if (indexHtml.exists()) {
            return ResponseEntity.ok()
                    .contentType(MediaType.TEXT_HTML)
                    .body(indexHtml);
        }
        String query = request.getURI().getRawQuery();
        String target = StringUtils.hasText(query) ? frontendUrl + "/?" + query : frontendUrl + "/";
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(target))
                .build();
    }

    /** UI goi de biet ai dang dang nhap. KHONG tra access token ra browser (BFF). */
    @GetMapping("/api/me")
    Map<String, Object> me(Authentication authentication) {
        if (authentication == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring(5))
                .sorted().toList();

        if (authentication.getPrincipal() instanceof OidcUser user) {
            String id = user.getSubject() != null ? user.getSubject() : authentication.getName();
            String username = user.getPreferredUsername() != null ? user.getPreferredUsername() : id;
            String name = user.getFullName() != null ? user.getFullName() : username;
            String picture = user.getPicture() != null ? user.getPicture() : "";
            return Map.of(
                    "id", id,
                    "username", username,
                    "name", name,
                    "picture", picture,
                    "roles", roles);
        }
        if (authentication.getPrincipal() instanceof Jwt jwt) {
            String id = jwt.getSubject() != null ? jwt.getSubject() : authentication.getName();
            String username = jwt.getClaimAsString("preferred_username");
            if (username == null) {
                username = id;
            }
            String name = jwt.getClaimAsString("name");
            if (name == null) {
                name = username;
            }
            String picture = jwt.getClaimAsString("picture");
            return Map.of(
                    "id", id,
                    "username", username,
                    "name", name,
                    "picture", picture != null ? picture : "",
                    "roles", roles);
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }

    /** Circuit breaker mo / service cham -> tra loi ngay 503 thay vi de user cho. */
    @RequestMapping("/fallback/{service}")
    ResponseEntity<ProblemDetail> fallback(@PathVariable String service) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                service + " tạm thời không phản hồi, vui lòng thử lại sau.");
        problem.setTitle("Service Unavailable");
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(problem);
    }
}
