const { WebSocketServer } = require("ws");
const { verifyToken } = require("./middleware/auth");

const rooms = new Map(); // adminId (string) -> Set<WebSocket>
const activeVoiceCalls = new Map(); // adminId (string) -> Map<participantKey, { key, userId, role, name, muted, ws }>

function participantKey(user) {
  return `${user.role}_${user.sub}`;
}

function getVoiceCallState(adminId) {
  const callMap = activeVoiceCalls.get(String(adminId));
  if (!callMap || callMap.size === 0) {
    return { active: false, participants: [] };
  }
  const participants = Array.from(callMap.values()).map((p) => ({
    key: p.key,
    name: p.name,
    role: p.role,
    muted: Boolean(p.muted)
  }));
  return { active: participants.length > 0, participants };
}

function broadcastVoiceState(adminRoom) {
  const state = getVoiceCallState(adminRoom);
  broadcastToAdminTeam(adminRoom, "VOICE_STATE", state);
}

function setupWebSocket(server) {
  const wss = new WebSocketServer({ server, path: "/ws" });

  wss.on("connection", (ws, req) => {
    try {
      const url = new URL(req.url, `http://${req.headers.host || "localhost"}`);
      const token = url.searchParams.get("token");
      if (!token) {
        ws.close(4001, "Missing auth token");
        return;
      }

      const payload = verifyToken(token);
      const adminRoom = String(payload.adminId);
      const pKey = participantKey(payload);
      ws.user = payload;
      ws.adminRoom = adminRoom;
      ws.participantKey = pKey;

      if (!rooms.has(adminRoom)) {
        rooms.set(adminRoom, new Set());
      }
      rooms.get(adminRoom).add(ws);

      ws.send(
        JSON.stringify({
          type: "CONNECTED",
          adminId: Number(adminRoom),
          role: payload.role,
          participantKey: pKey
        })
      );

      // Send current group voice call state immediately
      ws.send(
        JSON.stringify({
          type: "VOICE_STATE",
          ...getVoiceCallState(adminRoom)
        })
      );

      ws.on("message", (raw) => {
        let msg;
        try {
          msg = JSON.parse(raw.toString());
        } catch {
          return;
        }
        if (!msg || typeof msg.type !== "string") return;

        if (msg.type === "VOICE_JOIN") {
          if (!activeVoiceCalls.has(adminRoom)) {
            activeVoiceCalls.set(adminRoom, new Map());
          }
          const callMap = activeVoiceCalls.get(adminRoom);
          callMap.set(pKey, {
            key: pKey,
            userId: Number(payload.sub),
            role: payload.role,
            name: payload.name,
            muted: Boolean(msg.muted),
            ws
          });
          broadcastVoiceState(adminRoom);
        } else if (msg.type === "VOICE_LEAVE") {
          const callMap = activeVoiceCalls.get(adminRoom);
          if (callMap && callMap.delete(pKey)) {
            if (callMap.size === 0) activeVoiceCalls.delete(adminRoom);
            broadcastVoiceState(adminRoom);
          }
        } else if (msg.type === "VOICE_MUTE") {
          const callMap = activeVoiceCalls.get(adminRoom);
          const entry = callMap?.get(pKey);
          if (entry) {
            entry.muted = Boolean(msg.muted);
            broadcastVoiceState(adminRoom);
          }
        } else if (msg.type === "VOICE_AUDIO") {
          if (typeof msg.data !== "string" || msg.data.length === 0 || msg.data.length > 16384) {
            return;
          }
          const callMap = activeVoiceCalls.get(adminRoom);
          if (!callMap || !callMap.has(pKey)) return;

          const out = JSON.stringify({
            type: "VOICE_AUDIO",
            senderKey: pKey,
            senderName: payload.name,
            data: msg.data
          });

          for (const [otherKey, participant] of callMap.entries()) {
            if (otherKey !== pKey && participant.ws.readyState === 1) {
              participant.ws.send(out);
            }
          }
        }
      });

      ws.on("close", () => {
        const set = rooms.get(adminRoom);
        if (set) {
          set.delete(ws);
          if (set.size === 0) rooms.delete(adminRoom);
        }

        const callMap = activeVoiceCalls.get(adminRoom);
        const currentEntry = callMap?.get(pKey);
        if (currentEntry && currentEntry.ws === ws) {
          callMap.delete(pKey);
          if (callMap.size === 0) activeVoiceCalls.delete(adminRoom);
          broadcastVoiceState(adminRoom);
        }
      });
    } catch (err) {
      ws.close(4002, "Unauthorized WebSocket");
    }
  });

  return wss;
}

function broadcastToAdminTeam(adminId, eventType, payload = {}) {
  const room = rooms.get(String(adminId));
  if (!room || room.size === 0) return;

  const message = JSON.stringify({
    type: eventType,
    timestamp: new Date().toISOString(),
    ...payload
  });

  for (const client of room) {
    if (client.readyState === 1) {
      client.send(message);
    }
  }
}

module.exports = {
  setupWebSocket,
  broadcastToAdminTeam,
  getVoiceCallState
};
