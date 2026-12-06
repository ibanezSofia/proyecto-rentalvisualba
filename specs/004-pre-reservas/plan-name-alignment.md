# Alineación de nombres del plan con el esquema real

El plan funcional usa nombres en español, mientras que las migraciones existentes y el código usan nombres en inglés. Para evitar renombres destructivos y preservar el historial de Flyway, se mantiene el esquema real y se documenta la correspondencia.

| Nombre del plan | Tabla real | Uso |
|---|---|---|
| `alquileres` | `rentals` | Cabecera de alquiler |
| `lineas_detalle` | `rental_items` | Equipos y precio diario del alquiler |
| `devoluciones` | `return_operations` | Check-in y resultado técnico |
| `pre_reservas` | `pre_reservations` | Cabecera de pre-reserva |
| `pre_reserva_detalle` | `pre_reservation_items` | Equipos de la pre-reserva |
| `clientes` | `clients` | Cliente que solicita la pre-reserva |
| `equipos` | `equipment` | Unidad física reservable |

## Regla

- No se renombran tablas existentes.
- Las nuevas funcionalidades usan los nombres reales del esquema.
- Cualquier documento funcional nuevo debe referenciar esta tabla de correspondencia.
- Las migraciones V1–V9 no se modifican; la nueva estructura entra en V10.
