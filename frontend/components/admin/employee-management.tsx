"use client"

import { useEffect, useMemo, useState } from "react"
import {
  createEmployee,
  listEmployees,
  type EmployeeRecord,
  type EmployeeRole,
  updateEmployee,
} from "@/lib/auth"
import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { DataPagination } from "@/components/admin/data-pagination"

const initialPageSize = 10

const roles: { value: EmployeeRole; label: string }[] = [
  { value: "ADMINISTRADOR", label: "Administrador" },
  { value: "RECEPCIONISTA", label: "Recepcionista" },
  { value: "TECNICO", label: "Técnico" },
]

export function EmployeeManagement() {
  const [employees, setEmployees] = useState<EmployeeRecord[]>([])
  const [name, setName] = useState("")
  const [email, setEmail] = useState("")
  const [password, setPassword] = useState("")
  const [role, setRole] = useState<EmployeeRole>("RECEPCIONISTA")
  const [error, setError] = useState<string | null>(null)
  const [message, setMessage] = useState<string | null>(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [page, setPage] = useState(0)
  const [size, setSize] = useState(initialPageSize)

  const visibleEmployees = useMemo(
    () => employees.slice(page * size, (page + 1) * size),
    [employees, page, size],
  )

  async function refresh() {
    try {
      setEmployees(await listEmployees())
      setError(null)
    } catch {
      setError("No se pudo cargar la lista de empleados.")
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void refresh()
  }, [])

  async function handleCreate(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError(null)
    setMessage(null)
    setSaving(true)
    try {
      await createEmployee({ email, displayName: name, role, temporaryPassword: password })
      setName("")
      setEmail("")
      setPassword("")
      setMessage("Empleado creado correctamente.")
      setPage(0)
      await refresh()
    } catch (creationError) {
      setError(creationError instanceof Error ? creationError.message : "No se pudo crear el empleado.")
    } finally {
      setSaving(false)
    }
  }

  async function toggleEmployee(employee: EmployeeRecord) {
    setError(null)
    try {
      await updateEmployee(employee.id, {
        displayName: employee.displayName,
        role: employee.role,
        active: !employee.active,
      })
      await refresh()
    } catch (updateError) {
      setError(updateError instanceof Error ? updateError.message : "No se pudo actualizar el empleado.")
    }
  }

  return (
    <div className="mx-auto max-w-5xl space-y-6 px-4 py-8 sm:px-6">
      <header>
        <h1 className="font-display text-2xl font-bold text-foreground">Empleados</h1>
        <p className="text-sm text-muted-foreground">Creá cuentas y asigná uno de los tres roles fijos.</p>
      </header>

      <Card className="p-5">
        <h2 className="font-display text-base font-semibold text-foreground">Nuevo empleado</h2>
        <form onSubmit={handleCreate} className="mt-4 grid gap-4 sm:grid-cols-2">
          <input required value={name} onChange={(event) => setName(event.target.value)} placeholder="Nombre completo" className="h-10 rounded-lg border border-border bg-card px-3 text-sm" />
          <input required type="email" value={email} onChange={(event) => setEmail(event.target.value)} placeholder="mail@empresa.com" className="h-10 rounded-lg border border-border bg-card px-3 text-sm" />
          <input required minLength={5} type="password" value={password} onChange={(event) => setPassword(event.target.value)} placeholder="Contraseña temporal" className="h-10 rounded-lg border border-border bg-card px-3 text-sm" />
          <select value={role} onChange={(event) => setRole(event.target.value as EmployeeRole)} className="h-10 rounded-lg border border-border bg-card px-3 text-sm">
            {roles.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
          </select>
          <Button type="submit" disabled={saving} className="sm:col-span-2">{saving ? "Guardando…" : "Crear empleado"}</Button>
        </form>
        {error && <p className="mt-4 rounded-lg bg-destructive/10 px-3 py-2 text-sm text-destructive">{error}</p>}
        {message && <p className="mt-4 rounded-lg bg-verde/10 px-3 py-2 text-sm text-verde">{message}</p>}
      </Card>

      <Card className="overflow-hidden">
        <div className="border-b border-border px-5 py-4">
          <h2 className="font-display text-base font-semibold text-foreground">Empleados registrados</h2>
        </div>
        {loading ? <p className="p-5 text-sm text-muted-foreground">Cargando…</p> : (
          <div className="divide-y divide-border">
            {visibleEmployees.map((employee) => (
              <div key={employee.id} className="flex flex-wrap items-center justify-between gap-3 px-5 py-4">
                <div>
                  <p className="font-medium text-foreground">{employee.displayName}</p>
                  <p className="text-sm text-muted-foreground">{employee.email} · {roles.find((item) => item.value === employee.role)?.label}</p>
                </div>
                <Button type="button" variant="outline" size="sm" onClick={() => void toggleEmployee(employee)}>
                  {employee.active ? "Desactivar" : "Activar"}
                </Button>
              </div>
            ))}
            {employees.length === 0 && <p className="p-5 text-sm text-muted-foreground">No hay empleados registrados.</p>}
          </div>
        )}
        {employees.length >= initialPageSize && (
          <div className="border-t border-border p-4">
            <DataPagination
              page={page}
              size={size}
              totalElements={employees.length}
              totalPages={Math.ceil(employees.length / size)}
              loading={loading}
              onPageChange={setPage}
              onSizeChange={(nextSize) => {
                setPage(0)
                setSize(nextSize)
              }}
            />
          </div>
        )}
      </Card>
    </div>
  )
}
