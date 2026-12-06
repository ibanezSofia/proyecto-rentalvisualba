import type {
  PreReservationAvailability,
  PreReservationEquipment,
  PreReservationPayload,
  PreReservationRecord,
  PreReservationStatus,
} from "@/lib/pre-reservas-api"

export type PreReservaItemType = "EQUIPMENT" | "KIT"
export type PreReservaDecision = Exclude<PreReservationStatus, "PENDIENTE">
export type Decision = PreReservationStatus
export type Disponibilidad = "OK" | "CONFLICTO"

export type PreReservaItem = PreReservationEquipment & {
  dailyPrice?: number
  itemType?: "EQUIPMENT"
  itemId?: string
}

export type PreReserva = {
  id: string
  clientId: string
  cliente: string
  contacto: string
  equipos: string[]
  equipmentIds: string[]
  fechaInicio: string
  fechaDevolucion: string
  total: number
  estado: PreReservationStatus
  disponibilidad: PreReservationAvailability
  rentalId: string | null
  items: PreReservaItem[]
}

export type PreReservaDraft = {
  clientId: string
  cliente: string
  contacto: string
  equipos: string[]
  equipmentIds: string[]
  fechaInicio: string
  fechaDevolucion: string
  total: number
  disponibilidad: Disponibilidad
}

export const emptyPreReserva: PreReservaDraft = {
  clientId: "",
  cliente: "",
  contacto: "",
  equipos: [],
  equipmentIds: [],
  fechaInicio: "",
  fechaDevolucion: "",
  total: 0,
  disponibilidad: "OK",
}

export function itemKey(item: { itemType: PreReservaItemType; itemId: string }) {
  return `${item.itemType}:${item.itemId}`
}

export function fromApiPreReservation(record: PreReservationRecord): PreReserva {
  return {
    id: record.id,
    clientId: record.clientId,
    cliente: record.clientName,
    contacto: record.contact,
    equipos: record.equipment.map((item) => item.name),
    equipmentIds: record.equipment.map((item) => item.id),
    fechaInicio: record.startDate,
    fechaDevolucion: record.endDate,
    total: record.totalAmount,
    estado: record.status,
    disponibilidad: record.availability,
    rentalId: record.rentalId,
    items: record.equipment,
  }
}

export function toDraft(reservation: PreReserva): PreReservaDraft {
  return {
    clientId: reservation.clientId,
    cliente: reservation.cliente,
    contacto: reservation.contacto,
    equipos: [...reservation.equipos],
    equipmentIds: [...reservation.equipmentIds],
    fechaInicio: reservation.fechaInicio,
    fechaDevolucion: reservation.fechaDevolucion,
    total: reservation.total,
    disponibilidad: reservation.disponibilidad,
  }
}

export function toApiPayload(draft: PreReservaDraft): PreReservationPayload {
  return {
    clientId: draft.clientId,
    startDate: draft.fechaInicio,
    endDate: draft.fechaDevolucion,
    totalAmount: draft.total,
    equipmentIds: draft.equipmentIds,
  }
}
