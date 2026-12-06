"use client"

import { MapPin } from "lucide-react"
import type {
  InventoryItem,
  LocationStatus,
  LocationZone,
  TechnicalStatus,
} from "@/lib/inventory-types"
import {
  assignableLocationStatuses,
  locationStatusConfig,
  technicalStatusConfig,
} from "@/lib/inventory-status"
import { toneClasses } from "@/lib/status"
import { cn } from "@/lib/utils"
import { PriceInput, formatPrice } from "@/components/admin/inventory/price-input"
import { StatusSelect } from "@/components/admin/inventory/status-select"
import type { RequestZone } from "@/components/admin/inventory/add-device-form"

export type ItemPatch = Partial<{
  dailyPrice: number
  locationZoneId: string
  locationStatus: LocationStatus
  technicalStatus: TechnicalStatus
}>

export type CellProps = {
  item: InventoryItem
  zones: LocationZone[]
  onPatch: (item: InventoryItem, patch: ItemPatch) => void
  requestZone?: RequestZone
  canEdit?: boolean
}

const locationOptions = (Object.keys(locationStatusConfig) as LocationStatus[]).map((value) => ({
  value,
  ...locationStatusConfig[value],
}))
const technicalOptions = (Object.keys(technicalStatusConfig) as TechnicalStatus[]).map((value) => ({
  value,
  ...technicalStatusConfig[value],
}))

function DerivedBadge({ label, tone }: { label: string; tone: keyof typeof toneClasses }) {
  return (
    <span
      className={cn(
        "inline-flex h-7 items-center rounded-full border px-2.5 text-xs font-medium whitespace-nowrap",
        toneClasses[tone],
      )}
    >
      {label}
    </span>
  )
}

export function ItemIdentity({ item }: { item: InventoryItem }) {
  return (
    <>
      <p className="font-mono text-[11px] text-muted-foreground">{item.code}</p>
      <p className="font-medium text-foreground">{item.name}</p>
      <p className="text-xs text-muted-foreground">{item.itemType === "KIT" ? "Kit" : item.category}</p>
    </>
  )
}

export function ZoneCell({ item, zones, onPatch, requestZone, canEdit = false }: CellProps) {
  if (item.itemType === "KIT" || !item.locationZoneId) {
    return <span className="text-xs text-muted-foreground">Según componentes</span>
  }
  if (!canEdit || !item.editable) {
    return (
      <span className="inline-flex items-center gap-1 text-muted-foreground">
        <MapPin className="size-3.5" />
        {item.locationZoneName}
      </span>
    )
  }
  return (
    <span className="inline-flex items-center gap-1 text-muted-foreground">
      <MapPin className="size-3.5" />
      <select
        aria-label={`Zona de ${item.name}`}
        value={item.locationZoneId}
        onChange={(event) => {
          if (event.target.value === "__add__") {
            requestZone?.((zone) => onPatch(item, { locationZoneId: zone.id }))
            return
          }
          onPatch(item, { locationZoneId: event.target.value })
        }}
        className="cursor-pointer rounded-md bg-transparent py-0.5 pr-1 text-sm outline-none focus-visible:ring-2 focus-visible:ring-ring/50"
      >
        {zones.map((zone) => (
          <option key={zone.id} value={zone.id}>
            {zone.name}
          </option>
        ))}
        {requestZone ? <option value="__add__">Agregar Ubicación</option> : null}
      </select>
    </span>
  )
}

export function PriceCell({ item, onPatch, showHint, canEdit = false }: CellProps & { showHint?: boolean }) {
  if (item.itemType === "KIT") {
    return <span className="text-sm font-medium">{formatPrice(item.dailyPrice)} por día</span>
  }
  return (
    <PriceInput
      name={item.name}
      value={item.dailyPrice}
      disabled={!canEdit || !item.editable}
      showHint={showHint}
      onCommit={(dailyPrice) => onPatch(item, { dailyPrice })}
    />
  )
}

export function LocationStatusCell({ item, onPatch, canEdit = false }: CellProps) {
  if (item.itemType === "KIT" || !item.locationStatus) {
    return <DerivedBadge label="Derivada" tone="gris" />
  }
  if (!canEdit) {
    const status = locationStatusConfig[item.locationStatus]
    return <DerivedBadge label={status.label} tone={status.tone} />
  }
  if (item.locationStatus === "RENTED") {
    return <DerivedBadge label={locationStatusConfig.RENTED.label} tone="arena" />
  }
  return (
    <StatusSelect
      label={`Cambiar ubicación de ${item.name}`}
      value={item.locationStatus}
      options={locationOptions.filter((option) => assignableLocationStatuses.includes(option.value))}
      onChange={(locationStatus) => onPatch(item, { locationStatus })}
    />
  )
}

export function TechnicalStatusCell({ item, onPatch, canEdit = false }: CellProps) {
  if (item.itemType === "KIT" || !item.technicalStatus) {
    return <DerivedBadge label="Derivado" tone="gris" />
  }
  if (!canEdit) {
    const status = technicalStatusConfig[item.technicalStatus]
    return <DerivedBadge label={status.label} tone={status.tone} />
  }
  return (
    <StatusSelect
      label={`Cambiar estado técnico de ${item.name}`}
      value={item.technicalStatus}
      options={technicalOptions}
      disabled={!item.editable}
      onChange={(technicalStatus) => onPatch(item, { technicalStatus })}
    />
  )
}
