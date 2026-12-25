const express = require("express");
const pool = require("../db");
const { requireAuth } = require("../middleware/auth");
const { callSchema } = require("../validation/schemas");
const { broadcastToAdminTeam } = require("../realtime");

const router = express.Router();

router.get("/", requireAuth, async (req, res) => {
  try {
    const [rows] = await pool.query(
      `SELECT cc.id, cc.student_id, s.name AS student_name, cc.logged_by_name,
              cc.company_name, cc.hr_name, cc.hr_phone, cc.hr_email, cc.call_datetime, cc.remarks
       FROM company_calls cc
       INNER JOIN students s ON s.id = cc.student_id
       WHERE cc.admin_id = ?
       ORDER BY cc.created_at DESC`,
      [req.user.adminId]
    );

    return res.json({
      calls: rows.map((r) => ({
        id: r.id,
        studentId: r.student_id,
        studentName: r.student_name,
        loggedByName: r.logged_by_name,
        companyName: r.company_name,
        hrName: r.hr_name,
        hrPhone: r.hr_phone,
        hrEmail: r.hr_email || "",
        callDateTime: r.call_datetime,
        remarks: r.remarks || ""
      }))
    });
  } catch (err) {
    return res.status(500).json({ error: "Failed to load company calls." });
  }
});

router.post("/", requireAuth, async (req, res) => {
  const parsed = callSchema.safeParse(req.body);
  if (!parsed.success) {
    return res.status(400).json({ error: parsed.error.issues[0].message });
  }

  const { studentId, companyName, hrName, hrPhone, hrEmail, callDateTime, remarks } = parsed.data;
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
      `INSERT INTO company_calls
       (admin_id, student_id, coordinator_id, logged_by_name, company_name, hr_name, hr_phone, hr_email, call_datetime, remarks)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
      [req.user.adminId, studentId, coordinatorId, req.user.name, companyName, hrName, hrPhone, hrEmail || null, callDateTime, remarks]
    );

    broadcastToAdminTeam(req.user.adminId, "DATA_UPDATED", { entity: "calls" });
    return res.status(201).json({ id: result.insertId, message: "Company call logged." });
  } catch (err) {
    console.error("Create call error:", err.message);
    return res.status(500).json({ error: "Failed to save company call." });
  }
});

router.put("/:id", requireAuth, async (req, res) => {
  const callId = Number(req.params.id);
  if (!Number.isInteger(callId) || callId <= 0) {
    return res.status(400).json({ error: "Invalid call ID." });
  }

  const parsed = callSchema.safeParse(req.body);
  if (!parsed.success) {
    return res.status(400).json({ error: parsed.error.issues[0].message });
  }

  const { studentId, companyName, hrName, hrPhone, hrEmail, callDateTime, remarks } = parsed.data;

  try {
    const [result] = await pool.query(
      `UPDATE company_calls
       SET student_id = ?, company_name = ?, hr_name = ?, hr_phone = ?, hr_email = ?, call_datetime = ?, remarks = ?
       WHERE id = ? AND admin_id = ?`,
      [studentId, companyName, hrName, hrPhone, hrEmail || null, callDateTime, remarks, callId, req.user.adminId]
    );
    if (result.affectedRows === 0) {
      return res.status(404).json({ error: "Company call not found." });
    }
    broadcastToAdminTeam(req.user.adminId, "DATA_UPDATED", { entity: "calls" });
    return res.json({ message: "Company call updated." });
  } catch (err) {
    return res.status(500).json({ error: "Failed to update company call." });
  }
});

module.exports = router;
