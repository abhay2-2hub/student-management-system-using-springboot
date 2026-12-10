package com.sms.repository;

import com.sms.domain.entity.AdminHod;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminHodRepository extends JpaRepository<AdminHod, Long> {

    Optional<AdminHod> findByAdminId(Long adminId);
}
