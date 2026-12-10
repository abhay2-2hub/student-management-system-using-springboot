package com.sms.service;

import com.sms.dto.request.FeedbackRequest;
import com.sms.dto.request.LeaveApplyRequest;
import com.sms.dto.response.FeedbackDto;
import com.sms.dto.response.ItemsResponse;
import com.sms.dto.response.LeaveReportDto;
import com.sms.dto.response.StudentAttendanceRowDto;
import com.sms.dto.response.StudentDashboardDto;
import com.sms.dto.response.StudentResultRowDto;
import com.sms.dto.response.StudentSubjectDto;
import java.util.Map;

/**
 * Service interface for student portal operations.
 */
public interface StudentService {

    StudentDashboardDto getDashboard(Long userId);

    ItemsResponse<StudentSubjectDto> getSubjects(Long userId);

    ItemsResponse<StudentAttendanceRowDto> getAttendance(
            Long userId,
            Long subjectId,
            String startDate,
            String endDate
    );

    ItemsResponse<StudentResultRowDto> getResults(Long userId);

    ItemsResponse<LeaveReportDto> getLeaves(Long userId);

    Map<String, Object> applyLeave(Long userId, LeaveApplyRequest request);

    ItemsResponse<FeedbackDto> getFeedback(Long userId);

    Map<String, Object> submitFeedback(Long userId, FeedbackRequest request);
}
