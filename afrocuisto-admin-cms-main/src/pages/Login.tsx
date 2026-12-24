import React, { useState } from 'react';
import { supabase } from '../lib/supabase';
import { Loader2, AlertCircle, Eye, EyeOff } from '../components/SolarIcons';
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
            const authorizedEmails = ['andre.koutomi98@gmail.com', 'kokotcuisine@gmail.com'];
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
        <div className="login">
            <aside className="login-visual">
                <img src={loginBg} alt="" aria-hidden="true" className="login-visual-img" />
                <div className="login-visual-scrim" aria-hidden="true" />
                <div className="login-brand">
                    <img src={logoMarkWhite} alt="" width={30} height={28} />
                    <span>Kokot <span className="login-brand-sub">Studio</span></span>
                </div>
                <div className="login-statement">
                    <h2>La cuisine de Kokot, en coulisses.</h2>
                    <p>Recettes, écran d’accueil, communauté et mises à jour de l’app, au même endroit.</p>
                </div>
            </aside>

            <main className="login-panel">
                <div className="login-form-wrap">
                    <h1>Connexion</h1>
                    <p className="login-sub">Réservée aux administrateurs de Kokot.</p>

                    {error && (
                        <div className="login-error" role="alert">
                            <AlertCircle size={17} />
                            <span>{error}</span>
                        </div>
                    )}

                    <form onSubmit={handleLogin} className="login-form">
                        <label className="login-field">
                            <span className="form-label">Adresse e-mail</span>
                            <input
                                type="email"
                                className="form-control"
                                autoComplete="username"
                                required
                                value={email}
                                onChange={(e) => setEmail(e.target.value)}
                            />
                        </label>

                        <label className="login-field">
                            <span className="form-label">Mot de passe</span>
                            <span className="login-password">
                                <input
                                    type={showPassword ? 'text' : 'password'}
                                    className="form-control"
                                    autoComplete="current-password"
                                    required
                                    value={password}
                                    onChange={(e) => setPassword(e.target.value)}
                                />
                                <button
                                    type="button"
                                    className="row-action"
                                    onClick={() => setShowPassword(s => !s)}
                                    aria-label={showPassword ? 'Masquer le mot de passe' : 'Afficher le mot de passe'}
                                >
                                    {showPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                                </button>
                            </span>
                        </label>

                        <button type="submit" disabled={loading} className="btn btn-primary login-submit">
                            {loading ? <Loader2 className="spinning" size={18} /> : 'Se connecter'}
                        </button>
                    </form>

                    <p className="login-foot">Session protégée par Supabase.</p>
                </div>
            </main>
        </div>
    );
}
