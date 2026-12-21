import React, { useState } from 'react';
import { supabase } from '../lib/supabase';
import { Mail, Lock, LogIn, Loader2, AlertCircle, ShieldCheck, Eye, EyeOff, BookText, LayoutGrid } from '../components/SolarIcons';
import { useNavigate } from 'react-router-dom';
import logoMarkWhite from '../assets/logo_mark_white.svg';
import loginBg from '../assets/login_bg.jpg';

export function Login() {
    const [email, setEmail] = useState('');
    const [password, setPassword] = useState('');
    const [showPassword, setShowPassword] = useState(false);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const navigate = useNavigate();

    const handleLogin = async (e: React.FormEvent) => {
        e.preventDefault();
        setLoading(true);
        setError(null);

        try {
            const { error: authError } = await supabase.auth.signInWithPassword({
                email: email.trim().toLowerCase(),
                password,
            });

            if (authError) throw authError;

            const { data: { user } } = await supabase.auth.getUser();
            const authorizedEmails = ['andre.koutomi98@gmail.com', 'afrocuisto@gmail.com'];
            const normalizedEmail = (user?.email || '').trim().toLowerCase();

            if (!user || !authorizedEmails.includes(normalizedEmail)) {
                await supabase.auth.signOut();
                throw new Error('Accès refusé : seul l’administrateur autorisé peut se connecter.');
            }

            navigate('/dashboard');
        } catch (err: any) {
            console.error('Login error:', err);
            setError(err?.message || 'Une erreur est survenue lors de la connexion.');
        } finally {
            setLoading(false);
        }
    };

    return (
        <div style={{
            minHeight: '100vh',
            display: 'grid',
            gridTemplateColumns: 'repeat(auto-fit, minmax(340px, 1fr))',
            background: 'var(--bg-color)',
        }}>
            {/* Panneau gauche éditorial */}
            <div style={{
                backgroundColor: '#121110',
                color: '#f5f3ef',
                padding: '48px',
                display: 'flex',
                flexDirection: 'column',
                justifyContent: 'space-between',
                position: 'relative',
                overflow: 'hidden',
            }}>
                {/* Image de fond plein cadre */}
                <img
                    src={loginBg}
                    alt=""
                    aria-hidden="true"
                    style={{
                        position: 'absolute',
                        inset: 0,
                        width: '100%',
                        height: '100%',
                        objectFit: 'cover',
                        objectPosition: 'center 38%',
                        filter: 'brightness(0.86) contrast(1.05) saturate(1.08)',
                        pointerEvents: 'none',
                    }}
                />
                {/* Filtre dégradé intelligent (lisibilité + teinte bordeaux AfroCuisto) */}
                <div
                    aria-hidden="true"
                    style={{
                        position: 'absolute',
                        inset: 0,
                        background:
                            'radial-gradient(circle at 18% 24%, rgba(107, 1, 3, 0.42), transparent 58%), ' +
                            'linear-gradient(180deg, rgba(18, 12, 11, 0.76) 0%, rgba(20, 13, 12, 0.56) 35%, rgba(18, 12, 11, 0.78) 72%, rgba(14, 10, 9, 0.92) 100%)',
                        pointerEvents: 'none',
                    }}
                />

                <div style={{ position: 'relative', zIndex: 1, display: 'flex', alignItems: 'center', gap: '12px' }}>
                    <img
                        src={logoMarkWhite}
                        alt="AfroCuisto"
                        style={{
                            width: 46,
                            height: 42,
                            objectFit: 'contain',
                            filter: 'drop-shadow(0 2px 10px rgba(0,0,0,0.45))',
                            flexShrink: 0,
                        }}
                    />
                    <div>
                        <div style={{ fontSize: '19px', fontWeight: 800, letterSpacing: '-0.02em', color: '#f5f3ef', lineHeight: 1.15, textShadow: '0 1px 10px rgba(0,0,0,0.45)' }}>
                            Afro<span style={{ color: '#ff8a8d' }}>Cuisto</span>
                        </div>
                        <div style={{ fontSize: '11px', fontWeight: 700, letterSpacing: '0.08em', color: '#d6cfc6', textTransform: 'uppercase', marginTop: '2px', textShadow: '0 1px 8px rgba(0,0,0,0.45)' }}>
                            Studio CMS
                        </div>
                    </div>
                </div>

                <div style={{ position: 'relative', zIndex: 1, maxWidth: '460px', margin: '48px 0' }}>
                    <h2 style={{ fontSize: '34px', fontWeight: 800, lineHeight: 1.15, letterSpacing: '-0.03em', color: '#ffffff', marginBottom: '16px', textShadow: '0 2px 16px rgba(0,0,0,0.5)' }}>
                        Pilotez tout le contenu d’AfroCuisto en temps réel.
                    </h2>
                    <p style={{ fontSize: '15px', lineHeight: 1.6, color: '#e5dfd7', marginBottom: '32px', textShadow: '0 1px 10px rgba(0,0,0,0.55)' }}>
                        Publiez des recettes authentiques, organisez les sections de l’écran d’accueil, modérez la communauté et déployez vos mises à jour OTA.
                    </p>

                    <div style={{ display: 'flex', flexDirection: 'column', gap: '14px' }}>
                        {[
                            { icon: BookText, text: 'Catalogue recettes & assistant IA culinaire' },
                            { icon: LayoutGrid, text: 'Sections dynamiques de l’application Android' },
                        ].map((item) => {
                            const Icon = item.icon;
                            return (
                                <div key={item.text} style={{ display: 'flex', alignItems: 'center', gap: '12px', fontSize: '13.5px', fontWeight: 600, color: '#f5f2ed', textShadow: '0 1px 8px rgba(0,0,0,0.5)' }}>
                                    <div style={{
                                        width: 34,
                                        height: 34,
                                        borderRadius: '10px',
                                        background: 'rgba(18, 12, 11, 0.52)',
                                        backdropFilter: 'blur(8px)',
                                        WebkitBackdropFilter: 'blur(8px)',
                                        border: '1px solid rgba(255, 155, 158, 0.32)',
                                        display: 'flex',
                                        alignItems: 'center',
                                        justifyContent: 'center',
                                        color: '#ff9b9e',
                                        flexShrink: 0,
                                    }}>
                                        <Icon size={17} />
                                    </div>
                                    <span>{item.text}</span>
                                </div>
                            );
                        })}
                    </div>
                </div>

                <div style={{ position: 'relative', zIndex: 1, fontSize: '12px', color: '#cbc4ba', fontWeight: 600, textShadow: '0 1px 8px rgba(0,0,0,0.5)' }}>
                    AfroCuisto Studio — Back-Office Supabase
                </div>
            </div>

            {/* Panneau droit formulaire */}
            <div style={{
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                padding: '32px 24px',
            }}>
                <div className="card" style={{ width: '100%', maxWidth: '420px', padding: '40px 36px' }}>
                    <div style={{ marginBottom: '28px' }}>
                        <h1 style={{ fontSize: '24px', fontWeight: 800, color: 'var(--text-main)', letterSpacing: '-0.02em', marginBottom: '6px' }}>
                            Connexion Studio
                        </h1>
                        <p style={{ fontSize: '13.5px', color: 'var(--text-muted)', fontWeight: 500 }}>
                            Entrez vos identifiants administrateur pour continuer.
                        </p>
                    </div>

                    {error && (
                        <div style={{
                            background: 'rgba(239, 68, 68, 0.08)',
                            border: '1px solid rgba(239, 68, 68, 0.25)',
                            borderRadius: '12px',
                            padding: '12px 14px',
                            marginBottom: '20px',
                            display: 'flex',
                            gap: '10px',
                            alignItems: 'center',
                        }}>
                            <AlertCircle color="var(--danger)" size={18} style={{ flexShrink: 0 }} />
                            <p style={{ fontSize: '13px', color: 'var(--danger)', margin: 0, fontWeight: 600 }}>
                                {error}
                            </p>
                        </div>
                    )}

                    <form onSubmit={handleLogin} style={{ display: 'flex', flexDirection: 'column', gap: '18px' }}>
                        <div>
                            <label className="form-label">Adresse email</label>
                            <div style={{ position: 'relative' }}>
                                <Mail size={16} color="var(--text-muted)" style={{ position: 'absolute', left: '14px', top: '50%', transform: 'translateY(-50%)', pointerEvents: 'none' }} />
                                <input
                                    type="email"
                                    className="form-control"
                                    placeholder="admin@afrocuisto.com"
                                    required
                                    value={email}
                                    onChange={(e) => setEmail(e.target.value)}
                                    style={{ paddingLeft: '40px', height: '46px' }}
                                />
                            </div>
                        </div>

                        <div>
                            <label className="form-label">Mot de passe</label>
                            <div style={{ position: 'relative' }}>
                                <Lock size={16} color="var(--text-muted)" style={{ position: 'absolute', left: '14px', top: '50%', transform: 'translateY(-50%)', pointerEvents: 'none' }} />
                                <input
                                    type={showPassword ? 'text' : 'password'}
                                    className="form-control"
                                    placeholder="••••••••"
                                    required
                                    value={password}
                                    onChange={(e) => setPassword(e.target.value)}
                                    style={{ paddingLeft: '40px', paddingRight: '42px', height: '46px' }}
                                />
                                <button
                                    type="button"
                                    onClick={() => setShowPassword(s => !s)}
                                    style={{
                                        position: 'absolute',
                                        right: '8px',
                                        top: '50%',
                                        transform: 'translateY(-50%)',
                                        color: 'var(--text-muted)',
                                        display: 'flex',
                                        alignItems: 'center',
                                        justifyContent: 'center',
                                        width: '32px',
                                        height: '32px',
                                        padding: 0,
                                        borderRadius: '8px',
                                    }}
                                    aria-label={showPassword ? 'Masquer' : 'Afficher'}
                                >
                                    {showPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                                </button>
                            </div>
                        </div>

                        <button
                            type="submit"
                            disabled={loading}
                            className="btn btn-primary"
                            style={{ width: '100%', height: '46px', fontSize: '14px', marginTop: '6px' }}
                        >
                            {loading ? <Loader2 className="spinning" size={18} /> : <><LogIn size={17} /> Se connecter</>}
                        </button>
                    </form>

                    <div style={{
                        marginTop: '28px',
                        paddingTop: '18px',
                        borderTop: '1px solid var(--border)',
                        display: 'flex',
                        alignItems: 'center',
                        justifyContent: 'center',
                        gap: '8px',
                    }}>
                        <ShieldCheck size={15} color="var(--success)" />
                        <span style={{ fontSize: '12px', color: 'var(--text-muted)', fontWeight: 600 }}>
                            Accès protégé par Supabase Auth
                        </span>
                    </div>
                </div>
            </div>
        </div>
    );
}
