import type { BadgeTone } from "@/lib/status"
import type { CombinedState, InventoryItem, LocationStatus, TechnicalStatus } from "@/lib/inventory-types"
export type { CombinedState }

export const locationStatusConfig: Record<LocationStatus, { label: string; tone: BadgeTone }> = {
  IN_DEPOT: { label: "En Depósito", tone: "verde" },
  RENTED: { label: "Alquilado", tone: "arena" },
  IN_WORKSHOP: { label: "En Taller", tone: "warning" },
}

export const technicalStatusConfig: Record<TechnicalStatus, { label: string; tone: BadgeTone }> = {
  OPTIMAL: { label: "Óptimo", tone: "verde" },
  IN_REPAIR: { label: "En Reparación", tone: "mora" },
  UNDER_TECHNICAL_REVIEW: { label: "En Revisión Técnica", tone: "warning" },
}

// "Alquilado" nunca se asigna a mano: lo define la lógica de alquiler.
export const assignableLocationStatuses: LocationStatus[] = ["IN_DEPOT", "IN_WORKSHOP"]

// Los ejes de ubicación y técnico son independientes (Constitución III).
export function applyStatusRules(
  _item: InventoryItem,
  patch: Partial<{ locationStatus: LocationStatus; technicalStatus: TechnicalStatus }>,
) {
  return { ...patch }
}

export const combinedStateLabels: Record<CombinedState, string> = {
  AVAILABLE: "Disponible para alquilar",
  RENTED: "Alquilado",
  NEEDS_ATTENTION: "Requiere atención",
}

export function combinedStateOf(item: InventoryItem): CombinedState {
  if (item.combinedState) return item.combinedState
  if (item.locationStatus === "RENTED") return "RENTED"
  if (item.available) return "AVAILABLE"
  return "NEEDS_ATTENTION"
}
