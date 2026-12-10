package com.sms.repository;

import com.sms.domain.entity.LeaveReportStaff;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeaveReportStaffRepository extends JpaRepository<LeaveReportStaff, Long> {

    List<LeaveReportStaff> findByStaffIdOrderByIdDesc(Long staffId);

    List<LeaveReportStaff> findAllByOrderByIdDesc();

    long countByStaffIdAndLeaveStatus(Long staffId, int leaveStatus);
}
