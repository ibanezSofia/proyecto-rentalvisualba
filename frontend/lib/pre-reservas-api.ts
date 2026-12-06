import { apiRequest } from "@/lib/api"

export type PreReservationStatus = "PENDIENTE" | "AUTORIZADA" | "RECHAZADA"
export type PreReservationAvailability = "OK" | "CONFLICTO"

export type PreReservationEquipment = {
  id: string
  code: string
  name: string
}

export type PreReservationRecord = {
  id: string
  clientId: string
  clientName: string
  contact: string
  startDate: string
  endDate: string
  totalAmount: number
  status: PreReservationStatus
  availability: PreReservationAvailability
  rentalId: string | null
  equipment: PreReservationEquipment[]
  createdAt: string
  updatedAt: string
}

export type PreReservationPayload = {
  clientId: string
  startDate: string
  endDate: string
  totalAmount: number
  equipmentIds: string[]
}

export type CustomerPreReservationPayload = {
  startDate: string
  endDate: string
  equipmentIds: string[]
}

export const preReservasApi = {
  list: () => apiRequest<PreReservationRecord[]>("/api/v1/pre-reservations"),
  submitForCustomer: (body: CustomerPreReservationPayload) =>
    apiRequest<PreReservationRecord>("/api/v1/customer/pre-reservations", {
      method: "POST",
      body: JSON.stringify(body),
    }),
  create: (body: PreReservationPayload) =>
    apiRequest<PreReservationRecord>("/api/v1/pre-reservations", {
      method: "POST",
      body: JSON.stringify(body),
    }),
  update: (id: string, body: PreReservationPayload) =>
    apiRequest<PreReservationRecord>(`/api/v1/pre-reservations/${id}`, {
      method: "PUT",
      body: JSON.stringify(body),
    }),
  decide: (id: string, status: Exclude<PreReservationStatus, "PENDIENTE">) =>
    apiRequest<PreReservationRecord>(`/api/v1/pre-reservations/${id}/decision`, {
      method: "PATCH",
      body: JSON.stringify({ status }),
    }),
  checkOut: (id: string) =>
    apiRequest<PreReservationRecord>(`/api/v1/pre-reservations/${id}/check-out`, {
      method: "POST",
    }),
}
