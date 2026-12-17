package vti.dtn.authservice.policies;

import org.springframework.stereotype.Component;
import vti.dtn.authservice.dtos.AuthProperties;

import java.util.List;

@Component
public class AdminPolicy {

    private final List<String> adminGithubLogins;

    public AdminPolicy(AuthProperties props) {
        this.adminGithubLogins = props.adminGithubLogins() == null
                ? List.of()
                : props.adminGithubLogins().stream()
                        .filter(login -> login != null && !login.isBlank())
                        .map(String::trim)
                        .toList();
    }

    public boolean isAdminGithubLogin(String login) {
        if (login == null || login.isBlank()) {
            return false;
        }
        String normalized = login.trim();
        return adminGithubLogins.stream().anyMatch(admin -> admin.equalsIgnoreCase(normalized));
    }
}
