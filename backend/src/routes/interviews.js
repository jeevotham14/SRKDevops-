const express = require("express");
const pool = require("../db");
const { requireAuth, requireRole } = require("../middleware/auth");
const { interviewSchema } = require("../validation/schemas");
const { broadcastToAdminTeam } = require("../realtime");

const router = express.Router();

router.get("/", requireAuth, async (req, res) => {
  try {
    const [rows] = await pool.query(
      `SELECT iv.id, iv.student_id, s.name AS student_name, iv.company_name,
              iv.role_title, iv.interview_datetime, iv.status, iv.feedback
       FROM interviews iv
       INNER JOIN students s ON s.id = iv.student_id
       WHERE iv.admin_id = ?
       ORDER BY iv.created_at DESC`,
      [req.user.adminId]
    );

    return res.json({
      interviews: rows.map((r) => ({
        id: r.id,
        studentId: r.student_id,
        studentName: r.student_name,
        companyName: r.company_name,
        roleTitle: r.role_title,
        interviewDateTime: r.interview_datetime,
        status: r.status,
        feedback: r.feedback || ""
      }))
    });
  } catch (err) {
    return res.status(500).json({ error: "Failed to load interviews." });
  }
});

router.post("/", requireAuth, requireRole(["COORDINATOR"]), async (req, res) => {
  const parsed = interviewSchema.safeParse(req.body);
  if (!parsed.success) {
    return res.status(400).json({ error: parsed.error.issues[0].message });
  }

  const { studentId, companyName, roleTitle, interviewDateTime, status, feedback } = parsed.data;
  const coordinatorId = req.user.role === "COORDINATOR" ? req.user.id : null;

  try {
    const [students] = await pool.query(
      "SELECT id FROM students WHERE id = ? AND admin_id = ? LIMIT 1",
      [studentId, req.user.adminId]
    );
    if (students.length === 0) {
      return res.status(404).json({ error: "Selected student not found in your team." });
    }

    const [result] = await pool.query(
      `INSERT INTO interviews (admin_id, student_id, coordinator_id, company_name, role_title, interview_datetime, status, feedback)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
      [req.user.adminId, studentId, coordinatorId, companyName, roleTitle, interviewDateTime, status, feedback]
    );

    await pool.query(
      "UPDATE students SET updated_at = CURRENT_TIMESTAMP WHERE id = ? AND admin_id = ?",
      [studentId, req.user.adminId]
    );

    broadcastToAdminTeam(req.user.adminId, "DATA_UPDATED", { entity: "interviews" });
    return res.status(201).json({ id: result.insertId, message: "Interview scheduled." });
  } catch (err) {
    return res.status(500).json({ error: "Failed to schedule interview." });
  }
});

router.put("/:id", requireAuth, requireRole(["COORDINATOR"]), async (req, res) => {
  const interviewId = Number(req.params.id);
  if (!Number.isInteger(interviewId) || interviewId <= 0) {
    return res.status(400).json({ error: "Invalid interview ID." });
  }

  const parsed = interviewSchema.safeParse(req.body);
  if (!parsed.success) {
    return res.status(400).json({ error: parsed.error.issues[0].message });
  }

  const { studentId, companyName, roleTitle, interviewDateTime, status, feedback } = parsed.data;

  try {
    const [result] = await pool.query(
      `UPDATE interviews
       SET student_id = ?, company_name = ?, role_title = ?, interview_datetime = ?, status = ?, feedback = ?
       WHERE id = ? AND admin_id = ?`,
      [studentId, companyName, roleTitle, interviewDateTime, status, feedback, interviewId, req.user.adminId]
    );
    if (result.affectedRows === 0) {
      return res.status(404).json({ error: "Interview not found." });
    }

    await pool.query(
      "UPDATE students SET updated_at = CURRENT_TIMESTAMP WHERE id = ? AND admin_id = ?",
      [studentId, req.user.adminId]
    );

    broadcastToAdminTeam(req.user.adminId, "DATA_UPDATED", { entity: "interviews" });
    return res.json({ message: "Interview updated." });
  } catch (err) {
    return res.status(500).json({ error: "Failed to update interview." });
  }
});

module.exports = router;
