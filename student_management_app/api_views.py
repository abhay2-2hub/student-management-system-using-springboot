import datetime
import json
from functools import wraps

from django.core import signing
from django.core.files.storage import FileSystemStorage
from django.db import IntegrityError
from django.http import JsonResponse
from django.views.decorators.csrf import csrf_exempt

from student_management_app.EmailBackEnd import EmailBackEnd
from student_management_app.models import (
    Attendance,
    AttendanceReport,
    Courses,
    CustomUser,
    FeedBackStaffs,
    FeedBackStudent,
    LeaveReportStaff,
    LeaveReportStudent,
    SessionYearModel,
    Staffs,
    StudentResult,
    Students,
    Subjects,
)

TOKEN_SALT = "sms-api-token-v1"
TOKEN_MAX_AGE = 60 * 60 * 24 * 7

ROLE_NAMES = {
    "1": "HOD",
    "2": "Staff",
    "3": "Student",
}


def _json_error(message, status=400):
    return JsonResponse({"error": message}, status=status)


def _parse_body(request):
    if request.content_type and "multipart/form-data" in request.content_type:
        return request.POST
    if not request.body:
        return {}
    try:
        return json.loads(request.body.decode("utf-8"))
    except (ValueError, UnicodeDecodeError):
        return {}


def _issue_token(user):
    payload = {
        "uid": user.id,
        "ut": str(user.user_type),
        "pv": user.password[:12],
    }
    return signing.dumps(payload, salt=TOKEN_SALT)


def _resolve_user_from_request(request):
    header = request.META.get("HTTP_AUTHORIZATION", "")
    if not header.startswith("Bearer "):
        return None
    token = header[7:].strip()
    if not token:
        return None
    try:
        data = signing.loads(token, salt=TOKEN_SALT, max_age=TOKEN_MAX_AGE)
        user = CustomUser.objects.get(id=data["uid"])
    except (signing.BadSignature, signing.SignatureExpired, CustomUser.DoesNotExist, KeyError):
        return None
    if user.password[:12] != data.get("pv"):
        return None
    return user


def api_auth(roles=None):
    def decorator(view_func):
        @csrf_exempt
        @wraps(view_func)
        def wrapped(request, *args, **kwargs):
            user = _resolve_user_from_request(request)
            if user is None:
                return _json_error("Authentication required.", status=401)
            if roles and str(user.user_type) not in roles:
                return _json_error("Permission denied.", status=403)
            request.api_user = user
            return view_func(request, *args, **kwargs)

        return wrapped

    return decorator


def _serialize_user(user):
    ut = str(user.user_type)
    return {
        "id": user.id,
        "username": user.username,
        "email": user.email,
        "first_name": user.first_name,
        "last_name": user.last_name,
        "full_name": f"{user.first_name} {user.last_name}".strip() or user.username,
        "user_type": ut,
        "role": ROLE_NAMES.get(ut, "User"),
        "last_login": user.last_login.isoformat() if user.last_login else None,
        "date_joined": user.date_joined.isoformat() if user.date_joined else None,
    }


def _serialize_session(session):
    return {
        "id": session.id,
        "session_start_year": str(session.session_start_year),
        "session_end_year": str(session.session_end_year),
        "label": f"{session.session_start_year} to {session.session_end_year}",
    }


def _serialize_student(student):
    pic = str(student.profile_pic or "")
    if pic and not pic.startswith("/") and not pic.startswith("http"):
        pic = f"/media/{pic}"
    return {
        "id": student.id,
        "admin_id": student.admin.id,
        "first_name": student.admin.first_name,
        "last_name": student.admin.last_name,
        "full_name": f"{student.admin.first_name} {student.admin.last_name}".strip(),
        "username": student.admin.username,
        "email": student.admin.email,
        "address": student.address,
        "gender": student.gender,
        "profile_pic": pic or None,
        "course_id": student.course_id.id,
        "course_name": student.course_id.course_name,
        "session_year_id": student.session_year_id.id,
        "session_label": f"{student.session_year_id.session_start_year} to {student.session_year_id.session_end_year}",
        "last_login": student.admin.last_login.isoformat() if student.admin.last_login else None,
        "date_joined": student.admin.date_joined.isoformat() if student.admin.date_joined else None,
    }


def _serialize_staff(staff):
    return {
        "id": staff.id,
        "admin_id": staff.admin.id,
        "first_name": staff.admin.first_name,
        "last_name": staff.admin.last_name,
        "full_name": f"{staff.admin.first_name} {staff.admin.last_name}".strip(),
        "username": staff.admin.username,
        "email": staff.admin.email,
        "address": staff.address,
        "last_login": staff.admin.last_login.isoformat() if staff.admin.last_login else None,
        "date_joined": staff.admin.date_joined.isoformat() if staff.admin.date_joined else None,
    }


@csrf_exempt
def api_login(request):
    if request.method != "POST":
        return _json_error("Method not allowed.", status=405)

    data = _parse_body(request)
    email = (data.get("email") or "").strip()
    password = data.get("password") or ""
    if not email or not password:
        return _json_error("Email and password are required.", status=400)

    user = EmailBackEnd.authenticate(request, username=email, password=password)
    if user is None:
        return _json_error("Invalid email or password.", status=401)

    return JsonResponse({
        "token": _issue_token(user),
        "user": _serialize_user(user),
    })


@api_auth()
def api_me(request):
    user = request.api_user
    ut = str(user.user_type)

    if request.method == "GET":
        payload = _serialize_user(user)
        if ut == "2":
            staff = Staffs.objects.filter(admin=user).first()
            payload["address"] = staff.address if staff else ""
        elif ut == "3":
            student = Students.objects.select_related("course_id", "session_year_id").filter(admin=user).first()
            if student:
                payload["address"] = student.address
                payload["gender"] = student.gender
                payload["course_name"] = student.course_id.course_name
                payload["session_label"] = f"{student.session_year_id.session_start_year} to {student.session_year_id.session_end_year}"
        return JsonResponse({"user": payload})

    if request.method == "PUT":
        data = _parse_body(request)
        first_name = (data.get("first_name") or "").strip()
        last_name = (data.get("last_name") or "").strip()
        password = data.get("password") or ""
        address = (data.get("address") or "").strip()

        if first_name:
            user.first_name = first_name
        if last_name:
            user.last_name = last_name
        if password:
            user.set_password(password)
        user.save()

        if ut == "2":
            staff, _ = Staffs.objects.get_or_create(admin=user)
            staff.address = address
            staff.save()
        elif ut == "3":
            student = Students.objects.filter(admin=user).first()
            if student:
                student.address = address
                student.save()

        return JsonResponse({
            "message": "Profile updated.",
            "token": _issue_token(user),
            "user": _serialize_user(user),
        })

    return _json_error("Method not allowed.", status=405)


# ---------- HOD endpoints ----------

@api_auth(roles=["1"])
def hod_dashboard(request):
    if request.method != "GET":
        return _json_error("Method not allowed.", status=405)

    courses = list(Courses.objects.all())
    subjects = list(Subjects.objects.select_related("course_id", "staff_id"))
    staffs = list(Staffs.objects.select_related("admin"))
    students = list(Students.objects.select_related("admin", "course_id"))

    course_breakdown = []
    for c in courses:
        course_breakdown.append({
            "id": c.id,
            "name": c.course_name,
            "subjects": sum(1 for s in subjects if s.course_id_id == c.id),
            "students": sum(1 for st in students if st.course_id_id == c.id),
        })

    subject_breakdown = [
        {
            "id": s.id,
            "name": s.subject_name,
            "course_name": s.course_id.course_name,
            "students": sum(1 for st in students if st.course_id_id == s.course_id_id),
        }
        for s in subjects
    ]

    staff_activity = []
    for stf in staffs:
        stf_subject_ids = [s.id for s in subjects if s.staff_id_id == stf.admin_id]
        sessions_taken = Attendance.objects.filter(subject_id_id__in=stf_subject_ids).count()
        leaves = LeaveReportStaff.objects.filter(staff_id=stf, leave_status=1).count()
        staff_activity.append({
            "name": f"{stf.admin.first_name} {stf.admin.last_name}".strip(),
            "attendance_sessions": sessions_taken,
            "approved_leaves": leaves,
        })

    student_activity = []
    for stu in students:
        present = AttendanceReport.objects.filter(student_id=stu, status=True).count()
        absent = AttendanceReport.objects.filter(student_id=stu, status=False).count()
        leaves = LeaveReportStudent.objects.filter(student_id=stu, leave_status=1).count()
        student_activity.append({
            "name": f"{stu.admin.first_name} {stu.admin.last_name}".strip(),
            "present": present,
            "absent_or_leave": absent + leaves,
        })

    return JsonResponse({
        "counts": {
            "students": len(students),
            "staff": len(staffs),
            "courses": len(courses),
            "subjects": len(subjects),
            "pending_student_leaves": LeaveReportStudent.objects.filter(leave_status=0).count(),
            "pending_staff_leaves": LeaveReportStaff.objects.filter(leave_status=0).count(),
            "unreplied_student_feedback": FeedBackStudent.objects.filter(feedback_reply="").count(),
            "unreplied_staff_feedback": FeedBackStaffs.objects.filter(feedback_reply="").count(),
        },
        "course_breakdown": course_breakdown,
        "subject_breakdown": subject_breakdown,
        "staff_activity": staff_activity,
        "student_activity": student_activity,
    })


@api_auth(roles=["1"])
def hod_staff_list(request):
    if request.method == "GET":
        staffs = Staffs.objects.select_related("admin").order_by("id")
        return JsonResponse({"items": [_serialize_staff(s) for s in staffs]})

    if request.method == "POST":
        data = _parse_body(request)
        first_name = (data.get("first_name") or "").strip()
        last_name = (data.get("last_name") or "").strip()
        username = (data.get("username") or "").strip()
        email = (data.get("email") or "").strip()
        password = data.get("password") or ""
        address = (data.get("address") or "").strip()

        if not all([first_name, last_name, username, email, password]):
            return _json_error("First name, last name, username, email, and password are required.")
        if CustomUser.objects.filter(email=email).exists():
            return _json_error("A user with this email already exists.")
        if CustomUser.objects.filter(username=username).exists():
            return _json_error("A user with this username already exists.")

        try:
            user = CustomUser.objects.create_user(
                username=username,
                password=password,
                email=email,
                first_name=first_name,
                last_name=last_name,
                user_type="2",
            )
            staff, _ = Staffs.objects.get_or_create(admin=user)
            staff.address = address
            staff.save()
            return JsonResponse({"item": _serialize_staff(staff)}, status=201)
        except IntegrityError:
            return _json_error("Could not create staff record.")

    return _json_error("Method not allowed.", status=405)


@api_auth(roles=["1"])
def hod_staff_detail(request, admin_id):
    staff = Staffs.objects.select_related("admin").filter(admin_id=admin_id).first()
    if not staff:
        return _json_error("Staff member not found.", status=404)

    if request.method == "PUT":
        data = _parse_body(request)
        user = staff.admin
        email = (data.get("email") or user.email).strip()
        username = (data.get("username") or user.username).strip()

        if CustomUser.objects.exclude(id=user.id).filter(email=email).exists():
            return _json_error("Email is already in use.")
        if CustomUser.objects.exclude(id=user.id).filter(username=username).exists():
            return _json_error("Username is already in use.")

        user.first_name = (data.get("first_name") or user.first_name).strip()
        user.last_name = (data.get("last_name") or user.last_name).strip()
        user.email = email
        user.username = username
        user.save()

        staff.address = (data.get("address") if "address" in data else staff.address).strip()
        staff.save()
        return JsonResponse({"item": _serialize_staff(staff)})

    if request.method == "DELETE":
        staff.admin.delete()
        return JsonResponse({"deleted": True})

    return _json_error("Method not allowed.", status=405)


@api_auth(roles=["1"])
def hod_student_list(request):
    if request.method == "GET":
        students = Students.objects.select_related("admin", "course_id", "session_year_id").order_by("id")
        return JsonResponse({"items": [_serialize_student(s) for s in students]})

    if request.method == "POST":
        data = _parse_body(request)
        first_name = (data.get("first_name") or "").strip()
        last_name = (data.get("last_name") or "").strip()
        username = (data.get("username") or "").strip()
        email = (data.get("email") or "").strip()
        password = data.get("password") or ""
        address = (data.get("address") or "").strip()
        gender = (data.get("gender") or "Male").strip()
        course_id = data.get("course_id")
        session_year_id = data.get("session_year_id")

        if not all([first_name, last_name, username, email, password, course_id, session_year_id]):
            return _json_error("All student fields including course and session year are required.")
        if CustomUser.objects.filter(email=email).exists():
            return _json_error("A user with this email already exists.")
        if CustomUser.objects.filter(username=username).exists():
            return _json_error("A user with this username already exists.")

        course = Courses.objects.filter(id=course_id).first()
        session = SessionYearModel.objects.filter(id=session_year_id).first()
        if not course or not session:
            return _json_error("Invalid course or session year.")

        profile_pic_url = ""
        if request.FILES.get("profile_pic"):
            pic_file = request.FILES["profile_pic"]
            fs = FileSystemStorage()
            filename = fs.save(pic_file.name, pic_file)
            profile_pic_url = fs.url(filename)

        user = CustomUser.objects.create_user(
            username=username,
            password=password,
            email=email,
            first_name=first_name,
            last_name=last_name,
            user_type="3",
        )
        student, _ = Students.objects.update_or_create(
            admin=user,
            defaults={
                "address": address,
                "gender": gender,
                "course_id": course,
                "session_year_id": session,
                "profile_pic": profile_pic_url,
            },
        )
        return JsonResponse({"item": _serialize_student(student)}, status=201)

    return _json_error("Method not allowed.", status=405)


@api_auth(roles=["1"])
def hod_student_detail(request, admin_id):
    student = Students.objects.select_related("admin", "course_id", "session_year_id").filter(admin_id=admin_id).first()
    if not student:
        return _json_error("Student not found.", status=404)

    if request.method == "PUT" or request.method == "POST":
        data = _parse_body(request)
        user = student.admin
        email = (data.get("email") or user.email).strip()
        username = (data.get("username") or user.username).strip()

        if CustomUser.objects.exclude(id=user.id).filter(email=email).exists():
            return _json_error("Email is already in use.")
        if CustomUser.objects.exclude(id=user.id).filter(username=username).exists():
            return _json_error("Username is already in use.")

        if data.get("course_id"):
            course = Courses.objects.filter(id=data.get("course_id")).first()
            if not course:
                return _json_error("Invalid course.")
            student.course_id = course

        if data.get("session_year_id"):
            session = SessionYearModel.objects.filter(id=data.get("session_year_id")).first()
            if not session:
                return _json_error("Invalid session year.")
            student.session_year_id = session

        user.first_name = (data.get("first_name") or user.first_name).strip()
        user.last_name = (data.get("last_name") or user.last_name).strip()
        user.email = email
        user.username = username
        user.save()

        if "address" in data:
            student.address = (data.get("address") or "").strip()
        if data.get("gender"):
            student.gender = data.get("gender").strip()
        if request.FILES.get("profile_pic"):
            pic_file = request.FILES["profile_pic"]
            fs = FileSystemStorage()
            filename = fs.save(pic_file.name, pic_file)
            student.profile_pic = fs.url(filename)
        student.save()
        return JsonResponse({"item": _serialize_student(student)})

    if request.method == "DELETE":
        student.admin.delete()
        return JsonResponse({"deleted": True})

    return _json_error("Method not allowed.", status=405)


@api_auth(roles=["1"])
def hod_course_list(request):
    if request.method == "GET":
        courses = Courses.objects.all().order_by("id")
        return JsonResponse({
            "items": [
                {
                    "id": c.id,
                    "course_name": c.course_name,
                    "created_at": c.created_at.isoformat(),
                }
                for c in courses
            ]
        })

    if request.method == "POST":
        data = _parse_body(request)
        name = (data.get("course_name") or "").strip()
        if not name:
            return _json_error("Course name is required.")
        course = Courses.objects.create(course_name=name)
        return JsonResponse({"item": {"id": course.id, "course_name": course.course_name}}, status=201)

    return _json_error("Method not allowed.", status=405)


@api_auth(roles=["1"])
def hod_course_detail(request, course_id):
    course = Courses.objects.filter(id=course_id).first()
    if not course:
        return _json_error("Course not found.", status=404)

    if request.method == "PUT":
        data = _parse_body(request)
        name = (data.get("course_name") or "").strip()
        if not name:
            return _json_error("Course name is required.")
        course.course_name = name
        course.save()
        return JsonResponse({"item": {"id": course.id, "course_name": course.course_name}})

    if request.method == "DELETE":
        course.delete()
        return JsonResponse({"deleted": True})

    return _json_error("Method not allowed.", status=405)


@api_auth(roles=["1"])
def hod_subject_list(request):
    if request.method == "GET":
        subjects = Subjects.objects.select_related("course_id", "staff_id").order_by("id")
        return JsonResponse({
            "items": [
                {
                    "id": s.id,
                    "subject_name": s.subject_name,
                    "course_id": s.course_id.id,
                    "course_name": s.course_id.course_name,
                    "staff_id": s.staff_id.id,
                    "staff_name": f"{s.staff_id.first_name} {s.staff_id.last_name}".strip(),
                    "created_at": s.created_at.isoformat(),
                }
                for s in subjects
            ]
        })

    if request.method == "POST":
        data = _parse_body(request)
        subject_name = (data.get("subject_name") or "").strip()
        course_id = data.get("course_id")
        staff_id = data.get("staff_id")
        if not all([subject_name, course_id, staff_id]):
            return _json_error("Subject name, course, and staff are required.")
        course = Courses.objects.filter(id=course_id).first()
        staff = CustomUser.objects.filter(id=staff_id, user_type="2").first()
        if not course or not staff:
            return _json_error("Invalid course or staff member.")
        subject = Subjects.objects.create(subject_name=subject_name, course_id=course, staff_id=staff)
        return JsonResponse({
            "item": {
                "id": subject.id,
                "subject_name": subject.subject_name,
                "course_id": course.id,
                "course_name": course.course_name,
                "staff_id": staff.id,
                "staff_name": f"{staff.first_name} {staff.last_name}".strip(),
            }
        }, status=201)

    return _json_error("Method not allowed.", status=405)


@api_auth(roles=["1"])
def hod_subject_detail(request, subject_id):
    subject = Subjects.objects.filter(id=subject_id).first()
    if not subject:
        return _json_error("Subject not found.", status=404)

    if request.method == "PUT":
        data = _parse_body(request)
        subject_name = (data.get("subject_name") or subject.subject_name).strip()
        course_id = data.get("course_id") or subject.course_id_id
        staff_id = data.get("staff_id") or subject.staff_id_id

        course = Courses.objects.filter(id=course_id).first()
        staff = CustomUser.objects.filter(id=staff_id, user_type="2").first()
        if not course or not staff:
            return _json_error("Invalid course or staff member.")

        subject.subject_name = subject_name
        subject.course_id = course
        subject.staff_id = staff
        subject.save()
        return JsonResponse({
            "item": {
                "id": subject.id,
                "subject_name": subject.subject_name,
                "course_id": course.id,
                "course_name": course.course_name,
                "staff_id": staff.id,
                "staff_name": f"{staff.first_name} {staff.last_name}".strip(),
            }
        })

    if request.method == "DELETE":
        subject.delete()
        return JsonResponse({"deleted": True})

    return _json_error("Method not allowed.", status=405)


@api_auth(roles=["1"])
def hod_session_list(request):
    if request.method == "GET":
        sessions = SessionYearModel.objects.all().order_by("id")
        return JsonResponse({"items": [_serialize_session(s) for s in sessions]})

    if request.method == "POST":
        data = _parse_body(request)
        start = (data.get("session_start_year") or "").strip()
        end = (data.get("session_end_year") or "").strip()
        if not start or not end:
            return _json_error("Start date and end date are required.")
        try:
            session = SessionYearModel.objects.create(session_start_year=start, session_end_year=end)
            return JsonResponse({"item": _serialize_session(session)}, status=201)
        except Exception:
            return _json_error("Invalid date format (use YYYY-MM-DD).")

    return _json_error("Method not allowed.", status=405)


@api_auth(roles=["1"])
def hod_session_detail(request, session_id):
    session = SessionYearModel.objects.filter(id=session_id).first()
    if not session:
        return _json_error("Session year not found.", status=404)

    if request.method == "PUT":
        data = _parse_body(request)
        start = (data.get("session_start_year") or str(session.session_start_year)).strip()
        end = (data.get("session_end_year") or str(session.session_end_year)).strip()
        try:
            session.session_start_year = start
            session.session_end_year = end
            session.save()
            return JsonResponse({"item": _serialize_session(session)})
        except Exception:
            return _json_error("Invalid date format (use YYYY-MM-DD).")

    if request.method == "DELETE":
        session.delete()
        return JsonResponse({"deleted": True})

    return _json_error("Method not allowed.", status=405)


@api_auth(roles=["1"])
def hod_attendance_dates(request):
    if request.method != "GET":
        return _json_error("Method not allowed.", status=405)
    subject_id = request.GET.get("subject_id")
    session_year_id = request.GET.get("session_year_id")
    if not subject_id or not session_year_id:
        return _json_error("subject_id and session_year_id are required.")
    rows = Attendance.objects.filter(subject_id_id=subject_id, session_year_id_id=session_year_id).order_by("-attendance_date")
    return JsonResponse({
        "items": [
            {
                "id": r.id,
                "attendance_date": str(r.attendance_date),
                "session_year_id": r.session_year_id_id,
            }
            for r in rows
        ]
    })


@api_auth(roles=["1"])
def hod_attendance_detail(request, attendance_id):
    if request.method != "GET":
        return _json_error("Method not allowed.", status=405)
    attendance = Attendance.objects.filter(id=attendance_id).first()
    if not attendance:
        return _json_error("Attendance session not found.", status=404)
    reports = AttendanceReport.objects.select_related("student_id__admin").filter(attendance_id=attendance)
    return JsonResponse({
        "attendance_date": str(attendance.attendance_date),
        "items": [
            {
                "student_admin_id": rep.student_id.admin.id,
                "name": f"{rep.student_id.admin.first_name} {rep.student_id.admin.last_name}".strip(),
                "status": bool(rep.status),
            }
            for rep in reports
        ],
    })


@api_auth(roles=["1"])
def hod_student_leaves(request):
    if request.method != "GET":
        return _json_error("Method not allowed.", status=405)
    leaves = LeaveReportStudent.objects.select_related("student_id__admin").order_by("-id")
    return JsonResponse({
        "items": [
            {
                "id": lv.id,
                "person_id": lv.student_id.admin.id,
                "person_name": f"{lv.student_id.admin.first_name} {lv.student_id.admin.last_name}".strip(),
                "leave_date": lv.leave_date,
                "leave_message": lv.leave_message,
                "leave_status": lv.leave_status,
                "created_at": lv.created_at.isoformat(),
            }
            for lv in leaves
        ]
    })


@api_auth(roles=["1"])
def hod_student_leave_action(request, leave_id):
    if request.method != "POST":
        return _json_error("Method not allowed.", status=405)
    leave = LeaveReportStudent.objects.filter(id=leave_id).first()
    if not leave:
        return _json_error("Leave request not found.", status=404)
    action = (_parse_body(request).get("action") or "").lower()
    if action not in ("approve", "reject"):
        return _json_error("Action must be approve or reject.")
    leave.leave_status = 1 if action == "approve" else 2
    leave.save()
    return JsonResponse({"id": leave.id, "leave_status": leave.leave_status})


@api_auth(roles=["1"])
def hod_staff_leaves(request):
    if request.method != "GET":
        return _json_error("Method not allowed.", status=405)
    leaves = LeaveReportStaff.objects.select_related("staff_id__admin").order_by("-id")
    return JsonResponse({
        "items": [
            {
                "id": lv.id,
                "person_id": lv.staff_id.admin.id,
                "person_name": f"{lv.staff_id.admin.first_name} {lv.staff_id.admin.last_name}".strip(),
                "leave_date": lv.leave_date,
                "leave_message": lv.leave_message,
                "leave_status": lv.leave_status,
                "created_at": lv.created_at.isoformat(),
            }
            for lv in leaves
        ]
    })


@api_auth(roles=["1"])
def hod_staff_leave_action(request, leave_id):
    if request.method != "POST":
        return _json_error("Method not allowed.", status=405)
    leave = LeaveReportStaff.objects.filter(id=leave_id).first()
    if not leave:
        return _json_error("Leave request not found.", status=404)
    action = (_parse_body(request).get("action") or "").lower()
    if action not in ("approve", "reject"):
        return _json_error("Action must be approve or reject.")
    leave.leave_status = 1 if action == "approve" else 2
    leave.save()
    return JsonResponse({"id": leave.id, "leave_status": leave.leave_status})


@api_auth(roles=["1"])
def hod_student_feedback(request):
    if request.method != "GET":
        return _json_error("Method not allowed.", status=405)
    rows = FeedBackStudent.objects.select_related("student_id__admin", "student_id__session_year_id").order_by("-id")
    return JsonResponse({
        "items": [
            {
                "id": fb.id,
                "person_id": fb.student_id.admin.id,
                "person_name": f"{fb.student_id.admin.first_name} {fb.student_id.admin.last_name}".strip(),
                "session_label": f"{fb.student_id.session_year_id.session_start_year} to {fb.student_id.session_year_id.session_end_year}",
                "feedback": fb.feedback,
                "feedback_reply": fb.feedback_reply,
                "created_at": fb.created_at.isoformat(),
            }
            for fb in rows
        ]
    })


@api_auth(roles=["1"])
def hod_student_feedback_reply(request, feedback_id):
    if request.method != "POST":
        return _json_error("Method not allowed.", status=405)
    fb = FeedBackStudent.objects.filter(id=feedback_id).first()
    if not fb:
        return _json_error("Feedback not found.", status=404)
    reply = (_parse_body(request).get("reply") or "").strip()
    if not reply:
        return _json_error("Reply cannot be empty.")
    fb.feedback_reply = reply
    fb.save()
    return JsonResponse({"id": fb.id, "feedback_reply": fb.feedback_reply})


@api_auth(roles=["1"])
def hod_staff_feedback(request):
    if request.method != "GET":
        return _json_error("Method not allowed.", status=405)
    rows = FeedBackStaffs.objects.select_related("staff_id__admin").order_by("-id")
    return JsonResponse({
        "items": [
            {
                "id": fb.id,
                "person_id": fb.staff_id.admin.id,
                "person_name": f"{fb.staff_id.admin.first_name} {fb.staff_id.admin.last_name}".strip(),
                "feedback": fb.feedback,
                "feedback_reply": fb.feedback_reply,
                "created_at": fb.created_at.isoformat(),
            }
            for fb in rows
        ]
    })


@api_auth(roles=["1"])
def hod_staff_feedback_reply(request, feedback_id):
    if request.method != "POST":
        return _json_error("Method not allowed.", status=405)
    fb = FeedBackStaffs.objects.filter(id=feedback_id).first()
    if not fb:
        return _json_error("Feedback not found.", status=404)
    reply = (_parse_body(request).get("reply") or "").strip()
    if not reply:
        return _json_error("Reply cannot be empty.")
    fb.feedback_reply = reply
    fb.save()
    return JsonResponse({"id": fb.id, "feedback_reply": fb.feedback_reply})


# ---------- Staff endpoints ----------

@api_auth(roles=["2"])
def staff_dashboard(request):
    if request.method != "GET":
        return _json_error("Method not allowed.", status=405)

    subjects = list(Subjects.objects.select_related("course_id").filter(staff_id=request.api_user.id))
    course_ids = list({s.course_id_id for s in subjects})
    students = list(Students.objects.select_related("admin").filter(course_id_id__in=course_ids))
    attendance_total = Attendance.objects.filter(subject_id__in=subjects).count()
    staff = Staffs.objects.filter(admin=request.api_user.id).first()
    leave_approved = LeaveReportStaff.objects.filter(staff_id=staff, leave_status=1).count() if staff else 0

    subject_stats = [
        {
            "id": s.id,
            "name": s.subject_name,
            "course_name": s.course_id.course_name,
            "sessions": Attendance.objects.filter(subject_id=s).count(),
        }
        for s in subjects
    ]

    student_stats = [
        {
            "name": f"{stu.admin.first_name} {stu.admin.last_name}".strip(),
            "present": AttendanceReport.objects.filter(student_id=stu, status=True).count(),
            "absent": AttendanceReport.objects.filter(student_id=stu, status=False).count(),
        }
        for stu in students
    ]

    return JsonResponse({
        "counts": {
            "students": len(students),
            "attendance_taken": attendance_total,
            "approved_leaves": leave_approved,
            "subjects": len(subjects),
        },
        "subject_stats": subject_stats,
        "student_stats": student_stats,
    })


@api_auth(roles=["2"])
def staff_meta(request):
    if request.method != "GET":
        return _json_error("Method not allowed.", status=405)
    subjects = Subjects.objects.select_related("course_id").filter(staff_id=request.api_user.id)
    sessions = SessionYearModel.objects.all().order_by("id")
    return JsonResponse({
        "subjects": [
            {
                "id": s.id,
                "subject_name": s.subject_name,
                "course_id": s.course_id.id,
                "course_name": s.course_id.course_name,
            }
            for s in subjects
        ],
        "sessions": [_serialize_session(sy) for sy in sessions],
    })


@api_auth(roles=["2"])
def staff_students(request):
    if request.method != "GET":
        return _json_error("Method not allowed.", status=405)
    subject_id = request.GET.get("subject_id")
    session_year_id = request.GET.get("session_year_id")
    if not subject_id or not session_year_id:
        return _json_error("subject_id and session_year_id are required.")

    subject = Subjects.objects.filter(id=subject_id, staff_id=request.api_user.id).first()
    if not subject:
        return _json_error("Subject not found for this staff member.", status=404)

    students = Students.objects.select_related("admin").filter(
        course_id=subject.course_id,
        session_year_id_id=session_year_id,
    )
    results = {
        r.student_id_id: {
            "assignment_marks": r.subject_assignment_marks,
            "exam_marks": r.subject_exam_marks,
        }
        for r in StudentResult.objects.filter(subject_id=subject, student_id__in=students)
    }

    return JsonResponse({
        "items": [
            {
                "student_id": s.id,
                "admin_id": s.admin.id,
                "name": f"{s.admin.first_name} {s.admin.last_name}".strip(),
                "email": s.admin.email,
                "existing_result": results.get(s.id),
            }
            for s in students
        ]
    })


@api_auth(roles=["2"])
def staff_attendance(request):
    if request.method == "GET":
        subject_id = request.GET.get("subject_id")
        session_year_id = request.GET.get("session_year_id")
        if not subject_id or not session_year_id:
            return _json_error("subject_id and session_year_id are required.")
        subject = Subjects.objects.filter(id=subject_id, staff_id=request.api_user.id).first()
        if not subject:
            return _json_error("Subject not found.", status=404)
        rows = Attendance.objects.filter(subject_id=subject, session_year_id_id=session_year_id).order_by("-attendance_date")
        return JsonResponse({
            "items": [
                {
                    "id": r.id,
                    "attendance_date": str(r.attendance_date),
                    "session_year_id": r.session_year_id_id,
                }
                for r in rows
            ]
        })

    if request.method == "POST":
        data = _parse_body(request)
        subject_id = data.get("subject_id")
        session_year_id = data.get("session_year_id")
        attendance_date = (data.get("attendance_date") or "").strip()
        records = data.get("records") or []

        if not all([subject_id, session_year_id, attendance_date]) or not records:
            return _json_error("Subject, session year, attendance date, and student records are required.")

        subject = Subjects.objects.filter(id=subject_id, staff_id=request.api_user.id).first()
        session = SessionYearModel.objects.filter(id=session_year_id).first()
        if not subject or not session:
            return _json_error("Invalid subject or session year.")

        attendance = Attendance.objects.create(
            subject_id=subject,
            attendance_date=attendance_date,
            session_year_id=session,
        )
        for rec in records:
            student = Students.objects.filter(admin_id=rec.get("admin_id")).first()
            if student:
                AttendanceReport.objects.create(
                    student_id=student,
                    attendance_id=attendance,
                    status=bool(rec.get("status")),
                )

        return JsonResponse({"id": attendance.id, "saved": True}, status=201)

    return _json_error("Method not allowed.", status=405)


@api_auth(roles=["2"])
def staff_attendance_detail(request, attendance_id):
    attendance = Attendance.objects.select_related("subject_id").filter(
        id=attendance_id,
        subject_id__staff_id=request.api_user.id,
    ).first()
    if not attendance:
        return _json_error("Attendance session not found.", status=404)

    if request.method == "GET":
        reports = AttendanceReport.objects.select_related("student_id__admin").filter(attendance_id=attendance)
        return JsonResponse({
            "id": attendance.id,
            "attendance_date": str(attendance.attendance_date),
            "items": [
                {
                    "admin_id": r.student_id.admin.id,
                    "name": f"{r.student_id.admin.first_name} {r.student_id.admin.last_name}".strip(),
                    "status": bool(r.status),
                }
                for r in reports
            ],
        })

    if request.method == "PUT":
        records = _parse_body(request).get("records") or []
        for rec in records:
            student = Students.objects.filter(admin_id=rec.get("admin_id")).first()
            if student:
                report = AttendanceReport.objects.filter(student_id=student, attendance_id=attendance).first()
                if report:
                    report.status = bool(rec.get("status"))
                    report.save()
        return JsonResponse({"updated": True})

    return _json_error("Method not allowed.", status=405)


@api_auth(roles=["2"])
def staff_results(request):
    if request.method == "GET":
        subjects = Subjects.objects.filter(staff_id=request.api_user.id)
        rows = StudentResult.objects.select_related("student_id__admin", "subject_id").filter(subject_id__in=subjects).order_by("-id")
        return JsonResponse({
            "items": [
                {
                    "id": r.id,
                    "student_admin_id": r.student_id.admin.id,
                    "student_name": f"{r.student_id.admin.first_name} {r.student_id.admin.last_name}".strip(),
                    "subject_id": r.subject_id.id,
                    "subject_name": r.subject_id.subject_name,
                    "assignment_marks": r.subject_assignment_marks,
                    "exam_marks": r.subject_exam_marks,
                }
                for r in rows
            ]
        })

    if request.method == "POST":
        data = _parse_body(request)
        student_admin_id = data.get("student_admin_id")
        subject_id = data.get("subject_id")
        assignment_marks = data.get("assignment_marks")
        exam_marks = data.get("exam_marks")

        if student_admin_id is None or subject_id is None or assignment_marks is None or exam_marks is None:
            return _json_error("Student, subject, assignment marks, and exam marks are required.")

        try:
            a_marks = float(assignment_marks)
            e_marks = float(exam_marks)
        except (TypeError, ValueError):
            return _json_error("Marks must be valid numbers.")

        student = Students.objects.filter(admin_id=student_admin_id).first()
        subject = Subjects.objects.filter(id=subject_id, staff_id=request.api_user.id).first()
        if not student or not subject:
            return _json_error("Invalid student or subject.")

        result, created = StudentResult.objects.update_or_create(
            student_id=student,
            subject_id=subject,
            defaults={
                "subject_assignment_marks": a_marks,
                "subject_exam_marks": e_marks,
            },
        )
        return JsonResponse({
            "id": result.id,
            "created": created,
            "assignment_marks": result.subject_assignment_marks,
            "exam_marks": result.subject_exam_marks,
        })

    return _json_error("Method not allowed.", status=405)


@api_auth(roles=["2"])
def staff_leaves(request):
    staff = Staffs.objects.filter(admin=request.api_user).first()
    if not staff:
        return _json_error("Staff profile not found.", status=404)

    if request.method == "GET":
        leaves = LeaveReportStaff.objects.filter(staff_id=staff).order_by("-id")
        return JsonResponse({
            "items": [
                {
                    "id": lv.id,
                    "leave_date": lv.leave_date,
                    "leave_message": lv.leave_message,
                    "leave_status": lv.leave_status,
                    "created_at": lv.created_at.isoformat(),
                }
                for lv in leaves
            ]
        })

    if request.method == "POST":
        data = _parse_body(request)
        leave_date = (data.get("leave_date") or "").strip()
        leave_message = (data.get("leave_message") or "").strip()
        if not leave_date or not leave_message:
            return _json_error("Leave date and reason are required.")
        lv = LeaveReportStaff.objects.create(
            staff_id=staff,
            leave_date=leave_date,
            leave_message=leave_message,
            leave_status=0,
        )
        return JsonResponse({"id": lv.id, "leave_status": lv.leave_status}, status=201)

    return _json_error("Method not allowed.", status=405)


@api_auth(roles=["2"])
def staff_feedback(request):
    staff = Staffs.objects.filter(admin=request.api_user).first()
    if not staff:
        return _json_error("Staff profile not found.", status=404)

    if request.method == "GET":
        rows = FeedBackStaffs.objects.filter(staff_id=staff).order_by("-id")
        return JsonResponse({
            "items": [
                {
                    "id": fb.id,
                    "feedback": fb.feedback,
                    "feedback_reply": fb.feedback_reply,
                    "created_at": fb.created_at.isoformat(),
                }
                for fb in rows
            ]
        })

    if request.method == "POST":
        message = (_parse_body(request).get("feedback") or "").strip()
        if not message:
            return _json_error("Feedback message is required.")
        fb = FeedBackStaffs.objects.create(staff_id=staff, feedback=message, feedback_reply="")
        return JsonResponse({"id": fb.id}, status=201)

    return _json_error("Method not allowed.", status=405)


# ---------- Student endpoints ----------

@api_auth(roles=["3"])
def student_dashboard(request):
    if request.method != "GET":
        return _json_error("Method not allowed.", status=405)

    student = Students.objects.select_related("course_id", "session_year_id").filter(admin=request.api_user).first()
    if not student:
        return _json_error("Student profile not found.", status=404)

    total = AttendanceReport.objects.filter(student_id=student).count()
    present = AttendanceReport.objects.filter(student_id=student, status=True).count()
    absent = AttendanceReport.objects.filter(student_id=student, status=False).count()
    subjects = list(Subjects.objects.filter(course_id=student.course_id))

    subject_attendance = []
    for subj in subjects:
        att_ids = Attendance.objects.filter(subject_id=subj)
        p_cnt = AttendanceReport.objects.filter(attendance_id__in=att_ids, status=True, student_id=student).count()
        a_cnt = AttendanceReport.objects.filter(attendance_id__in=att_ids, status=False, student_id=student).count()
        subject_attendance.append({
            "id": subj.id,
            "subject_name": subj.subject_name,
            "present": p_cnt,
            "absent": a_cnt,
        })

    return JsonResponse({
        "counts": {
            "total_attendance": total,
            "present": present,
            "absent": absent,
            "subjects": len(subjects),
        },
        "course_name": student.course_id.course_name,
        "session_label": f"{student.session_year_id.session_start_year} to {student.session_year_id.session_end_year}",
        "subject_attendance": subject_attendance,
    })


@api_auth(roles=["3"])
def student_subjects(request):
    if request.method != "GET":
        return _json_error("Method not allowed.", status=405)
    student = Students.objects.filter(admin=request.api_user).first()
    if not student:
        return _json_error("Student profile not found.", status=404)
    subjects = Subjects.objects.select_related("staff_id").filter(course_id=student.course_id)
    return JsonResponse({
        "items": [
            {
                "id": s.id,
                "subject_name": s.subject_name,
                "staff_name": f"{s.staff_id.first_name} {s.staff_id.last_name}".strip(),
            }
            for s in subjects
        ]
    })


@api_auth(roles=["3"])
def student_attendance(request):
    if request.method != "GET":
        return _json_error("Method not allowed.", status=405)
    student = Students.objects.filter(admin=request.api_user).first()
    if not student:
        return _json_error("Student profile not found.", status=404)

    subject_id = request.GET.get("subject_id")
    start_date = (request.GET.get("start_date") or "").strip()
    end_date = (request.GET.get("end_date") or "").strip()

    att_qs = Attendance.objects.all()
    if subject_id:
        att_qs = att_qs.filter(subject_id_id=subject_id)
    if start_date and end_date:
        try:
            start_dt = datetime.datetime.strptime(start_date, "%Y-%m-%d").date()
            end_dt = datetime.datetime.strptime(end_date, "%Y-%m-%d").date()
            att_qs = att_qs.filter(attendance_date__range=(start_dt, end_dt))
        except ValueError:
            return _json_error("Invalid date range format.")

    reports = (
        AttendanceReport.objects.select_related("attendance_id__subject_id")
        .filter(attendance_id__in=att_qs, student_id=student)
        .order_by("-attendance_id__attendance_date")
    )
    return JsonResponse({
        "items": [
            {
                "id": r.id,
                "subject_name": r.attendance_id.subject_id.subject_name,
                "attendance_date": str(r.attendance_id.attendance_date),
                "status": bool(r.status),
            }
            for r in reports
        ]
    })


@api_auth(roles=["3"])
def student_results(request):
    if request.method != "GET":
        return _json_error("Method not allowed.", status=405)
    student = Students.objects.filter(admin=request.api_user).first()
    if not student:
        return _json_error("Student profile not found.", status=404)
    rows = StudentResult.objects.select_related("subject_id").filter(student_id=student).order_by("id")
    return JsonResponse({
        "items": [
            {
                "id": r.id,
                "subject_name": r.subject_id.subject_name,
                "assignment_marks": r.subject_assignment_marks,
                "exam_marks": r.subject_exam_marks,
                "total_marks": r.subject_assignment_marks + r.subject_exam_marks,
                "passed": r.subject_exam_marks >= 40,
            }
            for r in rows
        ]
    })


@api_auth(roles=["3"])
def student_leaves(request):
    student = Students.objects.filter(admin=request.api_user).first()
    if not student:
        return _json_error("Student profile not found.", status=404)

    if request.method == "GET":
        rows = LeaveReportStudent.objects.filter(student_id=student).order_by("-id")
        return JsonResponse({
            "items": [
                {
                    "id": lv.id,
                    "leave_date": lv.leave_date,
                    "leave_message": lv.leave_message,
                    "leave_status": lv.leave_status,
                    "created_at": lv.created_at.isoformat(),
                }
                for lv in rows
            ]
        })

    if request.method == "POST":
        data = _parse_body(request)
        leave_date = (data.get("leave_date") or "").strip()
        leave_message = (data.get("leave_message") or "").strip()
        if not leave_date or not leave_message:
            return _json_error("Leave date and reason are required.")
        lv = LeaveReportStudent.objects.create(
            student_id=student,
            leave_date=leave_date,
            leave_message=leave_message,
            leave_status=0,
        )
        return JsonResponse({"id": lv.id, "leave_status": lv.leave_status}, status=201)

    return _json_error("Method not allowed.", status=405)


@api_auth(roles=["3"])
def student_feedback(request):
    student = Students.objects.filter(admin=request.api_user).first()
    if not student:
        return _json_error("Student profile not found.", status=404)

    if request.method == "GET":
        rows = FeedBackStudent.objects.filter(student_id=student).order_by("-id")
        return JsonResponse({
            "items": [
                {
                    "id": fb.id,
                    "feedback": fb.feedback,
                    "feedback_reply": fb.feedback_reply,
                    "created_at": fb.created_at.isoformat(),
                }
                for fb in rows
            ]
        })

    if request.method == "POST":
        message = (_parse_body(request).get("feedback") or "").strip()
        if not message:
            return _json_error("Feedback message is required.")
        fb = FeedBackStudent.objects.create(student_id=student, feedback=message, feedback_reply="")
        return JsonResponse({"id": fb.id}, status=201)

    return _json_error("Method not allowed.", status=405)
