"use client"

import { useEffect, useState } from "react"
import { Button } from "@/components/ui/button"
import { Modal } from "@/components/ui/modal"
import type { InventoryItem } from "@/lib/inventory-types"

type Props = {
  item: InventoryItem | null
  onClose: () => void
  onConfirm: (item: InventoryItem) => Promise<void>
}

export function DeleteItemDialog({ item, onClose, onConfirm }: Props) {
  const [deleting, setDeleting] = useState(false)
  const [error, setError] = useState("")

  useEffect(() => {
    setDeleting(false)
    setError("")
  }, [item])

  const submit = async () => {
    if (!item) return
    setDeleting(true)
    setError("")
    try {
      await onConfirm(item)
      onClose()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "No se pudo eliminar el elemento.")
    } finally {
      setDeleting(false)
    }
  }

  return (
    <Modal
      open={item !== null}
      onClose={() => {
        if (!deleting) onClose()
      }}
      title="Eliminar del inventario"
      description={
        item
          ? `${item.itemType === "KIT" ? "Kit" : "Equipo"} ${item.code} · ${item.name}`
          : undefined
      }
    >
      <p className="text-sm text-muted-foreground">
        Esta acción no se puede deshacer. ¿Querés eliminar este elemento del inventario?
      </p>
      {error ? (
        <p role="alert" className="mt-3 rounded-lg bg-destructive/10 p-3 text-sm text-destructive">
          {error}
        </p>
      ) : null}
      <div className="mt-5 flex justify-end gap-2">
        <Button variant="outline" onClick={onClose} disabled={deleting}>
          Cancelar
        </Button>
        <Button variant="destructive" onClick={() => void submit()} disabled={deleting}>
          {deleting ? "Eliminando…" : "Eliminar"}
        </Button>
      </div>
    </Modal>
  )
}
