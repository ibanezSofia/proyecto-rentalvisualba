import { RentalCreationForm } from "@/components/admin/rental-creation-form"
import { RoleGuard } from "@/components/admin/role-guard"

export const metadata = {
  title: "Crear alquiler · Mostrador",
}

export default function CreateRentalPage() {
  return (
    <RoleGuard allow={["ADMINISTRADOR", "RECEPCIONISTA"]}>
      <div className="mx-auto max-w-3xl px-4 py-8 sm:px-6">
        <header className="mb-6">
          <h1 className="font-display text-2xl font-bold text-foreground">Crear alquiler</h1>
          <p className="text-sm text-muted-foreground">
            Elegí el cliente, el período y los equipos; el total se calcula con las tarifas vigentes.
          </p>
        </header>
        <RentalCreationForm />
      </div>
    </RoleGuard>
  )
}
