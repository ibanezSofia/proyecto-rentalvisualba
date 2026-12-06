"use client"

import { useEffect, useState } from "react"
import { createPortal } from "react-dom"
import { Loader2, X } from "lucide-react"
import { Button } from "@/components/ui/button"
import { clientsApi, type ClientOption } from "@/lib/clients-api"

const fieldClass =
  "h-9 w-full rounded-lg border border-border bg-card px-3 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/40"

const labelClass = "space-y-1 text-xs font-medium text-muted-foreground"

function messageOf(cause: unknown, fallback: string) {
  return cause instanceof Error ? cause.message : fallback
}

export function NewClientDialog({
  open,
  onClose,
  onCreated,
}: {
  open: boolean
  onClose: () => void
  onCreated: (client: ClientOption) => void
}) {
  const [displayName, setDisplayName] = useState("")
  const [email, setEmail] = useState("")
  const [phone, setPhone] = useState("")
  const [documentNumber, setDocumentNumber] = useState("")
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState("")

  useEffect(() => {
    if (!open) return
    const onKey = (event: KeyboardEvent) => {
      if (event.key !== "Escape") return
      event.preventDefault()
      event.stopImmediatePropagation()
      if (!saving) {
        setDisplayName("")
        setEmail("")
        setPhone("")
        setDocumentNumber("")
        setError("")
        onClose()
      }
    }
    document.addEventListener("keydown", onKey, true)
    return () => document.removeEventListener("keydown", onKey, true)
  }, [open, saving, onClose])

  if (!open || typeof document === "undefined") return null

  function close() {
    if (saving) return
    setDisplayName("")
    setEmail("")
    setPhone("")
    setDocumentNumber("")
    setError("")
    onClose()
  }

  async function submit(event: React.FormEvent) {
    event.preventDefault()
    event.stopPropagation()
    if (saving) return
    setSaving(true)
    setError("")
    try {
      const created = await clientsApi.create({
        displayName: displayName.trim(),
        email: email.trim(),
        phone: phone.trim(),
        documentNumber: documentNumber.trim(),
      })
      setDisplayName("")
      setEmail("")
      setPhone("")
      setDocumentNumber("")
      setSaving(false)
      onCreated(created)
      onClose()
    } catch (cause) {
      setError(messageOf(cause, "No se pudo crear el cliente."))
      setSaving(false)
    }
  }

  return createPortal(
    <div
      className="fixed inset-0 z-[60] flex items-end justify-center bg-marron/40 p-0 backdrop-blur-sm sm:items-center sm:p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="new-client-title"
      onClick={close}
    >
      <div
        className="max-h-[92vh] w-full overflow-y-auto rounded-t-2xl bg-card shadow-xl sm:max-w-md sm:rounded-2xl"
        onClick={(event) => event.stopPropagation()}
      >
        <div className="flex items-start justify-between gap-4 border-b border-border p-5">
          <div>
            <h2
              id="new-client-title"
              className="font-display text-lg font-semibold text-foreground"
            >
              Nuevo cliente
            </h2>
            <p className="mt-1 text-sm text-muted-foreground">
              El cliente se guarda y queda seleccionado en la pre-reserva.
            </p>
          </div>
          <button
            type="button"
            onClick={close}
            disabled={saving}
            aria-label="Cerrar"
            className="rounded-lg p-1.5 text-muted-foreground transition-colors hover:bg-muted hover:text-foreground disabled:opacity-50"
          >
            <X className="size-5" />
          </button>
        </div>

        <form onSubmit={submit} className="space-y-3 p-5">
          <label className={labelClass}>
            <span>Nombre de visualización</span>
            <input
              autoFocus
              required
              maxLength={200}
              value={displayName}
              onChange={(event) => setDisplayName(event.target.value)}
              placeholder="Ej. Productora Sur Cine"
              className={fieldClass}
            />
          </label>

          <label className={labelClass}>
            <span>Correo electrónico</span>
            <input
              required
              type="email"
              maxLength={320}
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              placeholder="cliente@empresa.com"
              className={fieldClass}
            />
          </label>

          <label className={labelClass}>
            <span>Teléfono</span>
            <input
              required
              type="tel"
              maxLength={50}
              value={phone}
              onChange={(event) => setPhone(event.target.value)}
              placeholder="+54 11 5555-5555"
              className={fieldClass}
            />
          </label>

          <label className={labelClass}>
            <span>Número de documento</span>
            <input
              required
              maxLength={100}
              value={documentNumber}
              onChange={(event) => setDocumentNumber(event.target.value)}
              placeholder="DNI, CUIT o pasaporte"
              className={fieldClass}
            />
          </label>

          {error ? (
            <p
              role="alert"
              className="rounded-lg bg-destructive/8 px-3 py-2 text-xs text-destructive"
            >
              {error}
            </p>
          ) : null}

          <div className="flex justify-end gap-2 pt-1">
            <Button
              type="button"
              variant="outline"
              onClick={close}
              disabled={saving}
            >
              Cancelar
            </Button>
            <Button type="submit" disabled={saving}>
              {saving ? <Loader2 className="animate-spin" /> : null}
              {saving ? "Guardando…" : "Crear cliente"}
            </Button>
          </div>
        </form>
      </div>
    </div>,
    document.body,
  )
}
