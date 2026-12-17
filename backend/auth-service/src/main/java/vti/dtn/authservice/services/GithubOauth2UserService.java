package vti.dtn.authservice.services;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vti.dtn.authservice.common.AuthProvider;
import vti.dtn.authservice.common.Role;
import vti.dtn.authservice.entities.AppUser;
import vti.dtn.authservice.policies.AdminPolicy;
import vti.dtn.authservice.repositories.AppUserRepository;

import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service(GithubOauth2UserService.USER_SERVICE_NAME)
public class GithubOauth2UserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {
    public static final String USER_SERVICE_NAME = "githubOauth2UserService";

    private final OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate;
    private final AppUserRepository appUserRepository;
    private final AdminPolicy adminPolicy;

    @Autowired
    public GithubOauth2UserService(AppUserRepository appUserRepository, AdminPolicy adminPolicy) {
        this(new org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService(),
                appUserRepository, adminPolicy);
    }

    GithubOauth2UserService(OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate,
                            AppUserRepository appUserRepository,
                            AdminPolicy adminPolicy) {
        this.delegate = delegate;
        this.appUserRepository = appUserRepository;
        this.adminPolicy = adminPolicy;
    }

    @Override
    @Transactional
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User githubUser = delegate.loadUser(userRequest);
        Map<String, Object> attributes = githubUser.getAttributes();
        Object id = attributes.get("id");
        String githubId = id == null ? null : String.valueOf(id);
        String login = stringAttribute(attributes, "login");
        if (githubId == null || login == null || login.isBlank()) {
            throw new OAuth2AuthenticationException(new OAuth2Error("invalid_user_info"),
                    "GitHub did not return the required id and login attributes");
        }

        AppUser user = appUserRepository.findByProviderAndProviderUserId(AuthProvider.GITHUB, githubId)
                .orElse(null);
        String displayName = stringAttribute(attributes, "name");
        String email = stringAttribute(attributes, "email");
        String avatarUrl = stringAttribute(attributes, "avatar_url");

        Set<Role> roles = resolveRoles(user, login);

        if (user == null) {
            user = AppUser.github(uniqueUsername(login, githubId), githubId, displayName, email, avatarUrl, roles);
            log.info("Creating account for GitHub user '{}'", login);
        } else {
            if (!user.isEnabled()) {
                throw new OAuth2AuthenticationException(new OAuth2Error("account_disabled"),
                        "Account is disabled");
            }
            user.updateGithubProfile(displayName, email, avatarUrl, roles);
        }
        user = appUserRepository.save(user);

        Map<String, Object> userAttributes = new LinkedHashMap<>();
        userAttributes.put("sub", user.getId().toString());
        userAttributes.put("preferred_username", user.getUsername());
        userAttributes.put("login", login);
        if (displayName != null) {
            userAttributes.put("name", displayName);
        }
        if (email != null) {
            userAttributes.put("email", email);
        }
        if (avatarUrl != null) {
            userAttributes.put("picture", avatarUrl);
        }

        List<SimpleGrantedAuthority> authorities = user.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.name()))
                .toList();
        return new DefaultOAuth2User(authorities, userAttributes, "sub");
    }

    private Set<Role> resolveRoles(AppUser existingUser, String login) {
        EnumSet<Role> roles = existingUser == null || existingUser.getRoles().isEmpty()
                ? EnumSet.of(Role.USER)
                : EnumSet.copyOf(existingUser.getRoles());
        roles.add(Role.USER);
        if (adminPolicy.isAdminGithubLogin(login)) {
            roles.add(Role.ADMIN);
        }
        return roles;
    }

    private String uniqueUsername(String login, String githubId) {
        if (!appUserRepository.existsByUsername(login)) {
            return login;
        }
        String candidate = login + "-" + githubId;
        return candidate.length() <= 100 ? candidate : candidate.substring(0, 100);
    }

    private static String stringAttribute(Map<String, Object> attributes, String name) {
        Object value = attributes.get(name);
        return value instanceof String string ? string : null;
    }
}
