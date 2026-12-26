import { defineConfig, loadEnv, type Plugin } from 'vite'
import react from '@vitejs/plugin-react'

const API_ROUTES = ['admins', 'ai', 'ai-models', 'backup', 'site-stats', 'supabase', 'waitlist']

/** Fait tourner en local les mêmes fonctions qu’en production (dossier api/), contrôle d’accès compris. */
function localApiProxyPlugin(): Plugin {
  return {
    name: 'afrocuisto-local-api-proxy',
    configureServer(server) {
      // Vite redémarre dans le même processus quand .env change : sans cela, les anciennes valeurs resteraient prioritaires.
      for (const name of ['SUPABASE_URL', 'SUPABASE_SERVICE_ROLE_KEY', 'GEMINI_API_KEY', 'AI_MODEL', 'RESEND_API_KEY']) delete process.env[name]
      const env = loadEnv('development', process.cwd(), '')
      process.env.SUPABASE_URL = env.SUPABASE_URL || env.VITE_SUPABASE_URL || ''
      process.env.SUPABASE_SERVICE_ROLE_KEY = env.SUPABASE_SERVICE_ROLE_KEY || ''
      process.env.GEMINI_API_KEY = env.GEMINI_API_KEY || ''
      process.env.AI_MODEL = env.AI_MODEL || 'gemini-3.8-flash'
      process.env.RESEND_API_KEY = env.RESEND_API_KEY || ''

      server.middlewares.use(async (req, res, next) => {
        const reqUrl = req.url || ''
        const route = reqUrl.match(/^\/api\/([a-z-]+)/)?.[1]
        if (!route || !API_ROUTES.includes(route)) return next()

        const mod = await server.ssrLoadModule(`/api/${route}.ts`)
        const chunks: Buffer[] = []
        for await (const chunk of req) chunks.push(Buffer.from(chunk))
        const body = Buffer.concat(chunks)
        const method = req.method || 'GET'
        const headers = new Headers()
        for (const [k, v] of Object.entries(req.headers)) {
          if (v) headers.set(k, Array.isArray(v) ? v.join(',') : v)
        }
        const webRes: Response = await (mod[method] ?? mod.GET)(new Request(`http://localhost:5174${reqUrl}`, {
          method,
          headers,
          body: method !== 'GET' && method !== 'HEAD' && body.length > 0 ? body : undefined,
        }))
        res.statusCode = webRes.status
        webRes.headers.forEach((val, key) => res.setHeader(key, val))
        res.end(Buffer.from(await webRes.arrayBuffer()))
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
