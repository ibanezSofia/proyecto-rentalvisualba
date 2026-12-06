import { ReturnRegistration } from "@/components/admin/return-registration"
import { RoleGuard } from "@/components/admin/role-guard"

export const metadata = {
  title: "Recepción de mercadería — Mostrador",
}

export default function DevolucionesPage() {
  return (
    <RoleGuard allow={["TECNICO"]}>
      <div className="mx-auto max-w-3xl px-4 py-8 sm:px-6">
        <header className="mb-6">
          <h1 className="font-display text-2xl font-bold text-foreground">
            Recepción de mercadería
          </h1>
          <p className="text-sm text-muted-foreground">
            Registrá si recibiste cada equipo, su estado técnico y su ubicación en el calendario.
          </p>
        </header>
        <ReturnRegistration />
      </div>
    </RoleGuard>
  )
}
