"use client"

import { useCallback, useEffect, useState } from "react"
import {
  AlertCircle,
  AlertTriangle,
  Calendar,
  Check,
  CheckCircle2,
  Inbox,
  Loader2,
  Mail,
  Pencil,
  Plus,
  RefreshCw,
  X,
} from "lucide-react"
import { Badge } from "@/components/ui/badge"
import { Button } from "@/components/ui/button"
import { Modal } from "@/components/ui/modal"
import { PreReservaForm } from "@/components/admin/pre-reserva-form"
import { formatARS } from "@/lib/data"
import { clientsApi, type Client } from "@/lib/clients-api"
import { inventoryApi } from "@/lib/inventory-api"
import type { InventoryItem, KitItem } from "@/lib/inventory-types"
import { formatFechaCorta } from "@/lib/pre-reserva-availability"
import {
  emptyPreReserva,
  fromApiPreReservation,
  toApiPayload,
  toDraft,
  type Decision,
  type PreReserva,
  type PreReservaDraft,
} from "@/lib/pre-reservas"
import { preReservasApi } from "@/lib/pre-reservas-api"

function messageOf(cause: unknown, fallback: string) {
  return cause instanceof Error ? cause.message : fallback
}

export function PreReservasPanel() {
  const [reservas, setReservas] = useState<PreReserva[]>([])
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState("")
  const [actionError, setActionError] = useState("")
  const [saving, setSaving] = useState(false)
  const [decidingId, setDecidingId] = useState<string | null>(null)
  const [checkingOutId, setCheckingOutId] = useState<string | null>(null)
  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState<PreReserva | null>(null)
  const [items, setItems] = useState<InventoryItem[]>([])
  const [kits, setKits] = useState<KitItem[]>([])
  const [clients, setClients] = useState<Client[]>([])
  const [inventoryLoading, setInventoryLoading] = useState(true)
  const [inventoryError, setInventoryError] = useState("")
  const [clientsLoading, setClientsLoading] = useState(true)
  const [clientsError, setClientsError] = useState("")

  const loadPreReservas = useCallback(async () => {
    setLoading(true)
    setLoadError("")
    try {
      const records = await preReservasApi.list()
      setReservas(records.map(fromApiPreReservation))
    } catch (cause) {
      setLoadError(messageOf(cause, "No se pudieron cargar las pre-reservas."))
    } finally {
      setLoading(false)
    }
  }, [])

  const loadInventory = useCallback(async () => {
    setInventoryLoading(true)
    setInventoryError("")
    try {
      const [inventory, kitList] = await Promise.all([
        inventoryApi.listAll(),
        inventoryApi.kits(),
      ])
      setItems(inventory)
      setKits(kitList)
    } catch (cause) {
      setInventoryError(
        messageOf(cause, "No se pudo cargar el inventario."),
      )
    } finally {
      setInventoryLoading(false)
    }
  }, [])

  const loadClients = useCallback(async () => {
    setClientsLoading(true)
    setClientsError("")
    try {
      setClients(await clientsApi.list())
    } catch (cause) {
      setClientsError(
        messageOf(cause, "No se pudieron cargar los clientes."),
      )
    } finally {
      setClientsLoading(false)
    }
  }, [])

  useEffect(() => {
    void loadPreReservas()
  }, [loadPreReservas])

  useEffect(() => {
    void loadInventory()
    void loadClients()
  }, [loadInventory, loadClients])

  const pendientes = reservas.filter((p) => p.estado === "PENDIENTE")
  const resueltas = reservas.filter((p) => p.estado !== "PENDIENTE")

  async function decidir(id: string, decision: Exclude<Decision, "PENDIENTE">) {
    setDecidingId(id)
    setActionError("")
    try {
      const updated = await preReservasApi.decide(id, decision)
      setReservas((prev) =>
        prev.map((p) => (p.id === id ? fromApiPreReservation(updated) : p)),
      )
    } catch (cause) {
      setActionError(messageOf(cause, "No se pudo registrar la decisión."))
    } finally {
      setDecidingId(null)
    }
  }

  async function checkOut(id: string) {
    setCheckingOutId(id)
    setActionError("")
    try {
      const updated = await preReservasApi.checkOut(id)
      setReservas((prev) =>
        prev.map((p) => (p.id === id ? fromApiPreReservation(updated) : p)),
      )
    } catch (cause) {
      setActionError(messageOf(cause, "No se pudo registrar el check-out."))
    } finally {
      setCheckingOutId(null)
    }
  }

  function openCreate() {
    setActionError("")
    setEditing(null)
    setFormOpen(true)
    void loadInventory()
    void loadClients()
  }

  function openEdit(reserva: PreReserva) {
    setActionError("")
    setEditing(reserva)
    setFormOpen(true)
    void loadInventory()
    void loadClients()
  }

  function closeForm() {
    setFormOpen(false)
    setEditing(null)
    setActionError("")
  }

  async function save(draft: PreReservaDraft) {
    setSaving(true)
    setActionError("")
    try {
      const payload = toApiPayload(draft)
      const saved = editing
        ? await preReservasApi.update(editing.id, payload)
        : await preReservasApi.create(payload)
      const mapped = fromApiPreReservation(saved)
      setReservas((prev) =>
        editing
          ? prev.map((p) => (p.id === editing.id ? mapped : p))
          : [mapped, ...prev],
      )
      closeForm()
    } catch (cause) {
      setActionError(messageOf(cause, "No se pudo guardar la pre-reserva."))
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="space-y-8">
      {actionError ? (
        <p className="rounded-lg border border-destructive/30 bg-destructive/8 px-4 py-3 text-sm text-destructive">
          {actionError}
        </p>
      ) : null}

      <section>
        <div className="mb-4 flex items-center gap-2">
          <h2 className="font-display text-sm font-semibold uppercase tracking-wide text-muted-foreground">
            Por autorizar
          </h2>
          <Badge tone="arena">{loading ? "…" : pendientes.length}</Badge>
          <Button
            className="ml-auto"
            variant="outline"
            size="icon"
            onClick={() => void loadPreReservas()}
            disabled={loading}
            aria-label="Actualizar pre-reservas"
            title="Actualizar"
          >
            <RefreshCw className={loading ? "animate-spin" : undefined} />
          </Button>
          <Button onClick={openCreate}>
            <Plus />
            Nueva pre-reserva
          </Button>
        </div>

        {loading ? (
          <div className="rounded-xl border border-border bg-card px-5 py-10 text-center text-sm text-muted-foreground">
            Cargando pre-reservas...
          </div>
        ) : loadError ? (
          <div className="flex flex-col items-center rounded-xl border border-dashed border-destructive/30 bg-card py-12 text-center">
            <AlertCircle className="size-8 text-destructive" />
            <p className="mt-2 text-sm font-medium text-foreground">
              No se pudieron cargar las pre-reservas
            </p>
            <p className="max-w-md text-xs text-muted-foreground">{loadError}</p>
            <Button
              className="mt-4"
              variant="outline"
              onClick={() => void loadPreReservas()}
            >
              <RefreshCw />
              Reintentar
            </Button>
          </div>
        ) : pendientes.length === 0 ? (
          <div className="flex flex-col items-center rounded-xl border border-dashed border-border bg-card py-12 text-center">
            <Inbox className="size-8 text-muted-foreground" />
            <p className="mt-2 text-sm font-medium text-foreground">
              No quedan solicitudes pendientes
            </p>
            <p className="text-xs text-muted-foreground">
              Todas las pre-reservas fueron procesadas.
            </p>
          </div>
        ) : (
          <div className="space-y-4">
            {pendientes.map((p) => {
              const conflicto = p.disponibilidad === "CONFLICTO"
              const processing = decidingId === p.id
              return (
                <article
                  key={p.id}
                  className="rounded-xl border border-border bg-card p-5 shadow-sm"
                >
                  <div className="flex flex-wrap items-start justify-between gap-3">
                    <div className="min-w-0">
                      <div className="flex items-center gap-2">
                        <span className="font-mono text-xs text-muted-foreground">
                          {p.id}
                        </span>
                        {conflicto ? (
                          <Badge tone="mora">
                            <AlertTriangle className="size-3.5" />
                            Conflicto de fechas
                          </Badge>
                        ) : (
                          <Badge tone="verde">
                            <CheckCircle2 className="size-3.5" />
                            Disponible
                          </Badge>
                        )}
                      </div>
                      <p className="mt-1.5 font-display text-lg font-semibold text-foreground">
                        {p.cliente}
                      </p>
                      <p className="inline-flex items-center gap-1.5 text-sm text-muted-foreground">
                        <Mail className="size-3.5" />
                        {p.contacto || "Sin contacto"}
                      </p>
                    </div>
                    <p className="font-display text-lg font-bold text-foreground">
                      {formatARS(p.total)}
                    </p>
                  </div>

                  <ul className="mt-4 flex flex-wrap gap-2">
                    {p.items.map((item) => (
                      <li
                        key={item.id}
                        className="rounded-lg border border-border bg-muted/50 px-2.5 py-1 text-xs font-medium text-foreground"
                      >
                        {item.name}
                      </li>
                    ))}
                  </ul>

                  <div className="mt-4 flex items-center gap-2 border-t border-border pt-3 text-sm text-muted-foreground">
                    <Calendar className="size-4" />
                    {formatFechaCorta(p.fechaInicio)} → {formatFechaCorta(p.fechaDevolucion)}
                  </div>

                  {conflicto && (
                    <p className="mt-3 rounded-lg bg-destructive/8 px-3 py-2 text-xs text-destructive">
                      Uno de los equipos solicitados esta alquilado en esas
                      fechas. Revisa el calendario antes de autorizar.
                    </p>
                  )}

                  <div className="mt-4 flex gap-2">
                    <Button
                      className="flex-1"
                      disabled={decidingId !== null}
                      onClick={() => void decidir(p.id, "AUTORIZADA")}
                    >
                      {processing ? (
                        <Loader2 className="animate-spin" />
                      ) : (
                        <Check />
                      )}
                      Autorizar
                    </Button>
                    <Button
                      variant="outline"
                      className="flex-1"
                      disabled={decidingId !== null}
                      onClick={() => void decidir(p.id, "RECHAZADA")}
                    >
                      {processing ? (
                        <Loader2 className="animate-spin" />
                      ) : (
                        <X />
                      )}
                      Rechazar
                    </Button>
                    <Button
                      variant="ghost"
                      size="icon"
                      aria-label={`Editar pre-reserva ${p.id}`}
                      title="Editar"
                      onClick={() => openEdit(p)}
                      disabled={processing}
                    >
                      <Pencil />
                    </Button>
                  </div>
                </article>
              )
            })}
          </div>
        )}
      </section>

      {!loading && !loadError && resueltas.length > 0 && (
        <section>
          <h2 className="mb-4 font-display text-sm font-semibold uppercase tracking-wide text-muted-foreground">
            Procesadas
          </h2>
          <div className="overflow-hidden rounded-xl border border-border">
            {resueltas.map((p) => (
              <div
                key={p.id}
                className="flex items-center justify-between gap-4 border-b border-border bg-card px-5 py-3.5 last:border-b-0"
              >
                <div className="min-w-0">
                  <p className="truncate text-sm font-medium text-foreground">
                    {p.cliente}
                  </p>
                  <p className="truncate text-xs text-muted-foreground">
                    {p.id} - {p.equipos.join(", ")}
                  </p>
                </div>
                <div className="flex shrink-0 items-center gap-2">
                  {p.estado === "AUTORIZADA" ? (
                    <Badge tone="verde">Autorizada</Badge>
                  ) : (
                    <Badge tone="gris">Rechazada</Badge>
                  )}
                  {p.estado === "AUTORIZADA" && p.rentalId ? (
                    <Badge tone="gris">Retirada</Badge>
                  ) : p.estado === "AUTORIZADA" ? (
                    <Button
                      size="sm"
                      disabled={checkingOutId !== null}
                      onClick={() => void checkOut(p.id)}
                    >
                      {checkingOutId === p.id ? "Procesando..." : "Registrar check-out"}
                    </Button>
                  ) : null}
                </div>
              </div>
            ))}
          </div>
        </section>
      )}

      <Modal
        open={formOpen}
        onClose={closeForm}
        title={editing ? "Editar pre-reserva" : "Nueva pre-reserva"}
        description={
          editing
            ? `Modificá los datos de ${editing.id}.`
            : "Cargá los datos de la solicitud. Quedará pendiente de autorización."
        }
        className="sm:max-w-4xl"
      >
        <PreReservaForm
          initial={editing ? toDraft(editing) : emptyPreReserva}
          initialItems={editing?.items}
          items={items}
          kits={kits}
          clients={clients}
          reservas={reservas.filter((p) => p.estado !== "RECHAZADA")}
          editingId={editing?.id}
          inventoryLoading={inventoryLoading}
          inventoryError={inventoryError}
          clientsLoading={clientsLoading}
          clientsError={clientsError}
          saving={saving}
          submitError={actionError}
          submitLabel={editing ? "Guardar cambios" : "Crear pre-reserva"}
          onCancel={closeForm}
          onSave={save}
        />
      </Modal>
    </div>
  )
}
