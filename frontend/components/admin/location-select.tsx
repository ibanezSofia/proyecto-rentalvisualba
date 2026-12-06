"use client"
import type { LocationZone } from "@/lib/inventory-types"
export function LocationSelect({
  value,
  zones,
  onChange,
  canManage,
  required,
  placeholder = "Todas las zonas",
}: {
  value: string
  zones: LocationZone[]
  onChange: (value: string) => void
  canManage?: boolean
  required?: boolean
  placeholder?: string
}) {
  return (
    <select
      value={value}
      required={required}
      onChange={(event) => onChange(event.target.value)}
      className="h-9 w-full rounded-lg border border-border bg-card px-2.5 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/40"
      aria-label="Zona del galpón"
    >
      <option value="">{placeholder}</option>
      {zones.map((zone) => <option key={zone.id} value={zone.id}>{zone.name}</option>)}
      {canManage ? <option value="__add__">Agregar Ubicación</option> : null}
    </select>
  )
}
