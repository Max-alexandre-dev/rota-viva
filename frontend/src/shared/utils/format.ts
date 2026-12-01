export const formatDateTime = (iso?: string | null) => (iso ? new Date(iso).toLocaleString('pt-BR') : '—')

export const formatNumber = (value: number) => value.toLocaleString('pt-BR')
