"use client"

import { useState } from "react"
import Link from "next/link"
import { ArrowLeft, CheckCircle2, Loader2 } from "lucide-react"
import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { clientsApi, type ClientOption, type CreateClientInput } from "@/lib/clients-api"

const fieldClass =
  "h-10 w-full rounded-lg border border-border bg-card px-3 text-sm text-foreground outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/40"

function messageOf(cause: unknown) {
  return cause instanceof Error ? cause.message : "No se pudo crear el cliente."
}

export function ClientCreationForm() {
  const [values, setValues] = useState<CreateClientInput>({
    displayName: "",
    email: "",
    phone: "",
    documentNumber: "",
  })
  const [created, setCreated] = useState<ClientOption | null>(null)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState("")

  function update(field: keyof CreateClientInput, value: string) {
    setValues((current) => ({ ...current, [field]: value }))
  }

  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setSaving(true)
    setError("")
    try {
      setCreated(await clientsApi.create({
        displayName: values.displayName.trim(),
        email: values.email.trim(),
        phone: values.phone.trim(),
        documentNumber: values.documentNumber.trim(),
      }))
    } catch (cause) {
      setError(messageOf(cause))
    } finally {
      setSaving(false)
    }
  }

  if (created) {
    return (
      <Card className="space-y-4 p-6">
        <p role="status" className="flex items-center gap-2 text-sm font-medium text-foreground">
          <CheckCircle2 className="size-5 text-verde" />
          Cliente creado: {created.displayName}
        </p>
        <div className="flex flex-wrap gap-2">
          <Link href="/admin/alquileres/nuevo">
            <Button>Crear un alquiler</Button>
          </Link>
          <Link href="/admin">
            <Button variant="outline">Volver al panel</Button>
          </Link>
        </div>
      </Card>
    )
  }

  return (
    <Card className="p-5 sm:p-6">
      <form onSubmit={submit} className="space-y-4">
        <label className="block space-y-1.5 text-sm font-medium text-foreground">
          Nombre y apellido / Razón social
          <input
            required
            maxLength={200}
            autoComplete="name"
            value={values.displayName}
            onChange={(event) => update("displayName", event.target.value)}
            className={fieldClass}
          />
        </label>
        <label className="block space-y-1.5 text-sm font-medium text-foreground">
          Correo electrónico
          <input
            required
            type="email"
            maxLength={320}
            autoComplete="email"
            value={values.email}
            onChange={(event) => update("email", event.target.value)}
            className={fieldClass}
          />
        </label>
        <label className="block space-y-1.5 text-sm font-medium text-foreground">
          Teléfono
          <input
            required
            type="tel"
            maxLength={50}
            autoComplete="tel"
            value={values.phone}
            onChange={(event) => update("phone", event.target.value)}
            className={fieldClass}
          />
        </label>
        <label className="block space-y-1.5 text-sm font-medium text-foreground">
          Número de documento
          <input
            required
            maxLength={100}
            value={values.documentNumber}
            onChange={(event) => update("documentNumber", event.target.value)}
            placeholder="DNI, CUIT o pasaporte"
            className={fieldClass}
          />
        </label>
        {error ? (
          <p role="alert" className="rounded-lg border border-destructive/30 bg-destructive/8 px-3 py-2 text-sm text-destructive">
            {error}
          </p>
        ) : null}
        <div className="flex flex-wrap justify-between gap-2 pt-2">
          <Link href="/admin">
            <Button type="button" variant="outline">
              <ArrowLeft />
              Volver
            </Button>
          </Link>
          <Button type="submit" disabled={saving}>
            {saving ? <Loader2 className="animate-spin" /> : null}
            {saving ? "Guardando..." : "Crear cliente"}
          </Button>
        </div>
      </form>
    </Card>
  )
}
