package com.sms.repository;

import com.sms.domain.entity.AttendanceReport;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttendanceReportRepository extends JpaRepository<AttendanceReport, Long> {

    List<AttendanceReport> findByAttendanceId(Long attendanceId);

    List<AttendanceReport> findByStudentIdOrderByAttendanceAttendanceDateDesc(Long studentId);

    List<AttendanceReport> findByStudentIdAndAttendanceSubjectIdOrderByAttendanceAttendanceDateDesc(
            Long studentId,
            Long subjectId
    );

    Optional<AttendanceReport> findByAttendanceIdAndStudentId(Long attendanceId, Long studentId);

    long countByStudentIdAndStatusTrue(Long studentId);

    long countByStudentIdAndStatusFalse(Long studentId);

    long countByStudentId(Long studentId);
}
