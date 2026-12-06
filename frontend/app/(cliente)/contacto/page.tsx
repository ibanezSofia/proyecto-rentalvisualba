import type { Metadata } from "next"
import {
  Clock,
  MapPin,
  MessageCircle,
  Phone,
} from "lucide-react"
import { RESUMEN_HORARIOS } from "@/lib/horarios"

export const metadata: Metadata = {
  title: "Contacto | Rental Visual BA",
  description:
    "Contactá a Rental Visual BA para consultas sobre alquiler de equipamiento audiovisual.",
}

const contactDetails = [
  {
    icon: Phone,
    label: "Teléfono",
    value: "+54 11 5555-0100",
    href: "tel:+541155550100",
  },
  {
    icon: MessageCircle,
    label: "WhatsApp",
    value: "+54 11 5555-0100",
    href: "https://wa.me/541155550100",
  },
  {
    icon: MapPin,
    label: "Dirección",
    value: "Av. Corrientes 1234, CABA",
    href: "https://maps.google.com/?q=Av.+Corrientes+1234,+CABA",
  },
  {
    icon: Clock,
    label: "Horario de atención",
    value: RESUMEN_HORARIOS,
  },
]

const mapSrc =
  "https://maps.google.com/maps?q=Av.+Corrientes+1234,+CABA&t=&z=15&ie=UTF8&iwloc=&output=embed"

export default function ContactoPage() {
  return (
    <section className="mx-auto max-w-6xl px-4 py-12 sm:px-6 sm:py-16">
      <header className="mb-8 sm:mb-10">
        <p className="text-sm font-semibold uppercase tracking-[0.16em] text-verde">
          Rental Visual BA
        </p>
        <h1 className="mt-2 font-display text-3xl font-bold text-foreground sm:text-4xl">
          Contacto
        </h1>
      </header>

      <div className="grid gap-6 lg:grid-cols-[0.85fr_1.15fr] lg:items-stretch">
        <div className="rounded-3xl border border-border bg-card p-6 shadow-sm sm:p-8">
          <h2 className="font-display text-xl font-bold text-foreground sm:text-2xl">
            Información de contacto
          </h2>
          <ul className="mt-7 space-y-6">
            {contactDetails.map(({ icon: Icon, label, value, href }) => {
              const row = (
                <div className="flex items-start gap-4">
                  <span className="flex size-11 shrink-0 items-center justify-center rounded-xl bg-crema-oscuro text-verde">
                    <Icon className="size-5" />
                  </span>
                  <div className="min-w-0">
                    <p className="text-xs font-semibold uppercase tracking-[0.14em] text-muted-foreground">
                      {label}
                    </p>
                    <p className="mt-1 text-sm font-medium leading-relaxed text-foreground sm:text-base">
                      {value}
                    </p>
                  </div>
                </div>
              )

              return (
                <li key={label}>
                  {href ? (
                    <a
                      href={href}
                      className="block rounded-xl transition-colors hover:text-verde"
                      {...(href.startsWith("http")
                        ? { target: "_blank", rel: "noreferrer" }
                        : {})}
                    >
                      {row}
                    </a>
                  ) : (
                    row
                  )}
                </li>
              )
            })}
          </ul>
        </div>

        <div className="relative min-h-[320px] overflow-hidden rounded-3xl border border-border bg-crema-oscuro shadow-sm sm:min-h-[420px] lg:min-h-[520px]">
          <iframe
            src={mapSrc}
            title="Ubicación de Rental Visual BA en Google Maps"
            className="absolute inset-0 size-full"
            loading="lazy"
            allowFullScreen
            referrerPolicy="no-referrer-when-downgrade"
          />
        </div>
      </div>
    </section>
  )
}
