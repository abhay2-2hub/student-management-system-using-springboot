package com.sms.service;

import com.sms.dto.request.CourseRequest;
import com.sms.dto.request.CreateStaffRequest;
import com.sms.dto.request.CreateStudentRequest;
import com.sms.dto.request.FeedbackReplyRequest;
import com.sms.dto.request.SessionYearRequest;
import com.sms.dto.request.SubjectRequest;
import com.sms.dto.request.UpdateStaffRequest;
import com.sms.dto.request.UpdateStudentRequest;
import com.sms.dto.response.AttendanceDetailDto;
import com.sms.dto.response.AttendanceSummaryDto;
import com.sms.dto.response.CourseDto;
import com.sms.dto.response.FeedbackDto;
import com.sms.dto.response.HodDashboardDto;
import com.sms.dto.response.LeaveReportDto;
import com.sms.dto.response.SessionYearDto;
import com.sms.dto.response.StaffDto;
import com.sms.dto.response.StudentDto;
import com.sms.dto.response.SubjectDto;
import java.util.List;
import java.util.Map;
import org.springframework.web.multipart.MultipartFile;

/**
 * Service interface for Head of Department (HOD) administration operations.
 */
public interface HodService {

    HodDashboardDto getDashboard();

    List<StaffDto> listStaff();

    StaffDto createStaff(CreateStaffRequest request);

    StaffDto updateStaff(Long adminId, UpdateStaffRequest request);

    void deleteStaff(Long adminId);

    List<StudentDto> listStudents();

    StudentDto createStudent(CreateStudentRequest request, MultipartFile profilePic);

    StudentDto updateStudent(Long adminId, UpdateStudentRequest request, MultipartFile profilePic);

    void deleteStudent(Long adminId);

    List<CourseDto> listCourses();

    CourseDto createCourse(CourseRequest request);

    CourseDto updateCourse(Long courseId, CourseRequest request);

    void deleteCourse(Long courseId);

    List<SubjectDto> listSubjects();

    SubjectDto createSubject(SubjectRequest request);

    SubjectDto updateSubject(Long subjectId, SubjectRequest request);

    void deleteSubject(Long subjectId);

    List<SessionYearDto> listSessions();

    SessionYearDto createSession(SessionYearRequest request);

    SessionYearDto updateSession(Long sessionId, SessionYearRequest request);

    void deleteSession(Long sessionId);

    List<AttendanceSummaryDto> listAttendance(Long subjectId, Long sessionYearId);

    AttendanceDetailDto getAttendanceDetail(Long attendanceId);

    List<LeaveReportDto> listStudentLeaves();

    Map<String, Object> approveStudentLeave(Long leaveId);

    Map<String, Object> rejectStudentLeave(Long leaveId);

    List<LeaveReportDto> listStaffLeaves();

    Map<String, Object> approveStaffLeave(Long leaveId);

    Map<String, Object> rejectStaffLeave(Long leaveId);

    List<FeedbackDto> listStudentFeedback();

    Map<String, Object> replyStudentFeedback(Long feedbackId, FeedbackReplyRequest request);

    List<FeedbackDto> listStaffFeedback();

    Map<String, Object> replyStaffFeedback(Long feedbackId, FeedbackReplyRequest request);
}
