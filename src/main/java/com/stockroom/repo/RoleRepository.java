package com.stockroom.repo;
import com.stockroom.model.*; import java.util.Optional; import org.springframework.data.jpa.repository.JpaRepository;
public interface RoleRepository extends JpaRepository<RoleDefinition,Long> { Optional<RoleDefinition> findByName(Role name); }
