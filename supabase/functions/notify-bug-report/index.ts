// Supabase Edge Function : notify-bug-report
// Déclenchée par un Database Webhook sur INSERT dans public.bug_reports.
// Met en forme le ticket de bug selon le template HTML AfroCuisto et l'envoie via SMTP.

import nodemailer from "npm:nodemailer@6.9.16";

interface BugReportRecord {
  id?: string;
  title?: string;
  description?: string;
  steps_to_reproduce?: string | null;
  severity?: string;
  category?: string;
  status?: string;
  source?: string;
  screen_name?: string | null;
  device_info?: string | null;
  app_version?: string | null;
  user_name?: string | null;
  user_email?: string | null;
  stack_trace?: string | null;
  fingerprint?: string | null;
  created_at?: string;
}

interface WebhookPayload {
  type?: string;
  table?: string;
  record?: BugReportRecord;
}

const SEVERITY_COLORS: Record<string, { bg: string; text: string; border: string }> = {
  Bloquant: { bg: "#fef2f2", text: "#b91c1c", border: "#fca5a5" },
  Majeur: { bg: "#fff7ed", text: "#c2410c", border: "#fdba74" },
  Mineur: { bg: "#fffbeb", text: "#b45309", border: "#fcd34d" },
  Cosmétique: { bg: "#f0f9ff", text: "#0369a1", border: "#7dd3fc" },
};

function escapeHtml(value: string): string {
  return value
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

function formatDateFr(iso?: string): string {
  try {
    const date = iso ? new Date(iso) : new Date();
    return new Intl.DateTimeFormat("fr-FR", {
      dateStyle: "full",
      timeStyle: "short",
      timeZone: "Europe/Paris",
    }).format(date);
  } catch {
    return iso || new Date().toISOString();
  }
}

function buildEmailHtml(bug: BugReportRecord, adminCmsUrl: string, firebaseProjectId: string): string {
  const severity = bug.severity || "Mineur";
  const sevStyle = SEVERITY_COLORS[severity] || SEVERITY_COLORS.Mineur;
  const isAuto = bug.source === "crashlytics_auto";
  const sourceLabel = isAuto ? "Détection automatique (Crashlytics)" : "Signalement utilisateur";
  const title = escapeHtml(bug.title || "Bug sans titre");
  const category = escapeHtml(bug.category || "Autre");
  const status = escapeHtml(bug.status || "Nouveau");
  const screenName = escapeHtml(bug.screen_name || "Non précisé");
  const deviceInfo = escapeHtml(bug.device_info || "Non précisé");
  const appVersion = escapeHtml(bug.app_version || "Non précisée");
  const userName = escapeHtml(bug.user_name || "Utilisateur AfroCuisto");
  const userEmail = escapeHtml(bug.user_email || "Non renseigné");
  const description = escapeHtml(bug.description || "Aucune description fournie.").replaceAll("\n", "<br/>");
  const steps = bug.steps_to_reproduce
    ? escapeHtml(bug.steps_to_reproduce).replaceAll("\n", "<br/>")
    : "";
  const stackTrace = bug.stack_trace ? escapeHtml(bug.stack_trace) : "";
  const fingerprint = bug.fingerprint ? escapeHtml(bug.fingerprint) : "";
  const ticketId = escapeHtml(bug.id || "n/a");
  const dateLabel = escapeHtml(formatDateFr(bug.created_at));
  const crashlyticsUrl =
    `https://console.firebase.google.com/project/${encodeURIComponent(firebaseProjectId)}/crashlytics`;

  return `<!doctype html>
<html lang="fr">
  <head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <title>${title}</title>
  </head>
  <body style="margin:0;padding:0;background:#f4f1ec;font-family:'Segoe UI',Arial,sans-serif;color:#181615;">
    <table width="100%" cellpadding="0" cellspacing="0" style="background:#f4f1ec;padding:28px 14px;">
      <tr>
        <td align="center">
          <table width="640" cellpadding="0" cellspacing="0" style="max-width:640px;width:100%;background:#ffffff;border-radius:16px;overflow:hidden;border:1px solid #e6e1d7;">
            <!-- Header -->
            <tr>
              <td style="background:#6b0103;padding:22px 28px;color:#ffffff;">
                <div style="font-size:12px;font-weight:700;letter-spacing:0.08em;text-transform:uppercase;color:#ffd4d6;margin-bottom:6px;">
                  AfroCuisto Studio — Ticket de bug
                </div>
                <h1 style="margin:0;font-size:20px;line-height:1.3;font-weight:800;color:#ffffff;">
                  ${title}
                </h1>
              </td>
            </tr>

            <!-- Badges -->
            <tr>
              <td style="padding:18px 28px 0;">
                <span style="display:inline-block;padding:4px 10px;border-radius:999px;font-size:12px;font-weight:700;background:${sevStyle.bg};color:${sevStyle.text};border:1px solid ${sevStyle.border};margin-right:6px;">
                  ${escapeHtml(severity)}
                </span>
                <span style="display:inline-block;padding:4px 10px;border-radius:999px;font-size:12px;font-weight:700;background:#f3f4f6;color:#374151;border:1px solid #e5e7eb;margin-right:6px;">
                  ${category}
                </span>
                <span style="display:inline-block;padding:4px 10px;border-radius:999px;font-size:12px;font-weight:700;background:${isAuto ? "#fef2f2" : "#eff6ff"};color:${isAuto ? "#991b1b" : "#1d4ed8"};border:1px solid ${isAuto ? "#fecaca" : "#bfdbfe"};">
                  ${sourceLabel}
                </span>
              </td>
            </tr>

            <!-- Metadata -->
            <tr>
              <td style="padding:18px 28px;">
                <table width="100%" cellpadding="0" cellspacing="0" style="background:#faf8f4;border:1px solid #e6e1d7;border-radius:12px;">
                  <tr>
                    <td style="padding:12px 16px;font-size:13px;border-bottom:1px solid #ebe7df;">
                      <strong style="color:#4e4943;">Ticket ID :</strong> <code style="font-size:12px;">${ticketId}</code>
                      ${fingerprint ? ` · <strong style="color:#4e4943;">Empreinte :</strong> <code style="font-size:12px;">${fingerprint}</code>` : ""}
                    </td>
                  </tr>
                  <tr>
                    <td style="padding:12px 16px;font-size:13px;line-height:1.7;">
                      <strong>Statut :</strong> ${status}<br/>
                      <strong>Date :</strong> ${dateLabel}<br/>
                      <strong>Utilisateur :</strong> ${userName} (${userEmail})<br/>
                      <strong>Écran actif :</strong> ${screenName}<br/>
                      <strong>Appareil / OS :</strong> ${deviceInfo}<br/>
                      <strong>Version app :</strong> ${appVersion}
                    </td>
                  </tr>
                </table>
              </td>
            </tr>

            <!-- Description -->
            <tr>
              <td style="padding:0 28px 18px;">
                <h2 style="margin:0 0 8px;font-size:14px;text-transform:uppercase;letter-spacing:0.05em;color:#6b0103;">
                  Description
                </h2>
                <div style="font-size:14px;line-height:1.6;color:#2b2724;background:#ffffff;border:1px solid #e6e1d7;border-radius:10px;padding:14px 16px;">
                  ${description}
                </div>
              </td>
            </tr>

            ${steps ? `
            <!-- Étapes / Historique -->
            <tr>
              <td style="padding:0 28px 18px;">
                <h2 style="margin:0 0 8px;font-size:14px;text-transform:uppercase;letter-spacing:0.05em;color:#6b0103;">
                  ${isAuto ? "Contexte & historique récent" : "Étapes pour reproduire"}
                </h2>
                <div style="font-size:13px;line-height:1.6;color:#2b2724;background:#faf8f4;border:1px solid #e6e1d7;border-radius:10px;padding:14px 16px;">
                  ${steps}
                </div>
              </td>
            </tr>` : ""}

            ${stackTrace ? `
            <!-- Stack trace -->
            <tr>
              <td style="padding:0 28px 20px;">
                <h2 style="margin:0 0 8px;font-size:14px;text-transform:uppercase;letter-spacing:0.05em;color:#6b0103;">
                  Stack trace
                </h2>
                <pre style="margin:0;padding:14px;border-radius:10px;background:#181615;color:#f5f3ef;font-size:11.5px;line-height:1.5;overflow-x:auto;white-space:pre-wrap;word-break:break-word;">${stackTrace}</pre>
              </td>
            </tr>` : ""}

            <!-- CTA -->
            <tr>
              <td style="padding:6px 28px 26px;">
                ${adminCmsUrl ? `
                <a href="${escapeHtml(adminCmsUrl)}" style="display:inline-block;padding:11px 18px;border-radius:10px;background:#6b0103;color:#ffffff;text-decoration:none;font-weight:700;font-size:13px;margin-right:10px;">
                  Ouvrir dans l'Admin CMS
                </a>` : ""}
                <a href="${escapeHtml(crashlyticsUrl)}" style="display:inline-block;padding:11px 18px;border-radius:10px;background:#f4f1ec;color:#181615;text-decoration:none;font-weight:700;font-size:13px;border:1px solid #d5cfc3;">
                  Ouvrir Crashlytics
                </a>
              </td>
            </tr>

            <!-- Footer -->
            <tr>
              <td style="padding:14px 28px;background:#faf8f4;border-top:1px solid #e6e1d7;font-size:12px;color:#827b72;">
                Email généré automatiquement par Supabase Edge Function (<code>notify-bug-report</code>).
              </td>
            </tr>
          </table>
        </td>
      </tr>
    </table>
  </body>
</html>`;
}

function buildEmailText(bug: BugReportRecord): string {
  return [
    `[AfroCuisto — Bug ${bug.severity || "Mineur"}] ${bug.title || "Sans titre"}`,
    `Source : ${bug.source === "crashlytics_auto" ? "Crashlytics Auto" : "Signalement manuel"}`,
    `Catégorie : ${bug.category || "Autre"} | Statut : ${bug.status || "Nouveau"}`,
    `Utilisateur : ${bug.user_name || "Utilisateur AfroCuisto"} (${bug.user_email || "n/a"})`,
    `Écran : ${bug.screen_name || "n/a"}`,
    `Appareil : ${bug.device_info || "n/a"}`,
    `Version : ${bug.app_version || "n/a"}`,
    "",
    "Description :",
    bug.description || "Aucune description.",
    bug.steps_to_reproduce ? `\nContexte / Étapes :\n${bug.steps_to_reproduce}` : "",
    bug.stack_trace ? `\nStack trace :\n${bug.stack_trace}` : "",
  ]
    .filter(Boolean)
    .join("\n");
}

Deno.serve(async (req: Request) => {
  if (req.method !== "POST") {
    return new Response(JSON.stringify({ error: "Method not allowed" }), {
      status: 405,
      headers: { "Content-Type": "application/json" },
    });
  }

  // Vérification optionnelle du secret webhook
  const expectedSecret = Deno.env.get("BUG_WEBHOOK_SECRET");
  if (expectedSecret) {
    const provided = req.headers.get("x-webhook-secret");
    if (provided !== expectedSecret) {
      return new Response(JSON.stringify({ error: "Unauthorized webhook" }), {
        status: 401,
        headers: { "Content-Type": "application/json" },
      });
    }
  }

  try {
    const payload = (await req.json()) as WebhookPayload;
    const bug = payload?.record;

    if (!bug || !bug.title) {
      return new Response(JSON.stringify({ skipped: true, reason: "Missing record payload" }), {
        status: 200,
        headers: { "Content-Type": "application/json" },
      });
    }

    const smtpHost = Deno.env.get("SMTP_HOST") || "smtp.gmail.com";
    const smtpPort = Number(Deno.env.get("SMTP_PORT") || "465");
    const smtpUser = Deno.env.get("SMTP_USER") || "afrocuisto@gmail.com";
    const smtpPass = Deno.env.get("SMTP_PASS");
    const notifyTo = Deno.env.get("BUG_NOTIFY_TO") || smtpUser;
    const senderName = Deno.env.get("SMTP_SENDER_NAME") || "AfroCuisto Bug Bot";
    const adminCmsUrl = Deno.env.get("ADMIN_CMS_URL") || "";
    const firebaseProjectId = Deno.env.get("FIREBASE_PROJECT_ID") || "afrocuisto-b023d";

    if (!smtpPass) {
      throw new Error("Variable secrète SMTP_PASS manquante dans Supabase Secrets.");
    }

    const transporter = nodemailer.createTransport({
      host: smtpHost,
      port: smtpPort,
      secure: smtpPort === 465,
      auth: {
        user: smtpUser,
        pass: smtpPass,
      },
    });

    const severityTag = (bug.severity || "Mineur").toUpperCase();
    const prefix = bug.source === "crashlytics_auto" ? "AUTO" : "USER";
    const subject = `[${prefix}][${severityTag}] ${bug.title}`.slice(0, 180);

    await transporter.sendMail({
      from: `"${senderName}" <${smtpUser}>`,
      to: notifyTo,
      subject,
      text: buildEmailText(bug),
      html: buildEmailHtml(bug, adminCmsUrl, firebaseProjectId),
    });

    return new Response(
      JSON.stringify({ ok: true, id: bug.id, to: notifyTo, subject }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  } catch (err) {
    const message = err instanceof Error ? err.message : String(err);
    console.error("notify-bug-report error:", message);
    return new Response(JSON.stringify({ error: message }), {
      status: 500,
      headers: { "Content-Type": "application/json" },
    });
  }
});
