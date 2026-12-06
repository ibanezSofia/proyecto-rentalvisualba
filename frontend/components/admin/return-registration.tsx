"use client"

import { useCallback, useEffect, useState } from "react"
import { AlertTriangle, CalendarDays, CheckCircle2, MapPin, PackageCheck, RotateCcw, Wrench } from "lucide-react"
import { Badge } from "@/components/ui/badge"
import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { formatARS } from "@/lib/data"
import { returnsApi, type AssignedReturn, type CheckInResult, type ReturnCalendarEvent } from "@/lib/returns-api"
import type { LocationStatus, LocationZone, TechnicalStatus } from "@/lib/inventory-types"

type Checklist = {
  functioning: boolean
  accessoriesComplete: boolean
  newPhysicalDamage: boolean
  observations: string
}

const initialChecklist: Checklist = {
  functioning: true,
  accessoriesComplete: true,
  newPhysicalDamage: false,
  observations: "",
}

function messageOf(cause: unknown, fallback: string) {
  return cause instanceof Error ? cause.message : fallback
}

function formatDate(value: string) {
  return new Date(`${value}T00:00:00`).toLocaleDateString("es-AR")
}

export function ReturnRegistration() {
  const [assigned, setAssigned] = useState<AssignedReturn[]>([])
  const [zones, setZones] = useState<LocationZone[]>([])
  const [selected, setSelected] = useState<AssignedReturn | null>(null)
  const [calendarEvents, setCalendarEvents] = useState<ReturnCalendarEvent[]>([])
  const [checklist, setChecklist] = useState<Checklist>(initialChecklist)
  const [received, setReceived] = useState(true)
  const [destinationStatus, setDestinationStatus] = useState<Exclude<LocationStatus, "RENTED">>("IN_DEPOT")
  const [technicalStatus, setTechnicalStatus] = useState<TechnicalStatus>("OPTIMAL")
  const [locationZoneId, setLocationZoneId] = useState("")
  const [result, setResult] = useState<CheckInResult | null>(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState("")
  const load = useCallback(async () => {
    setLoading(true)
    try {
      const [pendingReturns, availableZones] = await Promise.all([
        returnsApi.assigned(),
        returnsApi.locations(),
      ])
      setAssigned(pendingReturns)
      setZones(availableZones)
      setError("")
    } catch (cause) {
      setError(messageOf(cause, "No se pudieron cargar las devoluciones pendientes."))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    void load()
  }, [load])

  useEffect(() => {
    if (!selected) {
      setCalendarEvents([])
      return
    }
    let active = true
    returnsApi.calendar(selected.equipmentId)
      .then((events) => {
        if (active) setCalendarEvents(events)
      })
      .catch((cause) => {
        if (active) setError(messageOf(cause, "No se pudo cargar el calendario del equipo."))
      })
    return () => { active = false }
  }, [selected])

  const hasNegative = !checklist.functioning
    || !checklist.accessoriesComplete
    || checklist.newPhysicalDamage

  function select(item: AssignedReturn) {
    setSelected(item)
    setChecklist(initialChecklist)
    setReceived(true)
    setDestinationStatus("IN_DEPOT")
    setTechnicalStatus("OPTIMAL")
    setLocationZoneId(item.suggestedZoneId)
    setResult(null)
    setError("")
  }

  function updateChecklist(key: keyof Omit<Checklist, "observations">, value: boolean) {
    const next = { ...checklist, [key]: value }
    setChecklist(next)
    const hasIssue = !next.functioning || !next.accessoriesComplete || next.newPhysicalDamage
    setDestinationStatus(hasIssue ? "IN_WORKSHOP" : "IN_DEPOT")
    setTechnicalStatus(hasIssue ? "UNDER_TECHNICAL_REVIEW" : "OPTIMAL")
  }

  async function submit(event: React.FormEvent) {
    event.preventDefault()
    if (!selected) return
    if (received && (hasNegative || destinationStatus === "IN_WORKSHOP") && !checklist.observations.trim()) {
      setError(destinationStatus === "IN_WORKSHOP"
        ? "Indica el motivo de derivación al taller."
        : "Las observaciones son obligatorias cuando alguna respuesta es negativa.")
      return
    }

    setSaving(true)
    setError("")
    try {
      const checked = await returnsApi.checkIn(selected.returnId, {
        received,
        ...(received ? {
          functioning: checklist.functioning,
          accessoriesComplete: checklist.accessoriesComplete,
          newPhysicalDamage: checklist.newPhysicalDamage,
          destinationStatus,
          technicalStatus,
          locationZoneId: destinationStatus === "IN_DEPOT" ? locationZoneId : undefined,
        } : {}),
        observations: checklist.observations.trim() || undefined,
      })
      setResult(checked)
      setSelected(null)
      setChecklist(initialChecklist)
      setCalendarEvents([])
      await load()
    } catch (cause) {
      setError(messageOf(cause, "No se pudo registrar la devolución."))
    } finally {
      setSaving(false)
    }
  }

  if (loading) {
    return (
      <div className="grid place-items-center py-16">
        <span className="size-8 animate-spin rounded-full border-2 border-border border-t-verde" />
      </div>
    )
  }

  return (
    <div className="space-y-5">
      {error && (
        <p role="alert" className="rounded-lg border border-destructive/30 bg-destructive/8 px-4 py-3 text-sm text-destructive">
          {error}
        </p>
      )}

      {result && (
        <p className="flex items-start gap-2 rounded-lg border border-verde/40 bg-verde/10 px-4 py-3 text-sm text-foreground">
          <CheckCircle2 className="mt-0.5 size-4 shrink-0 text-verde" />
          <span>
            {result.received
              ? <>Recepción confirmada para <strong>{result.equipmentCode}</strong>: {result.locationStatusLabel} / {result.technicalStatusLabel}. {result.lateFeeFinalized ? "Recargo final del alquiler:" : "Recargo estimado acumulado:"} <strong>{formatARS(result.rentalLateFeeAmount)}</strong>.</>
              : <>Se registró que <strong>{result.equipmentCode}</strong> no fue recibido. El alquiler permanece pendiente.</>}
          </span>
        </p>
      )}

      {assigned.length === 0 ? (
        <p className="rounded-xl border border-dashed border-border bg-card py-12 text-center text-sm text-muted-foreground">
          No hay mercadería alquilada pendiente de recepción.
        </p>
      ) : (
        <div className="grid gap-3 sm:grid-cols-2">
          {assigned.map((item) => {
            const active = selected?.returnId === item.returnId
            return (
              <button
                key={item.returnId}
                type="button"
                onClick={() => select(item)}
                className={`rounded-xl border p-4 text-left transition-colors ${
                  active
                    ? "border-verde bg-verde/8"
                    : "border-border bg-card hover:bg-muted/50"
                }`}
              >
                <span className="flex items-center justify-between gap-2">
                  <span className="font-mono text-xs text-muted-foreground">
                    {item.equipmentCode}
                  </span>
                  <Badge tone={active ? "verde" : "gris"}>
                    <PackageCheck className="size-3.5" />
                    Pendiente
                  </Badge>
                </span>
                <span className="mt-1 block font-display text-sm font-semibold text-foreground">
                  {item.equipmentName}
                </span>
                <span className="mt-1 block text-xs text-muted-foreground">
                  Recepción prevista: {formatDate(item.rentalEndDate)}
                </span>
              </button>
            )
          })}
        </div>
      )}

      {selected && (
        <Card className="p-5">
          <form onSubmit={submit} className="space-y-4">
            <div>
              <h2 className="font-display text-base font-semibold text-foreground">
                Recepción de mercadería
              </h2>
              <p className="text-xs text-muted-foreground">
                {selected.equipmentCode} · {selected.equipmentName}
              </p>
            </div>

            <fieldset className="space-y-2">
              <legend className="text-sm font-medium text-foreground">¿Recibiste el equipo?</legend>
              <div className="grid grid-cols-2 gap-2">
                <Choice label="Sí, recibido" checked={received} onClick={() => setReceived(true)} />
                <Choice label="No recibido" checked={!received} onClick={() => setReceived(false)} />
              </div>
            </fieldset>

            {received && <>
              <div className="space-y-2">
                <Check label="El equipo funciona correctamente" checked={checklist.functioning} onChange={(value) => updateChecklist("functioning", value)} />
                <Check label="Los accesorios están completos" checked={checklist.accessoriesComplete} onChange={(value) => updateChecklist("accessoriesComplete", value)} />
                <Check label="Presenta daños físicos nuevos" checked={checklist.newPhysicalDamage} onChange={(value) => updateChecklist("newPhysicalDamage", value)} />
              </div>

              <div className="grid gap-3 sm:grid-cols-2">
                <label className="flex flex-col gap-1.5 text-sm font-medium text-foreground">
                  Destino
                  <select value={destinationStatus} onChange={(event) => {
                    const value = event.target.value as Exclude<LocationStatus, "RENTED">
                    setDestinationStatus(value)
                    setTechnicalStatus(value === "IN_DEPOT" ? "OPTIMAL" : "UNDER_TECHNICAL_REVIEW")
                  }} className="h-10 rounded-lg border border-border bg-card px-3 text-sm">
                    <option value="IN_DEPOT" disabled={hasNegative}>Depósito</option>
                    <option value="IN_WORKSHOP">Taller</option>
                  </select>
                </label>
                <label className="flex flex-col gap-1.5 text-sm font-medium text-foreground">
                  Estado técnico
                  <select value={technicalStatus} onChange={(event) => setTechnicalStatus(event.target.value as TechnicalStatus)} className="h-10 rounded-lg border border-border bg-card px-3 text-sm">
                    {destinationStatus === "IN_DEPOT"
                      ? <option value="OPTIMAL">Óptimo</option>
                      : <><option value="UNDER_TECHNICAL_REVIEW">En revisión técnica</option><option value="IN_REPAIR">En reparación</option></>}
                  </select>
                </label>
              </div>

              {destinationStatus === "IN_DEPOT" ? (
                <label className="flex flex-col gap-1.5 text-sm font-medium text-foreground">
                  <span className="flex items-center gap-1.5"><MapPin className="size-4" /> Zona de guardado</span>
                  <select required value={locationZoneId} onChange={(event) => setLocationZoneId(event.target.value)} className="h-10 rounded-lg border border-border bg-card px-3 text-sm">
                    <option value="">Seleccionar zona</option>
                    {zones.map((item) => <option key={item.id} value={item.id}>{item.name}{item.id === selected.suggestedZoneId ? " · sugerida" : ""}</option>)}
                  </select>
                  <span className="text-xs font-normal text-muted-foreground">Sugerencia actual: {selected.suggestedZoneName}</span>
                </label>
              ) : (
                <p className="flex items-start gap-2 rounded-lg bg-muted px-3 py-2 text-xs text-muted-foreground">
                  <Wrench className="mt-0.5 size-3.5 shrink-0" />
                  El equipo quedará en taller y no estará disponible para alquiler.
                </p>
              )}
            </>}

            <label className="flex flex-col gap-1.5 text-sm font-medium text-foreground">
              Observaciones {received && (hasNegative || destinationStatus === "IN_WORKSHOP") && <span className="text-destructive">(obligatorias)</span>}
              <textarea
                value={checklist.observations}
                onChange={(event) => setChecklist((current) => ({ ...current, observations: event.target.value }))}
                maxLength={1000}
                rows={3}
                placeholder={received ? "Estado, accesorios, daños o motivo de taller." : "Motivo por el que no se recibió."}
                className="rounded-lg border border-border bg-card px-3 py-2 text-sm text-foreground outline-none placeholder:text-muted-foreground focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/40"
              />
            </label>

            {received && hasNegative && (
              <p className="flex items-start gap-2 rounded-lg bg-muted px-3 py-2 text-xs text-muted-foreground">
                <AlertTriangle className="mt-0.5 size-3.5 shrink-0" />
                Por el estado registrado, el equipo debe enviarse al taller.
              </p>
            )}

            <section aria-label="Calendario del equipo" className="border-t border-border pt-4">
              <h3 className="flex items-center gap-2 text-sm font-semibold text-foreground"><CalendarDays className="size-4" /> Calendario del equipo</h3>
              {calendarEvents.length === 0 ? (
                <p className="mt-2 text-xs text-muted-foreground">Sin eventos anteriores.</p>
              ) : (
                <ol className="mt-2 space-y-2">
                  {calendarEvents.map((event) => (
                    <li key={event.eventId} className="flex flex-wrap items-start justify-between gap-x-4 gap-y-1 border-l-2 border-border pl-3 text-xs">
                      <span className="font-medium text-foreground">{calendarEventLabel(event)}</span>
                      <time className="text-muted-foreground">{formatDate(event.date)}</time>
                      <span className="basis-full text-muted-foreground">{event.locationZoneName ?? event.locationStatus ?? ""}{event.technicalStatus ? ` · ${event.technicalStatus}` : ""}{event.observations ? ` · ${event.observations}` : ""}</span>
                    </li>
                  ))}
                </ol>
              )}
            </section>

            <div className="flex gap-2">
              <Button
                type="button"
                variant="outline"
                className="flex-1"
                onClick={() => setSelected(null)}
                disabled={saving}
              >
                Cancelar
              </Button>
              <Button type="submit" className="flex-1" disabled={saving}>
                <RotateCcw />
                {saving ? "Registrando..." : received ? "Confirmar recepción" : "Registrar no recibido"}
              </Button>
            </div>
          </form>
        </Card>
      )}
    </div>
  )
}

function calendarEventLabel(event: ReturnCalendarEvent) {
  if (event.eventType === "RETURN_DUE") return "Devolución prevista"
  if (event.eventType === "RETURN_NOT_RECEIVED") return "No recibido"
  return "Recepción confirmada"
}

function Choice({ label, checked, onClick }: { label: string; checked: boolean; onClick: () => void }) {
  return (
    <button type="button" aria-pressed={checked} onClick={onClick} className={`min-h-10 rounded-lg border px-3 py-2 text-sm font-medium transition-colors ${checked ? "border-verde bg-verde/10 text-foreground" : "border-border bg-card text-muted-foreground hover:bg-muted"}`}>
      {label}
    </button>
  )
}

function Check({
  label,
  checked,
  onChange,
}: {
  label: string
  checked: boolean
  onChange: (value: boolean) => void
}) {
  return (
    <label className="flex items-center gap-2 rounded-lg border border-border px-3 py-2 text-sm text-foreground">
      <input
        type="checkbox"
        checked={checked}
        onChange={(event) => onChange(event.target.checked)}
        className="size-4 accent-verde"
      />
      {label}
    </label>
  )
}
