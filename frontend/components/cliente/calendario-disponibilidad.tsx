"use client"

import { CalendarioRango, type RangoFechas } from "@/components/ui/calendario-rango"
import { estadoDia } from "@/lib/horarios"
import type { Equipo } from "@/lib/data"

export type { RangoFechas }

export function CalendarioDisponibilidad({
  equipo,
  rango,
  onChange,
}: {
  equipo: Equipo
  rango: RangoFechas
  onChange: (r: RangoFechas) => void
}) {
  return (
    <CalendarioRango
      rango={rango}
      onChange={onChange}
      estadoDia={(dia) => estadoDia(equipo, dia)}
    />
  )
}
