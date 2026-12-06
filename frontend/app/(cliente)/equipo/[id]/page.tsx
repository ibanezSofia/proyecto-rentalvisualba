import { EquipoPageClient } from "@/components/cliente/equipo-page-client"

export default async function EquipoPage({
  params,
  searchParams,
}: {
  params: Promise<{ id: string }>
  searchParams: Promise<{ startDate?: string; endDate?: string }>
}) {
  const [{ id }, query] = await Promise.all([params, searchParams])
  return (
    <EquipoPageClient
      equipoId={id}
      startDate={query.startDate}
      endDate={query.endDate}
    />
  )
}
