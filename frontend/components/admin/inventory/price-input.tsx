"use client"

import { useEffect, useState } from "react"
import { Minus, Plus } from "lucide-react"

const STEP = 500
const PRICE_PATTERN = /^\d{0,10}([.,]\d{0,2})?$/

export function formatPrice(value: number) {
  return `$\u00a0${value.toLocaleString("es-AR")}`
}

export function PriceInput({
  value,
  name,
  disabled,
  onCommit,
  showHint = true,
}: {
  value: number
  name: string
  disabled?: boolean
  onCommit: (value: number) => void
  showHint?: boolean
}) {
  const [text, setText] = useState(String(value))
  useEffect(() => setText(String(value)), [value])

  const parse = (raw: string) => Number(raw.replace(",", "."))

  const commit = (raw: string) => {
    const next = parse(raw)
    if (raw.trim() === "" || Number.isNaN(next) || next < 0) {
      setText(String(value))
      return
    }
    if (next !== value) onCommit(next)
  }

  const bump = (delta: number) => {
    const next = Math.max(0, (Number.isNaN(parse(text)) ? value : parse(text)) + delta)
    setText(String(next))
    onCommit(next)
  }

  const buttonClass =
    "grid size-8 place-items-center rounded-lg border border-border bg-card text-muted-foreground transition-colors hover:bg-muted disabled:cursor-not-allowed disabled:opacity-50"

  return (
    <div className="flex flex-col items-start gap-0.5">
      <div className="inline-flex items-center gap-1">
        <button
          type="button"
          aria-label={`Bajar $${STEP} el precio de ${name}`}
          disabled={disabled || value <= 0}
          onClick={() => bump(-STEP)}
          className={buttonClass}
        >
          <Minus className="size-3.5" />
        </button>
        <span className="relative inline-flex items-center">
          <span className="pointer-events-none absolute left-2.5 text-xs text-muted-foreground">$</span>
          <input
            type="text"
            inputMode="decimal"
            aria-label={`Cambiar precio de ${name}`}
            disabled={disabled}
            value={text}
            onChange={(event) => PRICE_PATTERN.test(event.target.value) && setText(event.target.value)}
            onBlur={(event) => commit(event.target.value)}
            onKeyDown={(event) => {
              if (event.key === "Enter") event.currentTarget.blur()
              if (event.key === "ArrowUp") {
                event.preventDefault()
                bump(STEP)
              }
              if (event.key === "ArrowDown") {
                event.preventDefault()
                bump(-STEP)
              }
            }}
            className="h-8 w-28 rounded-lg border border-border bg-card pl-6 pr-2 text-right text-sm font-medium text-foreground outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/40 disabled:cursor-not-allowed disabled:opacity-70"
          />
        </span>
        <button
          type="button"
          aria-label={`Subir $${STEP} el precio de ${name}`}
          disabled={disabled}
          onClick={() => bump(STEP)}
          className={buttonClass}
        >
          <Plus className="size-3.5" />
        </button>
      </div>
      {showHint ? (
        <span className="text-[11px] text-muted-foreground">{formatPrice(value)} por día</span>
      ) : null}
    </div>
  )
}
