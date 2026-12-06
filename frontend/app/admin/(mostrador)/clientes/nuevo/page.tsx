import { ClientCreationForm } from "@/components/admin/client-creation-form"
import { RoleGuard } from "@/components/admin/role-guard"

export const metadata = {
  title: "Crear cliente · Mostrador",
}

export default function CreateClientPage() {
  return (
    <RoleGuard allow={["ADMINISTRADOR", "RECEPCIONISTA"]}>
      <div className="mx-auto max-w-2xl px-4 py-8 sm:px-6">
        <header className="mb-6">
          <h1 className="font-display text-2xl font-bold text-foreground">Crear cliente</h1>
          <p className="text-sm text-muted-foreground">
            Registrá los datos del cliente para asociarlo a sus alquileres.
          </p>
        </header>
        <ClientCreationForm />
      </div>
    </RoleGuard>
  )
}
