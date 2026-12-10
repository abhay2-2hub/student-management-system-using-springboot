package com.sms.repository;

import com.sms.domain.entity.Subject;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubjectRepository extends JpaRepository<Subject, Long> {

    List<Subject> findByCourseId(Long courseId);

    List<Subject> findByStaffId(Long staffId);

    List<Subject> findAllByOrderByIdDesc();

    long countByCourseId(Long courseId);

    long countByStaffId(Long staffId);
}
