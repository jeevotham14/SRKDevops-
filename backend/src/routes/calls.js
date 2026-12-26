const express = require("express");
const pool = require("../db");
const { requireAuth, requireRole } = require("../middleware/auth");
const { callSchema } = require("../validation/schemas");
const { broadcastToAdminTeam } = require("../realtime");

const router = express.Router();

function getPresentDatePrefix() {
  return new Intl.DateTimeFormat("en-GB", {
    timeZone: "Asia/Kolkata",
    day: "2-digit",
    month: "short",
    year: "numeric"
  }).format(new Date());
}

async function syncHrContactFromCall(conn, user, callData, previousHrPhone = null) {
  const { companyName, hrName, hrPhone, hrEmail } = callData;
  const lookupPhones = previousHrPhone && previousHrPhone !== hrPhone
    ? [hrPhone, previousHrPhone]
    : [hrPhone];

  let existingId = null;

  for (const phoneCandidate of lookupPhones) {
    const [byPhone] = await conn.query(
      "SELECT id FROM hr_contacts WHERE admin_id = ? AND phone = ? LIMIT 1",
      [user.adminId, phoneCandidate]
    );
    if (byPhone.length > 0) {
      existingId = byPhone[0].id;
      break;
    }
  }

  if (!existingId) {
    const [byNameCompany] = await conn.query(
      "SELECT id FROM hr_contacts WHERE admin_id = ? AND LOWER(company_name) = LOWER(?) AND LOWER(hr_name) = LOWER(?) LIMIT 1",
      [user.adminId, companyName, hrName]
    );
    if (byNameCompany.length > 0) {
      existingId = byNameCompany[0].id;
    }
  }

  if (existingId) {
    await conn.query(
      `UPDATE hr_contacts
       SET company_name = ?,
           hr_name = ?,
           phone = ?,
           email = COALESCE(NULLIF(?, ''), email)
       WHERE id = ? AND admin_id = ?`,
      [companyName, hrName, hrPhone, hrEmail || "", existingId, user.adminId]
    );
  } else {
    const coordId = user.role === "COORDINATOR" ? user.id : null;
    const adminSenderId = user.role === "ADMIN" ? user.id : null;
    await conn.query(
      `INSERT INTO hr_contacts
       (admin_id, shared_by_coordinator_id, shared_by_admin_id, shared_by_name, company_name, hr_name, phone, email)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
      [user.adminId, coordId, adminSenderId, user.name, companyName, hrName, hrPhone, hrEmail || null]
    );
  }
}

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

router.post("/", requireAuth, requireRole(["COORDINATOR"]), async (req, res) => {
  const parsed = callSchema.safeParse(req.body);
  if (!parsed.success) {
    return res.status(400).json({ error: parsed.error.issues[0].message });
  }

  const { studentId, companyName, hrName, hrPhone, hrEmail, callDateTime, remarks } = parsed.data;
  const presentDatePrefix = getPresentDatePrefix();
  if (!callDateTime.trim().startsWith(presentDatePrefix)) {
    return res.status(400).json({
      error: `Call date must be today's present date (${presentDatePrefix}). Previous or future dates are not allowed.`
    });
  }
  const coordinatorId = req.user.role === "COORDINATOR" ? req.user.id : null;
  const conn = await pool.getConnection();

  try {
    await conn.beginTransaction();

    const [students] = await conn.query(
      "SELECT id FROM students WHERE id = ? AND admin_id = ? LIMIT 1",
      [studentId, req.user.adminId]
    );
    if (students.length === 0) {
      await conn.rollback();
      return res.status(404).json({ error: "Selected student not found in your team." });
    }

    const [result] = await conn.query(
      `INSERT INTO company_calls
       (admin_id, student_id, coordinator_id, logged_by_name, company_name, hr_name, hr_phone, hr_email, call_datetime, remarks)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
      [req.user.adminId, studentId, coordinatorId, req.user.name, companyName, hrName, hrPhone, hrEmail || null, callDateTime, remarks]
    );

    await syncHrContactFromCall(conn, req.user, {
      companyName,
      hrName,
      hrPhone,
      hrEmail
    });

    await conn.query(
      "UPDATE students SET updated_at = CURRENT_TIMESTAMP WHERE id = ? AND admin_id = ?",
      [studentId, req.user.adminId]
    );

    await conn.commit();

    broadcastToAdminTeam(req.user.adminId, "DATA_UPDATED", { entity: "calls_and_hr" });
    return res.status(201).json({ id: result.insertId, message: "Company call logged and HR contacts updated." });
  } catch (err) {
    await conn.rollback();
    console.error("Create call error:", err.message);
    return res.status(500).json({ error: "Failed to save company call." });
  } finally {
    conn.release();
  }
});

router.put("/:id", requireAuth, requireRole(["COORDINATOR"]), async (req, res) => {
  const callId = Number(req.params.id);
  if (!Number.isInteger(callId) || callId <= 0) {
    return res.status(400).json({ error: "Invalid call ID." });
  }

  const parsed = callSchema.safeParse(req.body);
  if (!parsed.success) {
    return res.status(400).json({ error: parsed.error.issues[0].message });
  }

  const { studentId, companyName, hrName, hrPhone, hrEmail, callDateTime, remarks } = parsed.data;
  const conn = await pool.getConnection();

  try {
    await conn.beginTransaction();

    const [existingCalls] = await conn.query(
      "SELECT hr_phone FROM company_calls WHERE id = ? AND admin_id = ? LIMIT 1",
      [callId, req.user.adminId]
    );
    if (existingCalls.length === 0) {
      await conn.rollback();
      return res.status(404).json({ error: "Company call not found." });
    }
    const previousHrPhone = existingCalls[0].hr_phone;

    const [students] = await conn.query(
      "SELECT id FROM students WHERE id = ? AND admin_id = ? LIMIT 1",
      [studentId, req.user.adminId]
    );
    if (students.length === 0) {
      await conn.rollback();
      return res.status(404).json({ error: "Selected student not found in your team." });
    }

    await conn.query(
      `UPDATE company_calls
       SET student_id = ?, company_name = ?, hr_name = ?, hr_phone = ?, hr_email = ?, call_datetime = ?, remarks = ?
       WHERE id = ? AND admin_id = ?`,
      [studentId, companyName, hrName, hrPhone, hrEmail || null, callDateTime, remarks, callId, req.user.adminId]
    );

    await syncHrContactFromCall(
      conn,
      req.user,
      { companyName, hrName, hrPhone, hrEmail },
      previousHrPhone
    );

    await conn.query(
      "UPDATE students SET updated_at = CURRENT_TIMESTAMP WHERE id = ? AND admin_id = ?",
      [studentId, req.user.adminId]
    );

    await conn.commit();

    broadcastToAdminTeam(req.user.adminId, "DATA_UPDATED", { entity: "calls_and_hr" });
    return res.json({ message: "Company call and HR contacts updated." });
  } catch (err) {
    await conn.rollback();
    console.error("Update call error:", err.message);
    return res.status(500).json({ error: "Failed to update company call." });
  } finally {
    conn.release();
  }
});

module.exports = router;
