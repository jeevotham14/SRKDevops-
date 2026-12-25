const jwt = require("jsonwebtoken");

function getJwtSecret() {
  const secret = process.env.JWT_SECRET;
  if (!secret || secret.length < 32) {
    throw new Error("JWT_SECRET must be configured with at least 32 characters.");
  }
  return secret;
}

function signToken(user) {
  return jwt.sign(
    {
      sub: String(user.id),
      role: user.role,
      adminId: String(user.adminId),
      name: user.name,
      email: user.email
    },
    getJwtSecret(),
    {
      expiresIn: process.env.JWT_EXPIRES_IN || "24h",
      issuer: "srk-placement-tracker",
      audience: "srk-placement-mobile"
    }
  );
}

function verifyToken(token) {
  return jwt.verify(token, getJwtSecret(), {
    issuer: "srk-placement-tracker",
    audience: "srk-placement-mobile"
  });
}

function requireAuth(req, res, next) {
  const header = req.headers.authorization || "";
  if (!header.startsWith("Bearer ")) {
    return res.status(401).json({ error: "Authorization Bearer token is required." });
  }
  const token = header.slice(7).trim();
  if (!token) {
    return res.status(401).json({ error: "Invalid authorization token." });
  }

  try {
    const payload = verifyToken(token);
    req.user = {
      id: Number(payload.sub),
      role: payload.role,
      adminId: Number(payload.adminId),
      name: payload.name,
      email: payload.email
    };
    return next();
  } catch (err) {
    return res.status(401).json({ error: "Session expired or invalid token. Please login again." });
  }
}

function requireRole(allowedRoles) {
  return (req, res, next) => {
    if (!req.user || !allowedRoles.includes(req.user.role)) {
      return res.status(403).json({ error: "Forbidden: insufficient role permissions." });
    }
    return next();
  };
}

module.exports = {
  signToken,
  verifyToken,
  requireAuth,
  requireRole
};
