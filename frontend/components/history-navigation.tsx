"use client"

import { ArrowLeft, ArrowRight } from "lucide-react"

export function HistoryNavigation() {
  return (
    <nav
      aria-label="Navegación del historial"
      className="fixed bottom-4 right-4 z-50 flex items-center gap-2 rounded-full border border-border bg-background/95 p-1.5 shadow-lg backdrop-blur"
    >
      <button
        type="button"
        onClick={() => window.history.back()}
        aria-label="Ir a la página anterior"
        title="Atrás"
        className="inline-flex h-10 items-center gap-2 rounded-full px-3 text-sm font-medium text-foreground transition-colors hover:bg-muted focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
      >
        <ArrowLeft aria-hidden="true" className="size-4" />
        <span>Atrás</span>
      </button>
      <button
        type="button"
        onClick={() => window.history.forward()}
        aria-label="Volver a la página siguiente"
        title="Adelante"
        className="inline-flex h-10 items-center gap-2 rounded-full px-3 text-sm font-medium text-foreground transition-colors hover:bg-muted focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring"
      >
        <span>Adelante</span>
        <ArrowRight aria-hidden="true" className="size-4" />
      </button>
    </nav>
  )
}
