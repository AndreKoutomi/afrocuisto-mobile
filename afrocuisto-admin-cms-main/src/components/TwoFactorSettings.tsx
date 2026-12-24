import { useCallback, useEffect, useState } from 'react';
import { Plus, Smartphone, Trash2 } from './SolarIcons';
import { EnrollDevice, FormError } from './TwoFactor';
import { confirmAction, notify } from '../lib/dialogs';
import { listDevices, mfaErrorMessage, removeDevice, type MfaDevice } from '../lib/mfa';

export function TwoFactorSettings() {
    const [devices, setDevices] = useState<MfaDevice[]>([]);
    const [adding, setAdding] = useState(false);
    const [error, setError] = useState<string | null>(null);

    const refresh = useCallback(() => listDevices()
        .then(list => {
            setDevices(list);
            setError(null);
        })
        .catch(err => setError(mfaErrorMessage(err))), []);

    useEffect(() => { void refresh(); }, [refresh]);

    const remove = async (device: MfaDevice) => {
        const accepted = await confirmAction({
            title: `Retirer « ${device.name} » ?`,
            message: 'Les codes de cet appareil ne permettront plus de se connecter.',
            confirmLabel: 'Retirer',
            danger: true,
        });
        if (!accepted) return;
        try {
            await removeDevice(device.id);
            notify('Appareil retiré.');
            await refresh();
        } catch (err) {
            notify(mfaErrorMessage(err), 'error');
        }
    };

    return (
        <section className="card two-factor-card">
            <h2>Double authentification</h2>
            <p>Un code Google Authenticator est demandé à chaque connexion. Ajoutez un second appareil pour ne pas être bloqué si vous perdez le premier.</p>

            {error && <FormError message={error} />}

            <ul className="two-factor-devices">
                {devices.map(device => (
                    <li key={device.id}>
                        <Smartphone size={20} />
                        <div>
                            {device.name}
                            <small>Ajouté le {new Date(device.createdAt).toLocaleDateString('fr-FR')}</small>
                        </div>
                        {/* Le dernier appareil reste : la connexion exige toujours un code. */}
                        {devices.length > 1 && (
                            <button type="button" className="row-action" onClick={() => remove(device)} aria-label={`Retirer ${device.name}`}>
                                <Trash2 size={16} />
                            </button>
                        )}
                    </li>
                ))}
            </ul>

            {adding && (
                <div className="two-factor-add">
                    <EnrollDevice
                        defaultName="Appareil de secours"
                        onDone={() => {
                            setAdding(false);
                            notify('Appareil ajouté.');
                            void refresh();
                        }}
                    />
                </div>
            )}
            <button type="button" className="btn btn-secondary" style={{ marginTop: adding ? 16 : 0 }} onClick={() => setAdding(open => !open)}>
                {adding ? 'Annuler' : <><Plus size={15} /> Ajouter un appareil</>}
            </button>
        </section>
    );
}
