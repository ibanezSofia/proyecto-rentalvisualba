"use client"

import { useEffect } from "react"
import { useRouter } from "next/navigation"
import { useAuthSession } from "@/components/admin/auth-guard"
import type { EmployeeRole } from "@/lib/auth"

export function RoleGuard({
  allow,
  children,
}: {
  allow: EmployeeRole[]
  children: React.ReactNode
}) {
  const session = useAuthSession()
  const router = useRouter()
  const allowed = allow.includes(session.role)

  useEffect(() => {
    if (!allowed) router.replace("/admin")
  }, [allowed, router])

  if (!allowed) return null

  return <>{children}</>
}
