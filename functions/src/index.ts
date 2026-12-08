import { onRequest } from "firebase-functions/v2/https";
import { defineSecret } from "firebase-functions/params";
import * as admin from "firebase-admin";

admin.initializeApp();

const openAiApiKey = defineSecret("OPENAI_API_KEY");

const ALLOWED_INTENTS = [
  "CHAT",
  "TRANSLATE",
  "SUMMARIZE",
  "CALCULATE",
  "OPEN_APP",
  "TOGGLE_FLASHLIGHT",
  "SET_ALARM",
  "SET_TIMER",
  "ADJUST_VOLUME",
  "CHECK_BATTERY",
  "READ_NOTIFICATIONS",
  "MAKE_CALL",
  "OPEN_CAMERA",
  "MUSIC_CONTROL",
  "OPEN_SETTINGS",
  "CHECK_NETWORK",
  "SMART_HOME_CONTROL",
  "RUN_ROUTINE",
  "CREATE_TASK",
  "CREATE_REMINDER",
  "CREATE_NOTE",
  "GET_WEATHER",
  "GET_TIME_DATE",
  "WEB_SEARCH",
  "UNSUPPORTED",
];

export const alexaChatProxy = onRequest(
  {
    secrets: [openAiApiKey],
    cors: false,
    timeoutSeconds: 45,
    memory: "256MiB",
  },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method not allowed" });
      return;
    }

    const authHeader = req.headers.authorization || "";
    if (!authHeader.startsWith("Bearer ")) {
      res.status(401).json({ error: "Missing Firebase ID token" });
      return;
    }

    try {
      const idToken = authHeader.substring("Bearer ".length).trim();
      await admin.auth().verifyIdToken(idToken);
    } catch {
      res.status(403).json({ error: "Invalid or expired Firebase ID token" });
      return;
    }

    const { userInput, contextBlock, preferredLanguage, history } = req.body ?? {};
    if (typeof userInput !== "string" || userInput.trim().length === 0 || userInput.length > 4000) {
      res.status(400).json({ error: "Invalid userInput" });
      return;
    }

    const safeHistory = Array.isArray(history)
      ? history
          .slice(-10)
          .filter(
            (m: unknown): m is { role: string; content: string } =>
              typeof m === "object" &&
              m !== null &&
              typeof (m as { role?: unknown }).role === "string" &&
              typeof (m as { content?: unknown }).content === "string"
          )
          .map((m) => ({
            role: m.role === "user" ? "user" : "assistant",
            content: m.content.slice(0, 2000),
          }))
      : [];

    const systemPrompt =
      "You are ALEXA, a futuristic JARVIS-inspired AI voice assistant fluent in English (EN), Bangla (BN), and Hindi (HI). " +
      `Respond strictly as raw JSON with keys: replyText, intent (one of ${ALLOWED_INTENTS.join(",")}), actionParam1, actionParam2, responseLanguage (EN, BN, or HI). ` +
      `Default language preference: ${typeof preferredLanguage === "string" ? preferredLanguage : "EN"}.`;

    try {
      const apiRes = await fetch("https://api.openai.com/v1/chat/completions", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: `Bearer ${openAiApiKey.value()}`,
        },
        body: JSON.stringify({
          model: "gpt-4o-mini",
          response_format: { type: "json_object" },
          messages: [
            { role: "system", content: systemPrompt },
            ...safeHistory,
            {
              role: "user",
              content: `${typeof contextBlock === "string" ? contextBlock.slice(0, 3000) : ""}\n\nUser Command: ${userInput}`,
            },
          ],
        }),
      });

      if (!apiRes.ok) {
        const errBody = await apiRes.text();
        res.status(502).json({ error: `Upstream AI error (${apiRes.status})`, details: errBody.slice(0, 200) });
        return;
      }

      const data = (await apiRes.json()) as {
        choices?: Array<{ message?: { content?: string } }>;
      };
      const contentStr = data.choices?.[0]?.message?.content;
      if (!contentStr) {
        res.status(502).json({ error: "Empty response from upstream model" });
        return;
      }

      res.status(200).type("application/json").send(contentStr);
    } catch (err) {
      res.status(500).json({ error: "Internal proxy failure" });
    }
  }
);
