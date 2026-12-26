const express = require("express");
const pool = require("../db");
const { requireAuth, requireRole } = require("../middleware/auth");

const router = express.Router();

function buildCompanyFeedbackMap(callRows, interviewRows) {
  const byStudent = new Map();

  for (const iv of interviewRows) {
    if (!byStudent.has(iv.student_id)) byStudent.set(iv.student_id, []);
    byStudent.get(iv.student_id).push({
      kind: "INTERVIEW",
      sourceId: iv.id,
      companyName: iv.company_name,
      roleTitle: iv.role_title,
      dateTime: iv.interview_datetime,
      status: iv.status,
      feedback: iv.feedback || ""
    });
  }

  for (const cc of callRows) {
    if (!byStudent.has(cc.student_id)) byStudent.set(cc.student_id, []);
    byStudent.get(cc.student_id).push({
      kind: "CALL",
      sourceId: cc.id,
      companyName: cc.company_name,
      roleTitle: `HR: ${cc.hr_name}`,
      dateTime: cc.call_datetime,
      status: "CALL_LOGGED",
      feedback: cc.remarks || ""
    });
  }

  return byStudent;
}

// Accessible by both Coordinator and Admin (Admin gets coordinator operational view too)
// Daily counters reset automatically each fresh day (DATE(...) = CURDATE()).
router.get("/coordinator", requireAuth, async (req, res) => {
  try {
    const adminId = req.user.adminId;
    const isCoord = req.user.role === "COORDINATOR";

    const studentFilter = isCoord ? "admin_id = ? AND coordinator_id = ?" : "admin_id = ?";
    const studentParams = isCoord ? [adminId, req.user.id] : [adminId];

    const [[studentCountRow]] = await pool.query(
      `SELECT COUNT(*) AS cnt FROM students WHERE ${studentFilter}`,
      studentParams
    );

    const [[callTodayRow]] = await pool.query(
      `SELECT COUNT(*) AS cnt
       FROM company_calls
       WHERE ${studentFilter} AND DATE(created_at) = CURDATE()`,
      studentParams
    );

    const [[interviewTodayRow]] = await pool.query(
      `SELECT COUNT(*) AS cnt
       FROM interviews
       WHERE ${studentFilter}
         AND (DATE(created_at) = CURDATE() OR DATE(updated_at) = CURDATE())`,
      studentParams
    );

    const [[interviewFeedbackTodayRow]] = await pool.query(
      `SELECT COUNT(*) AS cnt
       FROM interviews
       WHERE ${studentFilter}
         AND (DATE(created_at) = CURDATE() OR DATE(updated_at) = CURDATE())
         AND (TRIM(COALESCE(feedback, '')) <> '' OR status IN ('COMPLETED', 'SELECTED'))`,
      studentParams
    );

    const [[callFeedbackTodayRow]] = await pool.query(
      `SELECT COUNT(*) AS cnt
       FROM company_calls
       WHERE ${studentFilter}
         AND (DATE(created_at) = CURDATE() OR DATE(updated_at) = CURDATE())
         AND TRIM(COALESCE(remarks, '')) <> ''`,
      studentParams
    );

    const [updates] = await pool.query(
      `SELECT s.id, s.name, s.track, s.phone, s.email, s.placement_status, s.managed_by_name,
              DATE_FORMAT(s.updated_at, '%d %b %Y, %h:%i %p') AS shared_date,
              (SELECT COUNT(*) FROM company_calls cc WHERE cc.student_id = s.id AND DATE(cc.created_at) = CURDATE()) AS callsCount,
              (SELECT COUNT(*) FROM interviews iv WHERE iv.student_id = s.id AND (DATE(iv.created_at) = CURDATE() OR DATE(iv.updated_at) = CURDATE())) AS interviewsCount
       FROM students s
       WHERE ${isCoord ? "s.admin_id = ? AND s.coordinator_id = ?" : "s.admin_id = ?"}
       ORDER BY s.updated_at DESC
       LIMIT 25`,
      studentParams
    );

    const [callRows] = await pool.query(
      `SELECT id, student_id, company_name, hr_name, call_datetime, remarks
       FROM company_calls
       WHERE ${studentFilter}
       ORDER BY updated_at DESC`,
      studentParams
    );

    const [interviewRows] = await pool.query(
      `SELECT id, student_id, company_name, role_title, interview_datetime, status, feedback
       FROM interviews
       WHERE ${studentFilter}
       ORDER BY updated_at DESC`,
      studentParams
    );

    const companyMap = buildCompanyFeedbackMap(callRows, interviewRows);

    return res.json({
      assignedStudents: Number(studentCountRow.cnt),
      companyCalls: Number(callTodayRow.cnt),
      interviewsCount: Number(interviewTodayRow.cnt),
      feedbackReceived: Number(interviewFeedbackTodayRow.cnt) + Number(callFeedbackTodayRow.cnt),
      updates: updates.map((u) => ({
        id: u.id,
        name: u.name,
        track: u.track,
        phone: u.phone || "",
        email: u.email || "",
        placementStatus: u.placement_status,
        managedByName: u.managed_by_name,
        sharedDate: u.shared_date,
        callsCount: Number(u.callsCount),
        interviewsCount: Number(u.interviewsCount),
        companies: companyMap.get(u.id) || []
      }))
    });
  } catch (err) {
    console.error("Coordinator dashboard error:", err.message);
    return res.status(500).json({ error: "Failed to load coordinator dashboard." });
  }
});

// Strictly Admin-only: Coordinators receive 403 Forbidden
router.get("/admin", requireAuth, requireRole(["ADMIN"]), async (req, res) => {
  try {
    const adminId = req.user.id;

    const [[adminInfo]] = await pool.query(
      "SELECT id, name, email, admin_code FROM admins WHERE id = ? LIMIT 1",
      [adminId]
    );
    const [[totalStudents]] = await pool.query(
      "SELECT COUNT(*) AS cnt FROM students WHERE admin_id = ?",
      [adminId]
    );
    const [[totalCoordinators]] = await pool.query(
      "SELECT COUNT(*) AS cnt FROM coordinators WHERE admin_id = ?",
      [adminId]
    );
    const [[callsToday]] = await pool.query(
      "SELECT COUNT(*) AS cnt FROM company_calls WHERE admin_id = ? AND DATE(created_at) = CURDATE()",
      [adminId]
    );
    const [[interviewsToday]] = await pool.query(
      `SELECT COUNT(*) AS cnt
       FROM interviews
       WHERE admin_id = ? AND (DATE(created_at) = CURDATE() OR DATE(updated_at) = CURDATE())`,
      [adminId]
    );
    const [[selectedCount]] = await pool.query(
      "SELECT COUNT(*) AS cnt FROM interviews WHERE admin_id = ? AND status = 'SELECTED'",
      [adminId]
    );
    const [[feedbackPending]] = await pool.query(
      "SELECT COUNT(*) AS cnt FROM interviews WHERE admin_id = ? AND status = 'FEEDBACK_PENDING'",
      [adminId]
    );

    const [coordinatorRows] = await pool.query(
      `SELECT c.id, c.name, c.email, c.phone,
              (SELECT COUNT(*) FROM students s WHERE s.coordinator_id = c.id) AS studentsCount,
              (SELECT COUNT(*) FROM company_calls cc WHERE cc.coordinator_id = c.id AND DATE(cc.created_at) = CURDATE()) AS callsCount,
              (SELECT COUNT(*) FROM interviews iv WHERE iv.coordinator_id = c.id AND (DATE(iv.created_at) = CURDATE() OR DATE(iv.updated_at) = CURDATE())) AS interviewsCount
       FROM coordinators c
       WHERE c.admin_id = ?
       ORDER BY c.created_at DESC`,
      [adminId]
    );

    const [studentRows] = await pool.query(
      `SELECT s.id, s.coordinator_id, s.managed_by_name, s.name, s.track, s.phone, s.email, s.placement_status,
              DATE_FORMAT(s.updated_at, '%d %b %Y, %h:%i %p') AS shared_date,
              (SELECT COUNT(*) FROM company_calls cc WHERE cc.student_id = s.id) AS callsCount,
              (SELECT COUNT(*) FROM interviews iv WHERE iv.student_id = s.id) AS interviewsCount
       FROM students s
       WHERE s.admin_id = ?
       ORDER BY s.updated_at DESC`,
      [adminId]
    );

    const [callRows] = await pool.query(
      `SELECT id, student_id, company_name, hr_name, call_datetime, remarks
       FROM company_calls
       WHERE admin_id = ?
       ORDER BY updated_at DESC`,
      [adminId]
    );

    const [interviewRows] = await pool.query(
      `SELECT id, student_id, company_name, role_title, interview_datetime, status, feedback
       FROM interviews
       WHERE admin_id = ?
       ORDER BY updated_at DESC`,
      [adminId]
    );

    const companyMap = buildCompanyFeedbackMap(callRows, interviewRows);

    const mapStudentDetail = (s) => ({
      id: s.id,
      name: s.name,
      track: s.track,
      phone: s.phone || "",
      email: s.email || "",
      placementStatus: s.placement_status,
      sharedDate: s.shared_date,
      callsCount: Number(s.callsCount),
      interviewsCount: Number(s.interviewsCount),
      companies: companyMap.get(s.id) || []
    });

    const coordinatorDetails = coordinatorRows.map((c) => ({
      coordinatorId: c.id,
      coordinatorName: c.name,
      coordinatorEmail: c.email,
      coordinatorPhone: c.phone,
      students: studentRows
        .filter((s) => Number(s.coordinator_id) === Number(c.id))
        .map(mapStudentDetail)
    }));

    const adminDirectStudents = studentRows
      .filter((s) => s.coordinator_id === null)
      .map(mapStudentDetail);

    if (adminDirectStudents.length > 0) {
      coordinatorDetails.push({
        coordinatorId: null,
        coordinatorName: `${adminInfo?.name || "Admin"} (Direct)`,
        coordinatorEmail: adminInfo?.email || "",
        coordinatorPhone: "",
        students: adminDirectStudents
      });
    }

    return res.json({
      adminCode: adminInfo?.admin_code || "",
      totalStudents: Number(totalStudents.cnt),
      coordinatorsCount: Number(totalCoordinators.cnt),
      companyCalls: Number(callsToday.cnt),
      interviewsCount: Number(interviewsToday.cnt),
      selectedCount: Number(selectedCount.cnt),
      feedbackPending: Number(feedbackPending.cnt),
      coordinatorPerformance: coordinatorRows.map((c) => ({
        id: c.id,
        name: c.name,
        email: c.email,
        phone: c.phone,
        studentsCount: Number(c.studentsCount),
        callsCount: Number(c.callsCount),
        interviewsCount: Number(c.interviewsCount)
      })),
      coordinatorDetails
    });
  } catch (err) {
    console.error("Admin dashboard error:", err.message);
    return res.status(500).json({ error: "Failed to load admin dashboard." });
  }
});

module.exports = router;
