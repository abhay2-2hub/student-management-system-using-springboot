package com.sms.repository;

import com.sms.domain.entity.FeedbackStudent;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FeedbackStudentRepository extends JpaRepository<FeedbackStudent, Long> {

    List<FeedbackStudent> findByStudentIdOrderByIdDesc(Long studentId);

    List<FeedbackStudent> findAllByOrderByIdDesc();
}
