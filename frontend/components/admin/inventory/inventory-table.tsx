"use client"

import { Pencil, Trash2 } from "lucide-react"
import type { InventoryItem, LocationZone } from "@/lib/inventory-types"
import {
  ItemIdentity,
  LocationStatusCell,
  PriceCell,
  TechnicalStatusCell,
  ZoneCell,
  type ItemPatch,
} from "@/components/admin/inventory/item-cells"
import type { RequestZone } from "@/components/admin/inventory/add-device-form"

type Props = {
  items: InventoryItem[]
  zones: LocationZone[]
  onPatch: (item: InventoryItem, patch: ItemPatch) => void
  requestZone?: RequestZone
  canDelete?: boolean
  onDelete?: (item: InventoryItem) => void
  onEditKit?: (item: InventoryItem) => void
  canEdit?: boolean
}

const keyOf = (item: InventoryItem) => `${item.itemType}-${item.id}`

function DeleteButton({ item, onDelete }: { item: InventoryItem; onDelete?: (item: InventoryItem) => void }) {
  return (
    <button
      type="button"
      aria-label={`Eliminar ${item.name}`}
      title="Eliminar"
      onClick={() => onDelete?.(item)}
      className="inline-flex size-8 items-center justify-center rounded-lg border border-border text-muted-foreground transition-colors hover:bg-destructive/10 hover:text-destructive"
    >
      <Trash2 className="size-4" />
    </button>
  )
}

function EditKitButton({ item, onEdit }: { item: InventoryItem; onEdit?: (item: InventoryItem) => void }) {
  return (
    <button
      type="button"
      aria-label={`Editar ${item.name}`}
      title="Editar kit"
      onClick={() => onEdit?.(item)}
      className="inline-flex size-8 items-center justify-center rounded-lg border border-border text-muted-foreground transition-colors hover:bg-muted hover:text-foreground"
    >
      <Pencil className="size-4" />
    </button>
  )
}

export function InventoryTable({ items, zones, onPatch, requestZone, canDelete, onDelete, onEditKit, canEdit = false }: Props) {
  const showActions = Boolean(canDelete || onEditKit)

  return (
    <>
      <div className="mt-4 hidden overflow-x-auto rounded-xl border border-border lg:block">
        <table className="w-full min-w-[680px] text-left text-sm">
          <thead>
            <tr className="border-b border-border bg-muted/60 text-xs uppercase tracking-wide text-muted-foreground">
              <th className="px-4 py-3 font-semibold">Equipo</th>
              <th className="px-4 py-3 font-semibold">Ubicación</th>
              <th className="px-4 py-3 font-semibold">Precio / día</th>
              <th className="px-4 py-3 font-semibold">Stock</th>
              <th className="px-4 py-3 font-semibold">Estado técnico</th>
              {showActions ? <th className="px-4 py-3 font-semibold">Acciones</th> : null}
            </tr>
          </thead>
          <tbody>
            {items.map((item) => (
              <tr key={keyOf(item)} className="border-b border-border last:border-b-0 hover:bg-muted/40">
                <td className="px-4 py-3"><ItemIdentity item={item} /></td>
                <td className="px-4 py-3"><ZoneCell item={item} zones={zones} onPatch={onPatch} requestZone={requestZone} canEdit={canEdit} /></td>
                <td className="px-4 py-3"><PriceCell item={item} zones={zones} onPatch={onPatch} requestZone={requestZone} canEdit={canEdit} /></td>
                <td className="px-4 py-3"><LocationStatusCell item={item} zones={zones} onPatch={onPatch} requestZone={requestZone} canEdit={canEdit} /></td>
                <td className="px-4 py-3"><TechnicalStatusCell item={item} zones={zones} onPatch={onPatch} requestZone={requestZone} canEdit={canEdit} /></td>
                {showActions ? (
                  <td className="px-4 py-3">
                    <div className="flex items-center gap-2">
                      {item.itemType === "KIT" && onEditKit ? <EditKitButton item={item} onEdit={onEditKit} /> : null}
                      {canDelete ? <DeleteButton item={item} onDelete={onDelete} /> : null}
                    </div>
                  </td>
                ) : null}
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <ul className="mt-4 flex flex-col gap-3 lg:hidden">
        {items.map((item) => (
          <li key={keyOf(item)} className="rounded-xl border border-border bg-card p-4">
            <div className="flex items-start justify-between gap-3">
              <ItemIdentity item={item} />
              <div className="flex items-center gap-2">
                {item.itemType === "KIT" && onEditKit ? <EditKitButton item={item} onEdit={onEditKit} /> : null}
                {canDelete ? <DeleteButton item={item} onDelete={onDelete} /> : null}
              </div>
            </div>
            <div className="mt-3 flex flex-col gap-3">
              <ZoneCell item={item} zones={zones} onPatch={onPatch} requestZone={requestZone} canEdit={canEdit} />
              <PriceCell item={item} zones={zones} onPatch={onPatch} requestZone={requestZone} canEdit={canEdit} />
              <div className="flex flex-wrap gap-2">
                <LocationStatusCell item={item} zones={zones} onPatch={onPatch} requestZone={requestZone} canEdit={canEdit} />
                <TechnicalStatusCell item={item} zones={zones} onPatch={onPatch} requestZone={requestZone} canEdit={canEdit} />
              </div>
            </div>
          </li>
        ))}
      </ul>
    </>
  )
}
