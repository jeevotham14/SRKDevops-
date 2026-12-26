const express = require("express");
const pool = require("../db");
const { requireAuth, requireRole } = require("../middleware/auth");
const { studentSchema } = require("../validation/schemas");
const { broadcastToAdminTeam } = require("../realtime");

const router = express.Router();

router.get("/", requireAuth, async (req, res) => {
  try {
    const [rows] = await pool.query(
      `SELECT s.id, s.admin_id, s.coordinator_id, s.managed_by_name, s.name, s.track, s.email, s.phone, s.placement_status,
              DATE_FORMAT(s.updated_at, '%d %b %Y, %h:%i %p') AS shared_date,
              (SELECT COUNT(*) FROM company_calls cc WHERE cc.student_id = s.id) AS callsCount,
              (SELECT COUNT(*) FROM interviews iv WHERE iv.student_id = s.id) AS interviewsCount,
              (SELECT COUNT(*) FROM interviews iv WHERE iv.student_id = s.id AND iv.status = 'FEEDBACK_PENDING') AS pendingCount,
              (SELECT COUNT(*) FROM interviews iv WHERE iv.student_id = s.id AND iv.status = 'SELECTED') AS selectedCount
       FROM students s
       WHERE s.admin_id = ?
       ORDER BY s.created_at DESC`,
      [req.user.adminId]
    );

    return res.json({
      students: rows.map((r) => ({
        id: r.id,
        coordinatorId: r.coordinator_id,
        managedByName: r.managed_by_name,
        name: r.name,
        track: r.track,
        email: r.email || "",
        phone: r.phone || "",
        placementStatus: r.placement_status,
        sharedDate: r.shared_date || "",
        callsCount: Number(r.callsCount),
        interviewsCount: Number(r.interviewsCount),
        pendingCount: Number(r.pendingCount),
        selectedCount: Number(r.selectedCount)
      }))
    });
  } catch (err) {
    console.error("Get students error:", err.message);
    return res.status(500).json({ error: "Failed to load students." });
  }
});

router.post("/", requireAuth, requireRole(["COORDINATOR"]), async (req, res) => {
  const parsed = studentSchema.safeParse(req.body);
  if (!parsed.success) {
    return res.status(400).json({ error: parsed.error.issues[0].message });
  }

  const { name, track, email, phone, placementStatus, coordinatorId } = parsed.data;
  const assignedCoordinatorId = req.user.role === "COORDINATOR" ? req.user.id : (coordinatorId || null);

  try {
    let managedBy = req.user.name;
    if (assignedCoordinatorId && req.user.role === "ADMIN") {
      const [coords] = await pool.query(
        "SELECT name FROM coordinators WHERE id = ? AND admin_id = ? LIMIT 1",
        [assignedCoordinatorId, req.user.adminId]
      );
      if (coords.length === 0) {
        return res.status(400).json({ error: "Selected coordinator does not belong to your team." });
      }
      managedBy = coords[0].name;
    }

    const [result] = await pool.query(
      `INSERT INTO students (admin_id, coordinator_id, managed_by_name, name, track, email, phone, placement_status)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
      [req.user.adminId, assignedCoordinatorId, managedBy, name, track, email || null, phone || null, placementStatus]
    );

    broadcastToAdminTeam(req.user.adminId, "DATA_UPDATED", { entity: "students" });
    return res.status(201).json({ id: result.insertId, message: "Student created." });
  } catch (err) {
    console.error("Create student error:", err.message);
    return res.status(500).json({ error: "Failed to create student." });
  }
});

router.put("/:id", requireAuth, requireRole(["COORDINATOR"]), async (req, res) => {
  const studentId = Number(req.params.id);
  if (!Number.isInteger(studentId) || studentId <= 0) {
    return res.status(400).json({ error: "Invalid student ID." });
  }

  const parsed = studentSchema.safeParse(req.body);
  if (!parsed.success) {
    return res.status(400).json({ error: parsed.error.issues[0].message });
  }

  const { name, track, email, phone, placementStatus } = parsed.data;

  try {
    const [result] = await pool.query(
      `UPDATE students
       SET name = ?, track = ?, email = ?, phone = ?, placement_status = ?
       WHERE id = ? AND admin_id = ?`,
      [name, track, email || null, phone || null, placementStatus, studentId, req.user.adminId]
    );

    if (result.affectedRows === 0) {
      return res.status(404).json({ error: "Student not found." });
    }

    broadcastToAdminTeam(req.user.adminId, "DATA_UPDATED", { entity: "students" });
    return res.json({ message: "Student updated." });
  } catch (err) {
    console.error("Update student error:", err.message);
    return res.status(500).json({ error: "Failed to update student." });
  }
});

router.delete("/:id", requireAuth, requireRole(["COORDINATOR"]), async (req, res) => {
  const studentId = Number(req.params.id);
  if (!Number.isInteger(studentId) || studentId <= 0) {
    return res.status(400).json({ error: "Invalid student ID." });
  }

  try {
    const [result] = await pool.query(
      "DELETE FROM students WHERE id = ? AND admin_id = ?",
      [studentId, req.user.adminId]
    );
    if (result.affectedRows === 0) {
      return res.status(404).json({ error: "Student not found." });
    }
    broadcastToAdminTeam(req.user.adminId, "DATA_UPDATED", { entity: "students" });
    return res.json({ message: "Student deleted." });
  } catch (err) {
    return res.status(500).json({ error: "Failed to delete student." });
  }
});

module.exports = router;
