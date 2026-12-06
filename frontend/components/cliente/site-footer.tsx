import Link from "next/link"
import { Brand } from "@/components/brand"

export function SiteFooter() {
  return (
    <footer className="mt-20 border-t border-border bg-crema-oscuro">
      <div className="mx-auto grid max-w-6xl gap-8 px-4 py-12 sm:px-6 md:grid-cols-3">
        <div>
          <Link
            href="/sobre-nosotros"
            className="inline-flex rounded-lg focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-verde"
            aria-label="Sobre nosotros - Rental Visual BA"
          >
            <Brand />
          </Link>
          <p className="mt-4 max-w-xs text-sm text-muted-foreground">
            Alquiler de equipamiento audiovisual profesional en Buenos Aires.
            Cámaras, ópticas, sonido, iluminación y generadores.
          </p>
        </div>
        <div>
          <h3 className="font-display text-sm font-semibold text-foreground">
            Navegación
          </h3>
          <ul className="mt-4 space-y-2 text-sm text-muted-foreground">
            <li>
              <Link href="/" className="hover:text-foreground">
                Catálogo
              </Link>
            </li>
            <li>
              <Link href="/contacto" className="hover:text-foreground">
                Contacto
              </Link>
            </li>
            <li>
              <Link href="/sobre-nosotros" className="hover:text-foreground">
                Sobre nosotros
              </Link>
            </li>
          </ul>
        </div>
        <div>
          <h3 className="font-display text-sm font-semibold text-foreground">
            Contacto
          </h3>
          <ul className="mt-4 space-y-2 text-sm text-muted-foreground">
            <li>
              <a href="https://maps.google.com/?q=Av.+Corrientes+1234,+CABA" className="hover:text-foreground">
                Av. Corrientes 1234, CABA
              </a>
            </li>
            <li>
              <a href="tel:+541155550100" className="hover:text-foreground">
                +54 11 5555-0100
              </a>
            </li>
            <li>
              <a href="mailto:hola@rentalvisual.ba" className="hover:text-foreground">
                hola@rentalvisual.ba
              </a>
            </li>
          </ul>
        </div>
      </div>
      <div className="border-t border-border py-5">
        <p className="mx-auto max-w-6xl px-4 text-xs text-muted-foreground sm:px-6">
          © {new Date().getFullYear()}{" "}
          <Link href="/sobre-nosotros" className="font-medium hover:text-foreground">
            Rental Visual BA
          </Link>
          . Prototipo de catálogo y gestión de alquileres.
        </p>
      </div>
    </footer>
  )
}
