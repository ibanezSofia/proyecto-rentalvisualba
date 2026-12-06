import { DashboardSummary } from "@/components/admin/dashboard-summary"
import { RoleGuard } from "@/components/admin/role-guard"

export const metadata = {
  title: "Resumen · Mostrador",
}

export default function ResumenPage() {
  return (
    <RoleGuard allow={["ADMINISTRADOR"]}>
      <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6">
        <header>
          <h1 className="font-display text-2xl font-bold text-foreground">
            Resumen
          </h1>
          <p className="text-sm text-muted-foreground">
            Métricas, ingresos y ocupación del mes.
          </p>
        </header>

        <DashboardSummary />
      </div>
    </RoleGuard>
  )
}