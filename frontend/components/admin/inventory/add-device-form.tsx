"use client"

import { useState } from "react"
import { X } from "lucide-react"
import { inventoryApi } from "@/lib/inventory-api"
import type { LocationZone } from "@/lib/inventory-types"
import { PriceInput } from "@/components/admin/inventory/price-input"
import { LocationSelect } from "@/components/admin/location-select"

export type RequestZone = (onDone: (zone: LocationZone) => void) => void

type Props = {
  zones: LocationZone[]
  requestZone?: RequestZone
  title?: string
  onClose: () => void
  onCreated: (created: { id: string }) => Promise<void> | void
  onError: (message: string) => void
}

const fieldClass =
  "h-9 w-full rounded-lg border border-border bg-card px-3 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/40"

export function AddDeviceForm({ zones, requestZone, title = "Nuevo dispositivo", onClose, onCreated, onError }: Props) {
  const [name, setName] = useState("")
  const [category, setCategory] = useState("")
  const [price, setPrice] = useState(0)
  const [zoneId, setZoneId] = useState("")
  const [saving, setSaving] = useState(false)

  const submit = async (event: React.FormEvent) => {
    event.preventDefault()
    event.stopPropagation()
    setSaving(true)
    try {
      const created = await inventoryApi.createEquipment({
        name: name.trim(),
        category: category.trim(),
        dailyPrice: price,
        locationZoneId: zoneId,
      })
      await onCreated(created)
      onClose()
    } catch (cause) {
      onError(cause instanceof Error ? cause.message : "No se pudo crear el dispositivo.")
    } finally {
      setSaving(false)
    }
  }

  return (
    <form onSubmit={submit} className="rounded-xl border border-border bg-card p-4">
      <div className="mb-3 flex items-center justify-between">
        <h2 className="text-sm font-semibold text-foreground">{title}</h2>
        <button type="button" aria-label="Cerrar" onClick={onClose} className="text-muted-foreground hover:text-foreground">
          <X className="size-4" />
        </button>
      </div>
      <p className="mb-3 text-xs text-muted-foreground">
        El identificador se genera automáticamente. Inicia En Depósito y con estado técnico Óptimo.
      </p>
      <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <input required value={name} onChange={(e) => setName(e.target.value)} placeholder="Nombre del dispositivo" aria-label="Nombre del dispositivo" className={fieldClass} />
        <input required value={category} onChange={(e) => setCategory(e.target.value)} placeholder="Categoría" aria-label="Categoría" className={fieldClass} />
        <PriceInput name="el nuevo dispositivo" value={price} showHint={false} onCommit={setPrice} />
        <LocationSelect
          value={zoneId}
          zones={zones}
          required
          placeholder="Seleccionar ubicación"
          canManage={Boolean(requestZone)}
          onChange={(value) =>
            value === "__add__" ? requestZone?.((zone) => setZoneId(zone.id)) : setZoneId(value)
          }
        />
      </div>
      <div className="mt-4 flex justify-end">
        <button type="submit" disabled={saving || !zoneId} className="h-9 rounded-lg bg-verde px-4 text-sm font-medium text-primary-foreground disabled:opacity-50">
          {saving ? "Guardando…" : "Guardar"}
        </button>
      </div>
    </form>
  )
}
