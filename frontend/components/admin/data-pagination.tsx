"use client"

import { ChevronLeft, ChevronRight } from "lucide-react"

type Props = {
  page: number
  size: number
  totalElements: number
  totalPages: number
  loading?: boolean
  onPageChange: (page: number) => void
  onSizeChange: (size: number) => void
}

const pageSizes = [10, 20, 50]

const buttonClass =
  "inline-flex size-9 items-center justify-center rounded-lg border border-border text-muted-foreground transition-colors hover:bg-muted hover:text-foreground disabled:cursor-not-allowed disabled:opacity-40"

export function DataPagination({
  page,
  size,
  totalElements,
  totalPages,
  loading,
  onPageChange,
  onSizeChange,
}: Props) {
  const lastPage = Math.max(totalPages - 1, 0)
  const currentPage = Math.min(Math.max(page, 0), lastPage)

  return (
    <div className="flex flex-col gap-3 rounded-xl border border-border bg-card p-3 sm:flex-row sm:items-center sm:justify-between">
      <p className="text-xs text-muted-foreground" aria-live="polite">
        {totalElements} resultado{totalElements === 1 ? "" : "s"}
      </p>

      <div className="flex flex-wrap items-center gap-2">
        <label className="flex items-center gap-2 text-xs text-muted-foreground">
          Por página
          <select
            value={size}
            onChange={(event) => onSizeChange(Number(event.target.value))}
            disabled={loading}
            className="h-9 rounded-lg border border-border bg-card px-2 text-sm text-foreground outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/40 disabled:opacity-50"
            aria-label="Cantidad de resultados por página"
          >
            {pageSizes.map((value) => (
              <option key={value} value={value}>
                {value}
              </option>
            ))}
          </select>
        </label>

        <button
          type="button"
          onClick={() => onPageChange(currentPage - 1)}
          disabled={loading || currentPage <= 0}
          className={buttonClass}
          aria-label="Página anterior"
        >
          <ChevronLeft className="size-4" />
        </button>

        <span className="min-w-28 text-center text-xs font-medium text-foreground">
          Página {currentPage + 1} de {lastPage + 1}
        </span>

        <button
          type="button"
          onClick={() => onPageChange(currentPage + 1)}
          disabled={loading || currentPage >= lastPage}
          className={buttonClass}
          aria-label="Página siguiente"
        >
          <ChevronRight className="size-4" />
        </button>
      </div>
    </div>
  )
}
