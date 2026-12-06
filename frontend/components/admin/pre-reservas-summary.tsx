"use client"

import Link from "next/link"
import { ArrowRight, ClipboardCheck, Loader2 } from "lucide-react"
import { Badge } from "@/components/ui/badge"
import { usePreReservas } from "@/hooks/use-pre-reservas"

export function PreReservasSummary() {
  const { reservas, loading, error } = usePreReservas()
  const pendientes = reservas.filter((p) => p.estado === "PENDIENTE")

  return (
    <section className="rounded-xl border border-border bg-card p-5 shadow-sm">
      <div className="flex items-center justify-between">
        <h2 className="font-display text-base font-semibold text-foreground">
          Pre-reservas por autorizar
        </h2>
        <Badge tone="arena">{loading ? "…" : pendientes.length}</Badge>
      </div>

      {loading ? (
        <p className="mt-4 inline-flex items-center gap-2 text-sm text-muted-foreground">
          <Loader2 className="size-4 animate-spin" />
          Cargando pre-reservas…
        </p>
      ) : error ? (
        <p className="mt-4 text-sm text-destructive">{error}</p>
      ) : pendientes.length === 0 ? (
        <p className="mt-4 text-sm text-muted-foreground">
          No hay pre-reservas pendientes.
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
  )
}
