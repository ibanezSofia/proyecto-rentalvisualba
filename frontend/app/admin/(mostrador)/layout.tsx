import type { ReactNode } from "react"
import { AuthGuard } from "@/components/admin/auth-guard"
import { AdminSidebar } from "@/components/admin/admin-sidebar"
import { AdminTopbar } from "@/components/admin/admin-topbar"

export const metadata = {
  title: "Mostrador · Rental Visual BA",
}

export default function MostradorLayout({ children }: { children: ReactNode }) {
  return (
    <AuthGuard>
      <div className="min-h-dvh bg-background md:pl-60">
        <AdminSidebar />
        <div className="flex min-h-dvh flex-col">
          <AdminTopbar />
          <div className="flex-1">{children}</div>
        </div>
      </div>
    </AuthGuard>
  )
}