package vti.dtn.authservice.controllers;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import vti.dtn.authservice.common.Role;
import vti.dtn.authservice.dtos.UserResponse;
import vti.dtn.authservice.entities.AppUser;
import vti.dtn.authservice.repositories.AppUserRepository;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@RequiredArgsConstructor
@RestController
public class UserController {
    private final AppUserRepository appUserRepository;

    @GetMapping("/api/users/me")
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = parseUserId(jwt.getSubject());
        return appUserRepository.findById(userId).map(UserResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    @GetMapping("/api/admin/users")
    public List<UserResponse> listUsers() {
        return appUserRepository.findAll(Sort.by(Sort.Direction.ASC, "createdAt")).stream()
                .map(UserResponse::from)
                .toList();
    }

    @PutMapping("/api/admin/users/{id}/roles")
    @Transactional
    public UserResponse updateRoles(@PathVariable UUID id,
                                    @Valid @RequestBody UpdateRolesRequest request,
                                    @AuthenticationPrincipal Jwt jwt) {
        if (id.toString().equals(jwt.getSubject())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot change your own roles");
        }
        AppUser user = appUserRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        EnumSet<Role> roles = EnumSet.copyOf(request.roles());
        roles.add(Role.USER);
        user.updateRoles(roles);
        return UserResponse.from(appUserRepository.save(user));
    }

    private static UUID parseUserId(String subject) {
        try {
            return UUID.fromString(subject);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }
    }

    public record UpdateRolesRequest(@NotEmpty Set<Role> roles) {
    }
}
