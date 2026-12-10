package com.sms.service;

import com.sms.dto.request.FeedbackRequest;
import com.sms.dto.request.LeaveApplyRequest;
import com.sms.dto.request.SaveResultRequest;
import com.sms.dto.request.TakeAttendanceRequest;
import com.sms.dto.request.UpdateAttendanceRequest;
import com.sms.dto.response.AttendanceDetailDto;
import com.sms.dto.response.AttendanceSummaryDto;
import com.sms.dto.response.FeedbackDto;
import com.sms.dto.response.ItemsResponse;
import com.sms.dto.response.LeaveReportDto;
import com.sms.dto.response.StaffDashboardDto;
import com.sms.dto.response.StaffMetaDto;
import com.sms.dto.response.StaffResultDto;
import com.sms.dto.response.StaffStudentRowDto;
import java.util.Map;

/**
 * Service contract for staff workspace operations, enforcing strict subject ownership.
 */
public interface StaffService {

    StaffDashboardDto getDashboard(Long staffUserId);

    StaffMetaDto getMeta(Long staffUserId);

    ItemsResponse<StaffStudentRowDto> getStudents(Long staffUserId, Long subjectId, Long sessionYearId);

    ItemsResponse<AttendanceSummaryDto> getAttendanceDates(Long staffUserId, Long subjectId, Long sessionYearId);

    Map<String, Object> takeAttendance(Long staffUserId, TakeAttendanceRequest request);

    AttendanceDetailDto getAttendanceDetail(Long staffUserId, Long attendanceId);

    Map<String, Object> updateAttendance(Long staffUserId, Long attendanceId, UpdateAttendanceRequest request);

    ItemsResponse<StaffResultDto> getResults(Long staffUserId);

    Map<String, Object> saveResult(Long staffUserId, SaveResultRequest request);

    ItemsResponse<LeaveReportDto> getLeaves(Long staffUserId);

    Map<String, Object> applyLeave(Long staffUserId, LeaveApplyRequest request);

    ItemsResponse<FeedbackDto> getFeedback(Long staffUserId);

    Map<String, Object> submitFeedback(Long staffUserId, FeedbackRequest request);
}
