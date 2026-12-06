import { EmployeeManagement } from "@/components/admin/employee-management"
import { RoleGuard } from "@/components/admin/role-guard"

export default function EmployeesPage() {
  return (
    <RoleGuard allow={["ADMINISTRADOR"]}>
      <EmployeeManagement />
    </RoleGuard>
  )
}
