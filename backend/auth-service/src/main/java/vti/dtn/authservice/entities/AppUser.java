package vti.dtn.authservice.entities;

import jakarta.persistence.*;
import lombok.Getter;
import vti.dtn.authservice.common.AuthProvider;
import vti.dtn.authservice.common.Role;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "app_user")
@Getter
public class AppUser {
    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(name = "display_name")
    private String displayName;

    private String email;

    @Column(name = "avatar_url")
    private String avatarUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AuthProvider provider;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "app_user_role", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "role")
    private Set<Role> roles = EnumSet.noneOf(Role.class);

    @Column(name = "provider_user_id")
    private String providerUserId;

    @Column(name = "password_hash")
    private String passwordHash;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    protected AppUser() {
    }

    public static AppUser github(String username, String providerUserId, String displayName,
                                 String email, String avatarUrl, Set<Role> roles) {
        AppUser user = new AppUser();
        user.id = UUID.randomUUID();
        user.username = username;
        user.provider = AuthProvider.GITHUB;
        user.providerUserId = providerUserId;
        user.createdAt = Instant.now();
        user.updateGithubProfile(displayName, email, avatarUrl, roles);
        return user;
    }

    public void updateGithubProfile(String displayName, String email, String avatarUrl, Set<Role> roles) {
        this.displayName = displayName;
        this.email = email;
        this.avatarUrl = avatarUrl;
        this.roles = roles.isEmpty() ? EnumSet.noneOf(Role.class) : EnumSet.copyOf(roles);
        this.lastLoginAt = Instant.now();
    }

    public void updateRoles(Set<Role> roles) {
        this.roles = roles == null || roles.isEmpty() ? EnumSet.of(Role.USER) : EnumSet.copyOf(roles);
    }
}
