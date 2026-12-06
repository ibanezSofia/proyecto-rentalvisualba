"use client"

import { useEffect, useState } from "react"
import { AlertTriangle, Calendar, PackageCheck, User } from "lucide-react"
import { Badge } from "@/components/ui/badge"
import { formatARS } from "@/lib/data"
import { rentalsApi, type ActiveRental } from "@/lib/rentals-api"
import type { BadgeTone } from "@/lib/status"

function formatDate(value: string) {
  const [year, month, day] = value.split("-").map(Number)
  return new Date(year, month - 1, day).toLocaleDateString("es-AR")
}

export function AlquileresPanel() {
  const [rentals, setRentals] = useState<ActiveRental[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState("")

  useEffect(() => {
    let active = true
    rentalsApi
      .listActive()
      .then((result) => {
        if (active) setRentals(result)
      })
      .catch((cause: unknown) => {
        if (active) {
          setError(
            cause instanceof Error
              ? cause.message
              : "No se pudieron cargar los alquileres activos.",
          )
        }
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [])

  const overdueRentals = rentals.filter((rental) => rental.overdue).length

  return (
    <div>
      <div className="mb-6 grid grid-cols-2 gap-4 sm:max-w-md">
        <div className="rounded-xl border border-border bg-card p-4">
          <p className="font-display text-2xl font-bold text-foreground">
            {rentals.length}
          </p>
          <p className="text-xs text-muted-foreground">Alquileres en curso</p>
        </div>
        <div className="rounded-xl border border-border bg-card p-4">
          <p className="font-display text-2xl font-bold text-destructive">
            {overdueRentals}
          </p>
          <p className="text-xs text-muted-foreground">En mora</p>
        </div>
      </div>

      {error ? (
        <p role="alert" className="mb-4 rounded-lg border border-destructive/30 bg-destructive/8 px-4 py-3 text-sm text-destructive">
          {error}
        </p>
      ) : null}

      {loading ? (
        <p className="rounded-xl border border-border bg-card py-12 text-center text-sm text-muted-foreground">
          Cargando alquileres activos...
        </p>
      ) : rentals.length === 0 ? (
        <p className="rounded-xl border border-dashed border-border bg-card py-12 text-center text-sm text-muted-foreground">
          No hay alquileres activos.
        </p>
      ) : (
        <div className="space-y-4">
          {rentals.map((rental) => {
            const tone: BadgeTone = rental.overdue ? "mora" : "verde"
            return (
              <article
                key={rental.id}
                className={`rounded-xl border bg-card p-5 shadow-sm ${
                  rental.overdue ? "border-destructive/40" : "border-border"
                }`}
              >
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    <span className="font-mono text-xs text-muted-foreground">
                      {rental.id}
                    </span>
                    <p className="mt-0.5 inline-flex items-center gap-1.5 font-display text-base font-semibold text-foreground">
                      <User className="size-4 text-muted-foreground" />
                      {rental.clientName}
                    </p>
                  </div>
                  <Badge tone={tone}>
                    {rental.overdue ? (
                      <>
                        <AlertTriangle className="size-3.5" />
                        Mora · {rental.overdueDays}{" "}
                        {rental.overdueDays === 1 ? "día" : "días"}
                      </>
                    ) : (
                      "En curso"
                    )}
                  </Badge>
                </div>

                <ul className="mt-3 flex flex-wrap gap-2">
                  {rental.equipment.map((item) => (
                    <li
                      key={item.id}
                      className="inline-flex items-center gap-1.5 rounded-lg border border-border bg-muted/50 px-2.5 py-1 text-xs font-medium text-foreground"
                    >
                      <PackageCheck className="size-3.5 text-verde" />
                      {item.name}
                    </li>
                  ))}
                </ul>

                <div className="mt-4 flex flex-wrap items-center justify-between gap-3 border-t border-border pt-3">
                  <span className="inline-flex items-center gap-1.5 text-sm text-muted-foreground">
                    <Calendar className="size-4" />
                    {formatDate(rental.startDate)} → devolución{" "}
                    {formatDate(rental.endDate)}
                  </span>
                  <span className="text-sm font-semibold text-foreground">
                    {formatARS(rental.totalAmount)}
                  </span>
                </div>
                {rental.lateFeeAmount > 0 && (
                  <p className="mt-2 text-right text-xs text-destructive">
                    Recargo acumulado estimado: {formatARS(rental.lateFeeAmount)}
                  </p>
                )}
              </article>
            )
          })}
        </div>
      )}
      <p className="mt-4 text-xs text-muted-foreground">
        El ingreso de equipos devueltos se registra desde el módulo Devoluciones.
      </p>
    </div>
  )
}
