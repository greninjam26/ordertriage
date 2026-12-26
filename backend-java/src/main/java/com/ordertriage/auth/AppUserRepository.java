package com.ordertriage.auth;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    // lower() matches the unique index on lower(email), so letter case does not
    // matter.
    @EntityGraph(attributePaths = "roles")
    @Query("SELECT u FROM AppUser u WHERE lower(u.email) = lower(:email)")
    Optional<AppUser> findByEmail(String email);

    @EntityGraph(attributePaths = "roles")
    List<AppUser> findByTenantIdOrderByDisplayName(Long tenantId);
}