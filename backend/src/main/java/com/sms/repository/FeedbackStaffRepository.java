package com.sms.repository;

import com.sms.domain.entity.FeedbackStaff;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FeedbackStaffRepository extends JpaRepository<FeedbackStaff, Long> {

    List<FeedbackStaff> findByStaffIdOrderByIdDesc(Long staffId);

    List<FeedbackStaff> findAllByOrderByIdDesc();
}
