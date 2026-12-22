import express from "express";
import helmet from "helmet";
import cors from "cors";
import rateLimit from "express-rate-limit";

const app = express();
const port = Number(process.env.PORT || 3000);
const apiKey = process.env.AI_API_KEY;
const baseUrl = (process.env.AI_BASE_URL || "").replace(/\/$/, "");
const model = process.env.AI_MODEL;

app.disable("x-powered-by");
app.use(helmet());
app.use(cors({
  origin: process.env.ALLOWED_ORIGIN || false,
  methods: ["GET", "POST"],
  allowedHeaders: ["Content-Type"]
}));
app.use(express.json({ limit: "32kb" }));
app.use(rateLimit({ windowMs: 60_000, limit: 20, standardHeaders: "draft-7", legacyHeaders: false }));

app.get("/health", (_req, res) => {
  res.json({ status: "ok", service: "ARES AI gateway", configured: Boolean(apiKey && baseUrl && model) });
});

app.post("/v1/chat", async (req, res) => {
  if (!apiKey || !baseUrl || !model) {
    return res.status(503).json({ error: "ARES AI service is not configured yet." });
  }

  const messages = req.body?.messages;
  if (!Array.isArray(messages) || messages.length < 1 || messages.length > 12) {
    return res.status(400).json({ error: "Send between 1 and 12 recent messages." });
  }

  const safeMessages = [];
  for (const item of messages) {
    if (!item || !["user", "assistant"].includes(item.role) || typeof item.content !== "string") {
      return res.status(400).json({ error: "Invalid message format." });
    }
    const content = item.content.trim();
    if (!content || content.length > 2000) {
      return res.status(400).json({ error: "Each message must be 1–2000 characters." });
    }
    safeMessages.push({ role: item.role, content });
  }
  if (safeMessages[safeMessages.length - 1].role !== "user") {
    return res.status(400).json({ error: "The last message must be from the user." });
  }

  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), 25_000);
  try {
    const upstream = await fetch(`${baseUrl}/chat/completions`, {
      method: "POST",
      headers: {
        "Authorization": `Bearer ${apiKey}`,
        "Content-Type": "application/json"
      },
      body: JSON.stringify({
        model,
        messages: [
          {
            role: "system",
            content: "You are ARES, a helpful and honest Android personal assistant. Speak naturally in the user's language, especially Hindi or Hinglish when they do. Be warm, calm, concise and respectful. Understand context from the supplied conversation. Never claim to be conscious, human, or to have real feelings. Never claim an action was performed unless the app confirms it. For device actions, explain that the Android app must separately request/confirm the action. Do not ask for passwords, OTPs, or private keys."
          },
          ...safeMessages
        ],
        temperature: 0.7,
        max_tokens: 500
      }),
      signal: controller.signal
    });

    if (!upstream.ok) {
      return res.status(502).json({ error: "AI provider temporarily unavailable." });
    }
    const data = await upstream.json();
    const reply = data?.choices?.[0]?.message?.content;
    if (typeof reply !== "string" || !reply.trim()) {
      return res.status(502).json({ error: "AI provider returned an empty response." });
    }
    return res.json({ reply: reply.trim() });
  } catch (error) {
    const timedOut = error?.name === "AbortError";
    return res.status(timedOut ? 504 : 502).json({
      error: timedOut ? "AI response timed out. Please try again." : "Could not reach the AI provider."
    });
  } finally {
    clearTimeout(timeout);
  }
});

app.listen(port, "0.0.0.0", () => {
  console.log(`ARES AI gateway listening on port ${port}`);
});
