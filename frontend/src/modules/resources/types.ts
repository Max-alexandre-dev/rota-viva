export interface Resource {
  id: string
  name: string
  unit: string
  estimatedUnitWeightKg: number
}

export interface ResourcePayload {
  name: string
  unit: string
  estimatedUnitWeightKg: number
}
