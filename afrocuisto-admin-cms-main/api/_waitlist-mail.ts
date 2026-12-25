/** Annonce de la sortie, dans le même style que les mails de connexion (supabase/templates). */
export const PLAY_URL = 'https://play.google.com/store/apps/details?id=com.afrocuisto.app';
export const REPLY_TO = 'kokotcuisine@gmail.com';

const HERO = 'https://ewoiqbhqtcdatpzhdaef.supabase.co/storage/v1/object/public/recipe-images/brand/mail-hero-bienvenue.jpg';
const WHY = 'Vous recevez cet e-mail parce que vous avez laissé votre adresse sur kokotcuisines.com. Pour être retiré de la liste, répondez simplement à cet e-mail.';

export interface Announcement {
  subject: string;
  title: string;
  message: string;
}

const escape = (value: string) =>
  value.replace(/[&<>"']/g, (char) => `&#${char.charCodeAt(0)};`);

const paragraphs = (message: string) => message.split(/\n\s*\n/).map((part) => part.trim()).filter(Boolean);

export function announcementHtml({ subject, title, message }: Announcement): string {
  const body = paragraphs(message)
    .map((part) => `<p style="margin:0 0 18px;font-size:17px;line-height:1.55;color:#3b2631;">${escape(part).replace(/\n/g, '<br />')}</p>`)
    .join('\n');
  return `<!DOCTYPE html>
<html lang="fr">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<meta name="color-scheme" content="light only" />
<meta name="supported-color-schemes" content="light" />
<title>${escape(subject)}</title>
</head>
<body style="margin:0;padding:0;background-color:#f5efef;font-family:'Google Sans Flex','Google Sans',Roboto,-apple-system,BlinkMacSystemFont,'Segoe UI',Helvetica,Arial,sans-serif;color:#1c0113;">
<table role="presentation" width="100%" cellspacing="0" cellpadding="0" border="0" style="background-color:#f5efef;">
<tr>
<td align="center" style="padding:28px 12px;">
<table role="presentation" width="100%" cellspacing="0" cellpadding="0" border="0" style="max-width:560px;background-color:#ffffff;border-radius:28px;overflow:hidden;">
<tr>
<td bgcolor="#6b0103" style="background-color:#6b0103;border-radius:28px 28px 0 0;font-size:30px;font-weight:700;color:#ffffff;line-height:0;">
<img src="${HERO}" alt="Kokot" width="560" style="display:block;width:100%;height:auto;border:0;border-radius:28px 28px 0 0;color:#ffffff;line-height:1.4;" />
</td>
</tr>
<tr>
<td bgcolor="#6b0103" style="background-color:#6b0103;padding:12px 36px 38px;">
<h1 style="margin:0;font-size:36px;font-weight:700;line-height:1.12;letter-spacing:-1px;color:#ffffff;">${escape(title)}</h1>
</td>
</tr>
<tr>
<td style="padding:36px 36px 32px;">
${body}
<table role="presentation" cellspacing="0" cellpadding="0" border="0" style="margin:10px 0 0;">
<tr>
<td bgcolor="#6b0103" style="background-color:#6b0103;border-radius:999px;">
<a href="${PLAY_URL}" style="display:inline-block;padding:16px 30px;font-size:17px;font-weight:700;line-height:1.2;color:#ffffff;text-decoration:none;">Installer depuis Google Play</a>
</td>
</tr>
</table>
</td>
</tr>
<tr>
<td bgcolor="#1c0113" style="background-color:#1c0113;border-radius:0 0 28px 28px;padding:26px 36px;">
<p style="margin:0 0 4px;font-size:16px;font-weight:700;line-height:1.4;color:#ffffff;">L'âme de la cuisine africaine et du quotidien</p>
<p style="margin:0;font-size:13px;line-height:1.5;color:#c9b8bf;">${WHY}</p>
</td>
</tr>
</table>
</td>
</tr>
</table>
</body>
</html>`;
}

export const announcementText = ({ title, message }: Announcement) =>
  [title, ...paragraphs(message), `Installer depuis Google Play : ${PLAY_URL}`, WHY].join('\n\n');
