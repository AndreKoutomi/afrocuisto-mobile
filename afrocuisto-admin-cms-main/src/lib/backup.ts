import { supabase } from './supabase';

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

export interface BackupStatusResponse {
  config: BackupConfig;
  manifest: {
    version: number;
    updatedAt: string;
    snapshots: BackupSnapshotMeta[];
  };
  availableTables: string[];
  protection: {
    encryptionAlgorithm: string;
    integrityAlgorithm: string;
    customKeyConfigured: boolean;
    privateBucket: string;
  };
}

export interface VerifyBackupResponse {
  id: string;
  valid: boolean;
  hmacVerified: boolean;
  sha256: string;
  encrypted: boolean;
  rowCounts: Record<string, number>;
}

async function getAdminHeaders(): Promise<Record<string, string>> {
  const { data: { session } } = await supabase.auth.getSession();
  if (!session?.access_token) {
    throw new Error('Session administrateur expirée. Veuillez vous reconnecter.');
  }
  return {
    'Content-Type': 'application/json',
    Authorization: `Bearer ${session.access_token}`,
  };
}

export async function fetchBackupStatus(): Promise<BackupStatusResponse> {
  const headers = await getAdminHeaders();
  const res = await fetch('/api/backup?action=status', { headers });
  const data = await res.json();
  if (!res.ok) throw new Error(data?.error || `Erreur HTTP ${res.status}`);
  return data as BackupStatusResponse;
}

export async function runBackupNow(options?: { note?: string; force?: boolean }) {
  const headers = await getAdminHeaders();
  const res = await fetch('/api/backup', {
    method: 'POST',
    headers,
    body: JSON.stringify({
      action: 'run',
      note: options?.note,
      force: options?.force ?? true,
    }),
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data?.error || `Erreur HTTP ${res.status}`);
  return data;
}

export async function updateBackupConfig(config: Partial<BackupConfig>): Promise<{ config: BackupConfig }> {
  const headers = await getAdminHeaders();
  const res = await fetch('/api/backup', {
    method: 'POST',
    headers,
    body: JSON.stringify({ action: 'update_config', config }),
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data?.error || `Erreur HTTP ${res.status}`);
  return data;
}

export async function verifyBackupIntegrity(id: string): Promise<VerifyBackupResponse> {
  const headers = await getAdminHeaders();
  const res = await fetch('/api/backup', {
    method: 'POST',
    headers,
    body: JSON.stringify({ action: 'verify', id }),
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data?.error || `Erreur HTTP ${res.status}`);
  return data as VerifyBackupResponse;
}

export async function togglePinBackup(id: string, pinned: boolean) {
  const headers = await getAdminHeaders();
  const res = await fetch('/api/backup', {
    method: 'POST',
    headers,
    body: JSON.stringify({ action: 'pin', id, pinned }),
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data?.error || `Erreur HTTP ${res.status}`);
  return data;
}

export async function deleteBackupSnapshot(id: string) {
  const headers = await getAdminHeaders();
  const res = await fetch('/api/backup', {
    method: 'POST',
    headers,
    body: JSON.stringify({ action: 'delete', id }),
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data?.error || `Erreur HTTP ${res.status}`);
  return data;
}

export async function restoreBackupSnapshot(params: {
  id: string;
  tables: string[];
  confirmCode: string;
}) {
  const headers = await getAdminHeaders();
  const res = await fetch('/api/backup', {
    method: 'POST',
    headers,
    body: JSON.stringify({ action: 'restore', ...params }),
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data?.error || `Erreur HTTP ${res.status}`);
  return data;
}

export async function downloadBackupFile(id: string) {
  const { data: { session } } = await supabase.auth.getSession();
  if (!session?.access_token) {
    throw new Error('Session administrateur expirée.');
  }
  const res = await fetch(`/api/backup?action=download&id=${encodeURIComponent(id)}`, {
    headers: { Authorization: `Bearer ${session.access_token}` },
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err?.error || `Téléchargement échoué (${res.status})`);
  }
  const blob = await res.blob();
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = `${id}.json`;
  document.body.appendChild(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(url);
}
