import crypto from 'node:crypto';
import { getSupabaseServerConfig, requireAdmin } from './_auth.js';

const BACKUP_BUCKET = 'afrocuisto-backups';
const CONFIG_PATH = 'config/backup-config.json';
const MANIFEST_PATH = 'manifest.json';

export const BACKUP_TABLES = [
  'recipes',
  'home_sections',
  'dish_suggestions',
  'profiles',
  'community_posts',
  'post_comments',
  'post_reports',
  'reviews',
  'bug_reports',
  'app_notifications',
  'app_releases',
  'waitlist',
] as const;

export type BackupFrequency = '6h' | '12h' | 'daily' | 'weekly' | 'monthly';

export interface BackupConfig {
  autoEnabled: boolean;
  frequency: BackupFrequency;
  retentionCount: number;
  encryptBackups: boolean;
  smartSkipUnchanged: boolean;
  includedTables: string[];
  lastAutoRunAt: string | null;
  lastCheckedAt: string | null;
  nextAutoRunAt: string | null;
  lastAutoStatus: 'ok' | 'skipped_unchanged' | 'error' | null;
  lastError: string | null;
}

export interface BackupSnapshotMeta {
  id: string;
  objectPath: string;
  createdAt: string;
  trigger: 'manual' | 'auto' | 'pre_restore';
  createdBy: string;
  note?: string;
  encrypted: boolean;
  pinned: boolean;
  tablesIncluded: string[];
  rowCounts: Record<string, number>;
  totalRows: number;
  rawSizeBytes: number;
  sha256: string;
  hmacSha256: string;
}

interface BackupManifest {
  version: number;
  updatedAt: string;
  snapshots: BackupSnapshotMeta[];
}

interface EncryptedEnvelope {
  format: 'afrocuisto-backup-v1';
  encrypted: boolean;
  metadata: Omit<BackupSnapshotMeta, 'objectPath' | 'pinned'>;
  iv?: string;
  authTag?: string;
  ciphertext?: string;
  payload?: Record<string, unknown[]>;
}

const DEFAULT_CONFIG: BackupConfig = {
  autoEnabled: true,
  frequency: 'daily',
  retentionCount: 20,
  encryptBackups: true,
  smartSkipUnchanged: true,
  includedTables: [...BACKUP_TABLES],
  lastAutoRunAt: null,
  lastCheckedAt: null,
  nextAutoRunAt: null,
  lastAutoStatus: null,
  lastError: null,
};

const FREQUENCY_MS: Record<BackupFrequency, number> = {
  '6h': 6 * 60 * 60 * 1000,
  '12h': 12 * 60 * 60 * 1000,
  daily: 24 * 60 * 60 * 1000,
  weekly: 7 * 24 * 60 * 60 * 1000,
  monthly: 30 * 24 * 60 * 60 * 1000,
};

const CRON_JITTER_GRACE_MS = 45 * 60 * 1000;

function computeNextAutoRun(frequency: BackupFrequency, fromMs = Date.now()): string {
  const interval = FREQUENCY_MS[frequency] ?? FREQUENCY_MS.daily;
  return new Date(fromMs + interval).toISOString();
}

function deriveProtectionKey(serviceRoleKey: string): Buffer {
  const secret = (process.env.BACKUP_ENCRYPTION_KEY || serviceRoleKey).trim();
  return crypto.createHash('sha256').update(`afrocuisto-backup-key:${secret}`).digest();
}

function sha256Hex(input: string): string {
  return crypto.createHash('sha256').update(input, 'utf8').digest('hex');
}

function hmacHex(key: Buffer, input: string): string {
  return crypto.createHmac('sha256', key).update(input, 'utf8').digest('hex');
}

function timingSafeHexEqual(a: string, b: string): boolean {
  if (!a || !b || a.length !== b.length) return false;
  return crypto.timingSafeEqual(Buffer.from(a, 'utf8'), Buffer.from(b, 'utf8'));
}

function encryptPayload(key: Buffer, plaintextJson: string): { iv: string; authTag: string; ciphertext: string } {
  const iv = crypto.randomBytes(12);
  const cipher = crypto.createCipheriv('aes-256-gcm', key, iv);
  const encrypted = Buffer.concat([cipher.update(plaintextJson, 'utf8'), cipher.final()]);
  const authTag = cipher.getAuthTag();
  return {
    iv: iv.toString('base64'),
    authTag: authTag.toString('base64'),
    ciphertext: encrypted.toString('base64'),
  };
}

function decryptPayload(key: Buffer, ivB64: string, authTagB64: string, ciphertextB64: string): string {
  const iv = Buffer.from(ivB64, 'base64');
  const authTag = Buffer.from(authTagB64, 'base64');
  const ciphertext = Buffer.from(ciphertextB64, 'base64');
  const decipher = crypto.createDecipheriv('aes-256-gcm', key, iv);
  decipher.setAuthTag(authTag);
  const decrypted = Buffer.concat([decipher.update(ciphertext), decipher.final()]);
  return decrypted.toString('utf8');
}

function supabaseHeaders(serviceRoleKey: string, extra?: Record<string, string>): Headers {
  const h = new Headers({
    apikey: serviceRoleKey,
    Authorization: `Bearer ${serviceRoleKey}`,
  });
  if (extra) {
    for (const [k, v] of Object.entries(extra)) h.set(k, v);
  }
  return h;
}

async function ensureBackupBucket(supabaseUrl: string, serviceRoleKey: string): Promise<void> {
  const checkRes = await fetch(`${supabaseUrl}/storage/v1/bucket/${BACKUP_BUCKET}`, {
    method: 'GET',
    headers: supabaseHeaders(serviceRoleKey),
  });
  if (checkRes.ok) return;

  const createRes = await fetch(`${supabaseUrl}/storage/v1/bucket`, {
    method: 'POST',
    headers: supabaseHeaders(serviceRoleKey, { 'Content-Type': 'application/json' }),
    body: JSON.stringify({
      id: BACKUP_BUCKET,
      name: BACKUP_BUCKET,
      public: false,
      file_size_limit: 52428800,
      allowed_mime_types: ['application/json'],
    }),
  });
  if (!createRes.ok && createRes.status !== 409) {
    const text = await createRes.text();
    throw new Error(`Impossible de créer le bucket privé de sauvegarde: ${text}`);
  }
}

async function readStorageJson<T>(supabaseUrl: string, serviceRoleKey: string, objectPath: string): Promise<T | null> {
  const res = await fetch(`${supabaseUrl}/storage/v1/object/${BACKUP_BUCKET}/${objectPath}`, {
    method: 'GET',
    headers: supabaseHeaders(serviceRoleKey),
  });
  if (res.status === 404 || res.status === 400) return null;
  if (!res.ok) {
    const txt = await res.text();
    throw new Error(`Lecture stockage (${objectPath}) échouée (${res.status}): ${txt}`);
  }
  return (await res.json()) as T;
}

async function writeStorageJson(supabaseUrl: string, serviceRoleKey: string, objectPath: string, data: unknown): Promise<void> {
  const body = JSON.stringify(data, null, 2);
  const res = await fetch(`${supabaseUrl}/storage/v1/object/${BACKUP_BUCKET}/${objectPath}`, {
    method: 'POST',
    headers: supabaseHeaders(serviceRoleKey, {
      'Content-Type': 'application/json',
      'x-upsert': 'true',
    }),
    body,
  });
  if (!res.ok) {
    const txt = await res.text();
    throw new Error(`Écriture stockage (${objectPath}) échouée (${res.status}): ${txt}`);
  }
}

async function deleteStorageObject(supabaseUrl: string, serviceRoleKey: string, objectPath: string): Promise<void> {
  await fetch(`${supabaseUrl}/storage/v1/object/${BACKUP_BUCKET}/${objectPath}`, {
    method: 'DELETE',
    headers: supabaseHeaders(serviceRoleKey),
  });
}

async function loadConfig(supabaseUrl: string, serviceRoleKey: string): Promise<BackupConfig> {
  const stored = await readStorageJson<Partial<BackupConfig>>(supabaseUrl, serviceRoleKey, CONFIG_PATH);
  const merged: BackupConfig = {
    ...DEFAULT_CONFIG,
    ...(stored || {}),
    includedTables:
      Array.isArray(stored?.includedTables) && stored.includedTables.length > 0
        ? stored.includedTables.filter((t) => (BACKUP_TABLES as readonly string[]).includes(t))
        : [...BACKUP_TABLES],
  };
  if (merged.autoEnabled && !merged.nextAutoRunAt) {
    merged.nextAutoRunAt = new Date().toISOString();
  }
  return merged;
}

async function loadManifest(supabaseUrl: string, serviceRoleKey: string): Promise<BackupManifest> {
  const stored = await readStorageJson<BackupManifest>(supabaseUrl, serviceRoleKey, MANIFEST_PATH);
  if (stored && Array.isArray(stored.snapshots)) {
    return stored;
  }
  return { version: 1, updatedAt: new Date().toISOString(), snapshots: [] };
}

async function fetchAllTableRows(
  supabaseUrl: string,
  serviceRoleKey: string,
  table: string
): Promise<{ rows: unknown[]; exists: boolean }> {
  const rows: unknown[] = [];
  const pageSize = 1000;
  let offset = 0;

  while (true) {
    const res = await fetch(`${supabaseUrl}/rest/v1/${table}?select=*&limit=${pageSize}&offset=${offset}`, {
      method: 'GET',
      headers: supabaseHeaders(serviceRoleKey),
    });
    if (res.status === 404 || res.status === 400) {
      return { rows: [], exists: false };
    }
    if (!res.ok) {
      const txt = await res.text();
      throw new Error(`Export table "${table}" échoué (${res.status}): ${txt}`);
    }
    const batch = (await res.json()) as unknown[];
    if (!Array.isArray(batch)) break;
    rows.push(...batch);
    if (batch.length < pageSize) break;
    offset += pageSize;
  }

  return { rows, exists: true };
}

async function executeBackupSnapshot(options: {
  supabaseUrl: string;
  serviceRoleKey: string;
  trigger: 'manual' | 'auto' | 'pre_restore';
  createdBy: string;
  note?: string;
  force?: boolean;
}): Promise<{
  skipped: boolean;
  reason?: string;
  snapshot?: BackupSnapshotMeta;
  config: BackupConfig;
  manifest: BackupManifest;
}> {
  const { supabaseUrl, serviceRoleKey, trigger, createdBy, note, force } = options;
  await ensureBackupBucket(supabaseUrl, serviceRoleKey);

  const config = await loadConfig(supabaseUrl, serviceRoleKey);
  const manifest = await loadManifest(supabaseUrl, serviceRoleKey);
  const tablesToBackup = config.includedTables.length > 0 ? config.includedTables : [...BACKUP_TABLES];

  const payload: Record<string, unknown[]> = {};
  const rowCounts: Record<string, number> = {};
  const tablesIncluded: string[] = [];
  let totalRows = 0;

  for (const table of tablesToBackup) {
    const { rows, exists } = await fetchAllTableRows(supabaseUrl, serviceRoleKey, table);
    if (!exists) continue;
    tablesIncluded.push(table);
    payload[table] = rows;
    rowCounts[table] = rows.length;
    totalRows += rows.length;
  }

  const canonicalPayload = JSON.stringify(payload);
  const sha256 = sha256Hex(canonicalPayload);
  const key = deriveProtectionKey(serviceRoleKey);
  const hmacSha256 = hmacHex(key, canonicalPayload);

  const latestSnapshot = manifest.snapshots[0];
  if (
    trigger === 'auto' &&
    !force &&
    config.smartSkipUnchanged &&
    latestSnapshot &&
    latestSnapshot.sha256 === sha256
  ) {
    const nowIso = new Date().toISOString();
    const updatedConfig: BackupConfig = {
      ...config,
      lastCheckedAt: nowIso,
      nextAutoRunAt: config.autoEnabled ? computeNextAutoRun(config.frequency) : null,
      lastAutoStatus: 'skipped_unchanged',
      lastError: null,
    };
    await writeStorageJson(supabaseUrl, serviceRoleKey, CONFIG_PATH, updatedConfig);
    return {
      skipped: true,
      reason: 'Aucune modification détectée depuis la dernière sauvegarde (déduplication intelligente).',
      config: updatedConfig,
      manifest,
    };
  }

  const now = new Date();
  const stamp = now.toISOString().replace(/[:.]/g, '-');
  const id = `bkp_${stamp}_${crypto.randomBytes(3).toString('hex')}`;
  const objectPath = `snapshots/${id}.json`;

  const metadata: Omit<BackupSnapshotMeta, 'objectPath' | 'pinned'> = {
    id,
    createdAt: now.toISOString(),
    trigger,
    createdBy,
    ...(note ? { note } : {}),
    encrypted: config.encryptBackups,
    tablesIncluded,
    rowCounts,
    totalRows,
    rawSizeBytes: Buffer.byteLength(canonicalPayload, 'utf8'),
    sha256,
    hmacSha256,
  };

  let envelope: EncryptedEnvelope;
  if (config.encryptBackups) {
    const enc = encryptPayload(key, canonicalPayload);
    envelope = {
      format: 'afrocuisto-backup-v1',
      encrypted: true,
      metadata,
      ...enc,
    };
  } else {
    envelope = {
      format: 'afrocuisto-backup-v1',
      encrypted: false,
      metadata,
      payload,
    };
  }

  await writeStorageJson(supabaseUrl, serviceRoleKey, objectPath, envelope);

  const newMeta: BackupSnapshotMeta = {
    ...metadata,
    objectPath,
    pinned: trigger === 'pre_restore',
  };

  let updatedSnapshots = [newMeta, ...manifest.snapshots];

  // Smart retention pruning: keep pinned snapshots & newest snapshots up to retentionCount
  const maxKeep = Math.max(3, Math.min(100, config.retentionCount || 20));
  if (updatedSnapshots.length > maxKeep) {
    const kept: BackupSnapshotMeta[] = [];
    const toDelete: BackupSnapshotMeta[] = [];
    let unpinnedCount = 0;

    for (const snap of updatedSnapshots) {
      if (snap.pinned) {
        kept.push(snap);
      } else if (unpinnedCount < maxKeep) {
        kept.push(snap);
        unpinnedCount += 1;
      } else {
        toDelete.push(snap);
      }
    }

    for (const oldSnap of toDelete) {
      await deleteStorageObject(supabaseUrl, serviceRoleKey, oldSnap.objectPath).catch(() => undefined);
    }
    updatedSnapshots = kept;
  }

  const nextManifest: BackupManifest = {
    version: 1,
    updatedAt: now.toISOString(),
    snapshots: updatedSnapshots,
  };
  await writeStorageJson(supabaseUrl, serviceRoleKey, MANIFEST_PATH, nextManifest);

  const nextConfig: BackupConfig = {
    ...config,
    lastCheckedAt: now.toISOString(),
    ...(trigger === 'auto'
      ? {
          lastAutoRunAt: now.toISOString(),
          nextAutoRunAt: config.autoEnabled ? computeNextAutoRun(config.frequency, now.getTime()) : null,
          lastAutoStatus: 'ok',
          lastError: null,
        }
      : {}),
  };
  await writeStorageJson(supabaseUrl, serviceRoleKey, CONFIG_PATH, nextConfig);

  return {
    skipped: false,
    snapshot: newMeta,
    config: nextConfig,
    manifest: nextManifest,
  };
}

async function readAndVerifySnapshot(
  supabaseUrl: string,
  serviceRoleKey: string,
  meta: BackupSnapshotMeta
): Promise<{
  payload: Record<string, unknown[]>;
  sha256: string;
  hmacVerified: boolean;
  integrityValid: boolean;
}> {
  const envelope = await readStorageJson<EncryptedEnvelope>(supabaseUrl, serviceRoleKey, meta.objectPath);
  if (!envelope || envelope.format !== 'afrocuisto-backup-v1') {
    throw new Error('Snapshot introuvable ou format de sauvegarde invalide.');
  }

  const key = deriveProtectionKey(serviceRoleKey);
  let canonicalPayload: string;
  let payload: Record<string, unknown[]>;

  if (envelope.encrypted) {
    if (!envelope.iv || !envelope.authTag || !envelope.ciphertext) {
      throw new Error('Enveloppe chiffrée incomplète.');
    }
    canonicalPayload = decryptPayload(key, envelope.iv, envelope.authTag, envelope.ciphertext);
    payload = JSON.parse(canonicalPayload) as Record<string, unknown[]>;
  } else {
    payload = envelope.payload || {};
    canonicalPayload = JSON.stringify(payload);
  }

  const computedSha = sha256Hex(canonicalPayload);
  const computedHmac = hmacHex(key, canonicalPayload);
  const shaOk = timingSafeHexEqual(computedSha, meta.sha256);
  const hmacOk = timingSafeHexEqual(computedHmac, meta.hmacSha256);

  return {
    payload,
    sha256: computedSha,
    hmacVerified: hmacOk,
    integrityValid: shaOk && hmacOk,
  };
}

async function authorizeBackupRequest(request: Request): Promise<
  | { ok: true; mode: 'admin' | 'cron'; actor: string; supabaseUrl: string; serviceRoleKey: string }
  | { ok: false; response: Response }
> {
  const cronSecret = (process.env.CRON_SECRET || '').trim();
  const authHeader = (request.headers.get('authorization') || '').trim();
  const hasVercelCronHeader =
    request.headers.get('x-vercel-cron') === '1' ||
    Boolean((request.headers.get('x-vercel-cron-schedule') || '').trim());

  const config = getSupabaseServerConfig();
  if (!config) {
    return {
      ok: false,
      response: Response.json({ error: 'Configuration serveur Supabase incomplète.' }, { status: 500 }),
    };
  }

  const isCronAuthorized =
    (Boolean(cronSecret) && authHeader === `Bearer ${cronSecret}`) ||
    (!cronSecret && hasVercelCronHeader && !request.headers.get('x-admin-auth'));

  if (isCronAuthorized) {
    return {
      ok: true,
      mode: 'cron',
      actor: 'cron@afrocuisto.system',
      supabaseUrl: config.supabaseUrl,
      serviceRoleKey: config.serviceRoleKey,
    };
  }

  const adminAuth = await requireAdmin(request);
  if (!adminAuth.ok) return adminAuth;
  return {
    ok: true,
    mode: 'admin',
    actor: adminAuth.admin.email,
    supabaseUrl: adminAuth.supabaseUrl,
    serviceRoleKey: adminAuth.serviceRoleKey,
  };
}

export async function GET(request: Request): Promise<Response> {
  const auth = await authorizeBackupRequest(request);
  if (!auth.ok) return auth.response;

  const url = new URL(request.url);
  const action = url.searchParams.get('action') || 'status';
  if (auth.mode === 'cron' && action !== 'cron') {
    return Response.json({ error: 'Authentification administrateur requise.' }, { status: 401 });
  }

  try {
    await ensureBackupBucket(auth.supabaseUrl, auth.serviceRoleKey);

    if (action === 'cron') {
      const config = await loadConfig(auth.supabaseUrl, auth.serviceRoleKey);
      if (!config.autoEnabled) {
        return Response.json({ ran: false, reason: 'Sauvegarde automatique désactivée.' });
      }
      const nextDueMs = config.nextAutoRunAt ? new Date(config.nextAutoRunAt).getTime() : 0;
      const due =
        !config.nextAutoRunAt ||
        Number.isNaN(nextDueMs) ||
        Date.now() + CRON_JITTER_GRACE_MS >= nextDueMs;
      if (!due) {
        const checkedConfig: BackupConfig = {
          ...config,
          lastCheckedAt: new Date().toISOString(),
        };
        await writeStorageJson(auth.supabaseUrl, auth.serviceRoleKey, CONFIG_PATH, checkedConfig).catch(() => undefined);
        return Response.json({ ran: false, nextAutoRunAt: config.nextAutoRunAt, reason: 'Pas encore due.' });
      }
      try {
        const res = await executeBackupSnapshot({
          supabaseUrl: auth.supabaseUrl,
          serviceRoleKey: auth.serviceRoleKey,
          trigger: 'auto',
          createdBy: auth.actor,
          note: `Sauvegarde auto (${config.frequency})`,
        });
        return Response.json({ ran: !res.skipped, ...res });
      } catch (cronErr: unknown) {
        const errMsg = cronErr instanceof Error ? cronErr.message : 'Erreur lors de la sauvegarde automatique.';
        const erroredConfig: BackupConfig = {
          ...config,
          lastCheckedAt: new Date().toISOString(),
          lastAutoStatus: 'error',
          lastError: errMsg,
        };
        await writeStorageJson(auth.supabaseUrl, auth.serviceRoleKey, CONFIG_PATH, erroredConfig).catch(() => undefined);
        return Response.json({ ran: false, error: errMsg }, { status: 500 });
      }
    }

    if (action === 'download') {
      const id = url.searchParams.get('id') || '';
      const manifest = await loadManifest(auth.supabaseUrl, auth.serviceRoleKey);
      const meta = manifest.snapshots.find((s) => s.id === id);
      if (!meta) {
        return Response.json({ error: 'Sauvegarde introuvable.' }, { status: 404 });
      }
      const verified = await readAndVerifySnapshot(auth.supabaseUrl, auth.serviceRoleKey, meta);
      if (!verified.integrityValid) {
        return Response.json({ error: 'Échec de vérification d’intégrité SHA-256 / HMAC.' }, { status: 422 });
      }
      const exportDoc = {
        format: 'afrocuisto-verified-export-v1',
        exportedAt: new Date().toISOString(),
        metadata: meta,
        integrity: { sha256: verified.sha256, hmacVerified: verified.hmacVerified },
        tables: verified.payload,
      };
      return new Response(JSON.stringify(exportDoc, null, 2), {
        status: 200,
        headers: {
          'Content-Type': 'application/json; charset=utf-8',
          'Content-Disposition': `attachment; filename="${meta.id}.json"`,
          'X-Backup-Checksum': verified.sha256,
          'Cache-Control': 'no-store',
        },
      });
    }

    const [config, manifest] = await Promise.all([
      loadConfig(auth.supabaseUrl, auth.serviceRoleKey),
      loadManifest(auth.supabaseUrl, auth.serviceRoleKey),
    ]);

    return Response.json({
      config,
      manifest,
      availableTables: BACKUP_TABLES,
      protection: {
        encryptionAlgorithm: 'AES-256-GCM',
        integrityAlgorithm: 'SHA-256 + HMAC-SHA256',
        customKeyConfigured: Boolean((process.env.BACKUP_ENCRYPTION_KEY || '').trim()),
        privateBucket: BACKUP_BUCKET,
      },
    });
  } catch (err: unknown) {
    const msg = err instanceof Error ? err.message : 'Erreur serveur sauvegarde.';
    return Response.json({ error: msg }, { status: 500 });
  }
}

export async function POST(request: Request): Promise<Response> {
  const auth = await authorizeBackupRequest(request);
  if (!auth.ok) return auth.response;
  if (auth.mode === 'cron') {
    return Response.json({ error: 'Authentification administrateur requise.' }, { status: 401 });
  }

  try {
    const body = (await request.json().catch(() => ({}))) as {
      action?: string;
      id?: string;
      note?: string;
      force?: boolean;
      pinned?: boolean;
      tables?: string[];
      confirmCode?: string;
      config?: Partial<BackupConfig>;
    };

    const action = body.action || 'run';
    await ensureBackupBucket(auth.supabaseUrl, auth.serviceRoleKey);

    if (action === 'run') {
      const result = await executeBackupSnapshot({
        supabaseUrl: auth.supabaseUrl,
        serviceRoleKey: auth.serviceRoleKey,
        trigger: 'manual',
        createdBy: auth.actor,
        note: body.note?.trim() || undefined,
        force: Boolean(body.force),
      });
      return Response.json(result);
    }

    if (action === 'update_config') {
      const current = await loadConfig(auth.supabaseUrl, auth.serviceRoleKey);
      const patch = body.config || {};
      const validFrequencies: BackupFrequency[] = ['6h', '12h', 'daily', 'weekly', 'monthly'];
      const nextFrequency =
        patch.frequency && validFrequencies.includes(patch.frequency) ? patch.frequency : current.frequency;
      const nextAutoEnabled =
        typeof patch.autoEnabled === 'boolean' ? patch.autoEnabled : current.autoEnabled;
      const nextTables =
        Array.isArray(patch.includedTables) && patch.includedTables.length > 0
          ? patch.includedTables.filter((t) => (BACKUP_TABLES as readonly string[]).includes(t))
          : current.includedTables;

      const lastAutoMs = current.lastAutoRunAt ? new Date(current.lastAutoRunAt).getTime() : NaN;
      const nextAutoRunAt = !nextAutoEnabled
        ? null
        : Number.isFinite(lastAutoMs)
          ? computeNextAutoRun(nextFrequency, lastAutoMs)
          : new Date().toISOString();

      const updated: BackupConfig = {
        ...current,
        autoEnabled: nextAutoEnabled,
        frequency: nextFrequency,
        retentionCount:
          typeof patch.retentionCount === 'number'
            ? Math.max(3, Math.min(100, Math.round(patch.retentionCount)))
            : current.retentionCount,
        encryptBackups:
          typeof patch.encryptBackups === 'boolean' ? patch.encryptBackups : current.encryptBackups,
        smartSkipUnchanged:
          typeof patch.smartSkipUnchanged === 'boolean' ? patch.smartSkipUnchanged : current.smartSkipUnchanged,
        includedTables: nextTables,
        nextAutoRunAt,
      };
      await writeStorageJson(auth.supabaseUrl, auth.serviceRoleKey, CONFIG_PATH, updated);
      return Response.json({ config: updated });
    }

    if (action === 'verify') {
      const manifest = await loadManifest(auth.supabaseUrl, auth.serviceRoleKey);
      const meta = manifest.snapshots.find((s) => s.id === body.id);
      if (!meta) return Response.json({ error: 'Sauvegarde introuvable.' }, { status: 404 });
      const verified = await readAndVerifySnapshot(auth.supabaseUrl, auth.serviceRoleKey, meta);
      return Response.json({
        id: meta.id,
        valid: verified.integrityValid,
        hmacVerified: verified.hmacVerified,
        sha256: verified.sha256,
        encrypted: meta.encrypted,
        rowCounts: meta.rowCounts,
      });
    }

    if (action === 'pin') {
      const manifest = await loadManifest(auth.supabaseUrl, auth.serviceRoleKey);
      const nextSnapshots = manifest.snapshots.map((s) =>
        s.id === body.id ? { ...s, pinned: Boolean(body.pinned) } : s
      );
      const nextManifest: BackupManifest = {
        ...manifest,
        updatedAt: new Date().toISOString(),
        snapshots: nextSnapshots,
      };
      await writeStorageJson(auth.supabaseUrl, auth.serviceRoleKey, MANIFEST_PATH, nextManifest);
      return Response.json({ manifest: nextManifest });
    }

    if (action === 'delete') {
      const manifest = await loadManifest(auth.supabaseUrl, auth.serviceRoleKey);
      const target = manifest.snapshots.find((s) => s.id === body.id);
      if (!target) return Response.json({ error: 'Sauvegarde introuvable.' }, { status: 404 });
      await deleteStorageObject(auth.supabaseUrl, auth.serviceRoleKey, target.objectPath);
      const nextManifest: BackupManifest = {
        ...manifest,
        updatedAt: new Date().toISOString(),
        snapshots: manifest.snapshots.filter((s) => s.id !== body.id),
      };
      await writeStorageJson(auth.supabaseUrl, auth.serviceRoleKey, MANIFEST_PATH, nextManifest);
      return Response.json({ manifest: nextManifest });
    }

    if (action === 'restore') {
      if (body.confirmCode !== 'RESTAURER') {
        return Response.json({ error: 'Confirmation requise (RESTAURER).' }, { status: 400 });
      }
      const manifest = await loadManifest(auth.supabaseUrl, auth.serviceRoleKey);
      const meta = manifest.snapshots.find((s) => s.id === body.id);
      if (!meta) return Response.json({ error: 'Sauvegarde introuvable.' }, { status: 404 });

      const verified = await readAndVerifySnapshot(auth.supabaseUrl, auth.serviceRoleKey, meta);
      if (!verified.integrityValid) {
        return Response.json(
          { error: 'Restauration bloquée : intégrité SHA-256 / HMAC invalide.' },
          { status: 422 }
        );
      }

      // Automatic safety snapshot before applying restore
      const safetyBackup = await executeBackupSnapshot({
        supabaseUrl: auth.supabaseUrl,
        serviceRoleKey: auth.serviceRoleKey,
        trigger: 'pre_restore',
        createdBy: auth.actor,
        note: `Sécurité pré-restauration avant ${meta.id}`,
        force: true,
      });

      const requestedTables =
        Array.isArray(body.tables) && body.tables.length > 0
          ? body.tables.filter((t) => Object.prototype.hasOwnProperty.call(verified.payload, t))
          : meta.tablesIncluded;

      const restoredCounts: Record<string, number> = {};
      for (const table of requestedTables) {
        const rows = verified.payload[table];
        if (!Array.isArray(rows) || rows.length === 0) {
          restoredCounts[table] = 0;
          continue;
        }
        const batchSize = 200;
        for (let i = 0; i < rows.length; i += batchSize) {
          const batch = rows.slice(i, i + batchSize);
          const upsertRes = await fetch(`${auth.supabaseUrl}/rest/v1/${table}`, {
            method: 'POST',
            headers: supabaseHeaders(auth.serviceRoleKey, {
              'Content-Type': 'application/json',
              Prefer: 'resolution=merge-duplicates,return=minimal',
            }),
            body: JSON.stringify(batch),
          });
          if (!upsertRes.ok) {
            const errTxt = await upsertRes.text();
            throw new Error(`Restauration table "${table}" échouée (${upsertRes.status}): ${errTxt}`);
          }
        }
        restoredCounts[table] = rows.length;
      }

      return Response.json({
        restored: true,
        restoredCounts,
        safetyBackup: safetyBackup.snapshot || null,
        manifest: safetyBackup.manifest,
      });
    }

    return Response.json({ error: 'Action backup non reconnue.' }, { status: 400 });
  } catch (err: unknown) {
    const msg = err instanceof Error ? err.message : 'Erreur serveur sauvegarde.';
    return Response.json({ error: msg }, { status: 500 });
  }
}
