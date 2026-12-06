import type { EquipmentActivity } from "@/lib/dashboard-api"

export function OcupacionCard({
  equipmentActivity,
}: {
  equipmentActivity: EquipmentActivity[]
}) {
  return (
    <section className="rounded-xl border border-border bg-card p-5 shadow-sm">
      <h2 className="font-display text-base font-semibold text-foreground">
        Ocupación por equipo
      </h2>
      <p className="text-xs text-muted-foreground">
        Equipos con mayor demanda histórica
      </p>

      {equipmentActivity.length === 0 ? (
        <p className="mt-5 text-sm text-muted-foreground">
          Todavía no hay operaciones históricas para mostrar.
        </p>
      ) : (
      <ul className="mt-5 space-y-4">
        {equipmentActivity.map((e) => (
          <li key={e.equipmentId}>
            <div className="flex items-center justify-between gap-3 text-sm">
              <span className="font-medium text-foreground">{e.name}</span>
              <span className="text-xs text-muted-foreground">
                {e.operationCount} operaciones
              </span>
              <span className="font-display font-bold text-foreground">
                {e.relativePercent}%
              </span>
            </div>
            <div className="mt-1.5 h-2 overflow-hidden rounded-full bg-muted">
              <div
                className="h-full rounded-full bg-verde transition-all"
                style={{ width: `${e.relativePercent}%` }}
              />
            </div>
          </li>
        ))}
      </ul>
      )}
    </section>
  )
}