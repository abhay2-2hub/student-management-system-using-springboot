package com.sms.repository;

import com.sms.domain.entity.Attendance;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    List<Attendance> findBySubjectIdAndSessionYearIdOrderByAttendanceDateDesc(Long subjectId, Long sessionYearId);

    List<Attendance> findBySubjectIdOrderByAttendanceDateDesc(Long subjectId);

    List<Attendance> findBySubjectStaffId(Long staffId);

    Optional<Attendance> findBySubjectIdAndAttendanceDateAndSessionYearId(
            Long subjectId,
            LocalDate attendanceDate,
            Long sessionYearId
    );

    long countBySubjectId(Long subjectId);
}
