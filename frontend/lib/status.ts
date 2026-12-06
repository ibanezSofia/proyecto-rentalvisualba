import type { EstadoAlquiler } from "@/lib/data"
import type { LocationStatus, TechnicalStatus } from "@/lib/inventory-types"

export type BadgeTone = "verde" | "turquesa" | "arena" | "gris" | "mora" | "warning"

export const toneClasses: Record<BadgeTone, string> = {
  verde: "bg-verde/12 text-verde border-verde/25",
  turquesa: "bg-turquesa/25 text-[#26403e] border-turquesa/50",
  arena: "bg-arena/25 text-[#4a3327] border-arena/50",
  gris: "bg-gris-calido/15 text-gris-calido border-gris-calido/30",
  mora: "bg-destructive/12 text-destructive border-destructive/30",
  warning: "bg-warning/15 text-warning border-warning/35",
}

export const stockConfig: Record<LocationStatus, { label: string; tone: BadgeTone }> = {
  IN_DEPOT: { label: "En Depósito", tone: "verde" },
  RENTED: { label: "Alquilado", tone: "arena" },
  IN_WORKSHOP: { label: "En Taller", tone: "warning" },
}

export const operativoConfig: Record<
  TechnicalStatus,
  { label: string; tone: BadgeTone }
> = {
  OPTIMAL: { label: "Óptimo", tone: "verde" },
  IN_REPAIR: { label: "En Reparación", tone: "mora" },
  UNDER_TECHNICAL_REVIEW: {
    label: "En Revisión Técnica",
    tone: "warning",
  },
}

export const alquilerConfig: Record<
  EstadoAlquiler,
  { label: string; tone: BadgeTone }
> = {
  "PRE-RESERVA": { label: "Pre-reserva", tone: "arena" },
  CONFIRMADA: { label: "Confirmada", tone: "turquesa" },
  EN_CURSO: { label: "En curso", tone: "verde" },
  CERRADA: { label: "Cerrada", tone: "gris" },
}
