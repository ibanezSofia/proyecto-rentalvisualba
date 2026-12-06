"use client"

import { useEffect, useRef, useState } from "react"
import {
  clientsApi,
  type ClientManagementRecord,
  type ClientManagementPage,
  type ClientStatus,
} from "@/lib/clients-api"
import { useAuthSession } from "@/components/admin/auth-guard"
import { DataPagination } from "@/components/admin/data-pagination"
import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"

export function CustomerManagement() {
  const session = useAuthSession()
  const isAdmin = session.role === "ADMINISTRADOR"
  const [results, setResults] = useState<ClientManagementPage | null>(null)
  const [search, setSearch] = useState("")
  const [status, setStatus] = useState<ClientStatus>("ACTIVE")
  const [page, setPage] = useState(0)
  const [size, setSize] = useState(10)
  const [editing, setEditing] = useState<string | null>(null)
  const [displayName, setDisplayName] = useState("")
  const [email, setEmail] = useState("")
  const [phone, setPhone] = useState("")
  const [documentNumber, setDocumentNumber] = useState("")
  const [error, setError] = useState<string | null>(null)
  const [message, setMessage] = useState<string | null>(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const requestSequence = useRef(0)

  async function refresh() {
    const requestId = ++requestSequence.current
    setLoading(true)
    try {
      const response = await clientsApi.management({
        page,
        size,
        search,
        status: isAdmin ? status : "ACTIVE",
      })
      if (requestId === requestSequence.current) {
        setResults(response)
        setError(null)
      }
    } catch (loadError) {
      if (requestId === requestSequence.current) {
        setError(loadError instanceof Error ? loadError.message : "No se pudo cargar la lista de clientes.")
      }
    } finally {
      if (requestId === requestSequence.current) setLoading(false)
    }
  }

  useEffect(() => {
    requestSequence.current += 1
    const timer = window.setTimeout(() => void refresh(), 250)
    return () => window.clearTimeout(timer)
  }, [page, size, search, status, isAdmin])

  useEffect(() => {
    if (results && page >= Math.max(results.totalPages, 1)) {
      setPage(Math.max(results.totalPages - 1, 0))
    }
  }, [page, results])

  function resetForm() {
    setEditing(null)
    setDisplayName("")
    setEmail("")
    setPhone("")
    setDocumentNumber("")
  }

  function startEditing(client: ClientManagementRecord) {
    setEditing(client.id)
    setDisplayName(client.displayName)
    setEmail(client.email)
    setPhone(client.phone)
    setDocumentNumber(client.documentNumber)
    setError(null)
    setMessage(null)
  }

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError(null)
    setMessage(null)
    setSaving(true)
    try {
      const input = { displayName, email, phone, documentNumber }
      if (editing) {
        await clientsApi.update(editing, input)
        setMessage("Cliente actualizado correctamente.")
      } else {
        await clientsApi.create(input)
        setMessage("Cliente creado correctamente.")
      }
      resetForm()
      await refresh()
    } catch (saveError) {
      setError(saveError instanceof Error ? saveError.message : "No se pudo guardar el cliente.")
    } finally {
      setSaving(false)
    }
  }

  async function toggleStatus(client: ClientManagementRecord) {
    if (client.active && !window.confirm(`¿Querés inactivar a ${client.displayName}?`)) return
    setError(null)
    setMessage(null)
    try {
      await clientsApi.updateStatus(client.id, !client.active)
      setMessage(client.active ? "Cliente inactivado." : "Cliente reactivado.")
      await refresh()
    } catch (statusError) {
      setError(statusError instanceof Error ? statusError.message : "No se pudo actualizar el estado del cliente.")
    }
  }

  return (
    <div className="mx-auto max-w-5xl space-y-6 px-4 py-8 sm:px-6">
      <header>
        <h1 className="font-display text-2xl font-bold text-foreground">Clientes</h1>
        <p className="text-sm text-muted-foreground">Administrá los datos de contacto y documento de tus clientes.</p>
      </header>

      <Card className="p-5">
        <h2 className="font-display text-base font-semibold text-foreground">
          {editing ? "Editar cliente" : "Nuevo cliente"}
        </h2>
        <form onSubmit={handleSubmit} className="mt-4 grid gap-4 sm:grid-cols-2">
          <input required maxLength={200} value={displayName} onChange={(event) => setDisplayName(event.target.value)} placeholder="Nombre de visualización" aria-label="Nombre de visualización" className="h-10 rounded-lg border border-border bg-card px-3 text-sm" />
          <input required maxLength={320} type="email" value={email} onChange={(event) => setEmail(event.target.value)} placeholder="Correo electrónico" aria-label="Correo electrónico" className="h-10 rounded-lg border border-border bg-card px-3 text-sm" />
          <input required maxLength={50} value={phone} onChange={(event) => setPhone(event.target.value)} placeholder="Teléfono" aria-label="Teléfono" className="h-10 rounded-lg border border-border bg-card px-3 text-sm" />
          <input required maxLength={100} value={documentNumber} onChange={(event) => setDocumentNumber(event.target.value)} placeholder="Número de documento" aria-label="Número de documento" className="h-10 rounded-lg border border-border bg-card px-3 text-sm" />
          <div className="flex gap-2 sm:col-span-2">
            <Button type="submit" disabled={saving}>{saving ? "Guardando…" : editing ? "Guardar cambios" : "Crear cliente"}</Button>
            {editing && <Button type="button" variant="outline" onClick={resetForm}>Cancelar</Button>}
          </div>
        </form>
        {error && <p role="alert" className="mt-4 rounded-lg bg-destructive/10 px-3 py-2 text-sm text-destructive">{error}</p>}
        {message && <p role="status" className="mt-4 rounded-lg bg-verde/10 px-3 py-2 text-sm text-verde">{message}</p>}
      </Card>

      <Card className="overflow-hidden">
        <div className="flex flex-wrap items-end justify-between gap-3 border-b border-border px-5 py-4">
          <div>
            <h2 className="font-display text-base font-semibold text-foreground">Clientes registrados</h2>
            <p className="text-sm text-muted-foreground">{results?.totalElements ?? 0} clientes</p>
          </div>
          <div className="flex flex-wrap gap-2">
            <input value={search} onChange={(event) => { setSearch(event.target.value); setPage(0) }} placeholder="Buscar clientes" aria-label="Buscar clientes" className="h-9 rounded-lg border border-border bg-card px-3 text-sm" />
            {isAdmin && (
              <select aria-label="Estado de clientes" value={status} onChange={(event) => { setStatus(event.target.value as ClientStatus); setPage(0) }} className="h-9 rounded-lg border border-border bg-card px-3 text-sm">
                <option value="ACTIVE">Activos</option>
                <option value="INACTIVE">Inactivos</option>
              </select>
            )}
          </div>
        </div>
        {loading ? <p className="p-5 text-sm text-muted-foreground">Cargando…</p> : (
          <div className="divide-y divide-border">
            {results?.items.map((client) => (
              <div key={client.id} className="flex flex-wrap items-center justify-between gap-3 px-5 py-4">
                <div className="min-w-0">
                  <p className="font-medium text-foreground">{client.displayName}</p>
                  <p className="break-all text-sm text-muted-foreground">{client.email} · {client.phone} · {client.documentNumber}</p>
                </div>
                <div className="flex gap-2">
                  <Button type="button" variant="outline" size="sm" onClick={() => startEditing(client)}>Editar</Button>
                  {isAdmin && (
                    <Button type="button" variant="outline" size="sm" onClick={() => void toggleStatus(client)}>
                      {client.active ? "Inactivar" : "Reactivar"}
                    </Button>
                  )}
                </div>
              </div>
            ))}
            {results?.items.length === 0 && <p className="p-5 text-sm text-muted-foreground">No hay clientes para mostrar.</p>}
          </div>
        )}
        {results && results.totalElements >= 10 && (
          <div className="border-t border-border p-4">
            <DataPagination
              page={page}
              size={size}
              totalElements={results.totalElements}
              totalPages={results.totalPages}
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
