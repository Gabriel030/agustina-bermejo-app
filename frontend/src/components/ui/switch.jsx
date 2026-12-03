import * as React from "react"
import { cn } from "@/lib/utils"
import { Switch as SwitchPrimitive } from "radix-ui"

function Switch({
  className,
  ...props
}) {
  return (
    <SwitchPrimitive.Root
      data-slot="switch"
      className={cn(
        "peer relative inline-flex h-5 w-9 shrink-0 cursor-pointer items-center rounded-full border-2 border-transparent transition-[color,background-color,border-color] duration-(--dur-fast) ease-standard after:absolute after:-inset-x-2 after:-inset-y-3.5 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-(--focus-ring) data-[state=checked]:bg-primary data-[state=unchecked]:border-ink-faint data-[state=unchecked]:bg-neutral-bg data-[disabled]:cursor-not-allowed data-[disabled]:border-(--disabled-fg) data-[disabled]:data-[state=unchecked]:bg-(--disabled-bg) data-[disabled]:data-[state=checked]:bg-(--disabled-fg)",
        className
      )}
      {...props}
    >
      <SwitchPrimitive.Thumb
        data-slot="switch-thumb"
        className="pointer-events-none block size-4 rounded-full shadow-lg ring-0 transition-transform duration-(--dur-fast) ease-standard data-[state=checked]:translate-x-4 data-[state=checked]:bg-primary-foreground data-[state=unchecked]:translate-x-0 data-[state=unchecked]:bg-ink-soft data-[disabled]:data-[state=unchecked]:bg-(--disabled-fg) data-[disabled]:data-[state=checked]:bg-(--disabled-bg)"
      />
    </SwitchPrimitive.Root>
  )
}

export { Switch }
