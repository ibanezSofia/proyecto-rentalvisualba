"use client"

import { ChevronDown } from "lucide-react"
import { toneClasses, type BadgeTone } from "@/lib/status"
import { cn } from "@/lib/utils"

type Option<T extends string> = { value: T; label: string; tone: BadgeTone }

export function StatusSelect<T extends string>({
  value,
  options,
  label,
  disabled,
  onChange,
}: {
  value: T
  options: Option<T>[]
  label: string
  disabled?: boolean
  onChange: (value: T) => void
}) {
  const current = options.find((option) => option.value === value)
  return (
    <span className="relative inline-flex">
      <select
        aria-label={label}
        value={value}
        disabled={disabled}
        onChange={(event) => onChange(event.target.value as T)}
        className={cn(
          "inline-flex h-7 cursor-pointer appearance-none items-center gap-1.5 rounded-full border py-0 pl-2.5 pr-7 text-xs font-medium whitespace-nowrap outline-none transition-colors focus-visible:ring-3 focus-visible:ring-ring/50 disabled:cursor-not-allowed disabled:opacity-70",
          toneClasses[current?.tone ?? "gris"],
        )}
      >
        {options.map((option) => (
          <option key={option.value} value={option.value} className="bg-card text-foreground">
            {option.label}
          </option>
        ))}
      </select>
      <ChevronDown
        className="pointer-events-none absolute right-2 top-1/2 size-3 -translate-y-1/2"
        aria-hidden="true"
      />
    </span>
  )
}
