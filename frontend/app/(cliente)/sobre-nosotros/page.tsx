import type { Metadata } from "next"
import Link from "next/link"
import {
  ArrowRight,
  Camera,
  Check,
  Lightbulb,
  MapPin,
  Mic,
  Zap,
} from "lucide-react"
import { Button } from "@/components/ui/button"

export const metadata: Metadata = {
  title: "Sobre nosotros | Rental Visual BA",
  description:
    "Conocé Rental Visual BA: alquiler de equipamiento audiovisual profesional en Buenos Aires para producciones y proyectos.",
}

const equipment = [
  { icon: Camera, label: "Cámaras y ópticas" },
  { icon: Mic, label: "Sonido" },
  { icon: Lightbulb, label: "Iluminación" },
  { icon: Zap, label: "Generadores" },
]

const benefits = [
  "Catálogo de equipos audiovisuales para cada etapa de tu producción.",
  "Información clara sobre disponibilidad y estado técnico.",
  "Gestión de reservas, entregas y devoluciones en un mismo lugar.",
]

export default function SobreNosotrosPage() {
  return (
    <>
      <section className="relative overflow-hidden bg-marron text-primary-foreground">
        <div
          className="pointer-events-none absolute inset-0 opacity-[0.08]"
          style={{
            backgroundImage:
              "radial-gradient(circle at 18% 25%, #92d1cd 0, transparent 42%), radial-gradient(circle at 85% 0%, #d2a893 0, transparent 38%)",
          }}
        />
        <div className="relative mx-auto max-w-6xl px-4 py-16 sm:px-6 sm:py-24">
          <span className="inline-flex items-center gap-2 rounded-full border border-white/15 bg-white/5 px-3 py-1 text-xs font-medium text-turquesa">
            <MapPin className="size-3.5" />
            Buenos Aires
          </span>
          <h1 className="mt-5 max-w-3xl text-balance font-display text-4xl font-bold leading-tight sm:text-5xl">
            Sobre Rental Visual BA
          </h1>
          <p className="mt-5 max-w-2xl text-pretty text-lg leading-relaxed text-primary-foreground/75">
            Acercamos equipamiento audiovisual profesional a productoras,
            realizadores y equipos creativos para que puedan enfocarse en hacer
            realidad sus proyectos.
          </p>
          <div className="mt-8">
            <Button
              size="lg"
              nativeButton={false}
              render={<Link href="/" />}
              className="bg-turquesa text-[#26403e] hover:bg-turquesa/85"
            >
              Explorar catálogo
              <ArrowRight />
            </Button>
          </div>
        </div>
      </section>

      <section className="mx-auto grid max-w-6xl gap-10 px-4 py-16 sm:px-6 md:grid-cols-[1.1fr_0.9fr] md:items-center md:py-20">
        <div>
          <p className="text-sm font-semibold uppercase tracking-[0.16em] text-verde">
            Qué hacemos
          </p>
          <h2 className="mt-3 font-display text-3xl font-bold text-foreground sm:text-4xl">
            Todo lo que necesitás para contar tu historia.
          </h2>
          <p className="mt-5 max-w-xl leading-relaxed text-muted-foreground">
            Somos un servicio de alquiler de equipamiento audiovisual en
            Buenos Aires. Reunimos distintas categorías de equipos en un
            catálogo para que puedas encontrar lo que necesitás y organizar tu
            alquiler con información clara.
          </p>
        </div>

        <div className="grid grid-cols-2 gap-3">
          {equipment.map(({ icon: Icon, label }) => (
            <div
              key={label}
              className="flex min-h-32 flex-col justify-between rounded-2xl border border-border bg-card p-5 shadow-sm"
            >
              <span className="flex size-10 items-center justify-center rounded-xl bg-crema-oscuro text-verde">
                <Icon className="size-5" />
              </span>
              <span className="mt-5 font-display font-semibold text-foreground">
                {label}
              </span>
            </div>
          ))}
        </div>
      </section>

      <section className="bg-crema-oscuro">
        <div className="mx-auto grid max-w-6xl gap-8 px-4 py-16 sm:px-6 md:grid-cols-2 md:items-center md:py-20">
          <div>
            <p className="text-sm font-semibold uppercase tracking-[0.16em] text-verde">
              Nuestra forma de trabajar
            </p>
            <h2 className="mt-3 font-display text-3xl font-bold text-foreground sm:text-4xl">
              Una experiencia simple, de la búsqueda a la devolución.
            </h2>
          </div>
          <ul className="space-y-4">
            {benefits.map((benefit) => (
              <li key={benefit} className="flex gap-3 text-foreground/80">
                <span className="mt-0.5 flex size-6 shrink-0 items-center justify-center rounded-full bg-verde text-primary-foreground">
                  <Check className="size-4" />
                </span>
                <span className="leading-relaxed">{benefit}</span>
              </li>
            ))}
          </ul>
        </div>
      </section>

      <section className="mx-auto max-w-6xl px-4 py-16 sm:px-6 md:py-20">
        <div className="flex flex-col items-start justify-between gap-6 rounded-3xl bg-verde p-8 text-primary-foreground sm:p-10 md:flex-row md:items-center">
          <div>
            <h2 className="font-display text-2xl font-bold sm:text-3xl">
              ¿Tenés una producción en marcha?
            </h2>
            <p className="mt-2 max-w-xl text-primary-foreground/75">
              Explorá el catálogo y encontrá el equipamiento para tu próximo
              proyecto.
            </p>
          </div>
          <Button
            size="lg"
            nativeButton={false}
            render={<Link href="/" />}
            className="shrink-0 bg-turquesa text-[#26403e] hover:bg-turquesa/85"
          >
            Ver catálogo
            <ArrowRight />
          </Button>
        </div>
      </section>
    </>
  )
}
