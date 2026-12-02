import * as React from "react"
import { Eye, EyeOff } from "lucide-react"

import { cn } from "@/lib/utils"
import { Input } from "@/components/ui/input"

/*
 * Variante de Input para contraseñas: ícono de ojo que alterna entre
 * type="password"/"text" — pedido explícito del usuario para Login y
 * cualquier otro campo de contraseña que se agregue después (reset,
 * cambio de contraseña en Opciones). Vive en components/ui/ porque es una
 * variante genérica de la primitiva Input, no algo específico de una
 * pantalla — ver docs/context/frontend.md.
 */
function PasswordInput({ className, disabled, ...props }) {
  const [visible, setVisible] = React.useState(false)

  return (
    <div className="relative">
      <Input
        type={visible ? "text" : "password"}
        disabled={disabled}
        className={cn("pr-8 max-md:pr-11", className)}
        {...props}
      />
      <button
        type="button"
        disabled={disabled}
        aria-label={visible ? "Ocultar contraseña" : "Mostrar contraseña"}
        aria-pressed={visible}
        onClick={() => setVisible((v) => !v)}
        className="absolute inset-y-0 right-2 flex items-center justify-center rounded-control px-1 max-md:right-0 max-md:min-w-11 max-md:after:absolute max-md:after:inset-x-0 max-md:after:-inset-y-1.5 max-md:after:content-[''] text-ink-faint transition-colors duration-(--dur-fast) ease-standard focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-(--focus-ring) hover:text-ink-soft disabled:pointer-events-none disabled:text-(--disabled-fg)"
      >
        {visible ? <EyeOff size={16} /> : <Eye size={16} />}
      </button>
    </div>
  )
}

export { PasswordInput }
