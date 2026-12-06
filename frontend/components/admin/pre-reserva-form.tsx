"use client"

import { useEffect, useMemo, useRef, useState } from "react"
import { Loader2, Plus, Search, X } from "lucide-react"
import { Badge } from "@/components/ui/badge"
import { Button } from "@/components/ui/button"
import { CalendarioRango, type RangoFechas } from "@/components/ui/calendario-rango"
import { NewClientDialog } from "@/components/admin/new-client-dialog"
import type { ClientOption } from "@/lib/clients-api"
import { formatARS } from "@/lib/data"
import {
  diasDeRenta,
  horarioDelDia,
  hoyInicio,
  sinHorarioParaRetiro,
  toISODate,
  type EstadoDia,
} from "@/lib/horarios"
import type { InventoryItem, KitItem } from "@/lib/inventory-types"
import {
  itemKey,
  type PreReserva,
  type PreReservaDraft,
  type PreReservaItem,
  type PreReservaItemType,
} from "@/lib/pre-reservas"
import {
  buildReservationRanges,
  equipmentAvailability,
  kitAvailability,
  parseFecha,
  type Availability,
} from "@/lib/pre-reserva-availability"
import { cn } from "@/lib/utils"

const fieldClass =
  "h-9 w-full rounded-lg border border-border bg-card px-3 text-sm outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/40"

const labelClass = "space-y-1 text-xs font-medium text-muted-foreground"

function toISOValue(value: string) {
  const date = parseFecha(value)
  return date ? toISODate(date) : null
}

type Selectable = {
  key: string
  id: string
  itemType: PreReservaItemType
  name: string
  code: string
  kind: "Equipo" | "Kit"
  price: number
  availability: Availability
}

function OptionRow({
  option,
  checked,
  onToggle,
}: {
  option: Selectable
  checked: boolean
  onToggle: () => void
}) {
  const disabled = !option.availability.available && !checked
  return (
    <label
      className={cn(
        "flex items-start gap-3 border-b border-border px-3 py-2.5 last:border-b-0",
        disabled ? "cursor-not-allowed opacity-60" : "cursor-pointer hover:bg-muted/40",
      )}
    >
      <input
        type="checkbox"
        className="mt-1 size-4 shrink-0"
        checked={checked}
        disabled={disabled}
        onChange={onToggle}
      />
      <span className="min-w-0 flex-1">
        <span className="flex flex-wrap items-center gap-1.5">
          <span className="text-sm font-medium text-foreground">{option.name}</span>
          <span className="font-mono text-[11px] text-muted-foreground">{option.code}</span>
          <Badge
            tone={option.availability.tone}
            className="ml-auto whitespace-normal text-left"
          >
            {option.availability.reason}
          </Badge>
        </span>
        <span className="text-[11px] text-muted-foreground">
          {option.kind} - {formatARS(option.price)} por dia
        </span>
      </span>
    </label>
  )
}

export function PreReservaForm({
  initial,
  initialItems,
  items,
  kits,
  clients,
  reservas,
  editingId,
  inventoryLoading,
  inventoryError,
  clientsLoading,
  clientsError,
  saving,
  submitError,
  submitLabel,
  onCancel,
  onSave,
}: {
  initial: PreReservaDraft
  initialItems?: PreReservaItem[]
  items: InventoryItem[]
  kits: KitItem[]
  clients: ClientOption[]
  reservas: PreReserva[]
  editingId?: string
  inventoryLoading: boolean
  inventoryError: string
  clientsLoading: boolean
  clientsError: string
  saving: boolean
  submitError: string
  submitLabel: string
  onCancel: () => void
  onSave: (draft: PreReservaDraft) => void | Promise<void>
}) {
  const [clientId, setClientId] = useState(initial.clientId)
  const [clientOptions, setClientOptions] = useState(clients)
  const [newClientOpen, setNewClientOpen] = useState(false)
  const [selected, setSelected] = useState<string[]>(
    initial.equipmentIds.map((id) => itemKey({ itemType: "EQUIPMENT", itemId: id })),
  )
  const [search, setSearch] = useState("")
  const [rango, setRango] = useState<RangoFechas>({
    inicio: toISOValue(initial.fechaInicio),
    fin: toISOValue(initial.fechaDevolucion),
  })
  const [total, setTotal] = useState(String(initial.total))

  useEffect(() => setClientOptions(clients), [clients])

  const selectedClient = clientOptions.find((client) => client.id === clientId)
  const cliente = selectedClient?.displayName ?? initial.cliente
  const contacto = selectedClient?.email ?? initial.contacto

  const start = useMemo(
    () => (rango.inicio ? parseFecha(rango.inicio) : null),
    [rango.inicio],
  )
  const end = useMemo(
    () => (rango.fin ? parseFecha(rango.fin) : null),
    [rango.fin],
  )
  const ranges = useMemo(
    () => buildReservationRanges(reservas, editingId),
    [reservas, editingId],
  )

  const initialByKey = useMemo(
    () => new Map((initialItems ?? []).map((item) => [
      itemKey({ itemType: "EQUIPMENT", itemId: item.id }),
      item,
    ])),
    [initialItems],
  )

  const selectable = useMemo<Selectable[]>(() => {
    const itemsById = new Map(items.map((item) => [item.id, item]))
    const equipment = items
      .filter((item) => item.itemType === "EQUIPMENT")
      .map((item) => ({
        key: itemKey({ itemType: "EQUIPMENT", itemId: item.id }),
        id: item.id,
        itemType: "EQUIPMENT" as const,
        name: item.name,
        code: item.code,
        kind: "Equipo" as const,
        price: item.dailyPrice,
        availability: equipmentAvailability(item, { start, end, ranges }),
      }))
    const kitOptions = kits.map((kit) => ({
      key: itemKey({ itemType: "KIT", itemId: kit.id }),
      id: kit.id,
      itemType: "KIT" as const,
      name: kit.name,
      code: kit.kitCode,
      kind: "Kit" as const,
      price: kit.dailyPrice,
      availability: kitAvailability(kit, itemsById, { start, end, ranges }),
    }))
    return [...equipment, ...kitOptions]
  }, [items, kits, start, end, ranges])

  const selectedDetails = useMemo(
    () =>
      selected.map((key) => ({
        key,
        option: selectable.find((candidate) => candidate.key === key),
        fallback: initialByKey.get(key),
      })),
    [selected, selectable, initialByKey],
  )

  const dias = useMemo(
    () => diasDeRenta(rango.inicio ?? "", rango.fin ?? ""),
    [rango.inicio, rango.fin],
  )
  const precioPorDia = useMemo(
    () =>
      selectedDetails.reduce(
        (sum, { option, fallback }) =>
          sum + (option?.price ?? fallback?.dailyPrice ?? 0),
        0,
      ),
    [selectedDetails],
  )
  const totalSugerido = dias * precioPorDia

  const autoCalculado = useRef(false)
  useEffect(() => {
    if (inventoryLoading) return
    if (!autoCalculado.current) {
      autoCalculado.current = true
      if (editingId) return
    }
    if (selected.length === 0) {
      setTotal("0")
      return
    }
    if (precioPorDia > 0 && dias > 0) {
      setTotal(String(totalSugerido))
    }
  }, [inventoryLoading, editingId, selected, precioPorDia, dias, totalSugerido])

  const query = search.trim().toLowerCase()
  const matches = (option: Selectable) =>
    !query ||
    option.name.toLowerCase().includes(query) ||
    option.code.toLowerCase().includes(query)

  const equipmentOptions = selectable.filter(
    (option) => option.kind === "Equipo" && matches(option),
  )
  const kitOptions = selectable.filter(
    (option) => option.kind === "Kit" && matches(option),
  )

  const unavailableSelected = selectedDetails.filter(
    ({ option }) => option !== undefined && !option.availability.available,
  )
  const unresolvedSelected = selectedDetails
    .filter(({ option, fallback }) => option === undefined && fallback === undefined)
    .map(({ key }) => key)
  const hasLegacySelected =
    !inventoryLoading && selectedDetails.some(({ option }) => option === undefined)
  const selectedEquipmentIds = [...new Set(selectedDetails.flatMap(({ option, fallback }) => {
    if (option?.itemType === "EQUIPMENT") return [option.id]
    if (option?.itemType === "KIT") {
      const kit = kits.find((candidate) => candidate.id === option.id)
      return kit?.components.map((component) => component.equipmentId) ?? []
    }
    return fallback ? [fallback.id] : []
  }))]

  function toggle(key: string) {
    setSelected((prev) =>
      prev.includes(key) ? prev.filter((value) => value !== key) : [...prev, key],
    )
  }

  function handleClientCreated(client: ClientOption) {
    setClientOptions((prev) => {
      const next = prev.filter((item) => item.id !== client.id)
      next.push(client)
      return next.sort((a, b) => a.displayName.localeCompare(b.displayName, "es"))
    })
    setClientId(client.id)
  }

  function disponibilidadDia(dia: Date): EstadoDia {
    if (dia < hoyInicio()) return "pasado"
    if (sinHorarioParaRetiro(dia)) return "pasado"
    if (!horarioDelDia(dia)) return "cerrado"
    if (selected.length === 0) return "disponible"
    const itemsById = new Map(items.map((item) => [item.id, item]))
    for (const key of selected) {
      const option = selectable.find((candidate) => candidate.key === key)
      if (!option) continue
      if (option.itemType === "EQUIPMENT") {
        const equipment = items.find(
          (item) => item.itemType === "EQUIPMENT" && item.id === option.id,
        )
        if (
          equipment &&
          !equipmentAvailability(equipment, { start: dia, end: dia, ranges })
            .available
        ) {
          return "ocupado"
        }
        continue
      }
      const kit = kits.find((item) => item.id === option.id)
      if (
        kit &&
        !kitAvailability(kit, itemsById, { start: dia, end: dia, ranges }).available
      ) {
        return "ocupado"
      }
    }
    return "disponible"
  }

  const conflicto = unavailableSelected.length > 0
  const canSubmit =
    !inventoryLoading &&
    !clientsLoading &&
    !clientsError &&
    !saving &&
    clientId.length > 0 &&
    selected.length > 0 &&
    unresolvedSelected.length === 0 &&
    rango.inicio !== null &&
    rango.fin !== null

  const submit = (event: React.FormEvent) => {
    event.preventDefault()
    if (!canSubmit || !rango.inicio || !rango.fin) return
    void onSave({
      clientId,
      cliente,
      contacto,
      equipos: selectedDetails.map(
        ({ option, fallback }) => option?.name ?? fallback?.name ?? "",
      ).filter(Boolean),
      equipmentIds: selectedEquipmentIds,
      fechaInicio: rango.inicio,
      fechaDevolucion: rango.fin,
      total: Math.max(0, Number(total.replace(",", ".")) || 0),
      disponibilidad: conflicto ? "CONFLICTO" : "OK",
    })
  }

  return (
    <>
      <form onSubmit={submit} className="space-y-4">
      <div className="grid gap-3 sm:grid-cols-2">
        <div className={labelClass}>
          <label htmlFor="pre-reserva-client">Cliente</label>
          <div className="flex gap-2">
            <select
              id="pre-reserva-client"
              required
              value={clientId}
              onChange={(event) => setClientId(event.target.value)}
              disabled={clientsLoading || saving}
              className={cn(fieldClass, "min-w-0 flex-1")}
            >
              <option value="">
                {clientsLoading
                  ? "Cargando clientes…"
                  : clients.length === 0
                    ? "No hay clientes disponibles"
                    : "Seleccioná un cliente"}
              </option>
              {clientOptions.map((client) => (
                <option key={client.id} value={client.id}>
                  {client.displayName}
                  {client.email ? ` · ${client.email}` : ""}
                </option>
              ))}
            </select>
            <Button
              type="button"
              variant="outline"
              size="icon"
              onClick={() => setNewClientOpen(true)}
              disabled={clientsLoading || saving}
              aria-label="Nuevo cliente"
              title="Nuevo cliente"
            >
              <Plus />
            </Button>
          </div>
          {clientsError ? (
            <span className="block text-[11px] font-normal text-destructive">
              {clientsError}
            </span>
          ) : null}
        </div>
        <div className={labelClass}>
          <span>Contacto del cliente</span>
          <p className="flex h-9 items-center rounded-lg border border-border bg-muted/40 px-3 text-sm text-foreground">
            {selectedClient?.email ?? selectedClient?.phone ?? "Seleccioná un cliente"}
          </p>
        </div>
      </div>

      <div className="space-y-2">
        <p className="text-xs font-medium text-muted-foreground">
          Fechas de la pre-reserva - elegi desde y hasta
        </p>
        <div className="rounded-lg border border-border p-3">
          <CalendarioRango
            rango={rango}
            onChange={setRango}
            estadoDia={disponibilidadDia}
            etiquetas={{ ocupado: "No disponible" }}
          />
        </div>
        {rango.inicio && !rango.fin ? (
          <p className="text-xs text-muted-foreground">
            Elegi la fecha de devolucion en el calendario.
          </p>
        ) : null}
      </div>

      <div className="space-y-2">
        <p className="text-xs font-medium text-muted-foreground">
          Equipos y kits
        </p>

        {selected.length > 0 ? (
          <div className="flex flex-wrap gap-1.5">
            {selectedDetails.map(({ key, option, fallback }) => {
              const name = option?.name ?? fallback?.name ?? key
              const blocked = option !== undefined && !option.availability.available
              return (
                <span
                  key={key}
                  className={cn(
                    "inline-flex items-center gap-1 rounded-full border px-2.5 py-1 text-xs font-medium",
                    blocked
                      ? "border-destructive/30 bg-destructive/10 text-destructive"
                      : "border-border bg-muted/50 text-foreground",
                  )}
                >
                  {name}
                  {option === undefined && !inventoryLoading ? (
                    <span className="text-muted-foreground">(fuera del inventario)</span>
                  ) : null}
                  <button
                    type="button"
                    onClick={() => toggle(key)}
                    aria-label={`Quitar ${name}`}
                    className="text-muted-foreground hover:text-foreground"
                  >
                    <X className="size-3.5" />
                  </button>
                </span>
              )
            })}
          </div>
        ) : (
          <p className="text-xs text-muted-foreground">
            Selecciona al menos un equipo o kit.
          </p>
        )}

        <div className="relative">
          <Search className="pointer-events-none absolute left-2.5 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
          <input
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            placeholder="Buscar por nombre o codigo..."
            aria-label="Buscar equipos y kits"
            className={`${fieldClass} pl-8`}
          />
        </div>

        <div className="max-h-72 overflow-y-auto rounded-lg border border-border">
          {inventoryLoading ? (
            <p className="px-3 py-6 text-center text-sm text-muted-foreground">
              Cargando inventario...
            </p>
          ) : inventoryError ? (
            <p className="px-3 py-6 text-center text-sm text-destructive">
              {inventoryError}
            </p>
          ) : equipmentOptions.length === 0 && kitOptions.length === 0 ? (
            <p className="px-3 py-6 text-center text-sm text-muted-foreground">
              {query
                ? "No hay articulos que coincidan con la busqueda."
                : "No hay equipos ni kits cargados en el inventario."}
            </p>
          ) : (
            <>
              {equipmentOptions.length > 0 ? (
                <div>
                  <p className="border-b border-border bg-muted/40 px-3 py-1.5 text-[11px] font-semibold uppercase tracking-wide text-muted-foreground">
                    Equipos
                  </p>
                  {equipmentOptions.map((option) => (
                    <OptionRow
                      key={option.key}
                      option={option}
                      checked={selected.includes(option.key)}
                      onToggle={() => toggle(option.key)}
                    />
                  ))}
                </div>
              ) : null}
              {kitOptions.length > 0 ? (
                <div>
                  <p className="border-b border-border bg-muted/40 px-3 py-1.5 text-[11px] font-semibold uppercase tracking-wide text-muted-foreground">
                    Kits
                  </p>
                  {kitOptions.map((option) => (
                    <OptionRow
                      key={option.key}
                      option={option}
                      checked={selected.includes(option.key)}
                      onToggle={() => toggle(option.key)}
                    />
                  ))}
                </div>
              ) : null}
            </>
          )}
        </div>

        {conflicto ? (
          <p className="rounded-lg bg-destructive/8 px-3 py-2 text-xs text-destructive">
            Se guardará como <strong>conflicto de fechas</strong> para revisión:{" "}
            {unavailableSelected
              .map(({ option, fallback, key }) => option?.name ?? fallback?.name ?? key)
              .join(", ")}
            .
          </p>
        ) : null}
        {unresolvedSelected.length > 0 ? (
          <p className="rounded-lg bg-destructive/8 px-3 py-2 text-xs text-destructive">
            No se pudieron resolver los siguientes articulos a equipos del
            inventario: {unresolvedSelected.join(", ")}. Quitalos para continuar.
          </p>
        ) : null}
        {hasLegacySelected ? (
          <p className="text-xs text-muted-foreground">
            Los articulos marcados como fuera del inventario se conservan de la
            solicitud original.
          </p>
        ) : null}
      </div>

      <div className="sm:max-w-xs">
        <label className={labelClass}>
          <span>Total</span>
          <input
            type="number"
            min={0}
            step="0.01"
            required
            value={total}
            onChange={(event) => setTotal(event.target.value)}
            className={fieldClass}
          />
          <span className="block text-[11px] font-normal text-muted-foreground">
            {dias > 0 && precioPorDia > 0
              ? `${dias} ${dias === 1 ? "dia" : "dias"} - ${formatARS(precioPorDia)} por dia`
              : "Se calcula al elegir fechas y articulos; podes ajustarlo."}
          </span>
        </label>
      </div>

      {submitError ? (
        <p className="rounded-lg bg-destructive/8 px-3 py-2 text-xs text-destructive">
          {submitError}
        </p>
      ) : null}

      <div className="flex justify-end gap-2 pt-1">
        <Button type="button" variant="outline" onClick={onCancel} disabled={saving}>
          Cancelar
        </Button>
        <Button
          type="submit"
          disabled={!canSubmit}
        >
          {saving ? <Loader2 className="animate-spin" /> : null}
          {saving ? "Guardando…" : submitLabel}
        </Button>
      </div>

      </form>

      <NewClientDialog
        open={newClientOpen}
        onClose={() => setNewClientOpen(false)}
        onCreated={handleClientCreated}
      />
    </>
  )
}
