// Verifica as rotas reais e o HTML renderizado sem depender de navegador/backend.
// A única adaptação é usar histórico em memória no ambiente Node.
import assert from 'node:assert/strict'
import { createServer } from 'vite'
import { createSSRApp } from 'vue'
import { renderToString } from 'vue/server-renderer'
import { createPinia } from 'pinia'

const server = await createServer({
  server: { middlewareMode: true },
  plugins: [{
    name: 'smoke-memory-history',
    enforce: 'pre',
    transform(code, id) {
      if (id.replaceAll('\\', '/').endsWith('/src/router.ts')) {
        return code.replaceAll('createWebHistory', 'createMemoryHistory')
      }
    },
  }],
})
const originalFetch = globalThis.fetch
try {
  const { default: router } = await server.ssrLoadModule('/src/router.ts')
  const { default: App } = await server.ssrLoadModule('/src/App.vue')
  const pinia = createPinia()
  for (const [path, title] of [
    ['/centros', 'Centros de apoio'],
    ['/recursos', 'Recursos'],
    ['/coordenadores', 'Coordenadores'],
  ]) {
    await router.push(path)
    assert.equal(router.currentRoute.value.path, path)
    assert.equal(router.currentRoute.value.meta.title, title)
    const html = await renderToString(createSSRApp(App).use(pinia).use(router))
    assert.match(html, /Consulta e cadastro indisponíveis/)
    assert.match(html, /<fieldset disabled/)
    assert.match(html, /Cadastro indisponível/)
    assert.match(html, /<table/)
    assert.match(html, /Verificar conexão/)
    for (const href of ['/centros', '/recursos', '/coordenadores', '/transferencias', '/']) {
      assert.ok(html.includes(`href="${href}"`), `Link ausente: ${href}`)
    }
    assert.doesNotMatch(html, /[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}/i)
    console.log(`OK: ${path}, título, navegação e estado indisponível`)
  }
  for (const path of ['/', '/transferencias', '/estoques']) {
    await router.push(path)
    assert.equal(router.currentRoute.value.path, path)
    assert.equal(router.currentRoute.value.matched.length, 1)
  }

  const { healthService } = await server.ssrLoadModule('/src/services/health.ts')
  globalThis.fetch = async (url) => {
    assert.equal(url, '/api/health')
    return Response.json({ status: 'ok', service: 'rota-viva-backend' })
  }
  assert.equal((await healthService.check()).status, 'ok')
  globalThis.fetch = async () => { throw new TypeError('offline') }
  await assert.rejects(healthService.check(), /Não foi possível conectar/)
  globalThis.fetch = async () => new Response(null, { status: 503 })
  await assert.rejects(healthService.check(), /HTTP 503/)
  globalThis.fetch = async () => Response.json({ unrelated: true })
  await assert.rejects(healthService.check(), /resposta de conexão inválida/)
  globalThis.fetch = async () => new Response('<html>fallback</html>')
  await assert.rejects(healthService.check(), /resposta de conexão inválida/)
  globalThis.fetch = async () => Response.json({ status: 'down', service: 'rota-viva-backend' })
  await assert.rejects(healthService.check(), /não confirmou/)
  console.log('OK: health check, falha de rede, HTTP, JSON inválido e status indisponível')
} finally {
  globalThis.fetch = originalFetch
  await server.close()
}
