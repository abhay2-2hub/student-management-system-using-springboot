package com.sms.repository;

import com.sms.domain.entity.LeaveReportStudent;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeaveReportStudentRepository extends JpaRepository<LeaveReportStudent, Long> {

    List<LeaveReportStudent> findByStudentIdOrderByIdDesc(Long studentId);

    List<LeaveReportStudent> findAllByOrderByIdDesc();

    long countByStudentIdAndLeaveStatus(Long studentId, int leaveStatus);
}
