import { MostradorDashboard } from "@/components/admin/mostrador-dashboard"
import { RoleGuard } from "@/components/admin/role-guard"

export const metadata = {
  title: "Panel de mostrador · Rental Visual BA",
}

export default function AdminDashboard() {
  return (
    <RoleGuard
      allow={["ADMINISTRADOR", "RECEPCIONISTA"]}
      redirectTo="/admin/devoluciones"
    >
      <div className="mx-auto max-w-5xl px-4 py-8 sm:px-6">
        <header>
          <h1 className="font-display text-2xl font-bold text-foreground">
            Panel de mostrador
          </h1>
          <p className="text-sm text-muted-foreground">
            Estado del inventario, reservas pendientes y devoluciones.
          </p>
        </header>

        <MostradorDashboard />
      </div>
    </RoleGuard>
  )
}
