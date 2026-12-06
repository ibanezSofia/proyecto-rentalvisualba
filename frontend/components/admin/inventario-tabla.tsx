"use client"

import { useCallback, useEffect, useState } from "react"
import { Boxes, Plus } from "lucide-react"
import { useInventory } from "@/hooks/use-inventory"
import { inventoryApi } from "@/lib/inventory-api"
import { getSession } from "@/lib/auth"
import { applyStatusRules } from "@/lib/inventory-status"
import type { InventoryItem, LocationZone } from "@/lib/inventory-types"
import { AddDeviceForm, type RequestZone } from "@/components/admin/inventory/add-device-form"
import { AddKitForm } from "@/components/admin/inventory/add-kit-form"
import { AddZoneDialog } from "@/components/admin/inventory/add-zone-dialog"
import { InventoryFiltersPanel } from "@/components/admin/inventory/inventory-filters"
import { DataPagination } from "@/components/admin/data-pagination"
import { InventoryTable } from "@/components/admin/inventory/inventory-table"
import { DeleteItemDialog } from "@/components/admin/inventory/delete-item-dialog"
import type { ItemPatch } from "@/components/admin/inventory/item-cells"

type Panel = null | "device" | "kit"
type ZoneRequest = { onDone: (zone: LocationZone) => void }

const buttonClass =
  "inline-flex h-9 items-center gap-1.5 rounded-lg px-3 text-sm font-medium"

export function InventarioTabla() {
  const inventory = useInventory()
  const { refresh, setError } = inventory
  const [isAdmin, setIsAdmin] = useState(false)
  const [panel, setPanel] = useState<Panel>(null)
  const [zoneRequest, setZoneRequest] = useState<ZoneRequest | null>(null)
  const [deleteTarget, setDeleteTarget] = useState<InventoryItem | null>(null)

  useEffect(() => {
    getSession().then((session) => setIsAdmin(session?.role === "ADMINISTRADOR"))
  }, [])

  const requestZone: RequestZone | undefined = isAdmin
    ? (onDone) => setZoneRequest({ onDone })
    : undefined

  const handlePatch = useCallback(
    async (item: InventoryItem, patch: ItemPatch) => {
      setError("")
      try {
        await inventoryApi.patchEquipment(item.id, applyStatusRules(item, patch))
        await refresh()
      } catch (cause) {
        await refresh()
        setError(cause instanceof Error ? cause.message : "No se pudo actualizar el dispositivo.")
      }
    },
    [refresh, setError],
  )

  const handleDelete = useCallback(
    async (item: InventoryItem) => {
      if (item.itemType === "KIT") {
        await inventoryApi.deleteKit(item.id)
      } else {
        await inventoryApi.deleteEquipment(item.id)
      }
      await refresh()
    },
    [refresh],
  )

  const togglePanel = (next: Exclude<Panel, null>) =>
    setPanel((current) => (current === next ? null : next))

  return (
    <div className="flex flex-col gap-4">
      {isAdmin ? (
        <div className="flex flex-wrap gap-2">
          <button type="button" onClick={() => togglePanel("device")} className={`${buttonClass} bg-verde text-primary-foreground`}>
            <Plus className="size-4" />
            Agregar Dispositivo
          </button>
          <button type="button" onClick={() => togglePanel("kit")} className={`${buttonClass} border border-border bg-card text-foreground hover:bg-muted`}>
            <Boxes className="size-4" />
            Agregar Kit
          </button>
        </div>
      ) : null}

      {isAdmin && panel === "device" ? (
        <AddDeviceForm
          zones={inventory.zones}
          requestZone={requestZone}
          onClose={() => setPanel(null)}
          onCreated={refresh}
          onError={setError}
        />
      ) : null}

      {isAdmin && panel === "kit" ? (
        <AddKitForm
          zones={inventory.zones}
          requestZone={requestZone}
          onClose={() => setPanel(null)}
          onCreated={refresh}
          onError={setError}
        />
      ) : null}

      <InventoryFiltersPanel
        filters={inventory.filters}
        zones={inventory.zones}
        categories={inventory.categories}
        resultCount={inventory.totalElements}
        onChange={inventory.updateFilter}
        onClear={inventory.clearFilters}
      />

      {inventory.error ? (
        <div role="alert" className="flex flex-wrap items-center justify-between gap-2 rounded-lg bg-destructive/10 p-3 text-sm text-destructive">
          <p>{inventory.error}</p>
          <button
            type="button"
            onClick={() => void inventory.refresh()}
            disabled={inventory.loading}
            className="rounded-lg border border-destructive/30 px-3 py-1.5 text-xs font-medium transition-colors hover:bg-destructive/10 disabled:opacity-50"
          >
            Reintentar
          </button>
        </div>
      ) : null}

      {inventory.loading && !inventory.items.length ? (
        <p className="text-sm text-muted-foreground">Cargando inventario…</p>
      ) : null}

      {inventory.loading && inventory.items.length ? (
        <p className="text-xs text-muted-foreground" aria-live="polite">Actualizando inventario…</p>
      ) : null}

      {!inventory.loading && !inventory.items.length ? (
        <p className="rounded-xl border border-dashed border-border p-8 text-center text-sm text-muted-foreground">
          No hay coincidencias. Limpiá los filtros para volver a intentar.
        </p>
      ) : null}

      {inventory.items.length ? (
        <div aria-busy={inventory.loading} className={inventory.loading ? "opacity-60 transition-opacity" : "transition-opacity"}>
          <InventoryTable
            items={inventory.items}
            zones={inventory.zones}
            onPatch={handlePatch}
            requestZone={requestZone}
            canDelete={isAdmin}
            onDelete={setDeleteTarget}
          />
        </div>
      ) : null}

      {inventory.totalElements > 0 ? (
        <DataPagination
          page={inventory.page}
          size={inventory.size}
          totalElements={inventory.totalElements}
          totalPages={inventory.totalPages}
          loading={inventory.loading}
          onPageChange={inventory.setPage}
          onSizeChange={inventory.setSize}
        />
      ) : null}

      <DeleteItemDialog
        item={deleteTarget}
        onClose={() => setDeleteTarget(null)}
        onConfirm={handleDelete}
      />

      <AddZoneDialog
        open={zoneRequest !== null}
        onClose={() => setZoneRequest(null)}
        onSubmit={async (name) => {
          const zone = await inventoryApi.createLocation(name)
          await refresh()
          zoneRequest?.onDone(zone)
        }}
      />
    </div>
  )
}
