import type { InventoryItem, KitItem } from "@/lib/inventory-types"
import type { PreReserva } from "@/lib/pre-reservas"
import type { BadgeTone } from "@/lib/status"
import { ALQUILERES_ACTIVOS, ALQUILERES_CLIENTE } from "@/lib/data"

export type Availability = {
  available: boolean
  reason: string
  tone: BadgeTone
}

export type ReservationRange = {
  label: string
  start: Date
  end: Date
  equipos: string[]
}

const MONTHS: Record<string, number> = {
  enero: 0,
  febrero: 1,
  marzo: 2,
  abril: 3,
  mayo: 4,
  junio: 5,
  julio: 6,
  agosto: 7,
  septiembre: 8,
  setiembre: 8,
  octubre: 9,
  noviembre: 10,
  diciembre: 11,
}

function normalize(value: string) {
  return value
    .trim()
    .toLowerCase()
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
}

export function parseFecha(value: string): Date | null {
  const text = value.trim()
  if (!text) return null

  const iso = text.match(/^(\d{4})-(\d{2})-(\d{2})$/)
  if (iso) return new Date(Number(iso[1]), Number(iso[2]) - 1, Number(iso[3]))

  const short = text.match(/^(\d{1,2})\/(\d{1,2})(?:\/(\d{2,4}))?$/)
  if (short) {
    const rawYear = short[3]
    const year = rawYear
      ? Number(rawYear.length === 2 ? `20${rawYear}` : rawYear)
      : new Date().getFullYear()
    return new Date(year, Number(short[2]) - 1, Number(short[1]))
  }

  const long = text.match(/^(\d{1,2})\s+de\s+([a-z]+)(?:\s+(?:de|del)\s+(\d{4}))?$/i)
  if (long) {
    const month = MONTHS[normalize(long[2])]
    if (month === undefined) return null
    const year = long[3] ? Number(long[3]) : new Date().getFullYear()
    return new Date(year, month, Number(long[1]))
  }

  return null
}

function startOfDay(date: Date) {
  return new Date(date.getFullYear(), date.getMonth(), date.getDate()).getTime()
}

function overlaps(aStart: Date, aEnd: Date, bStart: Date, bEnd: Date) {
  return (
    startOfDay(aStart) <= startOfDay(bEnd) &&
    startOfDay(bStart) <= startOfDay(aEnd)
  )
}

function formatDate(date: Date) {
  const day = String(date.getDate()).padStart(2, "0")
  const month = String(date.getMonth() + 1).padStart(2, "0")
  return `${day}/${month}`
}

export function formatFechaCorta(value: string) {
  const date = parseFecha(value)
  return date ? formatDate(date) : value
}

function preReservaRanges(reservas: PreReserva[], excludeId?: string): ReservationRange[] {
  return reservas.flatMap((reserva) => {
    if (reserva.id === excludeId) return []
    const start = parseFecha(reserva.fechaInicio)
    const end = parseFecha(reserva.fechaDevolucion)
    if (!start || !end) return []
    return [
      {
        label: `${formatDate(start)} → ${formatDate(end)}`,
        start,
        end,
        equipos: reserva.equipos,
      },
    ]
  })
}

function alquilerRanges(): ReservationRange[] {
  return [...ALQUILERES_ACTIVOS, ...ALQUILERES_CLIENTE]
    .filter((alquiler) => alquiler.estado !== "CERRADA")
    .flatMap((alquiler) => {
      const start = parseFecha(alquiler.fechaInicio)
      const end = parseFecha(alquiler.fechaDevolucion)
      if (!start || !end) return []
      return [
        {
          label: `${formatDate(start)} → ${formatDate(end)}`,
          start,
          end,
          equipos: alquiler.equipos,
        },
      ]
    })
}

export function buildReservationRanges(reservas: PreReserva[], excludeId?: string) {
  return [...alquilerRanges(), ...preReservaRanges(reservas, excludeId)]
}

function conflictFor(
  name: string,
  start: Date | null,
  end: Date | null,
  ranges: ReservationRange[],
) {
  if (!start || !end) return null
  return (
    ranges.find(
      (range) =>
        range.equipos.includes(name) && overlaps(start, end, range.start, range.end),
    ) ?? null
  )
}

export function equipmentAvailability(
  item: InventoryItem,
  options: { start: Date | null; end: Date | null; ranges: ReservationRange[] },
): Availability {
  if (item.technicalStatus === "IN_REPAIR") {
    return { available: false, reason: "En reparación", tone: "mora" }
  }
  if (item.technicalStatus === "UNDER_TECHNICAL_REVIEW") {
    return { available: false, reason: "En revisión técnica", tone: "warning" }
  }
  if (item.locationStatus === "IN_WORKSHOP") {
    return { available: false, reason: "En taller", tone: "warning" }
  }
  if (item.locationStatus === "RENTED") {
    return { available: false, reason: "Alquilado", tone: "arena" }
  }
  const conflict = conflictFor(item.name, options.start, options.end, options.ranges)
  if (conflict) {
    return { available: false, reason: `Ocupado ${conflict.label}`, tone: "arena" }
  }
  if (!item.available) {
    return { available: false, reason: "No disponible", tone: "gris" }
  }
  return { available: true, reason: "Disponible", tone: "verde" }
}

export function kitAvailability(
  kit: KitItem,
  itemsById: Map<string, InventoryItem>,
  options: { start: Date | null; end: Date | null; ranges: ReservationRange[] },
): Availability {
  const problems: string[] = []
  for (const component of kit.components) {
    const item = itemsById.get(component.equipmentId)
    if (!item) {
      problems.push(`${component.equipmentCode}: fuera de inventario`)
      continue
    }
    const availability = equipmentAvailability(item, options)
    if (!availability.available) {
      problems.push(`${component.equipmentCode}: ${availability.reason}`)
    }
  }
  if (problems.length > 0) {
    return { available: false, reason: problems.join(" · "), tone: "mora" }
  }
  if (!kit.available) {
    return { available: false, reason: "No disponible", tone: "gris" }
  }
  return { available: true, reason: "Disponible", tone: "verde" }
}
