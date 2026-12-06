import { apiRequest } from "@/lib/api"
import type { LocationStatus, LocationZone, TechnicalStatus } from "@/lib/inventory-types"

export type AssignedReturn = {
  returnId: string
  equipmentId: string
  equipmentCode: string
  equipmentName: string
  rentalEndDate: string
  suggestedZoneId: string
  suggestedZoneName: string
}

export type ReturnCalendarEvent = {
  eventId: string
  eventType: "RETURN_DUE" | "RETURN_RECEIVED" | "RETURN_NOT_RECEIVED"
  date: string
  rentalId: string
  received: boolean | null
  locationStatus: LocationStatus | null
  technicalStatus: TechnicalStatus | null
  locationZoneName: string | null
  observations: string | null
}

export type CheckInPayload = {
  received: boolean
  functioning?: boolean
  accessoriesComplete?: boolean
  newPhysicalDamage?: boolean
  destinationStatus?: Exclude<LocationStatus, "RENTED">
  technicalStatus?: TechnicalStatus
  locationZoneId?: string
  observations?: string
}

export type CheckInResult = {
  returnId: string
  equipmentId: string
  equipmentCode: string
  equipmentName: string
  received: boolean
  locationStatus: string
  locationStatusLabel: string
  technicalStatus: string
  technicalStatusLabel: string
  observations: string | null
  completedAt: string
  rentalLateFeeAmount: number
  lateFeeFinalized: boolean
}

export const returnsApi = {
  assigned: () => apiRequest<AssignedReturn[]>("/api/v1/returns/assigned"),
  calendar: (equipmentId: string) =>
    apiRequest<ReturnCalendarEvent[]>(`/api/v1/returns/equipment/${equipmentId}/calendar`),
  locations: () => apiRequest<LocationZone[]>("/api/v1/locations"),
  checkIn: (returnId: string, payload: CheckInPayload) =>
    apiRequest<CheckInResult>(`/api/v1/returns/${returnId}/check-in`, {
      method: "POST",
      body: JSON.stringify(payload),
    }),
}
