export interface Coordinator {
  id: number
  name: string
  email: string
  createdAt: string
}

export interface CoordinatorPayload {
  name: string
  email: string
}
