export const AZURE_API_URL = 'https://rotavida-hegwf3b6cshth7hu.chilecentral-01.azurewebsites.net/api/v1'

const defaultBaseUrl = import.meta.env.DEV ? '/api/v1' : AZURE_API_URL

export const apiBaseUrl = (import.meta.env.VITE_API_BASE_URL || defaultBaseUrl).replace(/\/$/, '')
