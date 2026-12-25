const http = require("http");
const express = require("express");
const cors = require("cors");
const helmet = require("helmet");
const rateLimit = require("express-rate-limit");
require("dotenv").config();

const pool = require("./db");
const { setupWebSocket } = require("./realtime");
const authRoutes = require("./routes/auth");
const dashboardRoutes = require("./routes/dashboard");
const studentRoutes = require("./routes/students");
const callRoutes = require("./routes/calls");
const interviewRoutes = require("./routes/interviews");
const hrRoutes = require("./routes/hr");
const chatRoutes = require("./routes/chat");

const app = express();
const PORT = Number(process.env.PORT || 4000);

app.use(helmet());
app.use(cors());
app.use(express.json({ limit: "100kb" }));

const authLimiter = rateLimit({
  windowMs: 15 * 60 * 1000,
  max: 60,
  standardHeaders: true,
  legacyHeaders: false,
  message: { error: "Too many authentication attempts. Please try again later." }
});

app.get("/api/health", async (_req, res) => {
  try {
    await pool.query("SELECT 1");
    return res.json({ status: "ok", database: "mysql" });
  } catch (err) {
    return res.status(503).json({ status: "error", database: "unreachable" });
  }
});

app.use("/api/auth", authLimiter, authRoutes);
app.use("/api/dashboard", dashboardRoutes);
app.use("/api/students", studentRoutes);
app.use("/api/calls", callRoutes);
app.use("/api/interviews", interviewRoutes);
app.use("/api/hr", hrRoutes);
app.use("/api/chat", chatRoutes);

app.use((_req, res) => {
  res.status(404).json({ error: "Endpoint not found." });
});

const server = http.createServer(app);
setupWebSocket(server);

server.listen(PORT, "0.0.0.0", () => {
  console.log(`SRK Placement Backend listening on http://0.0.0.0:${PORT}`);
});
