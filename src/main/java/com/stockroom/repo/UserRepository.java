package com.stockroom.repo;

import com.stockroom.model.AppUser;
import com.stockroom.model.Role;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByEmail(String email);
    Optional<AppUser> findByEmailIgnoreCase(String email);
    Optional<AppUser> findFirstByRole_Name(Role role);
    boolean existsByEmailIgnoreCase(String email);
}
