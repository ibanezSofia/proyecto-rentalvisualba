"use client"

import { useEffect, useMemo, useState } from "react"
import Link from "next/link"
import { ArrowRight, Search } from "lucide-react"
import { Badge } from "@/components/ui/badge"
import { inventoryApi } from "@/lib/inventory-api"
import { technicalStatusConfig } from "@/lib/inventory-status"
import type { InventoryItem } from "@/lib/inventory-types"

function normalize(value: string) {
  return value
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLocaleLowerCase("es")
    .trim()
}

export function QuickInventorySearch() {
  const [items, setItems] = useState<InventoryItem[]>([])
  const [query, setQuery] = useState("")
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState("")

  useEffect(() => {
    let active = true
    inventoryApi
      .list()
      .then((result) => {
        if (active) setItems(result.items)
      })
      .catch((cause: unknown) => {
        if (active) {
          setError(
            cause instanceof Error
              ? cause.message
              : "No se pudo cargar el inventario.",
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

  const categories = useMemo(
    () =>
      [...new Set(
        items
          .filter((item) => item.itemType === "EQUIPMENT")
          .map((item) => item.category),
      )].sort((a, b) => a.localeCompare(b, "es")),
    [items],
  )

  const matches = useMemo(() => {
    const term = normalize(query)
    if (!term) return []
    return items
      .filter((item) =>
        [item.name, item.code, item.category].some((value) =>
          normalize(value).includes(term),
        ),
      )
      .slice(0, 5)
  }, [items, query])

  return (
    <section
      aria-label="Búsqueda rápida de inventario"
      className="mt-5 rounded-xl border border-border bg-card p-5 shadow-sm"
    >
      <div className="flex items-start gap-3">
        <span className="grid size-9 shrink-0 place-items-center rounded-lg bg-turquesa/25 text-[#26403e]">
          <Search className="size-4.5" aria-hidden="true" />
        </span>
        <div>
          <h2 className="font-display text-base font-semibold text-foreground">
            Búsqueda rápida de equipos
          </h2>
          <p className="text-xs text-muted-foreground">
            Buscá por tipo, nombre o código para responder rápido en recepción.
          </p>
        </div>
      </div>

      <label className="relative mt-4 block">
        <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
        <input
          type="search"
          value={query}
          onChange={(event) => setQuery(event.target.value)}
          placeholder="Ej.: cámaras, audio, trípode o EQ-001"
          aria-label="Buscar equipos por tipo, nombre o código"
          className="h-11 w-full rounded-lg border border-border bg-background pl-9 pr-3 text-sm text-foreground outline-none placeholder:text-muted-foreground focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/40"
        />
      </label>

      {categories.length > 0 ? (
        <div className="mt-3 flex flex-wrap gap-2" aria-label="Tipos de equipo">
          {categories.slice(0, 6).map((category) => (
            <button
              key={category}
              type="button"
              onClick={() => setQuery(category)}
              className="rounded-full border border-border px-3 py-1 text-xs font-medium text-foreground transition-colors hover:border-verde hover:bg-verde/8"
            >
              {category}
            </button>
          ))}
        </div>
      ) : null}

      {error ? (
        <p role="alert" className="mt-4 rounded-lg bg-destructive/10 p-3 text-sm text-destructive">
          {error}
        </p>
      ) : loading ? (
        <p className="mt-4 text-sm text-muted-foreground">Cargando equipos…</p>
      ) : query.trim() ? (
        matches.length ? (
          <div className="mt-4 divide-y divide-border rounded-lg border border-border">
            {matches.map((item) => (
              <div
                key={`${item.itemType}-${item.id}`}
                className="flex flex-wrap items-center justify-between gap-2 px-3 py-3"
              >
                <div className="min-w-0">
                  <p className="truncate text-sm font-medium text-foreground">
                    {item.name}
                  </p>
                  <p className="text-xs text-muted-foreground">
                    {item.code} · {item.category}
                    {item.locationZoneName ? ` · ${item.locationZoneName}` : ""}
                  </p>
                </div>
                <div className="flex flex-wrap gap-1.5">
                  <Badge tone={item.available ? "verde" : "arena"}>
                    {item.available ? "Disponible" : item.locationStatusLabel ?? "No disponible"}
                  </Badge>
                  {item.technicalStatus && item.technicalStatusLabel ? (
                    <Badge tone={technicalStatusConfig[item.technicalStatus].tone}>
                      {technicalStatusConfig[item.technicalStatus].label}
                    </Badge>
                  ) : null}
                </div>
              </div>
            ))}
            <p className="px-3 py-2 text-xs text-muted-foreground">
              {matches.length === 5 ? "Mostrando los primeros 5 resultados." : `${matches.length} resultado${matches.length === 1 ? "" : "s"}`}
            </p>
          </div>
        ) : (
          <p className="mt-4 text-sm text-muted-foreground" aria-live="polite">
            No encontramos equipos que coincidan con “{query}”.
          </p>
        )
      ) : (
        <p className="mt-4 text-sm text-muted-foreground" aria-live="polite">
          Elegí un tipo o escribí qué equipo estás buscando.
        </p>
      )}

      <Link
        href="/admin/inventario"
        className="mt-4 inline-flex items-center gap-1.5 text-sm font-semibold text-verde hover:underline"
      >
        Abrir inventario completo
        <ArrowRight className="size-3.5" />
      </Link>
    </section>
  )
}
