"use client"

import { useCallback, useEffect, useMemo, useState, type FormEvent } from "react"
import Link from "next/link"
import { CalendarCheck, CheckCircle2, Clock, Info, UserRound } from "lucide-react"
import { Button } from "@/components/ui/button"
import { Modal } from "@/components/ui/modal"
import { Badge } from "@/components/ui/badge"
import { CalendarioDisponibilidad } from "@/components/cliente/calendario-disponibilidad"
import { formatARS, type Equipo } from "@/lib/data"
import { useEquipos } from "@/lib/equipos-context"
import { operativoConfig, stockConfig } from "@/lib/status"
import {
  diasDeRenta,
  fechaLegible,
  horarioDelDia,
  parseISO,
  RESUMEN_HORARIOS,
} from "@/lib/horarios"
import { preReservasApi } from "@/lib/pre-reservas-api"
import { inventoryApi } from "@/lib/inventory-api"
import { ApiError } from "@/lib/api"
import {
  customerAuthApi,
  type CustomerProfile,
} from "@/lib/customer-auth-api"

export function ReservarPanel({
  equipo,
  initialStartDate,
  initialEndDate,
}: {
  equipo: Equipo
  initialStartDate?: string
  initialEndDate?: string
}) {
  const { getEquipo } = useEquipos()
  const precioDia = getEquipo(equipo.id)?.precioDia ?? equipo.precioDia
  const [rango, setRango] = useState<{
    inicio: string | null
    fin: string | null
  }>({ inicio: initialStartDate ?? null, fin: initialEndDate ?? null })
  const [dateAvailable, setDateAvailable] = useState<boolean | null>(null)
  const [checkingAvailability, setCheckingAvailability] = useState(false)
  const [availabilityError, setAvailabilityError] = useState("")
  const [open, setOpen] = useState(false)
  const [enviado, setEnviado] = useState(false)
  const [enviando, setEnviando] = useState(false)
  const [totalRegistrado, setTotalRegistrado] = useState<number | null>(null)
  const [error, setError] = useState("")
  const [customerProfile, setCustomerProfile] = useState<CustomerProfile | null>(null)
  const [checkingCustomer, setCheckingCustomer] = useState(true)
  const [customerError, setCustomerError] = useState("")

  const checkCustomerSession = useCallback(async () => {
    setCheckingCustomer(true)
    setCustomerError("")
    try {
      setCustomerProfile(await customerAuthApi.me())
    } catch (cause) {
      if (cause instanceof ApiError && cause.status === 401) {
        setCustomerProfile(null)
      } else {
        setCustomerProfile(null)
        setCustomerError(
          cause instanceof Error
            ? cause.message
            : "No se pudo verificar tu sesión de cliente.",
        )
      }
    } finally {
      setCheckingCustomer(false)
    }
  }, [])

  const disponible =
    equipo.stock === "IN_DEPOT" && equipo.operatividad === "OPTIMAL"
  const stock = stockConfig[equipo.stock]
  const op = operativoConfig[equipo.operatividad]

  const dias = useMemo(
    () => diasDeRenta(rango.inicio ?? "", rango.fin ?? ""),
    [rango.inicio, rango.fin],
  )
  const total = dias * precioDia
  const rangoListo = dias > 0
  const puedeReservar =
    Boolean(customerProfile) &&
    disponible &&
    rangoListo &&
    dateAvailable === true &&
    !checkingAvailability &&
    !checkingCustomer

  const returnToParams = new URLSearchParams()
  if (rango.inicio) returnToParams.set("startDate", rango.inicio)
  if (rango.fin) returnToParams.set("endDate", rango.fin)
  const returnTo = `/equipo/${encodeURIComponent(equipo.id)}${
    returnToParams.size > 0 ? `?${returnToParams.toString()}` : ""
  }`
  const signInHref = `/cuenta?returnTo=${encodeURIComponent(returnTo)}`

  useEffect(() => {
    void checkCustomerSession()
  }, [checkCustomerSession])

  useEffect(() => {
    function recheckSession() {
      void checkCustomerSession()
    }

    window.addEventListener("focus", recheckSession)
    return () => window.removeEventListener("focus", recheckSession)
  }, [checkCustomerSession])

  useEffect(() => {
    if (
      !customerProfile ||
      checkingCustomer ||
      !rangoListo ||
      !rango.inicio ||
      !rango.fin
    ) {
      setDateAvailable(null)
      setAvailabilityError("")
      setCheckingAvailability(false)
      return
    }

    let active = true
    setCheckingAvailability(true)
    setDateAvailable(null)
    setAvailabilityError("")
    inventoryApi
      .publicCatalog({
        q: equipo.codigo,
        startDate: rango.inicio,
        endDate: rango.fin,
      })
      .then((records) => {
        if (active) {
          setDateAvailable(
            records.find((record) => record.id === equipo.id)?.available ?? false,
          )
        }
      })
      .catch((cause: unknown) => {
        if (active) {
          setAvailabilityError(
            cause instanceof Error
              ? cause.message
              : "No se pudo consultar la disponibilidad para esas fechas.",
          )
        }
      })
      .finally(() => {
        if (active) setCheckingAvailability(false)
      })

    return () => {
      active = false
    }
  }, [
    checkingCustomer,
    customerProfile,
    equipo.codigo,
    equipo.id,
    rango.inicio,
    rango.fin,
    rangoListo,
  ])

  const horarioInicio = rango.inicio
    ? horarioDelDia(parseISO(rango.inicio))
    : null
  const horarioFin = rango.fin ? horarioDelDia(parseISO(rango.fin)) : null

  async function enviarSolicitud(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!customerProfile) {
      setError("Iniciá sesión o creá una cuenta antes de enviar la solicitud.")
      return
    }
    setEnviando(true)
    setError("")
    try {
      const currentProfile = await customerAuthApi.me()
      setCustomerProfile(currentProfile)
      const saved = await preReservasApi.submitForCustomer({
        startDate: rango.inicio!,
        endDate: rango.fin!,
        equipmentIds: [equipo.id],
      })
      setTotalRegistrado(saved.totalAmount)
      setEnviado(true)
    } catch (cause) {
      if (cause instanceof ApiError && cause.status === 401) {
        setCustomerProfile(null)
      }
      setError(
        cause instanceof Error
          ? cause.message
          : "No se pudo enviar la solicitud. Intentá nuevamente.",
      )
    } finally {
      setEnviando(false)
    }
  }

  return (
    <div className="rounded-xl border border-border bg-card p-5 shadow-sm">
      <div className="flex items-baseline justify-between">
        <div>
          <p className="font-display text-2xl font-bold text-foreground">
            {formatARS(precioDia)}
          </p>
          <p className="text-xs text-muted-foreground">por día · IVA incluido</p>
        </div>
        <Badge tone={stock.tone}>{stock.label}</Badge>
      </div>

      {!disponible && (
        <div className="mt-4 flex gap-2 rounded-lg bg-arena/15 p-3 text-sm text-[#4a3327]">
          <Info className="mt-0.5 size-4 shrink-0" />
          <p>
            Actualmente no disponible.
            {equipo.disponibleDesde
              ? ` Fecha probable de liberación: ${equipo.disponibleDesde}.`
              : " Consultá disponibilidad con el mostrador."}
          </p>
        </div>
      )}

      <div className="mt-4 space-y-2 rounded-lg bg-muted/60 p-3 text-sm">
        <div className="flex items-center justify-between">
          <span className="text-muted-foreground">Equipo</span>
          <span className="font-medium text-foreground">{equipo.nombre}</span>
        </div>
        <div className="flex items-center justify-between">
          <span className="text-muted-foreground">Categoría</span>
          <span className="font-medium text-foreground">{equipo.categoria}</span>
        </div>
        <div className="flex items-center justify-between">
          <span className="text-muted-foreground">Ubicación</span>
          <span className="font-medium text-foreground">{equipo.ubicacion}</span>
        </div>
        <div className="flex items-center justify-between">
          <span className="text-muted-foreground">Costo de alquiler</span>
          <span className="font-semibold text-foreground">
            {formatARS(precioDia)} / día
          </span>
        </div>
        <div className="flex flex-wrap items-center gap-1.5 pt-1">
          <Badge tone={stock.tone}>{stock.label}</Badge>
          <Badge tone={op.tone}>{op.label}</Badge>
        </div>
      </div>

      <div className="mt-4 flex gap-2 rounded-lg bg-turquesa/15 p-3 text-xs text-[#26403e]">
        <Clock className="mt-0.5 size-4 shrink-0" />
        <p>
          Horario de atención: {RESUMEN_HORARIOS}. Si el mostrador ya cerró hoy,
          no se puede reservar para hoy; para fechas futuras no hay restricción
          de horario.
        </p>
      </div>

      <div className="mt-4">
        {checkingCustomer ? (
          <p className="rounded-lg bg-muted/60 px-3 py-4 text-center text-sm text-muted-foreground">
            Verificando tu sesión de cliente...
          </p>
        ) : customerError ? (
          <div className="space-y-3 rounded-lg border border-destructive/30 bg-destructive/8 p-4">
            <p role="alert" className="text-sm text-destructive">
              {customerError}
            </p>
            <Button
              type="button"
              variant="outline"
              className="w-full"
              onClick={() => void checkCustomerSession()}
            >
              Reintentar
            </Button>
          </div>
        ) : customerProfile ? (
          <>
            <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-muted-foreground">
              Disponibilidad · elegí desde y hasta
            </p>
            <CalendarioDisponibilidad
              equipo={equipo}
              rango={rango}
              onChange={setRango}
            />
          </>
        ) : (
          <div className="space-y-3 rounded-lg border border-border bg-muted/40 p-4 text-center">
            <UserRound className="mx-auto size-6 text-verde" />
            <p className="text-sm font-medium text-foreground">
              Iniciá sesión para elegir fechas y reservar
            </p>
            <p className="text-xs text-muted-foreground">
              Si todavía no tenés cuenta, podés crearla rápidamente.
            </p>
            <Button
              type="button"
              nativeButton={false}
              render={<Link href={signInHref} />}
              className="w-full"
            >
              Iniciar sesión o crear cuenta
            </Button>
          </div>
        )}
      </div>

      {customerProfile && rangoListo && (
        <div className="mt-4 space-y-1.5 rounded-lg bg-muted/60 p-3 text-sm">
          <div className="flex justify-between">
            <span className="text-muted-foreground">Retiro</span>
            <span className="font-medium text-foreground">
              {fechaLegible(rango.inicio!)}{" "}
              <span className="text-xs text-muted-foreground">
                ({horarioInicio?.abre}–{horarioInicio?.cierra})
              </span>
            </span>
          </div>
          <div className="flex justify-between">
            <span className="text-muted-foreground">Devolución</span>
            <span className="font-medium text-foreground">
              {fechaLegible(rango.fin!)}{" "}
              <span className="text-xs text-muted-foreground">
                ({horarioFin?.abre}–{horarioFin?.cierra})
              </span>
            </span>
          </div>
          <div className="flex justify-between text-muted-foreground">
            <span>
              {formatARS(precioDia)} × {dias}{" "}
              {dias === 1 ? "día" : "días"}
            </span>
            <span>{formatARS(total)}</span>
          </div>
          <div className="flex justify-between border-t border-border pt-1.5 font-semibold text-foreground">
            <span>Total estimado</span>
            <span>{formatARS(total)}</span>
          </div>
        </div>
      )}

      {customerProfile && !rangoListo && (
        <p className="mt-4 rounded-lg bg-muted/40 px-3 py-2 text-center text-xs text-muted-foreground">
          Seleccioná un rango de fechas en el calendario para estimar el alquiler.
        </p>
      )}

      {customerProfile && checkingAvailability ? (
        <p className="mt-3 rounded-lg bg-muted/60 px-3 py-2 text-center text-xs text-muted-foreground">
          Consultando disponibilidad real para esas fechas...
        </p>
      ) : customerProfile && dateAvailable === false ? (
        <p role="status" className="mt-3 rounded-lg bg-arena/15 px-3 py-2 text-center text-xs text-[#4a3327]">
          El equipo no está disponible en ese rango. Elegí otras fechas.
        </p>
      ) : customerProfile && dateAvailable === true ? (
        <p role="status" className="mt-3 rounded-lg bg-verde/10 px-3 py-2 text-center text-xs text-verde">
          Disponible para las fechas seleccionadas.
        </p>
      ) : null}
      {customerProfile && availabilityError ? (
        <p role="alert" className="mt-3 rounded-lg bg-destructive/8 px-3 py-2 text-center text-xs text-destructive">
          {availabilityError}
        </p>
      ) : null}

      {customerProfile ? (
        <Button
          size="lg"
          disabled={!puedeReservar}
          onClick={() => setOpen(true)}
          className="mt-5 w-full"
        >
          <CalendarCheck />
          {rangoListo
            ? `Solicitar pre-reserva · ${dias} ${dias === 1 ? "día" : "días"}`
            : "Solicitar pre-reserva"}
        </Button>
      ) : (
        <Button
          size="lg"
          nativeButton={false}
          render={<Link href={signInHref} />}
          disabled={checkingCustomer || Boolean(customerError)}
          className="mt-5 w-full"
        >
          <UserRound />
          {checkingCustomer ? "Verificando cuenta..." : "Ingresá para reservar"}
        </Button>
      )}
      <p className="mt-2 text-center text-[11px] text-muted-foreground">
        La pre-reserva queda sujeta a autorización del mostrador.
      </p>

      <Modal
        open={open}
        onClose={() => {
          if (enviando) return
          setOpen(false)
          setEnviado(false)
          setTotalRegistrado(null)
          setError("")
        }}
        title={enviado ? "Pre-reserva enviada" : "Confirmar pre-reserva"}
        description={
          enviado
            ? undefined
            : "Revisá los datos antes de enviar la solicitud al mostrador."
        }
      >
        {enviado ? (
          <div className="flex flex-col items-center py-4 text-center">
            <CheckCircle2 className="size-12 text-success" />
            <p className="mt-3 font-display text-lg font-semibold text-foreground">
              ¡Listo! Recibimos tu solicitud
            </p>
            <p className="mt-1 max-w-xs text-sm text-muted-foreground">
              El equipo de mostrador va a validar la disponibilidad de{" "}
              <span className="font-medium text-foreground">
                {equipo.nombre}
              </span>{" "}
              y se pondrá en contacto{" "}
              a través de tu cuenta de cliente.
            </p>
            <p className="mt-2 text-sm font-medium text-foreground">
              Total registrado: {formatARS(totalRegistrado ?? total)}
            </p>
            <Button
              variant="outline"
              className="mt-5"
              onClick={() => {
                setOpen(false)
                setEnviado(false)
                setTotalRegistrado(null)
              }}
            >
              Cerrar
            </Button>
          </div>
        ) : customerProfile ? (
          <form className="space-y-4" onSubmit={enviarSolicitud}>
            <div className="flex gap-3 rounded-lg border border-border p-3">
              <img
                src={equipo.imagen || "/placeholder.svg"}
                alt=""
                className="size-14 rounded-md object-cover"
              />
              <div>
                <p className="font-mono text-[11px] text-muted-foreground">
                  {equipo.codigo}
                </p>
                <p className="font-medium text-foreground">{equipo.nombre}</p>
                <p className="text-sm text-muted-foreground">
                  {equipo.categoria}
                </p>
              </div>
            </div>
            <p className="rounded-lg bg-muted/60 p-3 text-sm text-muted-foreground">
              La solicitud se asociará a tu cuenta de cliente{" "}
              <span className="font-medium text-foreground">
                {customerProfile.displayName} · {customerProfile.email}
              </span>
              .
            </p>
            <dl className="space-y-2 text-sm">
              <div className="flex justify-between">
                <dt className="text-muted-foreground">Retiro</dt>
                <dd className="font-medium text-foreground">
                  {fechaLegible(rango.inicio!)} (
                  {horarioInicio?.abre}–{horarioInicio?.cierra})
                </dd>
              </div>
              <div className="flex justify-between">
                <dt className="text-muted-foreground">Devolución</dt>
                <dd className="font-medium text-foreground">
                  {fechaLegible(rango.fin!)} (
                  {horarioFin?.abre}–{horarioFin?.cierra})
                </dd>
              </div>
              <div className="flex justify-between">
                <dt className="text-muted-foreground">Duración</dt>
                <dd className="font-medium text-foreground">
                  {dias} {dias === 1 ? "día" : "días"}
                </dd>
              </div>
              <div className="flex justify-between border-t border-border pt-2 text-base">
                <dt className="font-semibold text-foreground">Total</dt>
                <dd className="font-bold text-foreground">
                  {formatARS(total)}
                </dd>
              </div>
            </dl>
            {error ? (
              <p
                role="alert"
                className="rounded-lg border border-destructive/30 bg-destructive/8 px-3 py-2 text-sm text-destructive"
              >
                {error}
              </p>
            ) : null}
            <div className="flex gap-2">
              <Button
                type="button"
                variant="outline"
                className="flex-1"
                disabled={enviando}
                onClick={() => {
                  setOpen(false)
                  setError("")
                }}
              >
                Volver
              </Button>
              <Button className="flex-1" type="submit" disabled={enviando || checkingCustomer}>
                {enviando ? "Enviando..." : "Enviar solicitud"}
              </Button>
            </div>
          </form>
        ) : (
          <div className="space-y-4">
            <p role="alert" className="text-sm text-destructive">
              {error || "Tu sesión ya no está activa. Iniciá sesión para continuar."}
            </p>
            <Button
              type="button"
              nativeButton={false}
              render={<Link href={signInHref} />}
              className="w-full"
            >
              Iniciar sesión o crear cuenta
            </Button>
          </div>
        )}
      </Modal>
    </div>
  )
}