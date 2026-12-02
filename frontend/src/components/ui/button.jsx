import * as React from "react"
import { cva } from "class-variance-authority";
import { Slot } from "radix-ui"
import { Loader2 } from "lucide-react"

import { cn } from "@/lib/utils"

const buttonVariants = cva(
  "group/button relative inline-flex shrink-0 items-center justify-center rounded-control border border-transparent bg-clip-padding text-sm font-medium whitespace-nowrap transition-[color,background-color,border-color,box-shadow] duration-(--dur-fast) ease-standard select-none focus-visible:border-ring focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-(--focus-ring) disabled:pointer-events-none disabled:text-(--disabled-fg) aria-invalid:border-destructive aria-invalid:ring-3 aria-invalid:ring-destructive/20 dark:aria-invalid:border-destructive/50 dark:aria-invalid:ring-destructive/40 [&_svg]:pointer-events-none [&_svg]:shrink-0 [&_svg:not([class*='size-'])]:size-4",
  {
    variants: {
      variant: {
        default: "bg-primary text-primary-foreground hover:bg-primary/80 disabled:bg-(--disabled-bg)",
        outline:
          "border-border bg-control disabled:bg-(--disabled-bg) hover:text-foreground aria-expanded:text-foreground dark:border-input",
        secondary:
          "bg-secondary text-secondary-foreground disabled:bg-(--disabled-bg) hover:bg-[color-mix(in_oklch,var(--secondary),var(--foreground)_5%)] aria-expanded:bg-secondary aria-expanded:text-secondary-foreground",
        ghost:
          "hover:bg-muted hover:text-foreground aria-expanded:bg-muted aria-expanded:text-foreground dark:hover:bg-muted/50",
        destructive:
          "bg-destructive/10 text-destructive disabled:bg-(--disabled-bg) hover:bg-destructive/20 focus-visible:border-destructive/40 focus-visible:ring-destructive/20 dark:bg-destructive/20 dark:hover:bg-destructive/30 dark:focus-visible:ring-destructive/40",
        link: "text-primary underline-offset-4 hover:underline",
        text: "text-primary",
        subtle: "text-ink-faint hover:text-ink",
        "ghost-destructive":
          "text-ink-faint hover:bg-danger/10 hover:text-danger",
        row: "rounded-2xl border-0 hover:bg-neutral-bg/60",
        "row-card":
          "rounded-xl border-border bg-surface hover:bg-neutral-bg",
        primary:
          "rounded-(--r-btn-primary) border-(--btn-primary-border) disabled:border-(--border) disabled:bg-(--disabled-bg) bg-(--btn-primary-bg) font-semibold text-on-accent shadow-(--btn-primary-shadow) hover:bg-(--btn-primary-bg-hover) hover:shadow-(--btn-primary-shadow-hover)",
      },
      size: {
        default:
          "max-md:after:absolute max-md:after:top-1/2 max-md:after:left-1/2 max-md:after:min-h-11 max-md:after:min-w-11 max-md:after:-translate-x-1/2 max-md:after:-translate-y-1/2 max-md:after:content-[''] h-10 gap-1.5 px-2.5 has-data-[icon=inline-end]:pr-2 has-data-[icon=inline-start]:pl-2",
        xs: "max-md:after:absolute max-md:after:top-1/2 max-md:after:left-1/2 max-md:after:min-h-11 max-md:after:min-w-11 max-md:after:-translate-x-1/2 max-md:after:-translate-y-1/2 max-md:after:content-[''] h-6 gap-1 rounded-[min(var(--radius-md),10px)] px-2 text-xs in-data-[slot=button-group]:rounded-lg has-data-[icon=inline-end]:pr-1.5 has-data-[icon=inline-start]:pl-1.5 [&_svg:not([class*='size-'])]:size-3",
        sm: "max-md:after:absolute max-md:after:top-1/2 max-md:after:left-1/2 max-md:after:min-h-11 max-md:after:min-w-11 max-md:after:-translate-x-1/2 max-md:after:-translate-y-1/2 max-md:after:content-[''] h-8 gap-1 rounded-[min(var(--radius-md),12px)] px-2.5 text-[0.8rem] in-data-[slot=button-group]:rounded-lg has-data-[icon=inline-end]:pr-1.5 has-data-[icon=inline-start]:pl-1.5 [&_svg:not([class*='size-'])]:size-3.5",
        lg: "max-md:after:absolute max-md:after:top-1/2 max-md:after:left-1/2 max-md:after:min-h-11 max-md:after:min-w-11 max-md:after:-translate-x-1/2 max-md:after:-translate-y-1/2 max-md:after:content-[''] h-10 gap-1.5 px-2.5 has-data-[icon=inline-end]:pr-2 has-data-[icon=inline-start]:pl-2",
        inline:
          "h-auto gap-1 rounded-sm border-0 p-0 text-[1em] font-[weight:inherit] whitespace-normal",
        row: "h-auto w-full justify-between gap-4 px-4 py-3 text-left text-[1em] font-[weight:inherit] whitespace-normal",
        icon: "max-md:after:absolute max-md:after:top-1/2 max-md:after:left-1/2 max-md:after:min-h-11 max-md:after:min-w-11 max-md:after:-translate-x-1/2 max-md:after:-translate-y-1/2 max-md:after:content-[''] size-10",
        "icon-xs":
          "max-md:after:absolute max-md:after:top-1/2 max-md:after:left-1/2 max-md:after:min-h-11 max-md:after:min-w-11 max-md:after:-translate-x-1/2 max-md:after:-translate-y-1/2 max-md:after:content-[''] size-6 rounded-[min(var(--radius-md),10px)] in-data-[slot=button-group]:rounded-lg [&_svg:not([class*='size-'])]:size-3",
        "icon-sm":
          "max-md:after:absolute max-md:after:top-1/2 max-md:after:left-1/2 max-md:after:min-h-11 max-md:after:min-w-11 max-md:after:-translate-x-1/2 max-md:after:-translate-y-1/2 max-md:after:content-[''] size-8 rounded-[min(var(--radius-md),12px)] in-data-[slot=button-group]:rounded-lg",
        "icon-lg": "max-md:after:absolute max-md:after:top-1/2 max-md:after:left-1/2 max-md:after:min-h-11 max-md:after:min-w-11 max-md:after:-translate-x-1/2 max-md:after:-translate-y-1/2 max-md:after:content-[''] size-10",
      },
    },
    defaultVariants: {
      variant: "default",
      size: "default",
    },
  }
)

function Button({
  className,
  variant = "default",
  size = "default",
  asChild = false,
  loading = false,
  disabled,
  children,
  ...props
}) {
  const Comp = asChild ? Slot.Root : "button"

  return (
    <Comp
      data-slot="button"
      data-variant={variant}
      data-size={size}
      disabled={disabled || loading}
      className={cn(buttonVariants({ variant, size, className }))}
      {...props}
    >
      {asChild ? (
        children
      ) : (
        <>
          {loading && <Loader2 className="animate-spin" />}
          {children}
        </>
      )}
    </Comp>
  );
}

export { Button, buttonVariants }
