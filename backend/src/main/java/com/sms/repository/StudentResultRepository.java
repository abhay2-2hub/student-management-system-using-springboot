package com.sms.repository;

import com.sms.domain.entity.StudentResult;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentResultRepository extends JpaRepository<StudentResult, Long> {

    Optional<StudentResult> findByStudentIdAndSubjectId(Long studentId, Long subjectId);

    List<StudentResult> findByStudentIdOrderByIdDesc(Long studentId);

    List<StudentResult> findBySubjectStaffId(Long staffId);

    List<StudentResult> findBySubjectId(Long subjectId);
}
