const express = require("express");
const bcrypt = require("bcryptjs");
const crypto = require("crypto");
const pool = require("../db");
const { signToken, requireAuth } = require("../middleware/auth");
const { registerSchema, loginSchema } = require("../validation/schemas");

const router = express.Router();

function generateAdminCode() {
  return "SRK-" + crypto.randomBytes(3).toString("hex").toUpperCase();
}

router.post("/register", async (req, res) => {
  const parsed = registerSchema.safeParse(req.body);
  if (!parsed.success) {
    const firstIssue = parsed.error.issues[0];
    return res.status(400).json({ error: firstIssue.message });
  }

  const { name, email, phone, password, role, adminIdentifier } = parsed.data;
  const conn = await pool.getConnection();

  try {
    await conn.beginTransaction();

    // Cross-table uniqueness check for email & phone
    const [existingAdmin] = await conn.query(
      "SELECT id FROM admins WHERE email = ? OR phone = ? LIMIT 1",
      [email, phone]
    );
    const [existingCoord] = await conn.query(
      "SELECT id FROM coordinators WHERE email = ? OR phone = ? LIMIT 1",
      [email, phone]
    );

    if (existingAdmin.length > 0 || existingCoord.length > 0) {
      await conn.rollback();
      return res.status(409).json({ error: "An account with this email or phone number already exists." });
    }

    const passwordHash = await bcrypt.hash(password, 12);

    if (role === "ADMIN") {
      let adminCode = generateAdminCode();
      // Ensure code uniqueness
      for (let i = 0; i < 5; i++) {
        const [dup] = await conn.query("SELECT id FROM admins WHERE admin_code = ? LIMIT 1", [adminCode]);
        if (dup.length === 0) break;
        adminCode = generateAdminCode();
      }

      const [result] = await conn.query(
        "INSERT INTO admins (name, email, phone, password_hash, admin_code) VALUES (?, ?, ?, ?, ?)",
        [name, email, phone, passwordHash, adminCode]
      );

      await conn.commit();

      const user = {
        id: result.insertId,
        adminId: result.insertId,
        name,
        email,
        phone,
        role: "ADMIN",
        adminCode
      };

      const token = signToken(user);
      return res.status(201).json({ token, user });
    } else {
      // Coordinator must link to a valid Admin via email or admin_code
      const lookup = adminIdentifier.trim();
      const [admins] = await conn.query(
        "SELECT id, name, admin_code FROM admins WHERE email = ? OR admin_code = ? LIMIT 1",
        [lookup.toLowerCase(), lookup.toUpperCase()]
      );

      if (admins.length === 0) {
        await conn.rollback();
        return res.status(404).json({
          error: "No Admin found matching that Email or Admin Code. Please verify with your Admin."
        });
      }

      const linkedAdmin = admins[0];
      const [result] = await conn.query(
        "INSERT INTO coordinators (admin_id, name, email, phone, password_hash) VALUES (?, ?, ?, ?, ?)",
        [linkedAdmin.id, name, email, phone, passwordHash]
      );

      await conn.commit();

      const user = {
        id: result.insertId,
        adminId: linkedAdmin.id,
        adminName: linkedAdmin.name,
        name,
        email,
        phone,
        role: "COORDINATOR"
      };

      const token = signToken(user);
      return res.status(201).json({ token, user });
    }
  } catch (err) {
    await conn.rollback();
    console.error("Register error:", err.message);
    return res.status(500).json({ error: "Registration failed. Please try again." });
  } finally {
    conn.release();
  }
});

router.post("/login", async (req, res) => {
  const parsed = loginSchema.safeParse(req.body);
  if (!parsed.success) {
    return res.status(400).json({ error: parsed.error.issues[0].message });
  }

  const { email, password, role } = parsed.data;

  try {
    if (role === "ADMIN") {
      const [rows] = await pool.query(
        "SELECT id, name, email, phone, password_hash, admin_code FROM admins WHERE email = ? LIMIT 1",
        [email]
      );
      if (rows.length === 0) {
        return res.status(401).json({ error: "Invalid Admin email or password." });
      }
      const admin = rows[0];
      const match = await bcrypt.compare(password, admin.password_hash);
      if (!match) {
        return res.status(401).json({ error: "Invalid Admin email or password." });
      }

      const user = {
        id: admin.id,
        adminId: admin.id,
        name: admin.name,
        email: admin.email,
        phone: admin.phone,
        role: "ADMIN",
        adminCode: admin.admin_code
      };
      const token = signToken(user);
      return res.json({ token, user });
    } else {
      const [rows] = await pool.query(
        `SELECT c.id, c.admin_id, c.name, c.email, c.phone, c.password_hash, a.name AS admin_name
         FROM coordinators c
         INNER JOIN admins a ON a.id = c.admin_id
         WHERE c.email = ? LIMIT 1`,
        [email]
      );
      if (rows.length === 0) {
        return res.status(401).json({ error: "Invalid Coordinator email or password." });
      }
      const coord = rows[0];
      const match = await bcrypt.compare(password, coord.password_hash);
      if (!match) {
        return res.status(401).json({ error: "Invalid Coordinator email or password." });
      }

      const user = {
        id: coord.id,
        adminId: coord.admin_id,
        adminName: coord.admin_name,
        name: coord.name,
        email: coord.email,
        phone: coord.phone,
        role: "COORDINATOR"
      };
      const token = signToken(user);
      return res.json({ token, user });
    }
  } catch (err) {
    console.error("Login error:", err.message);
    return res.status(500).json({ error: "Login failed. Please try again." });
  }
});

router.get("/me", requireAuth, async (req, res) => {
  try {
    if (req.user.role === "ADMIN") {
      const [rows] = await pool.query(
        "SELECT id, name, email, phone, admin_code FROM admins WHERE id = ? LIMIT 1",
        [req.user.id]
      );
      if (rows.length === 0) return res.status(404).json({ error: "Account not found." });
      const a = rows[0];
      return res.json({
        user: {
          id: a.id,
          adminId: a.id,
          name: a.name,
          email: a.email,
          phone: a.phone,
          role: "ADMIN",
          adminCode: a.admin_code
        }
      });
    } else {
      const [rows] = await pool.query(
        `SELECT c.id, c.admin_id, c.name, c.email, c.phone, a.name AS admin_name
         FROM coordinators c
         INNER JOIN admins a ON a.id = c.admin_id
         WHERE c.id = ? LIMIT 1`,
        [req.user.id]
      );
      if (rows.length === 0) return res.status(404).json({ error: "Account not found." });
      const c = rows[0];
      return res.json({
        user: {
          id: c.id,
          adminId: c.admin_id,
          adminName: c.admin_name,
          name: c.name,
          email: c.email,
          phone: c.phone,
          role: "COORDINATOR"
        }
      });
    }
  } catch (err) {
    return res.status(500).json({ error: "Failed to verify profile." });
  }
});

module.exports = router;
