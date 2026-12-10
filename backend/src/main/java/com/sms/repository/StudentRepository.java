package com.sms.repository;

import com.sms.domain.entity.Student;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByAdminId(Long adminId);

    List<Student> findByCourseId(Long courseId);

    List<Student> findByCourseIdAndSessionYearId(Long courseId, Long sessionYearId);

    List<Student> findAllByOrderByIdDesc();

    long countByCourseId(Long courseId);

    long countBySessionYearId(Long sessionYearId);
}
