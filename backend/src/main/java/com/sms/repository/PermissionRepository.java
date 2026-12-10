package com.sms.repository;

import com.sms.domain.entity.Permission;
import com.sms.domain.enums.PermissionName;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PermissionRepository extends JpaRepository<Permission, Long> {

    Optional<Permission> findByName(PermissionName name);
}
