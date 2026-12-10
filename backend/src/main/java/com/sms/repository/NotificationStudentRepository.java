package com.sms.repository;

import com.sms.domain.entity.NotificationStudent;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationStudentRepository extends JpaRepository<NotificationStudent, Long> {

    List<NotificationStudent> findByStudentIdOrderByIdDesc(Long studentId);
}
