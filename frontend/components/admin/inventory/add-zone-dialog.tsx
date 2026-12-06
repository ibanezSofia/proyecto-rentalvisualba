"use client"

import { useState } from "react"
import { X } from "lucide-react"

export function AddZoneDialog({
  open,
  onClose,
  onSubmit,
}: {
  open: boolean
  onClose: () => void
  onSubmit: (name: string) => Promise<void>
}) {
  const [name, setName] = useState("")
  const [error, setError] = useState("")
  const [saving, setSaving] = useState(false)

  if (!open) return null

  const close = () => {
    setName("")
    setError("")
    onClose()
  }

  const submit = async (event: React.FormEvent) => {
    event.preventDefault()
    setSaving(true)
    setError("")
    try {
      await onSubmit(name.trim())
      close()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "No se pudo crear la ubicación.")
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="fixed inset-0 z-50 grid place-items-center bg-foreground/40 p-4" role="dialog" aria-modal="true" aria-label="Agregar ubicación">
      <form onSubmit={submit} className="w-full max-w-sm rounded-xl border border-border bg-card p-5 shadow-lg">
        <div className="mb-3 flex items-center justify-between">
          <h2 className="text-sm font-semibold text-foreground">Agregar ubicación</h2>
          <button type="button" aria-label="Cerrar" onClick={close} className="text-muted-foreground hover:text-foreground">
            <X className="size-4" />
          </button>
        </div>
        <input
          autoFocus
          required
          maxLength={160}
          value={name}
          onChange={(event) => setName(event.target.value)}
          placeholder="Ej. Estante B2"
          aria-label="Nombre de la zona"
          className="h-9 w-full rounded-lg border border-border bg-card px-3 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/40"
        />
        {error ? <p role="alert" className="mt-2 text-xs text-destructive">{error}</p> : null}
        <div className="mt-4 flex justify-end gap-2">
          <button type="button" onClick={close} className="h-9 rounded-lg border border-border px-3 text-sm hover:bg-muted">Cancelar</button>
          <button type="submit" disabled={saving || !name.trim()} className="h-9 rounded-lg bg-verde px-4 text-sm font-medium text-primary-foreground disabled:opacity-50">
            {saving ? "Guardando…" : "Agregar"}
          </button>
        </div>
      </form>
    </div>
  )
}
