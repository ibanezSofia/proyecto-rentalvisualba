"use client"

import { useCallback, useEffect, useState } from "react"
import { preReservasApi } from "@/lib/pre-reservas-api"
import type {
  PreReserva,
  PreReservaDecision,
  PreReservaDraft,
} from "@/lib/pre-reservas"
import {
  fromApiPreReservation,
  toApiPayload,
} from "@/lib/pre-reservas"

function messageOf(cause: unknown, fallback: string) {
  return cause instanceof Error ? cause.message : fallback
}

type Deciding = { id: string; decision: PreReservaDecision }

export function usePreReservas() {
  const [reservas, setReservas] = useState<PreReserva[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState("")
  const [actionError, setActionError] = useState("")
  const [saving, setSaving] = useState(false)
  const [deciding, setDeciding] = useState<Deciding | null>(null)

  const load = useCallback(async () => {
    setLoading(true)
    setError("")
    try {
      const records = await preReservasApi.list()
      setReservas(records.map(fromApiPreReservation))
    } catch (cause) {
      setError(messageOf(cause, "No se pudieron cargar las pre-reservas."))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    void load()
  }, [load])

  const create = useCallback(async (draft: PreReservaDraft) => {
    setSaving(true)
    setActionError("")
    try {
      const saved = fromApiPreReservation(
        await preReservasApi.create(toApiPayload(draft)),
      )
      setReservas((current) => [saved, ...current])
      return saved
    } catch (cause) {
      setActionError(messageOf(cause, "No se pudo crear la pre-reserva."))
      return null
    } finally {
      setSaving(false)
    }
  }, [])

  const update = useCallback(async (id: string, draft: PreReservaDraft) => {
    setSaving(true)
    setActionError("")
    try {
      const saved = fromApiPreReservation(
        await preReservasApi.update(id, toApiPayload(draft)),
      )
      setReservas((current) =>
        current.map((reserva) => (reserva.id === saved.id ? saved : reserva)),
      )
      return saved
    } catch (cause) {
      setActionError(messageOf(cause, "No se pudo actualizar la pre-reserva."))
      return null
    } finally {
      setSaving(false)
    }
  }, [])

  const decide = useCallback(async (id: string, decision: PreReservaDecision) => {
    setDeciding({ id, decision })
    setActionError("")
    try {
      const saved = fromApiPreReservation(await preReservasApi.decide(id, decision))
      setReservas((current) =>
        current.map((reserva) => (reserva.id === saved.id ? saved : reserva)),
      )
      return saved
    } catch (cause) {
      setActionError(messageOf(cause, "No se pudo procesar la pre-reserva."))
      return null
    } finally {
      setDeciding(null)
    }
  }, [])

  return {
    reservas,
    loading,
    error,
    actionError,
    saving,
    deciding,
    load,
    create,
    update,
    decide,
    setActionError,
  }
}
