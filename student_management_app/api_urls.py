from django.urls import path

from . import api_views

urlpatterns = [
    path("login/", api_views.api_login, name="api_login"),
    path("me/", api_views.api_me, name="api_me"),

    # HOD
    path("hod/dashboard/", api_views.hod_dashboard, name="api_hod_dashboard"),
    path("hod/staff/", api_views.hod_staff_list, name="api_hod_staff_list"),
    path("hod/staff/<int:admin_id>/", api_views.hod_staff_detail, name="api_hod_staff_detail"),
    path("hod/students/", api_views.hod_student_list, name="api_hod_student_list"),
    path("hod/students/<int:admin_id>/", api_views.hod_student_detail, name="api_hod_student_detail"),
    path("hod/courses/", api_views.hod_course_list, name="api_hod_course_list"),
    path("hod/courses/<int:course_id>/", api_views.hod_course_detail, name="api_hod_course_detail"),
    path("hod/subjects/", api_views.hod_subject_list, name="api_hod_subject_list"),
    path("hod/subjects/<int:subject_id>/", api_views.hod_subject_detail, name="api_hod_subject_detail"),
    path("hod/sessions/", api_views.hod_session_list, name="api_hod_session_list"),
    path("hod/sessions/<int:session_id>/", api_views.hod_session_detail, name="api_hod_session_detail"),
    path("hod/attendance/", api_views.hod_attendance_dates, name="api_hod_attendance_dates"),
    path("hod/attendance/<int:attendance_id>/", api_views.hod_attendance_detail, name="api_hod_attendance_detail"),
    path("hod/leaves/students/", api_views.hod_student_leaves, name="api_hod_student_leaves"),
    path("hod/leaves/students/<int:leave_id>/", api_views.hod_student_leave_action, name="api_hod_student_leave_action"),
    path("hod/leaves/staff/", api_views.hod_staff_leaves, name="api_hod_staff_leaves"),
    path("hod/leaves/staff/<int:leave_id>/", api_views.hod_staff_leave_action, name="api_hod_staff_leave_action"),
    path("hod/feedback/students/", api_views.hod_student_feedback, name="api_hod_student_feedback"),
    path("hod/feedback/students/<int:feedback_id>/", api_views.hod_student_feedback_reply, name="api_hod_student_feedback_reply"),
    path("hod/feedback/staff/", api_views.hod_staff_feedback, name="api_hod_staff_feedback"),
    path("hod/feedback/staff/<int:feedback_id>/", api_views.hod_staff_feedback_reply, name="api_hod_staff_feedback_reply"),

    # Staff
    path("staff/dashboard/", api_views.staff_dashboard, name="api_staff_dashboard"),
    path("staff/meta/", api_views.staff_meta, name="api_staff_meta"),
    path("staff/students/", api_views.staff_students, name="api_staff_students"),
    path("staff/attendance/", api_views.staff_attendance, name="api_staff_attendance"),
    path("staff/attendance/<int:attendance_id>/", api_views.staff_attendance_detail, name="api_staff_attendance_detail"),
    path("staff/results/", api_views.staff_results, name="api_staff_results"),
    path("staff/leaves/", api_views.staff_leaves, name="api_staff_leaves"),
    path("staff/feedback/", api_views.staff_feedback, name="api_staff_feedback"),

    # Student
    path("student/dashboard/", api_views.student_dashboard, name="api_student_dashboard"),
    path("student/subjects/", api_views.student_subjects, name="api_student_subjects"),
    path("student/attendance/", api_views.student_attendance, name="api_student_attendance"),
    path("student/results/", api_views.student_results, name="api_student_results"),
    path("student/leaves/", api_views.student_leaves, name="api_student_leaves"),
    path("student/feedback/", api_views.student_feedback, name="api_student_feedback"),
]
