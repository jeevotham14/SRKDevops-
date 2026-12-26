const express = require("express");
const pool = require("../db");
const { requireAuth } = require("../middleware/auth");
const { chatMessageSchema } = require("../validation/schemas");
const { broadcastToAdminTeam, getVoiceCallState } = require("../realtime");

const router = express.Router();

router.get("/", requireAuth, async (req, res) => {
  try {
    const [[coordCount]] = await pool.query(
      "SELECT COUNT(*) AS cnt FROM coordinators WHERE admin_id = ?",
      [req.user.adminId]
    );

    const [rows] = await pool.query(
      `SELECT id, sender_role, sender_id, sender_name, message_text, attachment_name, attachment_size,
              DATE_FORMAT(created_at, '%h:%i %p') AS sent_time
       FROM chat_messages
       WHERE admin_id = ?
       ORDER BY created_at ASC, id ASC
       LIMIT 200`,
      [req.user.adminId]
    );

    return res.json({
      memberCount: Number(coordCount.cnt) + 1,
      messages: rows.map((m) => ({
        id: m.id,
        senderRole: m.sender_role,
        senderId: m.sender_id,
        senderName: m.sender_name,
        text: m.message_text,
        attachmentName: m.attachment_name,
        attachmentSize: m.attachment_size,
        time: m.sent_time,
        isMine: m.sender_role === req.user.role && Number(m.sender_id) === req.user.id
      }))
    });
  } catch (err) {
    return res.status(500).json({ error: "Failed to load team chat." });
  }
});

router.post("/", requireAuth, async (req, res) => {
  const parsed = chatMessageSchema.safeParse(req.body);
  if (!parsed.success) {
    return res.status(400).json({ error: parsed.error.issues[0].message });
  }

  const { text, attachmentName, attachmentSize } = parsed.data;

  try {
    const [result] = await pool.query(
      `INSERT INTO chat_messages (admin_id, sender_role, sender_id, sender_name, message_text, attachment_name, attachment_size)
       VALUES (?, ?, ?, ?, ?, ?, ?)`,
      [req.user.adminId, req.user.role, req.user.id, req.user.name, text, attachmentName || null, attachmentSize || null]
    );

    broadcastToAdminTeam(req.user.adminId, "CHAT_MESSAGE", {
      messageId: result.insertId,
      senderName: req.user.name
    });

    return res.status(201).json({ id: result.insertId, message: "Sent." });
  } catch (err) {
    return res.status(500).json({ error: "Failed to send message." });
  }
});

router.get("/call-state", requireAuth, (req, res) => {
  return res.json(getVoiceCallState(req.user.adminId));
});

module.exports = router;
