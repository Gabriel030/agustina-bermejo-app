import * as React from "react"
import { cva } from "class-variance-authority";
import { Slot } from "radix-ui"
import { AlertTriangle, CheckCircle2, Circle, Info, XCircle } from "lucide-react"

import { cn } from "@/lib/utils"

const badgeVariants = cva(
  "group/badge inline-flex h-5 w-fit shrink-0 items-center justify-center gap-1 overflow-hidden rounded-4xl border border-transparent px-2 py-0.5 text-xs font-medium whitespace-nowrap transition-colors duration-fast ease-standard focus-visible:border-ring focus-visible:ring-[3px] focus-visible:ring-ring has-data-[icon=inline-end]:pr-1.5 has-data-[icon=inline-start]:pl-1.5 aria-invalid:border-destructive aria-invalid:ring-destructive/20 dark:aria-invalid:ring-destructive/40 [&>svg]:pointer-events-none [&>svg]:size-3!",
  {
    variants: {
      variant: {
        default: "bg-primary text-primary-foreground [a]:hover:bg-primary/80",
        secondary:
          "bg-secondary text-secondary-foreground [a]:hover:bg-secondary/80",
        destructive:
          "bg-destructive/10 text-destructive focus-visible:ring-destructive/20 dark:bg-destructive/20 dark:focus-visible:ring-destructive/40 [a]:hover:bg-destructive/20",
        outline:
          "border-border text-foreground [a]:hover:bg-muted [a]:hover:text-muted-foreground",
        ghost:
          "hover:bg-muted hover:text-muted-foreground dark:hover:bg-muted/50",
        link: "text-primary underline-offset-4 hover:underline",
        neutral: "bg-tone-neutral-bg text-tone-neutral-fg",
        accent: "bg-tone-accent-bg text-tone-accent-fg",
        success: "bg-tone-success-bg text-tone-success-fg",
        warning: "bg-tone-warning-bg text-tone-warning-fg",
        danger: "bg-tone-danger-bg text-tone-danger-fg",
      },
    },
    defaultVariants: {
      variant: "default",
    },
  }
)

const TONE_ICONS = {
  neutral: Circle,
  accent: Info,
  success: CheckCircle2,
  warning: AlertTriangle,
  danger: XCircle,
}

function Badge({
  className,
  variant = "default",
  asChild = false,
  icon,
  children,
  ...props
}) {
  const Comp = asChild ? Slot.Root : "span"
  const toneIcon = icon === undefined ? TONE_ICONS[variant] : icon
  const Icon = asChild ? null : toneIcon

  return (
    <Comp
      data-slot="badge"
      data-variant={variant}
      className={cn(badgeVariants({ variant }), className)}
      {...props}>
      {asChild ? children : (
        <>
          {Icon && <Icon data-icon="inline-start" aria-hidden="true" />}
          {children}
        </>
      )}
    </Comp>
  );
}

export { Badge, badgeVariants }
