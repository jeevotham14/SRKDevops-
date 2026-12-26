const express = require("express");
const pool = require("../db");
const { requireAuth, requireRole } = require("../middleware/auth");

const router = express.Router();

function buildCompanyFeedbackMap(callRows) {
  const byStudent = new Map();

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

    const [[callFeedbackTodayRow]] = await pool.query(
      `SELECT COUNT(*) AS cnt
       FROM company_calls
       WHERE ${studentFilter}
         AND (DATE(created_at) = CURDATE() OR DATE(updated_at) = CURDATE())
         AND TRIM(COALESCE(remarks, '')) <> ''`,
      studentParams
    );

    const [[hrCountRow]] = await pool.query(
      "SELECT COUNT(*) AS cnt FROM hr_contacts WHERE admin_id = ?",
      [adminId]
    );

    const [updates] = await pool.query(
      `SELECT s.id, s.name, s.track, s.phone, s.email, s.placement_status, s.managed_by_name,
              DATE_FORMAT(s.updated_at, '%d %b %Y, %h:%i %p') AS shared_date,
              (SELECT COUNT(*) FROM company_calls cc WHERE cc.student_id = s.id AND DATE(cc.created_at) = CURDATE()) AS callsCount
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

    const companyMap = buildCompanyFeedbackMap(callRows);

    return res.json({
      assignedStudents: Number(studentCountRow.cnt),
      companyCalls: Number(callTodayRow.cnt),
      feedbackReceived: Number(callFeedbackTodayRow.cnt),
      hrContactsCount: Number(hrCountRow.cnt),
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
    const [[feedbackToday]] = await pool.query(
      `SELECT COUNT(*) AS cnt
       FROM company_calls
       WHERE admin_id = ?
         AND (DATE(created_at) = CURDATE() OR DATE(updated_at) = CURDATE())
         AND TRIM(COALESCE(remarks, '')) <> ''`,
      [adminId]
    );

    const [coordinatorRows] = await pool.query(
      `SELECT c.id, c.name, c.email, c.phone,
              (SELECT COUNT(*) FROM students s WHERE s.coordinator_id = c.id) AS studentsCount,
              (SELECT COUNT(*) FROM company_calls cc WHERE cc.coordinator_id = c.id AND DATE(cc.created_at) = CURDATE()) AS callsCount,
              (SELECT COUNT(*) FROM company_calls cc WHERE cc.coordinator_id = c.id) AS totalCallsCount
       FROM coordinators c
       WHERE c.admin_id = ?
       ORDER BY c.created_at DESC`,
      [adminId]
    );

    const [studentRows] = await pool.query(
      `SELECT s.id, s.coordinator_id, s.managed_by_name, s.name, s.track, s.phone, s.email, s.placement_status,
              DATE_FORMAT(s.updated_at, '%d %b %Y, %h:%i %p') AS shared_date,
              (SELECT COUNT(*) FROM company_calls cc WHERE cc.student_id = s.id) AS callsCount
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

    const companyMap = buildCompanyFeedbackMap(callRows);

    const mapStudentDetail = (s) => ({
      id: s.id,
      name: s.name,
      track: s.track,
      phone: s.phone || "",
      email: s.email || "",
      placementStatus: s.placement_status,
      sharedDate: s.shared_date,
      callsCount: Number(s.callsCount),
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
      feedbackReceived: Number(feedbackToday.cnt),
      coordinatorPerformance: coordinatorRows.map((c) => ({
        id: c.id,
        name: c.name,
        email: c.email,
        phone: c.phone,
        studentsCount: Number(c.studentsCount),
        callsCount: Number(c.callsCount),
        totalCallsCount: Number(c.totalCallsCount)
      })),
      coordinatorDetails
    });
  } catch (err) {
    console.error("Admin dashboard error:", err.message);
    return res.status(500).json({ error: "Failed to load admin dashboard." });
  }
});

// Live chronological feed of updated data scoped to the user's team
router.get("/notifications", requireAuth, async (req, res) => {
  try {
    const adminId = req.user.adminId;
    const isCoord = req.user.role === "COORDINATOR";
    const callFilter = isCoord ? "cc.admin_id = ? AND cc.coordinator_id = ?" : "cc.admin_id = ?";
    const stuFilter = isCoord ? "s.admin_id = ? AND s.coordinator_id = ?" : "s.admin_id = ?";
    const params = isCoord ? [adminId, req.user.id] : [adminId];

    const [callRows] = await pool.query(
      `SELECT cc.id, cc.student_id, s.name AS student_name, cc.company_name, cc.hr_name,
              cc.remarks, cc.logged_by_name, cc.created_at, cc.updated_at,
              DATE_FORMAT(cc.updated_at, '%d %b %Y, %h:%i %p') AS time_label,
              UNIX_TIMESTAMP(cc.updated_at) * 1000 AS ts_ms,
              DATE(cc.updated_at) = CURDATE() AS is_today
       FROM company_calls cc
       INNER JOIN students s ON s.id = cc.student_id
       WHERE ${callFilter}
       ORDER BY cc.updated_at DESC
       LIMIT 30`,
      params
    );

    const [studentRows] = await pool.query(
      `SELECT s.id, s.name, s.track, s.managed_by_name, s.created_at, s.updated_at,
              DATE_FORMAT(s.updated_at, '%d %b %Y, %h:%i %p') AS time_label,
              UNIX_TIMESTAMP(s.updated_at) * 1000 AS ts_ms,
              DATE(s.updated_at) = CURDATE() AS is_today
       FROM students s
       WHERE ${stuFilter}
       ORDER BY s.updated_at DESC
       LIMIT 20`,
      params
    );

    const [hrRows] = await pool.query(
      `SELECT h.id, h.company_name, h.hr_name, h.phone, h.shared_by_name, h.created_at, h.updated_at,
              DATE_FORMAT(h.updated_at, '%d %b %Y, %h:%i %p') AS time_label,
              UNIX_TIMESTAMP(h.updated_at) * 1000 AS ts_ms,
              DATE(h.updated_at) = CURDATE() AS is_today
       FROM hr_contacts h
       WHERE h.admin_id = ?
       ORDER BY h.updated_at DESC
       LIMIT 20`,
      [adminId]
    );

    const [chatRows] = await pool.query(
      `SELECT m.id, m.sender_name, m.message_text, m.created_at,
              DATE_FORMAT(m.created_at, '%d %b %Y, %h:%i %p') AS time_label,
              UNIX_TIMESTAMP(m.created_at) * 1000 AS ts_ms,
              DATE(m.created_at) = CURDATE() AS is_today
       FROM chat_messages m
       WHERE m.admin_id = ?
       ORDER BY m.created_at DESC
       LIMIT 15`,
      [adminId]
    );

    const items = [];

    for (const c of callRows) {
      const wasEdited = new Date(c.updated_at).getTime() > new Date(c.created_at).getTime() + 1000;
      const hasFeedback = Boolean(c.remarks && c.remarks.trim().length > 0);
      items.push({
        id: `call_${c.id}_${Number(c.ts_ms)}`,
        category: hasFeedback ? "FEEDBACK" : "CALL",
        targetId: c.student_id,
        title: wasEdited
          ? `Updated Call & Feedback • ${c.company_name}`
          : `New Company Call • ${c.company_name}`,
        subtitle: hasFeedback
          ? `Student: ${c.student_name} • Feedback: ${c.remarks} • By ${c.logged_by_name}`
          : `Student: ${c.student_name} • HR: ${c.hr_name} • By ${c.logged_by_name}`,
        feedback: c.remarks || "",
        timeLabel: c.time_label,
        isToday: Boolean(c.is_today),
        timestampMs: Number(c.ts_ms)
      });
    }

    for (const s of studentRows) {
      const wasEdited = new Date(s.updated_at).getTime() > new Date(s.created_at).getTime() + 1000;
      items.push({
        id: `stu_${s.id}_${Number(s.ts_ms)}`,
        category: "STUDENT",
        targetId: s.id,
        title: wasEdited ? `Student Updated • ${s.name}` : `New Student Added • ${s.name}`,
        subtitle: `${s.track} • Managed by ${s.managed_by_name}`,
        feedback: "",
        timeLabel: s.time_label,
        isToday: Boolean(s.is_today),
        timestampMs: Number(s.ts_ms)
      });
    }

    for (const h of hrRows) {
      const wasEdited = new Date(h.updated_at).getTime() > new Date(h.created_at).getTime() + 1000;
      items.push({
        id: `hr_${h.id}_${Number(h.ts_ms)}`,
        category: "HR",
        targetId: h.id,
        title: wasEdited ? `HR Contact Updated • ${h.company_name}` : `New HR Contact • ${h.company_name}`,
        subtitle: `${h.hr_name} (${h.phone}) • Shared by ${h.shared_by_name}`,
        feedback: "",
        timeLabel: h.time_label,
        isToday: Boolean(h.is_today),
        timestampMs: Number(h.ts_ms)
      });
    }

    for (const m of chatRows) {
      items.push({
        id: `chat_${m.id}_${Number(m.ts_ms)}`,
        category: "CHAT",
        targetId: m.id,
        title: `Team Chat • ${m.sender_name}`,
        subtitle: m.message_text,
        feedback: "",
        timeLabel: m.time_label,
        isToday: Boolean(m.is_today),
        timestampMs: Number(m.ts_ms)
      });
    }

    items.sort((a, b) => b.timestampMs - a.timestampMs);

    return res.json({
      notifications: items.slice(0, 50)
    });
  } catch (err) {
    console.error("Notifications error:", err.message);
    return res.status(500).json({ error: "Failed to load notifications." });
  }
});

module.exports = router;
