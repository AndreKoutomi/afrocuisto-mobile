import { requireAdmin } from './_auth.js';
import { refusalFor } from './_proxy-rules.js';

const ALLOWED_PATH_PREFIXES = ['rest/v1/', 'storage/v1/', 'auth/v1/admin/users'];

const BLOCKED_REQUEST_HEADERS = new Set([
  'host',
  'connection',
  'content-length',
  'transfer-encoding',
  'accept-encoding',
  // Supabase refuse une clé secrète qui semble venir d’un navigateur.
  'user-agent',
  'authorization',
  'apikey',
  'x-admin-auth',
  'x-forwarded-for',
  'x-forwarded-host',
  'x-forwarded-proto',
  'x-vercel-id',
  'x-vercel-forwarded-for',
  'x-vercel-deployment-url',
  'x-vercel-ip-country',
  'x-vercel-ip-city',
  'x-vercel-ip-latitude',
  'x-vercel-ip-longitude',
  'x-vercel-ip-timezone',
  'x-real-ip',
  'cookie',
]);

const BLOCKED_RESPONSE_HEADERS = new Set([
  'connection',
  'keep-alive',
  'transfer-encoding',
  'content-encoding',
  'content-length',
]);

async function handleProxy(request: Request): Promise<Response> {
  const auth = await requireAdmin(request, { minRole: 'editor' });
  if (!auth.ok) return auth.response;

  const incomingUrl = new URL(request.url);
  let targetPath = incomingUrl.searchParams.get('__proxy_path') || '';
  if (!targetPath && incomingUrl.pathname.startsWith('/api/supabase/')) {
    targetPath = incomingUrl.pathname.slice('/api/supabase/'.length);
  }
  targetPath = targetPath.replace(/^\/+/, '');

  const isSafePath =
    targetPath.length > 0 &&
    !targetPath.includes('..') &&
    !targetPath.includes('\\') &&
    !targetPath.includes('%') &&
    !targetPath.includes('//') &&
    ALLOWED_PATH_PREFIXES.some((prefix) => targetPath.startsWith(prefix));

  if (!isSafePath) {
    return Response.json(
      { error: 'Chemin Supabase non autorisé.' },
      { status: 400 }
    );
  }

  const forwardedParams = new URLSearchParams(incomingUrl.searchParams);
  forwardedParams.delete('__proxy_path');
  const queryString = forwardedParams.toString();
  const upstreamUrl = `${auth.supabaseUrl}/${targetPath}${queryString ? `?${queryString}` : ''}`;

  const headers = new Headers();
  request.headers.forEach((value, key) => {
    if (!BLOCKED_REQUEST_HEADERS.has(key.toLowerCase())) {
      headers.set(key, value);
    }
  });
  headers.set('apikey', auth.serviceRoleKey);
  headers.set('Authorization', `Bearer ${auth.serviceRoleKey}`);

  const hasBody = request.method !== 'GET' && request.method !== 'HEAD';
  const body = hasBody ? await request.arrayBuffer() : undefined;

  const refusal = await refusalFor(auth, auth.admin.role, request.method, targetPath, forwardedParams, body);
  if (refusal) return Response.json({ error: refusal, message: refusal }, { status: 403 });

  try {
    const upstreamRes = await fetch(upstreamUrl, {
      method: request.method,
      headers,
      body: hasBody && body && body.byteLength > 0 ? body : undefined,
    });

    const responseHeaders = new Headers();
    upstreamRes.headers.forEach((value, key) => {
      if (!BLOCKED_RESPONSE_HEADERS.has(key.toLowerCase())) {
        responseHeaders.set(key, value);
      }
    });
    responseHeaders.set('Cache-Control', 'no-store');

    const nullBodyStatuses = new Set([204, 205, 304]);
    const responseBody =
      request.method === 'HEAD' || nullBodyStatuses.has(upstreamRes.status)
        ? null
        : await upstreamRes.arrayBuffer();
    return new Response(responseBody, {
      status: upstreamRes.status,
      statusText: upstreamRes.statusText,
      headers: responseHeaders,
    });
  } catch (err) {
    console.error('[api/supabase] Upstream proxy error:', err);
    return Response.json(
      { error: 'Erreur de communication avec Supabase.' },
      { status: 502 }
    );
  }
}

export async function GET(request: Request): Promise<Response> {
  return handleProxy(request);
}

export async function POST(request: Request): Promise<Response> {
  return handleProxy(request);
}

export async function PUT(request: Request): Promise<Response> {
  return handleProxy(request);
}

export async function PATCH(request: Request): Promise<Response> {
  return handleProxy(request);
}

export async function DELETE(request: Request): Promise<Response> {
  return handleProxy(request);
}

export async function HEAD(request: Request): Promise<Response> {
  return handleProxy(request);
}
