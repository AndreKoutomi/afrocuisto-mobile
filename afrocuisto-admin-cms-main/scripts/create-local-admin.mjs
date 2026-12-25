// Crée (ou met à jour) un compte administrateur sur la base de DÉVELOPPEMENT définie dans .env.
// Usage : node scripts/create-local-admin.mjs
import { readFileSync } from 'node:fs';
import { createInterface } from 'node:readline';
import { Writable } from 'node:stream';

const PRODUCTION_REF = 'ewoiqbhqtcdatpzhdaef';

const env = Object.fromEntries(
    readFileSync(new URL('../.env', import.meta.url), 'utf8').replace(/^\uFEFF/, '').split(/\r?\n/)
        .map(line => line.match(/^\s*([A-Z_]+)\s*=\s*(.*?)\s*$/)).filter(Boolean)
        .map(([, key, value]) => [key, value.replace(/^(['"])(.*)\1$/, '$2')]),
);
const stop = message => { console.error(`\n${message}`); process.exit(1); };

const url = (env.SUPABASE_URL || env.VITE_SUPABASE_URL || '').replace(/\/$/, '');
const key = env.SUPABASE_SERVICE_ROLE_KEY;
const allowed = (env.ADMIN_ALLOWED_EMAILS || '').split(',').map(e => e.trim().toLowerCase()).filter(Boolean);
if (!url) stop('SUPABASE_URL est absent de .env.');
if (url.includes(PRODUCTION_REF)) stop('Arrêt : .env pointe vers la base de production.');
if (!key) stop('SUPABASE_SERVICE_ROLE_KEY est absent de .env. Ajoutez-le puis relancez.');
if (!allowed.length) stop('ADMIN_ALLOWED_EMAILS est absent de .env.');

let hidden = false;
const output = new Writable({ write(chunk, _enc, done) { if (!hidden) process.stdout.write(chunk); done(); } });
const rl = createInterface({ input: process.stdin, output, terminal: Boolean(process.stdin.isTTY) });
const lines = rl[Symbol.asyncIterator]();
async function ask(question, secret = false) {
    process.stdout.write(question);
    hidden = secret;
    const { value = '' } = await lines.next();
    hidden = false;
    if (secret) process.stdout.write('\n');
    return value;
}

async function api(path, options = {}) {
    const res = await fetch(`${url}/auth/v1/admin/users${path}`, {
        ...options,
        headers: { apikey: key, Authorization: `Bearer ${key}`, 'Content-Type': 'application/json' },
    });
    const body = await res.json().catch(() => ({}));
    if (!res.ok) stop(`Supabase a refusé (${res.status}) : ${body.msg || body.message || body.error || 'erreur inconnue'}`);
    return body;
}

async function findUser(email) {
    for (let page = 1; ; page++) {
        const { users = [] } = await api(`?page=${page}&per_page=200`);
        const found = users.find(u => (u.email || '').toLowerCase() === email);
        if (found || users.length < 200) return found;
    }
}

console.log(`Base de développement : ${url}`);
allowed.forEach((email, i) => console.log(`  ${i + 1}. ${email}`));
const choice = Number(await ask('Numéro du compte [1] : ') || 1);
const email = allowed[choice - 1];
if (!email) stop('Numéro inconnu.');

const existing = await findUser(email);
if (existing) console.log('Ce compte existe déjà : son mot de passe va être remplacé (Ctrl+C pour annuler).');
const password = await ask('Mot de passe (8 caractères minimum, invisible) : ', true);
if (password.length < 8) stop('Mot de passe trop court.');
if (await ask('Confirmez le mot de passe : ', true) !== password) stop('Les deux mots de passe sont différents.');

if (existing) {
    await api(`/${existing.id}`, { method: 'PUT', body: JSON.stringify({ password, email_confirm: true }) });
} else {
    await api('', { method: 'POST', body: JSON.stringify({ email, password, email_confirm: true }) });
}
const { id } = await findUser(email);
const access = await fetch(`${url}/rest/v1/admins`, {
    method: 'POST',
    headers: { apikey: key, Authorization: `Bearer ${key}`, 'Content-Type': 'application/json', Prefer: 'resolution=merge-duplicates' },
    body: JSON.stringify({ user_id: id, email, name: email.split('@')[0], role: 'owner', is_active: true }),
});
if (!access.ok) stop(`Accès à l’admin refusé (${access.status}) : la migration 16_admin_accounts.sql est-elle appliquée sur cette base ?`);
rl.close();
console.log(`\nAccès prêt pour ${email}. Connectez-vous sur http://localhost:5174`);
