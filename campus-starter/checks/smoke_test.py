#!/usr/bin/env python3
"""
End-to-end test of a RUNNING Campus Starter server. Standard library only.

    CAMPUS_ADMIN_PASSWORD=... CAMPUS_DEMO_PASSWORD=... python3 checks/smoke_test.py [base-url]

Default base URL: http://localhost:9080/campus
Needs the demo data (CAMPUS_SEED_DEMO not false) on a fresh database.
Exit code 0 means every check passed.
"""
import http.cookiejar
import json
import os
import sys
import urllib.error
import urllib.request

BASE = (sys.argv[1] if len(sys.argv) > 1 else "http://localhost:9080/campus").rstrip("/")
ADMIN_PW = os.environ["CAMPUS_ADMIN_PASSWORD"]
DEMO_PW = os.environ["CAMPUS_DEMO_PASSWORD"]

passed = 0
failed = 0


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


class Client:
    """One browser: its own cookie jar, so each person has a separate session."""

    def __init__(self):
        self.jar = http.cookiejar.CookieJar()
        self.opener = urllib.request.build_opener(
            urllib.request.HTTPCookieProcessor(self.jar), NoRedirect())

    def call(self, method, path, body=None, csrf=True):
        data = None
        headers = {"Accept": "application/json"}
        if body is not None:
            data = json.dumps(body).encode()
            headers["Content-Type"] = "application/json"
        if csrf and method != "GET":
            headers["X-Requested-With"] = "campus"
        req = urllib.request.Request(BASE + path, data=data, method=method, headers=headers)
        try:
            with self.opener.open(req, timeout=60) as resp:
                status, raw, loc = resp.status, resp.read(), resp.headers.get("Location")
        except urllib.error.HTTPError as err:
            status, raw, loc = err.code, err.read(), err.headers.get("Location")
        try:
            payload = json.loads(raw) if raw else None
        except ValueError:
            payload = raw.decode(errors="replace")
        return status, payload, loc

    def login(self, username, password):
        return self.call("POST", "/api/auth/login", {"username": username, "password": password})


def check(label, condition, detail=""):
    global passed, failed
    if condition:
        passed += 1
        print("PASS  " + label)
    else:
        failed += 1
        print("FAIL  " + label + ("   -> " + str(detail) if detail else ""))


def expect(label, result, status, code=None):
    got, payload, _ = result
    ok = got == status and (code is None or (isinstance(payload, dict) and payload.get("code") == code))
    check(label, ok, "got %s %s" % (got, payload if not ok else ""))
    return payload


def signed_in(username, password, role):
    client = Client()
    status, payload, _ = client.login(username, password)
    check("sign in as %s (%s)" % (username, role),
          status == 200 and isinstance(payload, dict) and payload.get("role") == role, "%s %s" % (status, payload))
    return client


def main():
    anon = Client()

    print("\n== Public pages and protection ==")
    for page in ("/index.html", "/login.html", "/register.html"):
        status, _, _ = anon.call("GET", page)
        check("public page " + page, status == 200, status)
    expect("API without sign-in is 401 (/api/me)", anon.call("GET", "/api/me"), 401)
    expect("API without sign-in is 401 (/api/admin/overview)", anon.call("GET", "/api/admin/overview"), 401)
    status, _, location = anon.call("GET", "/headmaster/index.html")
    check("headmaster page without sign-in redirects to login", status == 302 and "login.html" in (location or ""), (status, location))
    expect("wrong password is 401", anon.login("headmaster", "not-the-password1"), 401, "BAD_CREDENTIALS")
    expect("unknown user looks the same as wrong password", anon.login("nobody.here", "whatever123"), 401, "BAD_CREDENTIALS")

    print("\n== Headmaster ==")
    head = signed_in("headmaster", ADMIN_PW, "HEADMASTER")
    overview = expect("overview", head.call("GET", "/api/admin/overview"), 200)
    check("overview counts the demo data", overview == {"students": 6, "teachers": 2, "pendingTeachers": 1,
                                                       "courses": 3, "enrollments": 5}, overview)
    expect("request without X-Requested-With is refused (CSRF)",
           head.call("POST", "/api/admin/announcements", {"title": "x", "message": "y"}, csrf=False), 403, "CSRF_HEADER_MISSING")
    expect("bad JSON is 400", head.call("POST", "/api/admin/courses", "not an object"), 400)
    expect("id that is not a number is 400", head.call("DELETE", "/api/admin/students/abc"), 400, "INVALID_INPUT")

    print("\n== Teacher sign-up and approval ==")
    expect("weak password is refused", anon.call("POST", "/api/auth/register-teacher", {
        "fullName": "Weak Pw", "email": "weak@demo.invalid", "username": "weakpw", "password": "short", "department": "Maths"}), 400)
    expect("teacher sign-up is accepted as PENDING", anon.call("POST", "/api/auth/register-teacher", {
        "fullName": "Nia Teacher", "email": "nia@demo.invalid", "username": "nia", "password": "NiaTeach2026", "department": "Maths"}), 201)
    expect("same username again is 409", anon.call("POST", "/api/auth/register-teacher", {
        "fullName": "Other", "email": "other@demo.invalid", "username": "nia", "password": "NiaTeach2026", "department": "Maths"}), 409, "USERNAME_EXISTS")
    expect("same email again is 409", anon.call("POST", "/api/auth/register-teacher", {
        "fullName": "Other", "email": "nia@demo.invalid", "username": "nia2", "password": "NiaTeach2026", "department": "Maths"}), 409, "EMAIL_EXISTS")
    expect("pending teacher cannot sign in", anon.login("nia", "NiaTeach2026"), 403, "PENDING_APPROVAL")
    expect("pending status is not revealed with a wrong password", anon.login("nia", "wrong-password1"), 401, "BAD_CREDENTIALS")
    pending = head.call("GET", "/api/admin/teachers?status=PENDING")[1]
    check("headmaster sees both pending teachers", sorted(t["username"] for t in pending) == ["nia", "pat"], pending)
    nia = next(t for t in pending if t["username"] == "nia")
    pat = next(t for t in pending if t["username"] == "pat")
    expect("approve the teacher", head.call("POST", "/api/admin/teachers/%d/status" % nia["id"], {"status": "ACTIVE"}), 200)
    expect("approving twice is 409", head.call("POST", "/api/admin/teachers/%d/status" % nia["id"], {"status": "ACTIVE"}), 409, "NO_CHANGE")
    expect("reject the other sign-up", head.call("POST", "/api/admin/teachers/%d/status" % pat["id"], {"status": "REJECTED"}), 200)
    expect("rejected teacher cannot sign in", anon.login("pat", DEMO_PW), 403, "REJECTED")
    teacher = signed_in("nia", "NiaTeach2026", "TEACHER")

    print("\n== Headmaster manages students ==")
    created = expect("create student with a login account", head.call("POST", "/api/admin/students", {
        "name": "Tess Student", "email": "tess@demo.invalid", "major": "cs", "username": "tess", "password": "TessStudent2026"}), 201)
    student_id = created["id"]
    check("student row has username and status", created.get("username") == "tess" and created.get("status") == "ACTIVE", created)
    expect("duplicate student email is 409", head.call("POST", "/api/admin/students", {
        "name": "Dup", "email": "tess@demo.invalid", "major": "cs"}), 409, "EMAIL_EXISTS")
    expect("duplicate username is 409", head.call("POST", "/api/admin/students", {
        "name": "Dup", "email": "dup@demo.invalid", "major": "cs", "username": "tess", "password": "TessStudent2026"}), 409, "USERNAME_EXISTS")
    expect("invalid email is 400", head.call("POST", "/api/admin/students", {
        "name": "Bad", "email": "nope", "major": "cs"}), 400)
    listing = head.call("GET", "/api/admin/students?q=tess")[1]
    check("search finds the new student", listing["total"] == 1 and listing["items"][0]["username"] == "tess", listing)
    student = signed_in("tess", "TessStudent2026", "STUDENT")

    print("\n== Roles keep out of each other's areas ==")
    expect("student cannot open the headmaster API", student.call("GET", "/api/admin/overview"), 403)
    expect("student cannot open the teacher API", student.call("GET", "/api/teacher/courses"), 403)
    expect("student cannot list all students", student.call("GET", "/api/students"), 403)
    expect("student cannot open the staff list page", student.call("GET", "/pages/students"), 403)
    expect("student cannot change data", student.call("POST", "/api/admin/announcements", {"title": "x", "message": "y"}), 403)
    expect("teacher cannot open the headmaster API", teacher.call("GET", "/api/admin/teachers"), 403)
    expect("teacher cannot approve teachers", teacher.call("POST", "/api/admin/teachers/%d/status" % pat["id"], {"status": "ACTIVE"}), 403)
    expect("teacher cannot open the student API", teacher.call("GET", "/api/student/profile"), 403)
    check("teacher can open the staff list page", teacher.call("GET", "/pages/students")[0] == 200)
    check("headmaster can open the staff list page", head.call("GET", "/pages/students")[0] == 200)

    print("\n== Classes, enrollments, marks ==")
    expect("cannot assign a rejected teacher to a class", head.call("POST", "/api/admin/courses", {
        "code": "TST100", "title": "Test Class", "teacherId": pat["id"]}), 409, "TEACHER_NOT_ACTIVE")
    course = expect("create a class with an approved teacher", head.call("POST", "/api/admin/courses", {
        "code": "tst100", "title": "Test Class", "teacherId": nia["id"]}), 201)
    check("class code is normalised and teacher shown", course["code"] == "TST100" and course["teacherName"] == "Nia Teacher", course)
    expect("duplicate class code is 409", head.call("POST", "/api/admin/courses", {"code": "TST100", "title": "Again"}), 409, "COURSE_EXISTS")
    enrollment = expect("enroll the student", head.call("POST", "/api/admin/registrations", {
        "studentId": student_id, "courseId": course["id"], "semester": "2026-FALL"}), 201)
    expect("enrolling twice is 409", head.call("POST", "/api/admin/registrations", {
        "studentId": student_id, "courseId": course["id"], "semester": "2026-FALL"}), 409, "ALREADY_REGISTERED")
    mine = teacher.call("GET", "/api/teacher/courses")[1]
    check("teacher sees only own class", [c["code"] for c in mine] == ["TST100"], mine)
    roster = expect("teacher sees the roster", teacher.call("GET", "/api/teacher/courses/%d/roster" % course["id"]), 200)
    check("roster lists the student", [r["studentName"] for r in roster] == ["Tess Student"], roster)
    expect("teacher gives a mark", teacher.call("PUT", "/api/teacher/registrations/%d/grade" % enrollment["id"], {"grade": 88}), 200)
    expect("mark above 100 is 400", teacher.call("PUT", "/api/teacher/registrations/%d/grade" % enrollment["id"], {"grade": 101}), 400)
    other_course = next(c for c in head.call("GET", "/api/admin/courses")[1] if c["code"] == "CS101")
    expect("teacher cannot see another teacher's roster", teacher.call("GET", "/api/teacher/courses/%d/roster" % other_course["id"]), 403, "NOT_YOUR_COURSE")
    other_reg = next(r for r in head.call("GET", "/api/admin/registrations")[1] if r["courseCode"] == "CS101")
    expect("teacher cannot mark another teacher's student", teacher.call("PUT", "/api/teacher/registrations/%d/grade" % other_reg["id"], {"grade": 1}), 403, "NOT_YOUR_COURSE")
    expect("teacher cannot post to another teacher's class", teacher.call("POST", "/api/teacher/courses/%d/announcements" % other_course["id"], {"title": "x", "message": "y"}), 403, "NOT_YOUR_COURSE")
    mine = student.call("GET", "/api/student/courses")[1]
    check("student sees own class with the mark", len(mine) == 1 and mine[0]["grade"] == 88 and mine[0]["teacherName"] == "Nia Teacher", mine)
    profile = student.call("GET", "/api/student/profile")[1]
    check("student profile is the student's own", profile["username"] == "tess", profile)

    print("\n== Announcements ==")
    note = expect("teacher posts a class announcement", teacher.call("POST", "/api/teacher/courses/%d/announcements" % course["id"],
                                                                      {"title": "Room change", "message": "We meet in B12."}), 201)
    titles = [a["title"] for a in student.call("GET", "/api/student/announcements")[1]]
    check("enrolled student sees it", "Room change" in titles, titles)
    ana = signed_in("ana", DEMO_PW, "STUDENT")
    titles = [a["title"] for a in ana.call("GET", "/api/student/announcements")[1]]
    check("a student of another class does not see it", "Room change" not in titles and "Welcome" in titles, titles)
    wide = expect("headmaster posts a school-wide announcement", head.call("POST", "/api/admin/announcements",
                                                                             {"title": "Holiday", "message": "School is closed Monday."}), 201)
    check("everyone sees school-wide news", "Holiday" in [a["title"] for a in ana.call("GET", "/api/announcements")[1]])
    expect("teacher cannot delete the headmaster's announcement", teacher.call("DELETE", "/api/teacher/announcements/%d" % wide["id"]), 403, "NOT_YOUR_ANNOUNCEMENT")
    expect("teacher deletes own announcement", teacher.call("DELETE", "/api/teacher/announcements/%d" % note["id"]), 204)
    expect("headmaster deletes an announcement", head.call("DELETE", "/api/admin/announcements/%d" % wide["id"]), 204)

    print("\n== Update and delete ==")
    updated = expect("headmaster updates the student", head.call("PUT", "/api/admin/students/%d" % student_id, {
        "name": "Tess Updated", "email": "tess@demo.invalid", "major": "ee"}), 200)
    check("update is stored and normalised", updated["name"] == "Tess Updated" and updated["major"] == "EE", updated)
    check("student sees the new name", student.call("GET", "/api/student/profile")[1]["name"] == "Tess Updated")
    expect("student with enrollments cannot be deleted", head.call("DELETE", "/api/admin/students/%d" % student_id), 409, "HAS_REGISTRATIONS")
    expect("class with enrollments cannot be deleted", head.call("DELETE", "/api/admin/courses/%d" % course["id"]), 409, "HAS_REGISTRATIONS")
    renamed = expect("headmaster updates the class", head.call("PUT", "/api/admin/courses/%d" % course["id"], {
        "code": "TST101", "title": "Renamed Class", "teacherId": None}), 200)
    check("class update works, teacher removed", renamed["code"] == "TST101" and renamed.get("teacherName") is None, renamed)
    expect("teacher no longer sees the class", teacher.call("GET", "/api/teacher/courses"), 200)
    check("class list of teacher is empty now", teacher.call("GET", "/api/teacher/courses")[1] == [])
    expect("headmaster removes the enrollment", head.call("DELETE", "/api/admin/registrations/%d" % enrollment["id"]), 204)
    expect("headmaster deletes the class", head.call("DELETE", "/api/admin/courses/%d" % course["id"]), 204)

    print("\n== Passwords and sessions ==")
    expect("wrong current password is 400", student.call("POST", "/api/me/password", {"currentPassword": "bad", "newPassword": "NewPassword2026"}), 400, "WRONG_PASSWORD")
    expect("weak new password is 400", student.call("POST", "/api/me/password", {"currentPassword": "TessStudent2026", "newPassword": "short"}), 400)
    expect("student changes own password", student.call("POST", "/api/me/password", {"currentPassword": "TessStudent2026", "newPassword": "NewPassword2026"}), 204)
    expect("old password no longer works", Client().login("tess", "TessStudent2026"), 401)
    signed_in("tess", "NewPassword2026", "STUDENT")
    expect("headmaster resets a student password", head.call("POST", "/api/admin/students/%d/reset-password" % student_id, {"newPassword": "ResetByHead2026"}), 204)
    signed_in("tess", "ResetByHead2026", "STUDENT")
    expect("headmaster disables the student", head.call("POST", "/api/admin/students/%d/status" % student_id, {"status": "DISABLED"}), 200)
    expect("open session of a disabled student stops working", student.call("GET", "/api/student/profile"), 401)
    expect("disabled student cannot sign in", Client().login("tess", "ResetByHead2026"), 403, "DISABLED")
    expect("headmaster enables the student again", head.call("POST", "/api/admin/students/%d/status" % student_id, {"status": "ACTIVE"}), 200)
    expect("headmaster deletes the student", head.call("DELETE", "/api/admin/students/%d" % student_id), 204)
    expect("deleted student cannot sign in", Client().login("tess", "ResetByHead2026"), 401, "BAD_CREDENTIALS")

    print("\n== Teacher lifecycle ==")
    expect("headmaster disables the teacher", head.call("POST", "/api/admin/teachers/%d/status" % nia["id"], {"status": "DISABLED"}), 200)
    expect("open session of a disabled teacher stops working", teacher.call("GET", "/api/teacher/courses"), 401)
    expect("disabled teacher cannot sign in", Client().login("nia", "NiaTeach2026"), 403, "DISABLED")
    expect("headmaster deletes the teacher", head.call("DELETE", "/api/admin/teachers/%d" % nia["id"]), 204)

    print("\n== Sign out and guessing protection ==")
    expect("sign out", ana.call("POST", "/api/auth/logout"), 204)
    expect("after sign out the API is closed again", ana.call("GET", "/api/me"), 401)
    guesser = Client()
    for _ in range(5):
        guesser.login("guess.target", "wrong-guess-1")
    expect("sixth wrong guess is slowed down (429)", guesser.login("guess.target", "wrong-guess-2"), 429, "TOO_MANY_ATTEMPTS")

    print("\n%d checks passed, %d failed" % (passed, failed))
    return 0 if failed == 0 else 1


if __name__ == "__main__":
    sys.exit(main())
