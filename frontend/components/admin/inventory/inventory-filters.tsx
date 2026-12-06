"use client"

import { RotateCcw, Search, SlidersHorizontal } from "lucide-react"
import type { LocationZone } from "@/lib/inventory-types"
import {
  combinedStateLabels,
  locationStatusConfig,
  technicalStatusConfig,
  type CombinedState,
} from "@/lib/inventory-status"
import {
  countActiveFilters,
  type InventoryFilters,
  type SortKey,
} from "@/lib/inventory-filters"

type Props = {
  filters: InventoryFilters
  zones: LocationZone[]
  categories: string[]
  resultCount: number
  onChange: <K extends keyof InventoryFilters>(key: K, value: InventoryFilters[K]) => void
  onClear: () => void
}

const fieldClass =
  "h-9 w-full rounded-lg border border-border bg-card px-2.5 text-sm text-foreground outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/40"

const sortLabels: Record<SortKey, string> = {
  name: "Nombre (A-Z)",
  code: "Identificador",
  "price-asc": "Precio: menor a mayor",
  "price-desc": "Precio: mayor a menor",
}

function Field({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <label className="flex flex-col gap-1">
      <span className="text-[11px] font-semibold uppercase tracking-wide text-muted-foreground">{label}</span>
      {children}
    </label>
  )
}

export function InventoryFiltersPanel({ filters, zones, categories, resultCount, onChange, onClear }: Props) {
  const active = countActiveFilters(filters)
  return (
    <section aria-label="Filtros de inventario" className="rounded-xl border border-border bg-card p-4">
      <div className="mb-3 flex items-center justify-between gap-2">
        <h2 className="inline-flex items-center gap-2 text-sm font-semibold text-foreground">
          <SlidersHorizontal className="size-4 text-muted-foreground" />
          Filtros
          {active ? (
            <span className="rounded-full bg-verde/12 px-2 py-0.5 text-[11px] font-medium text-verde">
              {active} activo{active > 1 ? "s" : ""}
            </span>
          ) : null}
        </h2>
        <button
          type="button"
          onClick={onClear}
          disabled={!active && filters.sort === "name"}
          className="inline-flex items-center gap-1 text-xs font-medium text-muted-foreground transition-colors hover:text-foreground disabled:opacity-40"
        >
          <RotateCcw className="size-3.5" />
          Limpiar
        </button>
      </div>

      <div className="relative mb-3">
        <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
        <input
          type="search"
          value={filters.q}
          onChange={(event) => onChange("q", event.target.value)}
          placeholder="Buscar por nombre o identificador (EQ-…)"
          aria-label="Buscar por nombre o identificador"
          className={`${fieldClass} pl-9`}
        />
      </div>

      <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
        <Field label="Tipo">
          <select value={filters.itemType} onChange={(e) => onChange("itemType", e.target.value as InventoryFilters["itemType"])} className={fieldClass}>
            <option value="">Equipos y kits</option>
            <option value="EQUIPMENT">Solo equipos</option>
            <option value="KIT">Solo kits</option>
          </select>
        </Field>
        <Field label="Categoría">
          <select value={filters.category} onChange={(e) => onChange("category", e.target.value)} className={fieldClass}>
            <option value="">Todas</option>
            {categories.map((category) => (
              <option key={category} value={category}>{category}</option>
            ))}
          </select>
        </Field>
        <Field label="Zona del galpón">
          <select value={filters.locationZoneId} onChange={(e) => onChange("locationZoneId", e.target.value)} className={fieldClass}>
            <option value="">Todas</option>
            {zones.map((zone) => (
              <option key={zone.id} value={zone.id}>{zone.name}</option>
            ))}
          </select>
        </Field>
        <Field label="Disponibilidad">
          <select value={filters.combined} onChange={(e) => onChange("combined", e.target.value as InventoryFilters["combined"])} className={fieldClass}>
            <option value="">Todas</option>
            {(Object.keys(combinedStateLabels) as CombinedState[]).map((state) => (
              <option key={state} value={state}>{combinedStateLabels[state]}</option>
            ))}
          </select>
        </Field>
        <Field label="Stock (ubicación)">
          <select value={filters.locationStatus} onChange={(e) => onChange("locationStatus", e.target.value)} className={fieldClass}>
            <option value="">Todos</option>
            {Object.entries(locationStatusConfig).map(([value, config]) => (
              <option key={value} value={value}>{config.label}</option>
            ))}
          </select>
        </Field>
        <Field label="Estado técnico">
          <select value={filters.technicalStatus} onChange={(e) => onChange("technicalStatus", e.target.value)} className={fieldClass}>
            <option value="">Todos</option>
            {Object.entries(technicalStatusConfig).map(([value, config]) => (
              <option key={value} value={value}>{config.label}</option>
            ))}
          </select>
        </Field>
        <Field label="Precio por día">
          <span className="flex items-center gap-2">
            <input type="number" min="0" step="500" inputMode="numeric" value={filters.minPrice} onChange={(e) => onChange("minPrice", e.target.value)} placeholder="Mín." aria-label="Precio mínimo" className={fieldClass} />
            <input type="number" min="0" step="500" inputMode="numeric" value={filters.maxPrice} onChange={(e) => onChange("maxPrice", e.target.value)} placeholder="Máx." aria-label="Precio máximo" className={fieldClass} />
          </span>
        </Field>
        <Field label="Ordenar por">
          <select value={filters.sort} onChange={(e) => onChange("sort", e.target.value as SortKey)} className={fieldClass}>
            {(Object.keys(sortLabels) as SortKey[]).map((key) => (
              <option key={key} value={key}>{sortLabels[key]}</option>
            ))}
          </select>
        </Field>
      </div>

      <p className="mt-3 text-xs text-muted-foreground" aria-live="polite">
        {resultCount} resultado{resultCount === 1 ? "" : "s"}
      </p>
    </section>
  )
}
