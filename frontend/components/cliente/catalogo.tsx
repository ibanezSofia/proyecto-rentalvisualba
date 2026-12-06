"use client"

import { useEffect, useState } from "react"
import { Search, SlidersHorizontal } from "lucide-react"
import { EquipoCard } from "@/components/cliente/equipo-card"
import { useEquipos } from "@/lib/equipos-context"
import type { Equipo } from "@/lib/data"
import { cn } from "@/lib/utils"

type Filtro = "TODOS" | string

export function Catalogo() {
  const { equipos, loading, error, buscarCatalogo } = useEquipos()
  const [q, setQ] = useState("")
  const [cat, setCat] = useState<Filtro>("TODOS")
  const [soloDisponibles, setSoloDisponibles] = useState(false)
  const [startDate, setStartDate] = useState("")
  const [endDate, setEndDate] = useState("")
  const [resultados, setResultados] = useState<Equipo[]>([])
  const [searchLoading, setSearchLoading] = useState(false)
  const [searchError, setSearchError] = useState("")

  useEffect(() => {
    if (loading) return
    let active = true
    const timer = window.setTimeout(() => {
      setSearchLoading(true)
      setSearchError("")
      void buscarCatalogo({
        q: q.trim() || undefined,
        category: cat === "TODOS" ? undefined : cat,
        startDate: startDate && endDate ? startDate : undefined,
        endDate: startDate && endDate ? endDate : undefined,
        availableOnly: soloDisponibles,
      })
        .then((items) => {
          if (active) setResultados(items)
        })
        .catch((cause: unknown) => {
          if (active) {
            setSearchError(
              cause instanceof Error
                ? cause.message
                : "No se pudo consultar el catálogo.",
            )
          }
        })
        .finally(() => {
          if (active) setSearchLoading(false)
        })
    }, 250)

    return () => {
      active = false
      window.clearTimeout(timer)
    }
  }, [
    loading,
    buscarCatalogo,
    q,
    cat,
    startDate,
    endDate,
    soloDisponibles,
  ])

  const chips: Filtro[] = [
    "TODOS",
    ...new Set(equipos.map((equipo) => equipo.categoria)),
  ]

  return (
    <section id="catalogo" className="mx-auto max-w-6xl px-4 py-12 sm:px-6">
      <div className="flex flex-col gap-4">
        <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h2 className="font-display text-2xl font-bold text-foreground">
              Catálogo de equipos
            </h2>
            <p className="text-sm text-muted-foreground">
              {resultados.length} equipos · disponibilidad consultada en tiempo real
            </p>
          </div>
          <div className="relative sm:w-72">
            <Search className="absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
            <input
              value={q}
              onChange={(e) => setQ(e.target.value)}
              placeholder="Buscar por nombre o código…"
              className="h-10 w-full rounded-lg border border-border bg-card pl-9 pr-3 text-sm text-foreground outline-none placeholder:text-muted-foreground focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/40"
            />
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {chips.map((c) => (
            <button
              key={c}
              type="button"
              onClick={() => setCat(c)}
              className={cn(
                "rounded-full border px-3.5 py-1.5 text-sm font-medium transition-colors",
                cat === c
                  ? "border-verde bg-verde text-primary-foreground"
                  : "border-border bg-card text-muted-foreground hover:border-verde/40 hover:text-foreground",
              )}
            >
              {c === "TODOS" ? "Todos" : c}
            </button>
          ))}
          <button
            type="button"
            onClick={() => setSoloDisponibles((v) => !v)}
            className={cn(
              "ml-auto inline-flex items-center gap-1.5 rounded-full border px-3.5 py-1.5 text-sm font-medium transition-colors",
              soloDisponibles
                ? "border-turquesa bg-turquesa text-[#26403e]"
                : "border-border bg-card text-muted-foreground hover:text-foreground",
            )}
          >
            <SlidersHorizontal className="size-3.5" />
            Solo disponibles
          </button>
        </div>
        <div className="grid gap-3 rounded-xl border border-border bg-card p-4 sm:grid-cols-2">
          <label className="space-y-1.5 text-xs font-medium text-muted-foreground">
            Desde
            <input
              type="date"
              value={startDate}
              onChange={(event) => setStartDate(event.target.value)}
              className="h-10 w-full rounded-lg border border-border bg-background px-3 text-sm text-foreground outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/40"
            />
          </label>
          <label className="space-y-1.5 text-xs font-medium text-muted-foreground">
            Hasta
            <input
              type="date"
              min={startDate || undefined}
              value={endDate}
              onChange={(event) => setEndDate(event.target.value)}
              className="h-10 w-full rounded-lg border border-border bg-background px-3 text-sm text-foreground outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/40"
            />
          </label>
          {Boolean(startDate) !== Boolean(endDate) ? (
            <p className="text-xs text-arena sm:col-span-2">
              Elegí las dos fechas para consultar disponibilidad por período.
            </p>
          ) : null}
        </div>
      </div>

      {loading || searchLoading ? (
        <p className="mt-8 rounded-xl border border-dashed border-border py-12 text-center text-sm text-muted-foreground">
          Cargando inventario...
        </p>
      ) : searchError || error ? (
        <p
          role="alert"
          className="mt-8 rounded-xl border border-destructive/30 bg-destructive/8 px-4 py-6 text-center text-sm text-destructive"
        >
          No se pudo cargar el catálogo: {searchError || error}
        </p>
      ) : resultados.length === 0 ? (
        <div className="mt-12 rounded-xl border border-dashed border-border py-16 text-center">
          <p className="font-display text-lg font-semibold text-foreground">
            {equipos.length === 0 ? "No hay equipos publicados" : "Sin resultados"}
          </p>
          <p className="mt-1 text-sm text-muted-foreground">
            Probá con otro término o quitá los filtros.
          </p>
        </div>
      ) : (
        <div className="mt-8 grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-3">
          {resultados.map((e) => (
            <EquipoCard key={e.id} equipo={e} />
          ))}
        </div>
      )}
    </section>
  )
}
