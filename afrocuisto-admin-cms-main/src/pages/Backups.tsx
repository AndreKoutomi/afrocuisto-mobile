import { useEffect, useState } from 'react';
import { confirmAction } from '../lib/dialogs';
import { AdminSelect } from '../components/AdminSelect';
import {
    AlertCircle,
    ArrowDown,
    CheckCircle2,
    Clock,
    Database,
    History,
    Layers,
    Loader2,
    Lock,
    RefreshCw,
    RotateCcw,
    Save,
    ShieldCheck,
    Trash2,
    X,
    Zap,
} from '../components/SolarIcons';
import {
    type BackupConfig,
    type BackupFrequency,
    type BackupSnapshotMeta,
    type BackupStatusResponse,
    deleteBackupSnapshot,
    downloadBackupFile,
    fetchBackupStatus,
    restoreBackupSnapshot,
    runBackupNow,
    togglePinBackup,
    updateBackupConfig,
    verifyBackupIntegrity,
} from '../lib/backup';

const FREQUENCY_OPTIONS: { value: BackupFrequency; label: string }[] = [
    { value: '6h', label: 'Toutes les 6 heures' },
    { value: '12h', label: 'Toutes les 12 heures' },
    { value: 'daily', label: 'Quotidienne (toutes les 24h)' },
    { value: 'weekly', label: 'Hebdomadaire (tous les 7 jours)' },
    { value: 'monthly', label: 'Mensuelle (tous les 30 jours)' },
];

const RETENTION_OPTIONS = [
    { value: '5', label: '5 snapshots conservés' },
    { value: '10', label: '10 snapshots conservés' },
    { value: '20', label: '20 snapshots conservés (recommandé)' },
    { value: '30', label: '30 snapshots conservés' },
    { value: '50', label: '50 snapshots conservés' },
];

const TABLE_LABELS: Record<string, string> = {
    recipes: 'Recettes',
    home_sections: 'Sections accueil & Config',
    dish_suggestions: 'Suggestions de plats',
    profiles: 'Profils utilisateurs',
    community_posts: 'Posts communauté',
    post_comments: 'Commentaires communauté',
    post_reports: 'Signalements',
    reviews: 'Avis & Notes',
    bug_reports: 'Rapports de bugs',
    app_notifications: 'Notifications app',
    app_releases: 'Releases OTA',
    waitlist: 'Waitlist Bêta',
};

function formatBytes(bytes: number): string {
    if (!bytes || bytes < 1024) return `${bytes || 0} o`;
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} Ko`;
    return `${(bytes / (1024 * 1024)).toFixed(2)} Mo`;
}

function formatDate(iso: string | null | undefined): string {
    if (!iso) return '—';
    try {
        return new Intl.DateTimeFormat('fr-FR', {
            dateStyle: 'medium',
            timeStyle: 'short',
        }).format(new Date(iso));
    } catch {
        return iso;
    }
}

export function BackupsPage() {
    const [loading, setLoading] = useState(true);
    const [statusData, setStatusData] = useState<BackupStatusResponse | null>(null);
    const [configDraft, setConfigDraft] = useState<BackupConfig | null>(null);
    const [savingConfig, setSavingConfig] = useState(false);
    const [runningBackup, setRunningBackup] = useState(false);
    const [backupNote, setBackupNote] = useState('');
    const [busyId, setBusyId] = useState<string | null>(null);
    const [verifiedMap, setVerifiedMap] = useState<Record<string, { valid: boolean; sha256: string }>>({});
    const [feedback, setFeedback] = useState<{ type: 'success' | 'error'; message: string } | null>(null);

    const [restoreTarget, setRestoreTarget] = useState<BackupSnapshotMeta | null>(null);
    const [restoreTables, setRestoreTables] = useState<string[]>([]);
    const [restoreConfirm, setRestoreConfirm] = useState('');
    const [restoring, setRestoring] = useState(false);

    const loadStatus = async () => {
        setLoading(true);
        try {
            const res = await fetchBackupStatus();
            setStatusData(res);
            setConfigDraft(res.config);
        } catch (err: any) {
            setFeedback({ type: 'error', message: err?.message || 'Impossible de charger les sauvegardes.' });
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        loadStatus();
    }, []);

    const handleRunNow = async () => {
        setRunningBackup(true);
        setFeedback(null);
        try {
            const res = await runBackupNow({ note: backupNote, force: true });
            setBackupNote('');
            await loadStatus();
            setFeedback({
                type: 'success',
                message: res?.snapshot
                    ? `Sauvegarde chiffrée créée (${res.snapshot.totalRows} lignes, empreinte ${res.snapshot.sha256.slice(0, 10)}…).`
                    : 'Sauvegarde terminée.',
            });
        } catch (err: any) {
            setFeedback({ type: 'error', message: err?.message || 'Échec de la sauvegarde.' });
        } finally {
            setRunningBackup(false);
        }
    };

    const handleSaveConfig = async () => {
        if (!configDraft) return;
        setSavingConfig(true);
        setFeedback(null);
        try {
            const res = await updateBackupConfig(configDraft);
            setConfigDraft(res.config);
            setStatusData((prev) => (prev ? { ...prev, config: res.config } : prev));
            setFeedback({
                type: 'success',
                message: res.config.autoEnabled
                    ? `Sauvegarde automatique enregistrée (${FREQUENCY_OPTIONS.find((f) => f.value === res.config.frequency)?.label}).`
                    : 'Configuration enregistrée (sauvegarde automatique en pause).',
            });
        } catch (err: any) {
            setFeedback({ type: 'error', message: err?.message || 'Erreur lors de la sauvegarde de la configuration.' });
        } finally {
            setSavingConfig(false);
        }
    };

    const handleVerify = async (snap: BackupSnapshotMeta) => {
        setBusyId(snap.id);
        setFeedback(null);
        try {
            const res = await verifyBackupIntegrity(snap.id);
            setVerifiedMap((prev) => ({ ...prev, [snap.id]: { valid: res.valid, sha256: res.sha256 } }));
            setFeedback({
                type: res.valid ? 'success' : 'error',
                message: res.valid
                    ? `Intégrité SHA-256 + HMAC vérifiée avec succès pour ${snap.id}.`
                    : `Alerte : intégrité invalide détectée sur ${snap.id} !`,
            });
        } catch (err: any) {
            setFeedback({ type: 'error', message: err?.message || 'Erreur de vérification.' });
        } finally {
            setBusyId(null);
        }
    };

    const handleDownload = async (snap: BackupSnapshotMeta) => {
        setBusyId(snap.id);
        setFeedback(null);
        try {
            await downloadBackupFile(snap.id);
            setFeedback({ type: 'success', message: `Archive vérifiée téléchargée (${snap.id}.json).` });
        } catch (err: any) {
            setFeedback({ type: 'error', message: err?.message || 'Téléchargement impossible.' });
        } finally {
            setBusyId(null);
        }
    };

    const handlePin = async (snap: BackupSnapshotMeta) => {
        setBusyId(snap.id);
        try {
            const res = await togglePinBackup(snap.id, !snap.pinned);
            setStatusData((prev) => (prev ? { ...prev, manifest: res.manifest } : prev));
        } catch (err: any) {
            setFeedback({ type: 'error', message: err?.message || 'Impossible de modifier l’épinglage.' });
        } finally {
            setBusyId(null);
        }
    };

    const handleDelete = async (snap: BackupSnapshotMeta) => {
        if (snap.pinned) {
            setFeedback({ type: 'error', message: 'Désépinglez cette sauvegarde avant de la supprimer.' });
            return;
        }
        if (!await confirmAction({ title: 'Supprimer cette sauvegarde ?', message: `${snap.id} sera supprimée définitivement.`, confirmLabel: 'Supprimer', danger: true })) return;
        setBusyId(snap.id);
        try {
            const res = await deleteBackupSnapshot(snap.id);
            setStatusData((prev) => (prev ? { ...prev, manifest: res.manifest } : prev));
            setFeedback({ type: 'success', message: `Snapshot ${snap.id} supprimé.` });
        } catch (err: any) {
            setFeedback({ type: 'error', message: err?.message || 'Suppression échouée.' });
        } finally {
            setBusyId(null);
        }
    };

    const openRestoreModal = (snap: BackupSnapshotMeta) => {
        setRestoreTarget(snap);
        setRestoreTables([...snap.tablesIncluded]);
        setRestoreConfirm('');
    };

    const handleRestore = async () => {
        if (!restoreTarget || restoreConfirm !== 'RESTAURER' || restoreTables.length === 0) return;
        setRestoring(true);
        setFeedback(null);
        try {
            const res = await restoreBackupSnapshot({
                id: restoreTarget.id,
                tables: restoreTables,
                confirmCode: restoreConfirm,
            });
            setRestoreTarget(null);
            await loadStatus();
            const restoredCount = Object.values(res.restoredCounts || {}).reduce(
                (acc: number, n: any) => acc + Number(n || 0),
                0
            );
            setFeedback({
                type: 'success',
                message: `Restauration réussie (${restoredCount} lignes sur ${restoreTables.length} table(s)). Un snapshot pré-restauration a été créé automatiquement.`,
            });
        } catch (err: any) {
            setFeedback({ type: 'error', message: err?.message || 'Restauration échouée.' });
        } finally {
            setRestoring(false);
        }
    };

    const toggleTable = (table: string) => {
        if (!configDraft) return;
        const exists = configDraft.includedTables.includes(table);
        if (exists && configDraft.includedTables.length <= 1) return;
        setConfigDraft({
            ...configDraft,
            includedTables: exists
                ? configDraft.includedTables.filter((t) => t !== table)
                : [...configDraft.includedTables, table],
        });
    };

    const snapshots = statusData?.manifest?.snapshots || [];
    const latest = snapshots[0] || null;

    if (loading && !statusData) {
        return (
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'center', minHeight: '320px', gap: '12px', color: 'var(--text-muted)' }}>
                <Loader2 className="spinning" size={26} color="var(--primary)" />
                <span>Chargement du coffre-fort de sauvegardes…</span>
            </div>
        );
    }

    return (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '20px', maxWidth: '1180px' }}>
            {feedback && (
                <div style={{
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    gap: '12px',
                    padding: '13px 16px',
                    borderRadius: '14px',
                    background: feedback.type === 'success' ? 'rgba(16, 185, 129, 0.1)' : 'rgba(239, 68, 68, 0.1)',
                    border: `1px solid ${feedback.type === 'success' ? 'rgba(16, 185, 129, 0.28)' : 'rgba(239, 68, 68, 0.28)'}`,
                    color: feedback.type === 'success' ? 'var(--success)' : 'var(--danger)',
                    fontSize: '13px',
                    fontWeight: 600,
                }}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
                        {feedback.type === 'success' ? <CheckCircle2 size={18} /> : <AlertCircle size={18} />}
                        <span>{feedback.message}</span>
                    </div>
                    <button type="button" onClick={() => setFeedback(null)} style={{ color: 'inherit', opacity: 0.75 }}>
                        <X size={16} />
                    </button>
                </div>
            )}

            {/* KPIs */}
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: '14px' }}>
                <div className="card" style={{ padding: '18px 20px', display: 'flex', alignItems: 'center', gap: '14px' }}>
                    <div style={{ width: 42, height: 42, borderRadius: '12px', background: 'var(--primary-light)', color: 'var(--primary)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                        <ShieldCheck size={20} />
                    </div>
                    <div>
                        <div style={{ fontSize: '12px', color: 'var(--text-muted)', fontWeight: 600 }}>Protection des données</div>
                        <div style={{ fontSize: '15px', fontWeight: 600, color: 'var(--text-main)' }}>
                            {configDraft?.encryptBackups ? 'AES-256-GCM + HMAC' : 'SHA-256 + HMAC'}
                        </div>
                    </div>
                </div>

                <div className="card" style={{ padding: '18px 20px', display: 'flex', alignItems: 'center', gap: '14px' }}>
                    <div style={{ width: 42, height: 42, borderRadius: '12px', background: 'rgba(16, 185, 129, 0.12)', color: 'var(--success)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                        <Database size={20} />
                    </div>
                    <div>
                        <div style={{ fontSize: '12px', color: 'var(--text-muted)', fontWeight: 600 }}>Dernière sauvegarde</div>
                        <div style={{ fontSize: '14px', fontWeight: 600, color: 'var(--text-main)' }}>
                            {latest ? formatDate(latest.createdAt) : 'Aucune encore'}
                        </div>
                    </div>
                </div>

                <div className="card" style={{ padding: '18px 20px', display: 'flex', alignItems: 'center', gap: '14px' }}>
                    <div style={{ width: 42, height: 42, borderRadius: '12px', background: 'var(--primary-light)', color: 'var(--primary)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                        <Clock size={20} />
                    </div>
                    <div>
                        <div style={{ fontSize: '12px', color: 'var(--text-muted)', fontWeight: 600 }}>Prochaine auto</div>
                        <div style={{ fontSize: '14px', fontWeight: 600, color: 'var(--text-main)' }}>
                            {configDraft?.autoEnabled ? formatDate(configDraft.nextAutoRunAt) : 'Désactivée'}
                        </div>
                    </div>
                </div>

                <div className="card" style={{ padding: '18px 20px', display: 'flex', alignItems: 'center', gap: '14px' }}>
                    <div style={{ width: 42, height: 42, borderRadius: '12px', background: 'var(--surface-muted)', color: 'var(--text-main)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                        <History size={20} />
                    </div>
                    <div>
                        <div style={{ fontSize: '12px', color: 'var(--text-muted)', fontWeight: 600 }}>Snapshots coffre-fort</div>
                        <div style={{ fontSize: '15px', fontWeight: 600, color: 'var(--text-main)' }}>
                            {snapshots.length} / {configDraft?.retentionCount ?? 20}
                        </div>
                    </div>
                </div>
            </div>

            {/* Action rapide + Config backup auto */}
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(340px, 1fr))', gap: '18px' }}>
                <div className="card" style={{ padding: '24px', display: 'flex', flexDirection: 'column', gap: '16px' }}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
                        <div style={{ width: 40, height: 40, borderRadius: '11px', background: 'var(--primary-light)', color: 'var(--primary)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                            <Zap size={19} />
                        </div>
                        <div>
                            <h2 style={{ margin: 0, fontSize: '16px', fontWeight: 600, color: 'var(--text-main)' }}>
                                Sauvegarde manuelle immédiate
                            </h2>
                            <p style={{ margin: '2px 0 0', fontSize: '12.5px', color: 'var(--text-muted)' }}>
                                Crée un snapshot chiffré et signé dans le bucket privé.
                            </p>
                        </div>
                    </div>

                    <div>
                        <label className="form-label">Note de snapshot (optionnel)</label>
                        <input
                            type="text"
                            className="form-control"
                            placeholder="Ex: Avant import catalogue recettes v2"
                            value={backupNote}
                            onChange={(e) => setBackupNote(e.target.value)}
                        />
                    </div>

                    <div style={{ display: 'flex', alignItems: 'center', gap: '10px', flexWrap: 'wrap', marginTop: 'auto' }}>
                        <button
                            type="button"
                            className="btn btn-primary"
                            onClick={handleRunNow}
                            disabled={runningBackup}
                        >
                            {runningBackup ? <Loader2 className="spinning" size={16} /> : <Database size={16} />}
                            {runningBackup ? 'Sauvegarde en cours…' : 'Lancer une sauvegarde'}
                        </button>
                        <button
                            type="button"
                            className="btn btn-secondary"
                            onClick={loadStatus}
                            disabled={loading}
                        >
                            <RefreshCw size={15} />
                            Actualiser
                        </button>
                    </div>
                </div>

                {configDraft && (
                    <div className="card" style={{ padding: '24px', display: 'flex', flexDirection: 'column', gap: '16px' }}>
                        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '12px' }}>
                            <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
                                <div style={{ width: 40, height: 40, borderRadius: '11px', background: 'var(--primary-light)', color: 'var(--primary)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                                    <Lock size={19} />
                                </div>
                                <div>
                                    <h2 style={{ margin: 0, fontSize: '16px', fontWeight: 600, color: 'var(--text-main)' }}>
                                        Backup auto & Protection intelligente
                                    </h2>
                                    <p style={{ margin: '2px 0 0', fontSize: '12.5px', color: 'var(--text-muted)' }}>
                                        Fréquence, chiffrement AES-256-GCM et déduplication.
                                    </p>
                                </div>
                            </div>

                            <label style={{ display: 'inline-flex', alignItems: 'center', gap: '8px', cursor: 'pointer', fontSize: '13px', fontWeight: 600, color: configDraft.autoEnabled ? 'var(--primary)' : 'var(--text-muted)' }}>
                                <input
                                    type="checkbox"
                                    checked={configDraft.autoEnabled}
                                    onChange={(e) => setConfigDraft({ ...configDraft, autoEnabled: e.target.checked })}
                                    style={{ accentColor: 'var(--primary)', width: 16, height: 16 }}
                                />
                                Auto actif
                            </label>
                        </div>

                        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '12px' }}>
                            <div>
                                <label className="form-label">Fréquence automatique</label>
                                <AdminSelect
                                    ariaLabel="Fréquence de sauvegarde automatique"
                                    value={configDraft.frequency}
                                    onChange={(val) => setConfigDraft({ ...configDraft, frequency: val as BackupFrequency })}
                                    options={FREQUENCY_OPTIONS}
                                    style={{ width: '100%' }}
                                />
                            </div>
                            <div>
                                <label className="form-label">Rétention maximale</label>
                                <AdminSelect
                                    ariaLabel="Rétention maximale"
                                    value={String(configDraft.retentionCount)}
                                    onChange={(val) => setConfigDraft({ ...configDraft, retentionCount: Number(val) })}
                                    options={RETENTION_OPTIONS}
                                    style={{ width: '100%' }}
                                />
                            </div>
                        </div>

                        <div style={{ display: 'flex', flexDirection: 'column', gap: '10px', padding: '12px 14px', borderRadius: '12px', background: 'var(--surface-muted)', border: '1px solid var(--border)' }}>
                            <label style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '10px', cursor: 'pointer', fontSize: '13px' }}>
                                <span>
                                    <strong>Chiffrement AES-256-GCM authentifié</strong>
                                    <span style={{ display: 'block', fontSize: '11.5px', color: 'var(--text-muted)' }}>
                                        Chiffre les données au repos et signe chaque archive via HMAC-SHA256.
                                    </span>
                                </span>
                                <input
                                    type="checkbox"
                                    checked={configDraft.encryptBackups}
                                    onChange={(e) => setConfigDraft({ ...configDraft, encryptBackups: e.target.checked })}
                                    style={{ accentColor: 'var(--primary)', width: 16, height: 16 }}
                                />
                            </label>

                            <label style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '10px', cursor: 'pointer', fontSize: '13px' }}>
                                <span>
                                    <strong>Déduplication intelligente</strong>
                                    <span style={{ display: 'block', fontSize: '11.5px', color: 'var(--text-muted)' }}>
                                        Ignore une sauvegarde auto si l’empreinte SHA-256 des données n’a pas changé.
                                    </span>
                                </span>
                                <input
                                    type="checkbox"
                                    checked={configDraft.smartSkipUnchanged}
                                    onChange={(e) => setConfigDraft({ ...configDraft, smartSkipUnchanged: e.target.checked })}
                                    style={{ accentColor: 'var(--primary)', width: 16, height: 16 }}
                                />
                            </label>
                        </div>

                        <div style={{ display: 'flex', flexDirection: 'column', gap: '6px', padding: '10px 12px', borderRadius: '10px', background: 'var(--surface-muted)', border: '1px solid var(--border)', fontSize: '12px', color: 'var(--text-muted)' }}>
                            <div style={{ display: 'flex', justifyContent: 'space-between', gap: '8px', flexWrap: 'wrap' }}>
                                <span>Dernier passage cron : <strong style={{ color: 'var(--text-main)' }}>{formatDate(configDraft.lastCheckedAt)}</strong></span>
                                <span>Dernière auto réussie : <strong style={{ color: 'var(--text-main)' }}>{formatDate(configDraft.lastAutoRunAt)}</strong></span>
                            </div>
                            {configDraft.lastAutoStatus && (
                                <div>
                                    Statut :{' '}
                                    <strong style={{
                                        color: configDraft.lastAutoStatus === 'error'
                                            ? 'var(--danger)'
                                            : configDraft.lastAutoStatus === 'ok'
                                                ? 'var(--success)'
                                                : 'var(--text-main)',
                                    }}>
                                        {configDraft.lastAutoStatus === 'ok'
                                            ? 'Succès'
                                            : configDraft.lastAutoStatus === 'skipped_unchanged'
                                                ? 'Ignorée (données inchangées)'
                                                : 'Erreur'}
                                    </strong>
                                    {configDraft.lastError ? ` — ${configDraft.lastError}` : ''}
                                </div>
                            )}
                            {(configDraft.frequency === '6h' || configDraft.frequency === '12h') && (
                                <div style={{ color: 'var(--warning, var(--warning))' }}>
                                    Note : le cron Vercel configuré (<code>0 3 * * *</code>) s’exécute 1×/jour à 03:00 UTC.
                                </div>
                            )}
                        </div>

                        <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
                            <button
                                type="button"
                                className="btn btn-primary"
                                onClick={handleSaveConfig}
                                disabled={savingConfig}
                            >
                                {savingConfig ? <Loader2 className="spinning" size={15} /> : <Save size={15} />}
                                {savingConfig ? 'Enregistrement…' : 'Enregistrer la config'}
                            </button>
                        </div>
                    </div>
                )}
            </div>

            {/* Tables protégées */}
            {configDraft && statusData && (
                <div className="card" style={{ padding: '20px 24px' }}>
                    <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: '12px', marginBottom: '12px', flexWrap: 'wrap' }}>
                        <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
                            <Layers size={18} color="var(--primary)" />
                            <h3 style={{ margin: 0, fontSize: '14.5px', fontWeight: 600, color: 'var(--text-main)' }}>
                                Tables incluses dans la sauvegarde ({configDraft.includedTables.length}/{statusData.availableTables.length})
                            </h3>
                        </div>
                        <span style={{ fontSize: '12px', color: 'var(--text-muted)' }}>
                            Bucket privé : <code>{statusData.protection.privateBucket}</code>
                        </span>
                    </div>

                    <div style={{ display: 'flex', flexWrap: 'wrap', gap: '8px' }}>
                        {statusData.availableTables.map((table) => {
                            const active = configDraft.includedTables.includes(table);
                            return (
                                <button
                                    key={table}
                                    type="button"
                                    onClick={() => toggleTable(table)}
                                    style={{
                                        padding: '7px 12px',
                                        borderRadius: '10px',
                                        fontSize: '12.5px',
                                        fontWeight: 600,
                                        border: `1px solid ${active ? 'var(--primary)' : 'var(--border)'}`,
                                        background: active ? 'var(--primary-light)' : 'var(--surface)',
                                        color: active ? 'var(--primary)' : 'var(--text-muted)',
                                        transition: 'all 0.15s ease',
                                    }}
                                >
                                    {TABLE_LABELS[table] || table}
                                </button>
                            );
                        })}
                    </div>
                </div>
            )}

            {/* Historique des snapshots */}
            <div className="card" style={{ padding: '22px 24px' }}>
                <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '16px', flexWrap: 'wrap', gap: '10px' }}>
                    <div>
                        <h3 style={{ margin: 0, fontSize: '16px', fontWeight: 600, color: 'var(--text-main)' }}>
                            Historique des sauvegardes ({snapshots.length})
                        </h3>
                        <p style={{ margin: '2px 0 0', fontSize: '12.5px', color: 'var(--text-muted)' }}>
                            Chaque restauration crée automatiquement un snapshot de sécurité préalable.
                        </p>
                    </div>
                </div>

                {snapshots.length === 0 ? (
                    <div style={{ padding: '32px 16px', textAlign: 'center', color: 'var(--text-muted)', fontSize: '13.5px' }}>
                        Aucune sauvegarde enregistrée pour l’instant. Lancez votre première sauvegarde ci-dessus.
                    </div>
                ) : (
                    <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
                        {snapshots.map((snap) => {
                            const isBusy = busyId === snap.id;
                            const verified = verifiedMap[snap.id];
                            return (
                                <div
                                    key={snap.id}
                                    style={{
                                        padding: '14px 16px',
                                        borderRadius: '14px',
                                        border: '1px solid var(--border)',
                                        background: 'var(--surface-hover)',
                                        display: 'flex',
                                        alignItems: 'center',
                                        justifyContent: 'space-between',
                                        gap: '14px',
                                        flexWrap: 'wrap',
                                    }}
                                >
                                    <div style={{ display: 'flex', flexDirection: 'column', gap: '4px', minWidth: '240px', flex: '1 1 320px' }}>
                                        <div style={{ display: 'flex', alignItems: 'center', gap: '8px', flexWrap: 'wrap' }}>
                                            <span style={{ fontWeight: 600, fontSize: '13.5px', color: 'var(--text-main)' }}>
                                                {formatDate(snap.createdAt)}
                                            </span>
                                            <span className="badge badge-primary" style={{ fontSize: '12px' }}>
                                                {snap.trigger === 'auto' ? 'Auto' : snap.trigger === 'pre_restore' ? 'Pré-restauration' : 'Manuel'}
                                            </span>
                                            {snap.encrypted && (
                                                <span className="badge badge-success" style={{ fontSize: '12px' }}>
                                                    AES-256
                                                </span>
                                            )}
                                            {snap.pinned && (
                                                <span className="badge" style={{ fontSize: '12px', background: 'var(--surface-muted)', color: 'var(--text-main)' }}>
                                                    Épinglé
                                                </span>
                                            )}
                                            {verified && (
                                                <span className={`badge ${verified.valid ? 'badge-success' : 'badge-danger'}`} style={{ fontSize: '12px' }}>
                                                    {verified.valid ? 'Intégrité OK' : 'Corrompu'}
                                                </span>
                                            )}
                                        </div>

                                        <div style={{ fontSize: '12px', color: 'var(--text-muted)' }}>
                                            {snap.totalRows} lignes · {snap.tablesIncluded.length} tables · {formatBytes(snap.rawSizeBytes)} · SHA-256{' '}
                                            <code className="font-mono">{snap.sha256.slice(0, 12)}…</code>
                                            {snap.note ? ` · ${snap.note}` : ''}
                                        </div>
                                    </div>

                                    <div style={{ display: 'flex', alignItems: 'center', gap: '8px', flexWrap: 'wrap' }}>
                                        <button
                                            type="button"
                                            className="btn btn-secondary"
                                            style={{ padding: '7px 11px', fontSize: '12px' }}
                                            onClick={() => handleVerify(snap)}
                                            disabled={isBusy}
                                            title="Vérifier l'intégrité cryptographique SHA-256 + HMAC"
                                        >
                                            <ShieldCheck size={14} />
                                            Vérifier
                                        </button>

                                        <button
                                            type="button"
                                            className="btn btn-secondary"
                                            style={{ padding: '7px 11px', fontSize: '12px' }}
                                            onClick={() => handleDownload(snap)}
                                            disabled={isBusy}
                                            title="Télécharger l'archive JSON vérifiée"
                                        >
                                            <ArrowDown size={14} />
                                            Exporter
                                        </button>

                                        <button
                                            type="button"
                                            className="btn btn-secondary"
                                            style={{ padding: '7px 11px', fontSize: '12px' }}
                                            onClick={() => handlePin(snap)}
                                            disabled={isBusy}
                                        >
                                            {snap.pinned ? 'Désépingler' : 'Épingler'}
                                        </button>

                                        <button
                                            type="button"
                                            className="btn btn-primary"
                                            style={{ padding: '7px 12px', fontSize: '12px' }}
                                            onClick={() => openRestoreModal(snap)}
                                            disabled={isBusy}
                                        >
                                            <RotateCcw size={14} />
                                            Restaurer
                                        </button>

                                        {!snap.pinned && (
                                            <button
                                                type="button"
                                                className="btn btn-secondary"
                                                style={{ padding: '7px 10px', color: 'var(--danger)' }}
                                                onClick={() => handleDelete(snap)}
                                                disabled={isBusy}
                                                title="Supprimer ce snapshot"
                                            >
                                                <Trash2 size={14} />
                                            </button>
                                        )}
                                    </div>
                                </div>
                            );
                        })}
                    </div>
                )}
            </div>

            {/* Modale de restauration sécurisée */}
            {restoreTarget && (
                <div style={{
                    position: 'fixed',
                    inset: 0,
                    background: 'rgba(15, 23, 42, 0.55)',
                    zIndex: 1200,
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'center',
                    padding: '20px',
                }}>
                    <div className="card" style={{ width: '100%', maxWidth: '540px', padding: '24px', display: 'flex', flexDirection: 'column', gap: '16px' }}>
                        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
                            <h3 style={{ margin: 0, fontSize: '17px', fontWeight: 600, color: 'var(--text-main)' }}>
                                Restauration protégée
                            </h3>
                            <button type="button" onClick={() => setRestoreTarget(null)} style={{ color: 'var(--text-muted)' }}>
                                <X size={18} />
                            </button>
                        </div>

                        <p style={{ margin: 0, fontSize: '13px', color: 'var(--text-secondary)', lineHeight: 1.5 }}>
                            Restauration depuis le snapshot du <strong>{formatDate(restoreTarget.createdAt)}</strong>. Un snapshot de sécurité{' '}
                            <strong>pré-restauration</strong> sera automatiquement créé avant toute écriture.
                        </p>

                        <div>
                            <label className="form-label">Tables à restaurer ({restoreTables.length})</label>
                            <div style={{ display: 'flex', flexWrap: 'wrap', gap: '6px' }}>
                                {restoreTarget.tablesIncluded.map((t) => {
                                    const checked = restoreTables.includes(t);
                                    return (
                                        <button
                                            key={t}
                                            type="button"
                                            onClick={() =>
                                                setRestoreTables((prev) =>
                                                    prev.includes(t) ? prev.filter((x) => x !== t) : [...prev, t]
                                                )
                                            }
                                            style={{
                                                padding: '5px 10px',
                                                borderRadius: '8px',
                                                fontSize: '12px',
                                                fontWeight: 600,
                                                border: `1px solid ${checked ? 'var(--primary)' : 'var(--border)'}`,
                                                background: checked ? 'var(--primary-light)' : 'var(--surface)',
                                                color: checked ? 'var(--primary)' : 'var(--text-muted)',
                                            }}
                                        >
                                            {TABLE_LABELS[t] || t} ({restoreTarget.rowCounts[t] ?? 0})
                                        </button>
                                    );
                                })}
                            </div>
                        </div>

                        <div>
                            <label className="form-label">Tapez <code>RESTAURER</code> pour confirmer</label>
                            <input
                                type="text"
                                className="form-control font-mono"
                                placeholder="RESTAURER"
                                value={restoreConfirm}
                                onChange={(e) => setRestoreConfirm(e.target.value.toUpperCase())}
                            />
                        </div>

                        <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '10px' }}>
                            <button type="button" className="btn btn-secondary" onClick={() => setRestoreTarget(null)} disabled={restoring}>
                                Annuler
                            </button>
                            <button
                                type="button"
                                className="btn btn-primary"
                                onClick={handleRestore}
                                disabled={restoring || restoreConfirm !== 'RESTAURER' || restoreTables.length === 0}
                            >
                                {restoring ? <Loader2 className="spinning" size={15} /> : <RotateCcw size={15} />}
                                {restoring ? 'Restauration…' : 'Confirmer la restauration'}
                            </button>
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
}
