export class ApiError extends Error {
  constructor(message: string, readonly status: number) {
    super(message)
    this.name = 'ApiError'
  }
}

export const NO_RESPONSE_MESSAGE = 'Não foi possível conectar à API.'

export function errorMessage(error: unknown): string {
  return error instanceof Error && error.message ? error.message : NO_RESPONSE_MESSAGE
}
