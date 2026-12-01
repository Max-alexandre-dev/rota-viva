// Smoke checks das telas e rotas integradas, usando renderização Vue no Node.
import assert from 'node:assert/strict'
import { createServer } from 'vite'
import { createSSRApp } from 'vue'
import { renderToString } from 'vue/server-renderer'
import { createPinia } from 'pinia'

const server = await createServer({
  server: { middlewareMode: true },
  plugins: [{ name: 'smoke-memory-history', enforce: 'pre', transform(code, id) {
    if (id.replaceAll('\\', '/').endsWith('/src/router.ts')) return code.replaceAll('createWebHistory', 'createMemoryHistory')
  } }],
})
try {
  const { default: router } = await server.ssrLoadModule('/src/router.ts')
  const { default: App } = await server.ssrLoadModule('/src/App.vue')
  for (const [path, heading] of [['/centros', 'Centros de apoio'], ['/recursos', 'Recursos'], ['/coordenadores', 'Coordenadores'], ['/estoques', 'Estoques'], ['/necessidades', 'Necessidades dos centros'], ['/transferencias', 'Transferências']]) {
    await router.push(path)
    const html = await renderToString(createSSRApp(App).use(createPinia()).use(router))
    assert.ok(html.includes(heading), `Título ausente em ${path}`)
    assert.ok(html.includes('Entrar na API'), 'A autenticação deve estar acessível')
    assert.doesNotMatch(html, /10000000-0000-4000-8000-00000000000[1-3]|20000000-0000-4000-8000-000000000001/i)
  }
  for (const hidden of ['/voluntarios', '/missoes']) {
    await router.push(hidden)
    assert.equal(router.currentRoute.value.path, '/')
  }
  console.log('OK: telas do MVP, autenticação e rotas de Voluntários/Missões fora do MVP')
} finally {
  await server.close()
}
