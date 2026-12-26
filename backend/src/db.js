const mysql = require("mysql2/promise");
require("dotenv").config();

const pool = mysql.createPool({
  host: process.env.DB_HOST || "127.0.0.1",
  port: Number(process.env.DB_PORT || 3306),
  database: process.env.DB_NAME || "srk_placement_tracker",
  user: process.env.DB_USER || "srk_app",
  password: process.env.DB_PASSWORD || "srk_app_pass_change_me",
  waitForConnections: true,
  connectionLimit: 10,
  queueLimit: 0,
  charset: "utf8mb4",
  timezone: "+05:30"
});

pool.on("connection", (connection) => {
  connection.query("SET time_zone = '+05:30'");
});

module.exports = pool;
