export type LocationStatus = "IN_DEPOT" | "RENTED" | "IN_WORKSHOP"
export type TechnicalStatus = "OPTIMAL" | "IN_REPAIR" | "UNDER_TECHNICAL_REVIEW"
export type PublicEquipment = {
  id: string
  code: string
  name: string
  category: string
  dailyPrice: number
  locationZoneName: string
  locationStatus: LocationStatus
  technicalStatus: TechnicalStatus
  available: boolean
  availabilityReasons: string[]
  startDate: string | null
  endDate: string | null
}
export type CombinedState = "AVAILABLE" | "RENTED" | "NEEDS_ATTENTION"
export type InventoryItem = {
  itemType: "EQUIPMENT" | "KIT"
  id: string
  code: string
  name: string
  category: string
  dailyPrice: number
  locationZoneId: string | null
  locationZoneName: string | null
  locationStatus: LocationStatus | null
  locationStatusLabel: string | null
  technicalStatus: TechnicalStatus | null
  technicalStatusLabel: string | null
  available: boolean
  editable: boolean
  combinedState?: CombinedState
  unavailableReason?: string | null
}
export type LocationZone = { id: string; name: string; active: boolean }

export type PageInfo = {
  number: number
  size: number
  totalElements: number
  totalPages: number
}

export type InventoryPage = {
  items: InventoryItem[]
  page: PageInfo
}

export type KitComponent = {
  equipmentId: string
  equipmentCode: string
  name: string
}

export type KitItem = {
  id: string
  kitCode: string
  name: string
  dailyPrice: number
  components: KitComponent[]
  available: boolean
  editable: boolean
  version: number
}
