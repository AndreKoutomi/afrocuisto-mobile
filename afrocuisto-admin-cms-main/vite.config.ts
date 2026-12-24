import { defineConfig, loadEnv, type Plugin } from 'vite'
import react from '@vitejs/plugin-react'

function localApiProxyPlugin(): Plugin {
  return {
    name: 'afrocuisto-local-api-proxy',
    configureServer(server) {
      const env = loadEnv('development', process.cwd(), '')
      const supabaseUrl = (env.SUPABASE_URL || env.VITE_SUPABASE_URL || '').trim().replace(/\/$/, '')
      const serviceKey = (env.SUPABASE_SERVICE_ROLE_KEY || '').trim()
      const geminiKey = (env.GEMINI_API_KEY || '').trim()
      const defaultModel = (env.AI_MODEL || 'gemini-3.8-flash').trim()
      const allowedEmails = (env.ADMIN_ALLOWED_EMAILS || 'andre.koutomi98@gmail.com,kokotcuisine@gmail.com')
        .split(',')
        .map((e) => e.trim().toLowerCase())
        .filter(Boolean)

      const verifyAdmin = async (req: import('http').IncomingMessage) => {
        const raw = String(req.headers['x-admin-auth'] || req.headers.authorization || '')
        const token = raw.match(/^Bearer\s+(.+)$/i)?.[1]?.trim()
        if (!token || !supabaseUrl || !serviceKey) return false
        const res = await fetch(`${supabaseUrl}/auth/v1/user`, {
          headers: { apikey: serviceKey, Authorization: `Bearer ${token}` },
        })
        if (!res.ok) return false
        const user = (await res.json()) as { email?: string }
        return Boolean(user?.email && allowedEmails.includes(user.email.trim().toLowerCase()))
      }

      server.middlewares.use(async (req, res, next) => {
        const reqUrl = req.url || ''
        if (!reqUrl.startsWith('/api/')) return next()

        const authorized = await verifyAdmin(req)
        if (!authorized) {
          res.statusCode = 401
          res.setHeader('Content-Type', 'application/json')
          res.end(JSON.stringify({ error: 'Authentification administrateur requise.' }))
          return
        }

        if (reqUrl.startsWith('/api/supabase/')) {
          const targetPathAndQuery = reqUrl.slice('/api/supabase/'.length)
          const upstreamUrl = `${supabaseUrl}/${targetPathAndQuery}`
          const headers = new Headers()
          for (const [k, v] of Object.entries(req.headers)) {
            const lk = k.toLowerCase()
            if (!v || ['host', 'connection', 'content-length', 'authorization', 'apikey', 'x-admin-auth', 'cookie'].includes(lk)) continue
            headers.set(k, Array.isArray(v) ? v.join(',') : v)
          }
          headers.set('apikey', serviceKey)
          headers.set('Authorization', `Bearer ${serviceKey}`)

          const chunks: Buffer[] = []
          for await (const chunk of req) chunks.push(Buffer.from(chunk))
          const bodyBuf = Buffer.concat(chunks)
          const hasBody = req.method !== 'GET' && req.method !== 'HEAD' && bodyBuf.length > 0

          const upstreamRes = await fetch(upstreamUrl, {
            method: req.method,
            headers,
            body: hasBody ? bodyBuf : undefined,
          })

          res.statusCode = upstreamRes.status
          upstreamRes.headers.forEach((val, key) => {
            if (!['connection', 'keep-alive', 'transfer-encoding', 'content-encoding', 'content-length'].includes(key.toLowerCase())) {
              res.setHeader(key, val)
            }
          })
          if (req.method === 'HEAD' || [204, 205, 304].includes(upstreamRes.status)) {
            res.end()
          } else {
            const buf = Buffer.from(await upstreamRes.arrayBuffer())
            res.end(buf)
          }
          return
        }

        if (reqUrl.startsWith('/api/ai-models')) {
          res.statusCode = 200
          res.setHeader('Content-Type', 'application/json')
          res.end(JSON.stringify({ hasServerKey: Boolean(geminiKey), defaultModel }))
          return
        }

        const isAi = reqUrl.split('?')[0] === '/api/ai'
        if (isAi || reqUrl.startsWith('/api/backup')) {
          process.env.SUPABASE_URL = supabaseUrl
          process.env.SUPABASE_SERVICE_ROLE_KEY = serviceKey
          process.env.ADMIN_ALLOWED_EMAILS = allowedEmails.join(',')
          process.env.GEMINI_API_KEY ||= geminiKey
          process.env.AI_MODEL ||= defaultModel
          const mod = await server.ssrLoadModule(isAi ? '/api/ai.ts' : '/api/backup.ts')
          const chunks: Buffer[] = []
          for await (const chunk of req) chunks.push(Buffer.from(chunk))
          const bodyBuf = Buffer.concat(chunks)
          const reqHeaders = new Headers()
          for (const [k, v] of Object.entries(req.headers)) {
            if (v) reqHeaders.set(k, Array.isArray(v) ? v.join(',') : v)
          }
          const webReq = new Request(`http://localhost:5174${reqUrl}`, {
            method: req.method || 'GET',
            headers: reqHeaders,
            body: req.method !== 'GET' && req.method !== 'HEAD' && bodyBuf.length > 0 ? bodyBuf : undefined,
          })
          const handler = req.method === 'POST' ? mod.POST : mod.GET
          const webRes: Response = await handler(webReq)
          res.statusCode = webRes.status
          webRes.headers.forEach((val, key) => res.setHeader(key, val))
          res.end(Buffer.from(await webRes.arrayBuffer()))
          return
        }

        next()
      })
    },
  }
}

// https://vite.dev/config/
export default defineConfig({
  plugins: [react(), localApiProxyPlugin()],
  publicDir: 'public',
  server: {
    port: 5174,
    strictPort: true,
    open: true
  }
})
