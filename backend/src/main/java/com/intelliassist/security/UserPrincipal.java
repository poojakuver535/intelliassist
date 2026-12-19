package com.intelliassist.security;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.intelliassist.entity.Role;
import com.intelliassist.entity.User;

/**
 * Adapter between our User entity and Spring Security's UserDetails interface.
 * Spring Security stores this object in the SecurityContext for the current request,
 * and controllers can receive it with @AuthenticationPrincipal.
 */
public record UserPrincipal(Long id, String email, String password, String fullName, Role role) implements UserDetails {

    public static UserPrincipal from(User user) {
        return new UserPrincipal(user.getId(), user.getEmail(), user.getPassword(), user.getFullName(), user.getRole());
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        // hasRole("ADMIN") in SecurityConfig checks for the authority "ROLE_ADMIN"
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return email;
    }
}
