"use client"

import { useEffect, useState } from "react"
import Link from "next/link"
import {
  Boxes,
  PackageCheck,
  Wrench,
  AlertTriangle,
  ArrowRight,
  ClipboardCheck,
} from "lucide-react"
import { Badge } from "@/components/ui/badge"
import { QuickInventorySearch } from "@/components/admin/quick-inventory-search"
import { inventoryApi } from "@/lib/inventory-api"
import { preReservasApi } from "@/lib/pre-reservas-api"
import { rentalsApi, type ActiveRental } from "@/lib/rentals-api"
import { fromApiPreReservation, type PreReserva } from "@/lib/pre-reservas"
import type { InventoryItem } from "@/lib/inventory-types"
import { operativoConfig, stockConfig } from "@/lib/status"

type PanelData = {
  equipment: InventoryItem[]
  rentals: ActiveRental[]
  preReservas: PreReserva[]
}

function messageOf(cause: unknown, fallback: string) {
  return cause instanceof Error ? cause.message : fallback
}

function formatDate(value: string) {
  const [year, month, day] = value.split("-").map(Number)
  return new Date(year, month - 1, day).toLocaleDateString("es-AR")
}

function StatCard({
  icon: Icon,
  label,
  value,
  hint,
  tone = "verde",
}: {
  icon: React.ElementType
  label: string
  value: string | number
  hint?: string
  tone?: "verde" | "turquesa" | "arena" | "mora"
}) {
  const tones = {
    verde: "bg-verde/12 text-verde",
    turquesa: "bg-turquesa/25 text-[#26403e]",
    arena: "bg-arena/25 text-[#4a3327]",
    mora: "bg-destructive/12 text-destructive",
  }
  return (
    <div className="rounded-xl border border-border bg-card p-5 shadow-sm">
      <div className="flex items-center justify-between">
        <span
          className={`grid size-9 place-items-center rounded-lg ${tones[tone]}`}
        >
          <Icon className="size-4.5" />
        </span>
      </div>
      <p className="mt-3 font-display text-3xl font-bold text-foreground">
        {value}
      </p>
      <p className="text-sm font-medium text-foreground">{label}</p>
      {hint && <p className="mt-0.5 text-xs text-muted-foreground">{hint}</p>}
    </div>
  )
}

export function MostradorDashboard() {
  const [data, setData] = useState<PanelData | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState("")
  const [retry, setRetry] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError("")

    Promise.all([
      inventoryApi.listAll(),
      rentalsApi.listActive(),
      preReservasApi.list(),
    ])
      .then(([items, rentals, preReservas]) => {
        if (!active) return
        setData({
          equipment: items.filter((item) => item.itemType === "EQUIPMENT"),
          rentals,
          preReservas: preReservas.map(fromApiPreReservation),
        })
      })
      .catch((cause: unknown) => {
        if (active) {
          setError(
            messageOf(cause, "No se pudo cargar el panel de mostrador."),
          )
        }
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [retry])

  if (loading) {
    return (
      <p
        className="mt-6 rounded-xl border border-border bg-card p-6 text-sm text-muted-foreground"
        role="status"
        aria-live="polite"
      >
        Cargando datos del mostrador…
      </p>
    )
  }

  if (error || !data) {
    return (
      <section
        className="mt-6 rounded-xl border border-destructive/40 bg-card p-6"
        role="alert"
      >
        <p className="text-sm text-foreground">
          {error || "No se recibieron datos del panel."}
        </p>
        <button
          type="button"
          className="mt-4 rounded-lg border border-border px-4 py-2 text-sm font-semibold text-foreground hover:bg-muted"
          onClick={() => setRetry((value) => value + 1)}
        >
          Reintentar
        </button>
      </section>
    )
  }

  const { equipment, rentals, preReservas } = data
  const disponibles = equipment.filter((item) => item.available).length
  const enStock = equipment.filter(
    (item) => item.locationStatus === "IN_DEPOT",
  ).length
  const enServicio = equipment.filter(
    (item) => item.locationStatus === "IN_WORKSHOP",
  ).length
  const requierenAtencion = equipment.filter(
    (item) => item.technicalStatus !== null && item.technicalStatus !== "OPTIMAL",
  ).length
  const enMora = rentals.filter((rental) => rental.overdue)
  const pendientes = preReservas.filter(
    (preReserva) => preReserva.estado === "PENDIENTE",
  )

  return (
    <>
      <div className="mt-6 grid grid-cols-2 gap-4 lg:grid-cols-4">
        <StatCard
          icon={Boxes}
          label="Equipos disponibles"
          value={disponibles}
          hint={`de ${equipment.length} en inventario`}
          tone="turquesa"
        />
        <StatCard
          icon={PackageCheck}
          label="En stock"
          value={enStock}
          hint="Ubicados en depósito"
          tone="verde"
        />
        <StatCard
          icon={Wrench}
          label="Requieren atención"
          value={requierenAtencion}
          hint={`${enServicio} en taller`}
          tone="arena"
        />
        <StatCard
          icon={AlertTriangle}
          label="En mora"
          value={enMora.length}
          hint="Devoluciones vencidas"
          tone="mora"
        />
      </div>

      <QuickInventorySearch />

      <div className="mt-8 grid gap-6 lg:grid-cols-2">
        <section className="rounded-xl border border-border bg-card p-5 shadow-sm">
          <div className="flex items-center justify-between">
            <h2 className="font-display text-base font-semibold text-foreground">
              Pre-reservas por autorizar
            </h2>
            <Badge tone="arena">{pendientes.length}</Badge>
          </div>
          {pendientes.length === 0 ? (
            <p className="mt-4 text-sm text-muted-foreground">
              No quedan solicitudes pendientes.
            </p>
          ) : (
            <ul className="mt-4 space-y-3">
              {pendientes.slice(0, 3).map((p) => (
                <li
                  key={p.id}
                  className="flex items-center justify-between gap-3 border-b border-border pb-3 last:border-b-0 last:pb-0"
                >
                  <div className="min-w-0">
                    <p className="truncate text-sm font-medium text-foreground">
                      {p.cliente}
                    </p>
                    <p className="truncate text-xs text-muted-foreground">
                      {p.equipos.join(", ")}
                    </p>
                  </div>
                  {p.disponibilidad === "CONFLICTO" ? (
                    <Badge tone="mora">Conflicto</Badge>
                  ) : (
                    <Badge tone="verde">Sin conflicto</Badge>
                  )}
                </li>
              ))}
            </ul>
          )}
          <Link
            href="/admin/pre-reservas"
            className="mt-4 inline-flex items-center gap-1.5 text-sm font-semibold text-verde hover:underline"
          >
            <ClipboardCheck className="size-4" />
            Gestionar autorizaciones
            <ArrowRight className="size-3.5" />
          </Link>
        </section>

        <section className="rounded-xl border border-border bg-card p-5 shadow-sm">
          <h2 className="font-display text-base font-semibold text-foreground">
            Devoluciones en mora
          </h2>
          {enMora.length === 0 ? (
            <p className="mt-4 text-sm text-muted-foreground">
              Sin devoluciones vencidas.
            </p>
          ) : (
            <ul className="mt-4 space-y-3">
              {enMora.map((rental) => (
                <li
                  key={rental.id}
                  className="flex items-center justify-between gap-3 rounded-lg bg-destructive/8 px-3 py-2.5"
                >
                  <div className="min-w-0">
                    <p className="truncate text-sm font-medium text-foreground">
                      {rental.clientName}
                    </p>
                    <p className="truncate text-xs text-muted-foreground">
                      {rental.equipment.map((item) => item.name).join(", ")} ·
                      venció {formatDate(rental.endDate)}
                    </p>
                  </div>
                  <Badge tone="mora">
                    {rental.overdueDays}{" "}
                    {rental.overdueDays === 1 ? "día" : "días"}
                  </Badge>
                </li>
              ))}
            </ul>
          )}
          <Link
            href="/admin/alquileres"
            className="mt-4 inline-flex items-center gap-1.5 text-sm font-semibold text-verde hover:underline"
          >
            Ver alquileres activos
            <ArrowRight className="size-3.5" />
          </Link>
        </section>
      </div>

      <section className="mt-6 rounded-xl border border-border bg-card p-5 shadow-sm">
        <h2 className="font-display text-base font-semibold text-foreground">
          Inventario reciente
        </h2>
        <p className="text-xs text-muted-foreground">
          Doble estado: ubicación/stock y operatividad técnica.
        </p>
        {equipment.length === 0 ? (
          <p className="mt-4 text-sm text-muted-foreground">
            No hay equipos registrados.
          </p>
        ) : (
          <div className="mt-4 space-y-2">
            {equipment.slice(0, 5).map((item) => {
              const stock = item.locationStatus
                ? stockConfig[item.locationStatus]
                : null
              const operativo = item.technicalStatus
                ? operativoConfig[item.technicalStatus]
                : null
              return (
                <div
                  key={item.id}
                  className="flex flex-wrap items-center justify-between gap-2 rounded-lg border border-border px-3 py-2.5"
                >
                  <div className="min-w-0">
                    <p className="font-mono text-[11px] text-muted-foreground">
                      {item.code}
                    </p>
                    <p className="truncate text-sm font-medium text-foreground">
                      {item.name}
                    </p>
                  </div>
                  <div className="flex flex-wrap gap-1.5">
                    {stock && <Badge tone={stock.tone}>{stock.label}</Badge>}
                    {operativo && (
                      <Badge tone={operativo.tone}>{operativo.label}</Badge>
                    )}
                  </div>
                </div>
              )
            })}
          </div>
        )}
        <Link
          href="/admin/inventario"
          className="mt-4 inline-flex items-center gap-1.5 text-sm font-semibold text-verde hover:underline"
        >
          Ver inventario completo
          <ArrowRight className="size-3.5" />
        </Link>
      </section>
    </>
  )
}
