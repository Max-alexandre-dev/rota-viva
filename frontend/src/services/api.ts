// O proxy do Vite encaminha /api ao backend durante o desenvolvimento.
export const apiBaseUrl = (import.meta.env.VITE_API_BASE_URL || '/api').replace(/\/$/, '')
