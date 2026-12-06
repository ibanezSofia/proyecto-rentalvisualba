"use client"

import { useEffect, useState } from "react"
import { Button } from "@/components/ui/button"
import { IngresosCard } from "@/components/admin/ingresos-chart"
import { KpiCards } from "@/components/admin/kpi-cards"
import { OcupacionCard } from "@/components/admin/ocupacion-card"
import { getDashboardSummary, type DashboardSummary as DashboardSummaryData } from "@/lib/dashboard-api"

export function DashboardSummary() {
  const [summary, setSummary] = useState<DashboardSummaryData | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(true)
  const [retry, setRetry] = useState(0)

  useEffect(() => {
    let cancelled = false
    setLoading(true)
    setError(null)
    setSummary(null)

    getDashboardSummary()
      .then((result) => {
        if (!cancelled) setSummary(result)
      })
      .catch((cause: unknown) => {
        if (!cancelled) {
          setError(
            cause instanceof Error
              ? cause.message
              : "No se pudo cargar el resumen. Volvé a intentarlo.",
          )
        }
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })

    return () => {
      cancelled = true
    }
  }, [retry])

  if (loading) {
    return (
      <p className="mt-6 rounded-xl border border-border bg-card p-6 text-sm text-muted-foreground" role="status" aria-live="polite">
        Cargando métricas del negocio…
      </p>
    )
  }

  if (error || !summary) {
    return (
      <section
        className="mt-6 rounded-xl border border-destructive/40 bg-card p-6"
        role="alert"
      >
        <p className="text-sm text-foreground">
          {error ?? "No se recibieron datos del resumen."}
        </p>
        <Button
          className="mt-4"
          variant="outline"
          onClick={() => setRetry((value) => value + 1)}
        >
          Reintentar
        </Button>
      </section>
    )
  }

  return (
    <>
      <div className="mt-6">
        <KpiCards summary={summary} />
      </div>

      <div className="mt-6 grid gap-6 lg:grid-cols-2">
        <IngresosCard
          monthlyRevenue={summary.monthlyRevenue}
          monthlyRevenueChangePercent={summary.kpis.monthlyRevenueChangePercent}
        />
        <OcupacionCard equipmentActivity={summary.equipmentActivity} />
      </div>
    </>
  )
}
