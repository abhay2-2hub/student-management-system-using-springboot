package com.sms.repository;

import com.sms.domain.entity.NotificationStaff;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationStaffRepository extends JpaRepository<NotificationStaff, Long> {

    List<NotificationStaff> findByStaffIdOrderByIdDesc(Long staffId);
}
