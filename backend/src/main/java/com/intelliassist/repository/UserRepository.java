package com.intelliassist.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.intelliassist.entity.Role;
import com.intelliassist.entity.User;

/**
 * Spring Data JPA generates the implementation at runtime.
 * Method names like findByEmailIgnoreCase are parsed into SQL automatically ("derived queries").
 */
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<User> findByRoleOrderByCreatedAtDesc(Role role);

    long countByRole(Role role);

    long countByRoleAndCreatedAtAfter(Role role, Instant after);
}
