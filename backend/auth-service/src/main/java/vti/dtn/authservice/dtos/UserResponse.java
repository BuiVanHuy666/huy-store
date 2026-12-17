package vti.dtn.authservice.dtos;

import vti.dtn.authservice.common.AuthProvider;
import vti.dtn.authservice.common.Role;
import vti.dtn.authservice.entities.AppUser;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String username,
        String displayName,
        String email,
        String avatarUrl,
        AuthProvider provider,
        Set<Role> roles,
        Instant createdAt,
        Instant lastLoginAt) {
    public static UserResponse from(AppUser user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getDisplayName(),
                user.getEmail(),
                user.getAvatarUrl(),
                user.getProvider(),
                user.getRoles(),
                user.getCreatedAt(),
                user.getLastLoginAt()
        );
    }
}