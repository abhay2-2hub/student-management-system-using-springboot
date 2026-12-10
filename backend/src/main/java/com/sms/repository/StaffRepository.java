package com.sms.repository;

import com.sms.domain.entity.Staff;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StaffRepository extends JpaRepository<Staff, Long> {

    Optional<Staff> findByAdminId(Long adminId);

    List<Staff> findAllByOrderByIdDesc();
}
