import { createClient } from '@supabase/supabase-js';

const supabaseUrl = import.meta.env.VITE_SUPABASE_URL;
const supabaseAnonKey = import.meta.env.VITE_SUPABASE_ANON_KEY;

if (!supabaseUrl || !supabaseAnonKey) {
    throw new Error('Supabase variables are missing.');
}

// Standard client for Auth and public URLs (respects RLS)
export const supabase = createClient(supabaseUrl, supabaseAnonKey);

const adminProxyBaseUrl =
    typeof window !== 'undefined'
        ? `${window.location.origin}/api/supabase`
        : 'http://localhost:5174/api/supabase';

const adminProxyFetch: typeof fetch = async (input, init) => {
    const { data: { session } } = await supabase.auth.getSession();
    const headers = new Headers(init?.headers);

    if (session?.access_token) {
        headers.set('x-admin-auth', `Bearer ${session.access_token}`);
    }

    return fetch(input, {
        ...init,
        headers,
    });
};

// Admin client routed through the authenticated server-side Vercel Function (/api/supabase).
// The service role key never leaves the server.
export const supabaseAdmin = createClient(
    adminProxyBaseUrl,
    'server-side-proxy-key',
    {
        auth: {
            persistSession: false,
            autoRefreshToken: false,
        },
        global: {
            fetch: adminProxyFetch,
        },
    }
);
