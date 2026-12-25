const { WebSocketServer } = require("ws");
const { verifyToken } = require("./middleware/auth");

const rooms = new Map(); // adminId (string) -> Set<WebSocket>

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
      ws.user = payload;
      ws.adminRoom = adminRoom;

      if (!rooms.has(adminRoom)) {
        rooms.set(adminRoom, new Set());
      }
      rooms.get(adminRoom).add(ws);

      ws.send(
        JSON.stringify({
          type: "CONNECTED",
          adminId: Number(adminRoom),
          role: payload.role
        })
      );

      ws.on("close", () => {
        const set = rooms.get(adminRoom);
        if (set) {
          set.delete(ws);
          if (set.size === 0) rooms.delete(adminRoom);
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
  broadcastToAdminTeam
};
