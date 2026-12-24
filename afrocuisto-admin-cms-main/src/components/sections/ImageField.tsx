import { useState } from 'react';
import { supabase, supabaseAdmin } from '../../lib/supabase';
import { ImagePlus, Trash2 } from '../SolarIcons';

/** Image d’une section : envoi d’un fichier ou adresse web. */
export function ImageField({ label, hint, value, prefix, onChange }: {
    label: string; hint?: string; value: string; prefix: string; onChange: (url: string) => void;
}) {
    const [uploading, setUploading] = useState(false);
    const [error, setError] = useState('');

    const upload = async (e: React.ChangeEvent<HTMLInputElement>) => {
        const input = e.target;
        const file = input.files?.[0];
        if (!file) return;
        setUploading(true);
        setError('');
        try {
            const ext = (file.name.split('.').pop() || 'jpg').toLowerCase();
            const path = `${prefix}_${Date.now()}_${Math.random().toString(36).slice(2, 8)}.${ext}`;
            const { error: failed } = await supabaseAdmin.storage
                .from('recipe-images').upload(path, file, { contentType: file.type || 'image/jpeg' });
            if (failed) throw failed;
            onChange(supabase.storage.from('recipe-images').getPublicUrl(path).data.publicUrl);
        } catch (err) {
            setError('Envoi impossible : ' + (err as Error).message);
        } finally {
            setUploading(false);
            input.value = '';
        }
    };

    return (
        <div className="ce-field is-wide">
            <span className="ce-label">{label}</span>
            <div className="sm-image">
                {value ? <img src={value} alt="" /> : <span className="sm-image-empty"><ImagePlus size={20} /></span>}
                <div className="sm-image-controls">
                    <input className="form-control" value={value} placeholder="https://…" aria-label={`${label} : adresse web`} onChange={e => onChange(e.target.value)} />
                    <div className="sm-image-actions">
                        <label className={`btn btn-secondary ${uploading ? 'is-busy' : ''}`}>
                            <input type="file" accept="image/*" className="sr-only" disabled={uploading} onChange={upload} />
                            <ImagePlus size={15} /> {uploading ? 'Envoi…' : 'Envoyer une image'}
                        </label>
                        {value && (
                            <button type="button" className="row-action is-danger" onClick={() => onChange('')} aria-label="Retirer l’image" title="Retirer l’image">
                                <Trash2 size={15} />
                            </button>
                        )}
                    </div>
                </div>
            </div>
            {error ? <span className="sm-error" role="alert">{error}</span> : hint && <span className="ce-hint">{hint}</span>}
        </div>
    );
}
