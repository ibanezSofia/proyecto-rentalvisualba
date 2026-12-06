"use client"

import Image from "next/image"
import Link from "next/link"
import { ChevronRight, MapPin, PackageCheck, Wrench } from "lucide-react"
import { EquipoCard } from "@/components/cliente/equipo-card"
import { ReservarPanel } from "@/components/cliente/reservar-panel"
import { Badge } from "@/components/ui/badge"
import { useEquipos } from "@/lib/equipos-context"
import { formatARS } from "@/lib/data"
import { operativoConfig, stockConfig } from "@/lib/status"

export function EquipoPageClient({
  equipoId,
  startDate,
  endDate,
}: {
  equipoId: string
  startDate?: string
  endDate?: string
}) {
  const { equipos, loading, error, getEquipo } = useEquipos()
  const equipo = getEquipo(equipoId)

  if (loading) {
    return (
      <p className="mx-auto max-w-6xl px-4 py-16 text-center text-sm text-muted-foreground sm:px-6">
        Cargando equipo...
      </p>
    )
  }

  if (error || !equipo) {
    return (
      <div className="mx-auto max-w-6xl px-4 py-16 text-center sm:px-6">
        <p className="font-display text-xl font-semibold text-foreground">
          {error ? "No se pudo cargar el equipo" : "Equipo no encontrado"}
        </p>
        <p className="mt-2 text-sm text-muted-foreground">
          {error || "El equipo ya no está disponible en el catálogo."}
        </p>
        <Link
          href="/"
          className="mt-5 inline-block rounded-lg bg-verde px-4 py-2 text-sm font-semibold text-primary-foreground"
        >
          Volver al catálogo
        </Link>
      </div>
    )
  }

  const stock = stockConfig[equipo.stock]
  const op = operativoConfig[equipo.operatividad]
  const relacionados = equipos
    .filter((item) => item.categoria === equipo.categoria && item.id !== equipo.id)
    .slice(0, 3)

  return (
    <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6">
      <nav className="flex items-center gap-1 text-sm text-muted-foreground">
        <Link href="/" className="hover:text-foreground">
          Catálogo
        </Link>
        <ChevronRight className="size-4" />
        <span className="text-foreground">{equipo.categoria}</span>
      </nav>

      <div className="mt-6 grid gap-8 lg:grid-cols-[1.4fr_1fr]">
        <div>
          <div className="relative aspect-[4/3] overflow-hidden rounded-2xl border border-border bg-muted">
            <Image
              src={equipo.imagen || "/placeholder.svg"}
              alt={equipo.nombre}
              fill
              sizes="(max-width: 1024px) 100vw, 60vw"
              className="object-cover"
              priority
            />
          </div>

          <div className="mt-6">
            <p className="font-mono text-xs text-muted-foreground">
              {equipo.codigo}
            </p>
            <h1 className="mt-1 font-display text-3xl font-bold text-foreground">
              {equipo.nombre}
            </h1>
            <div className="mt-3 flex flex-wrap items-center gap-2">
              <Badge tone={stock.tone}>
                <PackageCheck className="size-3.5" />
                {stock.label}
              </Badge>
              <Badge tone={op.tone}>
                <Wrench className="size-3.5" />
                {op.label}
              </Badge>
              <span className="inline-flex items-center gap-1 text-sm text-muted-foreground">
                <MapPin className="size-3.5" />
                {equipo.ubicacion}
              </span>
            </div>

            <p className="mt-5 max-w-prose text-pretty leading-relaxed text-muted-foreground">
              {equipo.descripcion}
            </p>
            <p className="mt-4 text-sm text-muted-foreground">
              {formatARS(equipo.precioDia)} por día · IVA incluido
            </p>
          </div>
        </div>

        <aside className="lg:sticky lg:top-24 lg:self-start">
          <ReservarPanel
            equipo={equipo}
            initialStartDate={startDate}
            initialEndDate={endDate}
          />
        </aside>
      </div>

      {relacionados.length > 0 && (
        <section className="mt-16">
          <h2 className="font-display text-xl font-bold text-foreground">
            Otros equipos de {equipo.categoria}
          </h2>
          <div className="mt-5 grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-3">
            {relacionados.map((item) => (
              <EquipoCard key={item.id} equipo={item} />
            ))}
          </div>
        </section>
      )}
    </div>
  )
}
