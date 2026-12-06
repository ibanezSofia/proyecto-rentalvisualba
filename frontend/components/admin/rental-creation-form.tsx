"use client"

import { useEffect, useMemo, useState } from "react"
import Link from "next/link"
import { ArrowLeft, CheckCircle2, Loader2, Search } from "lucide-react"
import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { clientsApi, type ClientOption } from "@/lib/clients-api"
import { formatARS } from "@/lib/data"
import { inventoryApi, type EquipmentAvailability } from "@/lib/inventory-api"
import type { InventoryItem } from "@/lib/inventory-types"
import { rentalsApi, type ActiveRental } from "@/lib/rentals-api"

const fieldClass =
  "h-10 w-full rounded-lg border border-border bg-card px-3 text-sm text-foreground outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/40"

function localDateValue(date: Date) {
  return [
    date.getFullYear(),
    String(date.getMonth() + 1).padStart(2, "0"),
    String(date.getDate()).padStart(2, "0"),
  ].join("-")
}

function addDays(date: Date, count: number) {
  const result = new Date(date)
  result.setDate(result.getDate() + count)
  return result
}

function rentalDays(startDate: string, endDate: string) {
  if (!startDate || !endDate) return 0
  const start = Date.parse(`${startDate}T00:00:00Z`)
  const end = Date.parse(`${endDate}T00:00:00Z`)
  return Math.floor((end - start) / 86_400_000) + 1
}

function messageOf(cause: unknown, fallback: string) {
  return cause instanceof Error ? cause.message : fallback
}

export function RentalCreationForm() {
  const today = localDateValue(new Date())
  const [clients, setClients] = useState<ClientOption[]>([])
  const [equipment, setEquipment] = useState<InventoryItem[]>([])
  const [clientLoading, setClientLoading] = useState(true)
  const [equipmentLoading, setEquipmentLoading] = useState(true)
  const [clientError, setClientError] = useState("")
  const [equipmentError, setEquipmentError] = useState("")
  const [clientId, setClientId] = useState("")
  const [startDate, setStartDate] = useState(today)
  const [endDate, setEndDate] = useState(localDateValue(addDays(new Date(), 1)))
  const [selectedIds, setSelectedIds] = useState<string[]>([])
  const [search, setSearch] = useState("")
  const [availability, setAvailability] = useState<Record<string, EquipmentAvailability>>({})
  const [availabilityLoading, setAvailabilityLoading] = useState(false)
  const [availabilityError, setAvailabilityError] = useState("")
  const [saving, setSaving] = useState(false)
  const [submitError, setSubmitError] = useState("")
  const [created, setCreated] = useState<ActiveRental | null>(null)

  useEffect(() => {
    let active = true
    clientsApi.list()
      .then((result) => {
        if (active) setClients(result)
      })
      .catch((cause: unknown) => {
        if (active) setClientError(messageOf(cause, "No se pudieron cargar los clientes."))
      })
      .finally(() => {
        if (active) setClientLoading(false)
      })
    inventoryApi.listAll()
      .then((result) => {
        if (active) setEquipment(result.filter((item) => item.itemType === "EQUIPMENT"))
      })
      .catch((cause: unknown) => {
        if (active) setEquipmentError(messageOf(cause, "No se pudo cargar el inventario."))
      })
      .finally(() => {
        if (active) setEquipmentLoading(false)
      })
    return () => {
      active = false
    }
  }, [])

  useEffect(() => {
    if (equipmentLoading || equipment.length === 0 || !startDate || !endDate || endDate < startDate) {
      setAvailability({})
      setAvailabilityError("")
      setAvailabilityLoading(false)
      return
    }
    let active = true
    setAvailabilityLoading(true)
    setAvailabilityError("")
    inventoryApi.checkAvailability(
      startDate,
      endDate,
      equipment.map((item) => item.id),
    )
      .then((result) => {
        if (active) {
          setAvailability(Object.fromEntries(result.items.map((item) => [item.itemId, item])))
        }
      })
      .catch((cause: unknown) => {
        if (active) {
          setAvailability({})
          setAvailabilityError(messageOf(cause, "No se pudo comprobar la disponibilidad."))
        }
      })
      .finally(() => {
        if (active) setAvailabilityLoading(false)
      })
    return () => {
      active = false
    }
  }, [equipment, equipmentLoading, startDate, endDate])

  const selectedEquipment = useMemo(
    () => equipment.filter((item) => selectedIds.includes(item.id)),
    [equipment, selectedIds],
  )
  const days = rentalDays(startDate, endDate)
  const total = selectedEquipment.reduce((sum, item) => sum + item.dailyPrice, 0) * days
  const query = search.trim().toLocaleLowerCase("es")
  const filteredEquipment = equipment.filter((item) =>
    !query || item.name.toLocaleLowerCase("es").includes(query) || item.code.toLocaleLowerCase("es").includes(query),
  )
  const unavailableSelected = selectedEquipment.filter((item) => !availability[item.id]?.available)
  const canSubmit = Boolean(
    clientId
    && selectedIds.length > 0
    && days > 0
    && startDate >= today
    && !clientLoading
    && !equipmentLoading
    && !availabilityLoading
    && !availabilityError
    && unavailableSelected.length === 0
    && !saving,
  )

  function toggleEquipment(id: string) {
    setSelectedIds((current) =>
      current.includes(id) ? current.filter((value) => value !== id) : [...current, id],
    )
  }

  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!canSubmit) return
    setSaving(true)
    setSubmitError("")
    try {
      setCreated(await rentalsApi.create({ clientId, startDate, endDate, equipmentIds: selectedIds }))
    } catch (cause) {
      setSubmitError(messageOf(cause, "No se pudo crear el alquiler."))
    } finally {
      setSaving(false)
    }
  }

  if (created) {
    return (
      <Card className="space-y-4 p-6">
        <p role="status" className="flex items-center gap-2 text-sm font-medium text-foreground">
          <CheckCircle2 className="size-5 text-verde" />
          Alquiler creado correctamente para {created.clientName}.
        </p>
        <p className="text-sm text-muted-foreground">
          {created.equipment.map((item) => item.name).join(", ")} · Total {formatARS(created.totalAmount)}
        </p>
        <div className="flex flex-wrap gap-2">
          <Link href="/admin/alquileres">
            <Button>Ver alquileres</Button>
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
      <form onSubmit={submit} className="space-y-5">
        <div className="grid gap-4 sm:grid-cols-3">
          <label className="space-y-1.5 text-sm font-medium text-foreground sm:col-span-1">
            Cliente
            <select
              required
              value={clientId}
              onChange={(event) => setClientId(event.target.value)}
              disabled={clientLoading || clients.length === 0}
              className={fieldClass}
            >
              <option value="">
                {clientLoading ? "Cargando clientes..." : "Seleccioná un cliente"}
              </option>
              {clients.map((client) => (
                <option key={client.id} value={client.id}>
                  {client.displayName} · {client.email ?? client.documentNumber}
                </option>
              ))}
            </select>
            {clientError ? <span role="alert" className="block text-xs text-destructive">{clientError}</span> : null}
            {!clientLoading && !clientError && clients.length === 0 ? (
              <Link className="block text-xs font-semibold text-verde hover:underline" href="/admin/clientes/nuevo">
                Crear un cliente primero
              </Link>
            ) : null}
          </label>
          <label className="space-y-1.5 text-sm font-medium text-foreground">
            Fecha de inicio
            <input
              required
              type="date"
              min={today}
              value={startDate}
              onChange={(event) => {
                setStartDate(event.target.value)
                if (endDate < event.target.value) setEndDate(event.target.value)
              }}
              className={fieldClass}
            />
          </label>
          <label className="space-y-1.5 text-sm font-medium text-foreground">
            Fecha de devolución
            <input
              required
              type="date"
              min={startDate || today}
              value={endDate}
              onChange={(event) => setEndDate(event.target.value)}
              className={fieldClass}
            />
          </label>
        </div>

        <section className="space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <h2 className="text-sm font-semibold text-foreground">Equipos</h2>
              <p className="text-xs text-muted-foreground">La disponibilidad se comprueba para el período elegido.</p>
            </div>
            <div className="relative w-full sm:max-w-xs">
              <Search className="pointer-events-none absolute left-2.5 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
              <input
                aria-label="Buscar equipos"
                value={search}
                onChange={(event) => setSearch(event.target.value)}
                placeholder="Buscar por nombre o código"
                className={`${fieldClass} pl-8`}
              />
            </div>
          </div>

          {equipmentError ? <p role="alert" className="text-sm text-destructive">{equipmentError}</p> : null}
          {availabilityError ? <p role="alert" className="text-sm text-destructive">{availabilityError}</p> : null}
          {availabilityLoading ? (
            <p role="status" className="text-sm text-muted-foreground">Consultando disponibilidad...</p>
          ) : null}
          {!equipmentLoading && !equipmentError && equipment.length === 0 ? (
            <p className="rounded-lg border border-dashed border-border p-4 text-sm text-muted-foreground">No hay equipos disponibles en el inventario.</p>
          ) : null}
          <div className="max-h-80 overflow-y-auto rounded-lg border border-border">
            {filteredEquipment.map((item) => {
              const checked = selectedIds.includes(item.id)
              const status = availability[item.id]
              const available = status?.available === true
              return (
                <label
                  key={item.id}
                  className={`flex items-start gap-3 border-b border-border px-3 py-3 last:border-b-0 ${
                    available || checked ? "cursor-pointer hover:bg-muted/40" : "cursor-not-allowed opacity-60"
                  }`}
                >
                  <input
                    type="checkbox"
                    checked={checked}
                    disabled={!available && !checked || availabilityLoading || !status}
                    onChange={() => toggleEquipment(item.id)}
                    className="mt-1 size-4"
                  />
                  <span className="min-w-0 flex-1">
                    <span className="flex flex-wrap items-center justify-between gap-2">
                      <span className="font-medium text-foreground">{item.name}</span>
                      <span className={`text-xs ${available ? "text-verde" : "text-muted-foreground"}`}>
                        {availabilityLoading ? "Verificando..." : available ? "Disponible" : status?.issues.flatMap((issue) => issue.reasons).join(" ") || "No disponible"}
                      </span>
                    </span>
                    <span className="font-mono text-xs text-muted-foreground">{item.code} · {formatARS(item.dailyPrice)} por día</span>
                  </span>
                </label>
              )
            })}
            {!equipmentLoading && filteredEquipment.length === 0 ? (
              <p className="p-4 text-center text-sm text-muted-foreground">No hay equipos que coincidan con la búsqueda.</p>
            ) : null}
          </div>
          {unavailableSelected.length > 0 ? (
            <p role="alert" className="text-xs text-destructive">
              Cambiaron las fechas y algunos equipos seleccionados ya no están disponibles. Quitalos o elegí otro período.
            </p>
          ) : null}
        </section>

        <div className="rounded-lg bg-muted/50 px-4 py-3">
          <p className="text-xs text-muted-foreground">
            {days > 0 ? `${days} ${days === 1 ? "día" : "días"} · Total calculado con las tarifas vigentes` : "Seleccioná un período válido."}
          </p>
          <p className="mt-1 font-display text-xl font-bold text-foreground">{formatARS(total)}</p>
        </div>

        {submitError ? <p role="alert" className="rounded-lg border border-destructive/30 bg-destructive/8 px-3 py-2 text-sm text-destructive">{submitError}</p> : null}

        <div className="flex flex-wrap justify-between gap-2">
          <Link href="/admin/alquileres">
            <Button type="button" variant="outline"><ArrowLeft /> Volver</Button>
          </Link>
          <Button type="submit" disabled={!canSubmit}>
            {saving ? <Loader2 className="animate-spin" /> : null}
            {saving ? "Creando alquiler..." : "Crear alquiler"}
          </Button>
        </div>
      </form>
    </Card>
  )
}
