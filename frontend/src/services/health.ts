import { apiBaseUrl } from './api'

// HealthController.health(): Map<String, String> com estas duas chaves.
export interface HealthResponse {
  status: string
  service: string
}

export const healthService = {
  async check(): Promise<HealthResponse> {
    let response: Response
    try {
      response = await fetch(`${apiBaseUrl}/health`, { signal: AbortSignal.timeout(10000) })
    } catch {
      throw new Error('Não foi possível conectar à API. Verifique se o backend está em execução e tente novamente.')
    }
    if (!response.ok) throw new Error(`Não foi possível verificar a conexão (HTTP ${response.status}).`)
    const body: unknown = await response.json().catch(() => null)
    if (!body || typeof body !== 'object' || !('status' in body) || !('service' in body)
      || typeof body.status !== 'string' || typeof body.service !== 'string') {
      throw new Error('A API retornou uma resposta de conexão inválida.')
    }
    if (body.status !== 'ok') throw new Error('O backend não confirmou que está disponível. Tente novamente mais tarde.')
    return { status: body.status, service: body.service }
  },
}
