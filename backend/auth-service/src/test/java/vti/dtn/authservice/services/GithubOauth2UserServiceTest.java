package vti.dtn.authservice.services;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import vti.dtn.authservice.common.AuthProvider;
import vti.dtn.authservice.common.Role;
import vti.dtn.authservice.dtos.AuthProperties;
import vti.dtn.authservice.entities.AppUser;
import vti.dtn.authservice.policies.AdminPolicy;
import vti.dtn.authservice.repositories.AppUserRepository;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GithubOauth2UserServiceTest {

    @Mock
    private OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate;

    @Mock
    private AppUserRepository appUserRepository;

    @Test
    void createsNewAdminUserAndKeepsOnlyCleanClaims() {
        AdminPolicy adminPolicy = new AdminPolicy(new AuthProperties(
                "http://localhost:9000", List.of(" huy-admin "), null, null, false));
        GithubOauth2UserService service = new GithubOauth2UserService(delegate, appUserRepository, adminPolicy);

        OAuth2User rawGithubUser = new DefaultOAuth2User(
                List.of(),
                Map.of(
                        "id", 12345,
                        "login", "Huy-Admin",
                        "name", "Huy Bui",
                        "email", "huy@example.com",
                        "avatar_url", "https://avatars.githubusercontent.com/u/12345",
                        "plan", Map.of("name", "free")
                ),
                "id"
        );
        OAuth2UserRequest request = mock(OAuth2UserRequest.class);
        when(delegate.loadUser(request)).thenReturn(rawGithubUser);
        when(appUserRepository.findByProviderAndProviderUserId(AuthProvider.GITHUB, "12345"))
                .thenReturn(Optional.empty());
        when(appUserRepository.existsByUsername("Huy-Admin")).thenReturn(false);
        when(appUserRepository.save(any(AppUser.class))).thenAnswer(inv -> inv.getArgument(0));

        OAuth2User result = service.loadUser(request);

        assertThat(result.getAuthorities())
                .extracting("authority")
                .containsExactlyInAnyOrder("ROLE_USER", "ROLE_ADMIN");
        assertThat(result.getAttributes())
                .containsKeys("sub", "preferred_username", "login", "name", "email", "picture")
                .doesNotContainKey("plan");
        assertThat(result.getName()).isEqualTo(result.getAttribute("sub"));
    }

    @Test
    void preservesDatabaseGrantedAdminRoleOnRelogin() {
        AdminPolicy adminPolicy = new AdminPolicy(new AuthProperties(
                "http://localhost:9000", List.of(), null, null, false));
        GithubOauth2UserService service = new GithubOauth2UserService(delegate, appUserRepository, adminPolicy);

        AppUser existing = AppUser.github(
                "bob", "999", "Bob", "bob@example.com", null, EnumSet.of(Role.USER, Role.ADMIN));
        OAuth2User rawGithubUser = new DefaultOAuth2User(
                List.of(),
                Map.of("id", 999, "login", "bob", "name", "Bob Updated"),
                "id"
        );
        OAuth2UserRequest request = mock(OAuth2UserRequest.class);
        when(delegate.loadUser(request)).thenReturn(rawGithubUser);
        when(appUserRepository.findByProviderAndProviderUserId(AuthProvider.GITHUB, "999"))
                .thenReturn(Optional.of(existing));
        when(appUserRepository.save(any(AppUser.class))).thenAnswer(inv -> inv.getArgument(0));

        OAuth2User result = service.loadUser(request);

        assertThat(existing.getRoles()).containsExactlyInAnyOrder(Role.USER, Role.ADMIN);
        assertThat(result.getAuthorities())
                .extracting("authority")
                .containsExactlyInAnyOrder("ROLE_USER", "ROLE_ADMIN");
        assertThat(existing.getDisplayName()).isEqualTo("Bob Updated");
    }

    @Test
    void rejectsMissingIdOrLogin() {
        AdminPolicy adminPolicy = new AdminPolicy(new AuthProperties(
                "http://localhost:9000", List.of(), null, null, false));
        GithubOauth2UserService service = new GithubOauth2UserService(delegate, appUserRepository, adminPolicy);

        OAuth2User rawGithubUser = new DefaultOAuth2User(List.of(), Map.of("id", 123), "id");
        OAuth2UserRequest request = mock(OAuth2UserRequest.class);
        when(delegate.loadUser(request)).thenReturn(rawGithubUser);

        assertThatThrownBy(() -> service.loadUser(request))
                .isInstanceOf(OAuth2AuthenticationException.class);
    }
}
