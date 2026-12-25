const express = require("express");
const pool = require("../db");
const { requireAuth } = require("../middleware/auth");
const { hrContactSchema } = require("../validation/schemas");
const { broadcastToAdminTeam } = require("../realtime");

const router = express.Router();

router.get("/", requireAuth, async (req, res) => {
  try {
    const [rows] = await pool.query(
      `SELECT id, company_name, hr_name, phone, email, shared_by_name,
              DATE_FORMAT(created_at, '%d %b, %h:%i %p') AS shared_at
       FROM hr_contacts
       WHERE admin_id = ?
       ORDER BY created_at DESC`,
      [req.user.adminId]
    );

    return res.json({
      hrContacts: rows.map((r) => ({
        id: r.id,
        companyName: r.company_name,
        hrName: r.hr_name,
        phone: r.phone,
        email: r.email || "",
        sharedBy: r.shared_by_name,
        sharedAt: r.shared_at
      }))
    });
  } catch (err) {
    return res.status(500).json({ error: "Failed to load HR contacts." });
  }
});

router.post("/", requireAuth, async (req, res) => {
  const parsed = hrContactSchema.safeParse(req.body);
  if (!parsed.success) {
    return res.status(400).json({ error: parsed.error.issues[0].message });
  }

  const { companyName, hrName, phone, email } = parsed.data;
  const coordId = req.user.role === "COORDINATOR" ? req.user.id : null;
  const adminSenderId = req.user.role === "ADMIN" ? req.user.id : null;

  try {
    const [result] = await pool.query(
      `INSERT INTO hr_contacts (admin_id, shared_by_coordinator_id, shared_by_admin_id, shared_by_name, company_name, hr_name, phone, email)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
      [req.user.adminId, coordId, adminSenderId, req.user.name, companyName, hrName, phone, email || null]
    );

    broadcastToAdminTeam(req.user.adminId, "DATA_UPDATED", { entity: "hr" });
    return res.status(201).json({ id: result.insertId, message: "HR contact saved." });
  } catch (err) {
    return res.status(500).json({ error: "Failed to save HR contact." });
  }
});

router.put("/:id", requireAuth, async (req, res) => {
  const hrId = Number(req.params.id);
  if (!Number.isInteger(hrId) || hrId <= 0) {
    return res.status(400).json({ error: "Invalid HR contact ID." });
  }

  const parsed = hrContactSchema.safeParse(req.body);
  if (!parsed.success) {
    return res.status(400).json({ error: parsed.error.issues[0].message });
  }

  const { companyName, hrName, phone, email } = parsed.data;

  try {
    const [result] = await pool.query(
      `UPDATE hr_contacts
       SET company_name = ?, hr_name = ?, phone = ?, email = ?
       WHERE id = ? AND admin_id = ?`,
      [companyName, hrName, phone, email || null, hrId, req.user.adminId]
    );
    if (result.affectedRows === 0) {
      return res.status(404).json({ error: "HR contact not found." });
    }
    broadcastToAdminTeam(req.user.adminId, "DATA_UPDATED", { entity: "hr" });
    return res.json({ message: "HR contact updated." });
  } catch (err) {
    return res.status(500).json({ error: "Failed to update HR contact." });
  }
});

module.exports = router;
