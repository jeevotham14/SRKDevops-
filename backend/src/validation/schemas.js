const { z } = require("zod");

const passwordSchema = z
  .string()
  .min(8, "Password must be at least 8 characters.")
  .max(72, "Password must not exceed 72 characters.")
  .regex(/[A-Z]/, "Password must include at least one uppercase letter.")
  .regex(/[a-z]/, "Password must include at least one lowercase letter.")
  .regex(/[0-9]/, "Password must include at least one number.")
  .regex(/[^A-Za-z0-9]/, "Password must include at least one special character.");

const phoneSchema = z
  .string()
  .trim()
  .transform((v) => v.replace(/[\s\-()]/g, ""))
  .refine((v) => /^\+?[0-9]{10,15}$/.test(v), {
    message: "Phone number must contain 10 to 15 digits."
  });

const registerSchema = z
  .object({
    name: z.string().trim().min(2, "Name must be at least 2 characters.").max(100),
    email: z.string().trim().toLowerCase().email("Enter a valid email address.").max(160),
    phone: phoneSchema,
    password: passwordSchema,
    confirmPassword: z.string(),
    role: z.enum(["ADMIN", "COORDINATOR"]),
    adminIdentifier: z.string().trim().max(160).optional().default("")
  })
  .refine((data) => data.password === data.confirmPassword, {
    message: "Password and Confirm Password do not match.",
    path: ["confirmPassword"]
  })
  .refine(
    (data) => data.role !== "COORDINATOR" || data.adminIdentifier.trim().length > 0,
    {
      message: "Coordinators must enter their Admin Email or Admin Code.",
      path: ["adminIdentifier"]
    }
  );

const loginSchema = z.object({
  email: z.string().trim().toLowerCase().email("Enter a valid email address."),
  password: z.string().min(1, "Password is required."),
  role: z.enum(["ADMIN", "COORDINATOR"])
});

const studentSchema = z.object({
  name: z.string().trim().min(2, "Student name is required.").max(100),
  track: z.string().trim().min(2).max(100).default("DevOps Trainee"),
  email: z.string().trim().toLowerCase().email().max(160).or(z.literal("")).optional().default(""),
  phone: z.string().trim().max(20).optional().default(""),
  placementStatus: z.enum(["ACTIVE", "PLACED", "ON_HOLD"]).optional().default("ACTIVE"),
  coordinatorId: z.number().int().positive().optional().nullable()
});

const callSchema = z.object({
  studentId: z.number().int().positive("Select a valid student."),
  companyName: z.string().trim().min(2, "Company name is required.").max(120),
  hrName: z.string().trim().min(2, "HR name is required.").max(100),
  hrPhone: phoneSchema,
  hrEmail: z.string().trim().toLowerCase().email().max(160).or(z.literal("")).optional().default(""),
  callDateTime: z.string().trim().min(3, "Call date & time is required.").max(64),
  remarks: z.string().trim().max(1000).optional().default("")
});

const interviewSchema = z.object({
  studentId: z.number().int().positive("Select a valid student."),
  companyName: z.string().trim().min(2, "Company name is required.").max(120),
  roleTitle: z.string().trim().min(2, "Role title is required.").max(120),
  interviewDateTime: z.string().trim().min(3, "Date & time is required.").max(64),
  status: z.enum(["SCHEDULED", "COMPLETED", "FEEDBACK_PENDING", "SELECTED"]).default("SCHEDULED"),
  feedback: z.string().trim().max(1000).optional().default("")
});

const hrContactSchema = z.object({
  companyName: z.string().trim().min(2, "Company name is required.").max(120),
  hrName: z.string().trim().min(2, "HR name is required.").max(100),
  phone: phoneSchema,
  email: z.string().trim().toLowerCase().email().max(160).or(z.literal("")).optional().default("")
});

const chatMessageSchema = z.object({
  text: z.string().trim().min(1, "Message cannot be empty.").max(2000),
  attachmentName: z.string().trim().max(160).optional().nullable(),
  attachmentSize: z.string().trim().max(32).optional().nullable()
});

module.exports = {
  registerSchema,
  loginSchema,
  studentSchema,
  callSchema,
  interviewSchema,
  hrContactSchema,
  chatMessageSchema
};
