const express = require("express");
const pool = require("../db");
const { requireAuth, requireRole } = require("../middleware/auth");

const router = express.Router();

// Accessible by both Coordinator and Admin (Admin gets coordinator operational view too)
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

    const [[callCountRow]] = await pool.query(
      `SELECT COUNT(*) AS cnt FROM company_calls WHERE ${studentFilter}`,
      studentParams
    );

    const [[interviewCountRow]] = await pool.query(
      `SELECT COUNT(*) AS cnt FROM interviews WHERE ${studentFilter}`,
      studentParams
    );

    const [[feedbackCountRow]] = await pool.query(
      `SELECT COUNT(*) AS cnt FROM interviews WHERE ${studentFilter} AND status IN ('COMPLETED', 'SELECTED')`,
      studentParams
    );

    const [updates] = await pool.query(
      `SELECT s.id, s.name, s.track, s.managed_by_name,
              (SELECT COUNT(*) FROM company_calls cc WHERE cc.student_id = s.id) AS callsCount,
              (SELECT COUNT(*) FROM interviews iv WHERE iv.student_id = s.id) AS interviewsCount
       FROM students s
       WHERE ${isCoord ? "s.admin_id = ? AND s.coordinator_id = ?" : "s.admin_id = ?"}
       ORDER BY s.updated_at DESC
       LIMIT 10`,
      studentParams
    );

    return res.json({
      assignedStudents: Number(studentCountRow.cnt),
      companyCalls: Number(callCountRow.cnt),
      interviewsCount: Number(interviewCountRow.cnt),
      feedbackReceived: Number(feedbackCountRow.cnt),
      updates: updates.map((u) => ({
        id: u.id,
        name: u.name,
        track: u.track,
        managedByName: u.managed_by_name,
        callsCount: Number(u.callsCount),
        interviewsCount: Number(u.interviewsCount)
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
    const [[totalCalls]] = await pool.query(
      "SELECT COUNT(*) AS cnt FROM company_calls WHERE admin_id = ?",
      [adminId]
    );
    const [[totalInterviews]] = await pool.query(
      "SELECT COUNT(*) AS cnt FROM interviews WHERE admin_id = ?",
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
              (SELECT COUNT(*) FROM company_calls cc WHERE cc.coordinator_id = c.id) AS callsCount,
              (SELECT COUNT(*) FROM interviews iv WHERE iv.coordinator_id = c.id) AS interviewsCount
       FROM coordinators c
       WHERE c.admin_id = ?
       ORDER BY c.created_at DESC`,
      [adminId]
    );

    return res.json({
      adminCode: adminInfo?.admin_code || "",
      totalStudents: Number(totalStudents.cnt),
      coordinatorsCount: Number(totalCoordinators.cnt),
      companyCalls: Number(totalCalls.cnt),
      interviewsCount: Number(totalInterviews.cnt),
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
      }))
    });
  } catch (err) {
    console.error("Admin dashboard error:", err.message);
    return res.status(500).json({ error: "Failed to load admin dashboard." });
  }
});

module.exports = router;
