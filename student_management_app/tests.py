import json

from django.test import Client, TestCase

from student_management_app.models import Courses, CustomUser, SessionYearModel, Subjects


class ApiFlowTests(TestCase):
    def setUp(self):
        self.client = Client()
        self.course = Courses.objects.create(course_name="B.Tech")
        self.session = SessionYearModel.objects.create(
            session_start_year="2024-07-01",
            session_end_year="2025-06-30",
        )
        self.hod = CustomUser.objects.create_user(
            username="hod1",
            email="hod@test.local",
            password="pass123",
            first_name="Head",
            last_name="Admin",
            user_type="1",
        )
        self.staff_user = CustomUser.objects.create_user(
            username="staff1",
            email="staff@test.local",
            password="pass123",
            first_name="Ada",
            last_name="Lovelace",
            user_type="2",
        )
        self.student_user = CustomUser.objects.create_user(
            username="stu1",
            email="stu@test.local",
            password="pass123",
            first_name="Alan",
            last_name="Turing",
            user_type="3",
        )
        from student_management_app.models import Staffs, Students

        Staffs.objects.create(admin=self.staff_user, address="Room 101")
        Students.objects.create(
            admin=self.student_user,
            gender="Male",
            address="Hostel A",
            course_id=self.course,
            session_year_id=self.session,
            profile_pic="",
        )
        self.subject = Subjects.objects.create(
            subject_name="Algorithms",
            course_id=self.course,
            staff_id=self.staff_user,
        )

    def _login(self, email, password):
        res = self.client.post(
            "/api/login/",
            data=json.dumps({"email": email, "password": password}),
            content_type="application/json",
        )
        self.assertEqual(res.status_code, 200)
        return res.json()["token"]

    def test_hod_crud_and_role_guard(self):
        hod_token = self._login("hod@test.local", "pass123")
        stu_token = self._login("stu@test.local", "pass123")

        # Student cannot access HOD endpoint
        denied = self.client.get("/api/hod/courses/", HTTP_AUTHORIZATION=f"Bearer {stu_token}")
        self.assertEqual(denied.status_code, 403)

        # Create, update, delete course
        created = self.client.post(
            "/api/hod/courses/",
            data=json.dumps({"course_name": "M.Tech"}),
            content_type="application/json",
            HTTP_AUTHORIZATION=f"Bearer {hod_token}",
        )
        self.assertEqual(created.status_code, 201)
        cid = created.json()["item"]["id"]

        updated = self.client.put(
            f"/api/hod/courses/{cid}/",
            data=json.dumps({"course_name": "M.Tech AI"}),
            content_type="application/json",
            HTTP_AUTHORIZATION=f"Bearer {hod_token}",
        )
        self.assertEqual(updated.status_code, 200)
        self.assertEqual(updated.json()["item"]["course_name"], "M.Tech AI")

        deleted = self.client.delete(
            f"/api/hod/courses/{cid}/",
            HTTP_AUTHORIZATION=f"Bearer {hod_token}",
        )
        self.assertEqual(deleted.status_code, 200)

    def test_attendance_result_leave_and_feedback_flow(self):
        hod_token = self._login("hod@test.local", "pass123")
        staff_token = self._login("staff@test.local", "pass123")
        stu_token = self._login("stu@test.local", "pass123")

        # Staff takes attendance
        att_res = self.client.post(
            "/api/staff/attendance/",
            data=json.dumps({
                "subject_id": self.subject.id,
                "session_year_id": self.session.id,
                "attendance_date": "2026-04-01",
                "records": [{"admin_id": self.student_user.id, "status": True}],
            }),
            content_type="application/json",
            HTTP_AUTHORIZATION=f"Bearer {staff_token}",
        )
        self.assertEqual(att_res.status_code, 201)

        # Staff adds result
        res_save = self.client.post(
            "/api/staff/results/",
            data=json.dumps({
                "subject_id": self.subject.id,
                "student_admin_id": self.student_user.id,
                "assignment_marks": 18,
                "exam_marks": 72,
            }),
            content_type="application/json",
            HTTP_AUTHORIZATION=f"Bearer {staff_token}",
        )
        self.assertEqual(res_save.status_code, 200)

        # Student sees attendance & result
        stu_att = self.client.get("/api/student/attendance/", HTTP_AUTHORIZATION=f"Bearer {stu_token}")
        self.assertEqual(len(stu_att.json()["items"]), 1)
        self.assertTrue(stu_att.json()["items"][0]["status"])

        stu_res = self.client.get("/api/student/results/", HTTP_AUTHORIZATION=f"Bearer {stu_token}")
        self.assertEqual(len(stu_res.json()["items"]), 1)
        self.assertTrue(stu_res.json()["items"][0]["passed"])

        # Student applies leave -> HOD approves
        lv = self.client.post(
            "/api/student/leaves/",
            data=json.dumps({"leave_date": "2026-04-05", "leave_message": "Medical"}),
            content_type="application/json",
            HTTP_AUTHORIZATION=f"Bearer {stu_token}",
        )
        self.assertEqual(lv.status_code, 201)
        lv_id = lv.json()["id"]

        act = self.client.post(
            f"/api/hod/leaves/students/{lv_id}/",
            data=json.dumps({"action": "approve"}),
            content_type="application/json",
            HTTP_AUTHORIZATION=f"Bearer {hod_token}",
        )
        self.assertEqual(act.status_code, 200)
        self.assertEqual(act.json()["leave_status"], 1)
