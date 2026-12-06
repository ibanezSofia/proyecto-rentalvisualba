import { CustomerManagement } from "@/components/admin/customer-management"
import { RoleGuard } from "@/components/admin/role-guard"

export default function ClientsPage() {
  return (
    <RoleGuard allow={["ADMINISTRADOR", "RECEPCIONISTA"]}>
      <CustomerManagement />
    </RoleGuard>
  )
}
