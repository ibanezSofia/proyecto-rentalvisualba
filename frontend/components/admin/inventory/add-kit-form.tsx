"use client"

import { useEffect, useMemo, useState } from "react"
import { Plus, X } from "lucide-react"
import { inventoryApi } from "@/lib/inventory-api"
import type { InventoryItem, LocationZone } from "@/lib/inventory-types"
import { locationStatusConfig, technicalStatusConfig } from "@/lib/inventory-status"
import { toneClasses } from "@/lib/status"
import { cn } from "@/lib/utils"
import { AddDeviceForm, type RequestZone } from "@/components/admin/inventory/add-device-form"
import { PriceInput, formatPrice } from "@/components/admin/inventory/price-input"

type Props = {
  zones: LocationZone[]
  requestZone?: RequestZone
  onClose: () => void
  onCreated: () => Promise<void> | void
  onError: (message: string) => void
}

const fieldClass =
  "h-9 w-full rounded-lg border border-border bg-card px-3 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/40"

function Chip({ label, tone }: { label: string; tone: keyof typeof toneClasses }) {
  return (
    <span className={cn("inline-flex h-5 items-center rounded-full border px-2 text-[11px] font-medium whitespace-nowrap", toneClasses[tone])}>
      {label}
    </span>
  )
}

export function AddKitForm({ zones, requestZone, onClose, onCreated, onError }: Props) {
  const [devices, setDevices] = useState<InventoryItem[]>([])
  const [selected, setSelected] = useState<string[]>([])
  const [name, setName] = useState("")
  const [price, setPrice] = useState(0)
  const [search, setSearch] = useState("")
  const [creatingDevice, setCreatingDevice] = useState(false)
  const [saving, setSaving] = useState(false)

  const loadDevices = async () => {
    const all = await inventoryApi.listAll(new URLSearchParams({ itemType: "EQUIPMENT" }))
    setDevices(all.filter((item) => item.itemType === "EQUIPMENT"))
  }

  useEffect(() => {
    loadDevices().catch(() => onError("No se pudieron cargar los dispositivos."))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const visible = useMemo(() => {
    const term = search.trim().toLowerCase()
    return devices
      .filter((d) => !term || d.name.toLowerCase().includes(term) || d.code.toLowerCase().includes(term))
      .sort((a, b) => a.code.localeCompare(b.code, "es", { numeric: true }))
  }, [devices, search])

  const sum = useMemo(
    () => devices.filter((d) => selected.includes(d.id)).reduce((total, d) => total + d.dailyPrice, 0),
    [devices, selected],
  )

  const toggle = (id: string) =>
    setSelected((current) => (current.includes(id) ? current.filter((x) => x !== id) : [...current, id]))

  const save = async () => {
    setSaving(true)
    try {
      await inventoryApi.createKit({ name: name.trim(), dailyPrice: price, componentEquipmentIds: selected })
      await onCreated()
      onClose()
    } catch (cause) {
      onError(cause instanceof Error ? cause.message : "No se pudo crear el kit.")
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="rounded-xl border border-border bg-card p-4">
      <div className="mb-3 flex items-center justify-between">
        <h2 className="text-sm font-semibold text-foreground">Nuevo kit</h2>
        <button type="button" aria-label="Cerrar" onClick={onClose} className="text-muted-foreground hover:text-foreground">
          <X className="size-4" />
        </button>
      </div>

      <div className="grid gap-3 sm:grid-cols-2">
        <input value={name} onChange={(e) => setName(e.target.value)} placeholder="Nombre del kit" aria-label="Nombre del kit" className={fieldClass} />
        <div className="flex flex-wrap items-start gap-2">
          <PriceInput name="el kit" value={price} showHint={false} onCommit={setPrice} />
          {sum > 0 && sum !== price ? (
            <button type="button" onClick={() => setPrice(sum)} className="h-8 rounded-lg border border-border px-2 text-xs hover:bg-muted">
              Usar suma de componentes ({formatPrice(sum)})
            </button>
          ) : null}
        </div>
      </div>

      <div className="mt-4 flex flex-wrap items-center justify-between gap-2">
        <p className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">
          Dispositivos del kit ({selected.length} seleccionado{selected.length === 1 ? "" : "s"})
        </p>
        <button
          type="button"
          onClick={() => setCreatingDevice((current) => !current)}
          className="inline-flex h-8 items-center gap-1 rounded-lg border border-border px-2.5 text-xs font-medium hover:bg-muted"
        >
          <Plus className="size-3.5" />
          Agregar dispositivo nuevo
        </button>
      </div>

      {creatingDevice ? (
        <div className="mt-3">
          <AddDeviceForm
            title="Dispositivo nuevo para el kit"
            zones={zones}
            requestZone={requestZone}
            onClose={() => setCreatingDevice(false)}
            onError={onError}
            onCreated={async (created) => {
              await loadDevices()
              setSelected((current) => [...current, created.id])
            }}
          />
        </div>
      ) : null}

      <input
        type="search"
        value={search}
        onChange={(e) => setSearch(e.target.value)}
        placeholder="Buscar dispositivo por nombre o identificador"
        aria-label="Buscar dispositivo"
        className={`${fieldClass} mt-3`}
      />

      <ul className="mt-2 max-h-72 divide-y divide-border overflow-y-auto rounded-lg border border-border">
        {visible.map((device) => {
          const location = device.locationStatus ? locationStatusConfig[device.locationStatus] : null
          const technical = device.technicalStatus ? technicalStatusConfig[device.technicalStatus] : null
          return (
            <li key={device.id}>
              <label className="flex cursor-pointer items-center gap-3 px-3 py-2 hover:bg-muted/40">
                <input type="checkbox" checked={selected.includes(device.id)} onChange={() => toggle(device.id)} className="size-4" />
                <span className="min-w-0 flex-1">
                  <span className="block font-mono text-[11px] text-muted-foreground">{device.code}</span>
                  <span className="block truncate text-sm font-medium text-foreground">{device.name}</span>
                  <span className="block text-xs text-muted-foreground">{device.category} · {device.locationZoneName}</span>
                </span>
                <span className="flex flex-col items-end gap-1">
                  {location ? <Chip label={location.label} tone={location.tone} /> : null}
                  {technical ? <Chip label={technical.label} tone={technical.tone} /> : null}
                </span>
              </label>
            </li>
          )
        })}
        {!visible.length ? <li className="p-4 text-center text-xs text-muted-foreground">No hay dispositivos para mostrar.</li> : null}
      </ul>

      <div className="mt-4 flex justify-end">
        <button
          type="button"
          onClick={save}
          disabled={saving || !name.trim() || !selected.length}
          className="h-9 rounded-lg bg-verde px-4 text-sm font-medium text-primary-foreground disabled:opacity-50"
        >
          {saving ? "Guardando…" : "Guardar kit"}
        </button>
      </div>
    </div>
  )
}
