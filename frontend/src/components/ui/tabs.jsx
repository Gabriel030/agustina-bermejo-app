import * as React from "react"
import { cva } from "class-variance-authority";
import { Tabs as TabsPrimitive } from "radix-ui"

import { cn } from "@/lib/utils"

function Tabs({
  className,
  orientation = "horizontal",
  ...props
}) {
  return (
    <TabsPrimitive.Root
      data-slot="tabs"
      data-orientation={orientation}
      className={cn("group/tabs flex gap-2 data-horizontal:flex-col", className)}
      {...props} />
  );
}

const TabsVariantContext = React.createContext("default");

const tabsListVariants = cva(
  "group/tabs-list inline-flex w-fit items-center justify-center rounded-lg p-[3px] text-muted-foreground group-data-horizontal/tabs:h-8 group-data-vertical/tabs:h-fit group-data-vertical/tabs:flex-col",
  {
    variants: {
      variant: {
        default: "bg-muted",
        segmented: "relative h-auto w-fit max-w-full gap-0 overflow-x-auto rounded-control border border-border bg-neutral-bg p-1 [scrollbar-width:none] [&::-webkit-scrollbar]:hidden",
        line: "w-full max-w-full justify-start gap-0.5 overflow-x-auto rounded-none border-b border-border bg-transparent p-0 group-data-horizontal/tabs:h-auto [scrollbar-width:none] [&::-webkit-scrollbar]:hidden",
      },
    },
    defaultVariants: {
      variant: "default",
    },
  }
)

const DEFAULT_TRIGGER =
  "relative inline-flex h-[calc(100%-1px)] flex-1 items-center justify-center gap-1.5 rounded-md border border-transparent px-1.5 py-0.5 text-sm font-medium whitespace-nowrap text-foreground/60 transition-colors duration-fast ease-standard group-data-vertical/tabs:w-full group-data-vertical/tabs:justify-start hover:text-foreground focus-visible:border-ring focus-visible:ring-[3px] focus-visible:ring-ring focus-visible:outline-1 focus-visible:outline-ring disabled:pointer-events-none disabled:text-(--disabled-fg) dark:disabled:text-(--disabled-fg) has-data-[icon=inline-end]:pr-1 has-data-[icon=inline-start]:pl-1 dark:text-muted-foreground dark:hover:text-foreground data-active:bg-background data-active:text-foreground data-active:shadow-sm dark:data-active:border-input dark:data-active:bg-input/30 dark:data-active:text-foreground [&_svg]:pointer-events-none [&_svg]:shrink-0 [&_svg:not([class*='size-'])]:size-4"

const LINE_TRIGGER =
  "relative inline-flex min-h-11 min-w-11 flex-none items-center justify-center gap-1.5 whitespace-nowrap rounded-control border-b-[3px] border-transparent px-3 text-size-13 font-semibold text-ink-soft transition-colors duration-fast ease-standard hover:bg-neutral-bg hover:text-ink focus-visible:outline-none focus-visible:ring-3 focus-visible:ring-inset focus-visible:ring-ring disabled:pointer-events-none disabled:text-(--disabled-fg) data-active:rounded-none data-active:border-b-(--accent) data-active:text-(--accent) data-active:hover:text-(--accent) [&_svg]:pointer-events-none [&_svg]:shrink-0 [&_svg:not([class*='size-'])]:size-4"

const SEGMENTED_TRIGGER =
  "relative z-10 inline-flex min-h-9 flex-none items-center justify-center gap-1.5 whitespace-nowrap rounded-control px-3 text-size-13 font-semibold text-ink-soft transition-colors duration-fast ease-standard hover:text-ink focus-visible:outline-none focus-visible:ring-3 focus-visible:ring-ring disabled:pointer-events-none disabled:text-(--disabled-fg) data-active:text-(--seg-active-fg) data-active:hover:text-(--seg-active-fg) [&_svg]:pointer-events-none [&_svg]:shrink-0 [&_svg:not([class*='size-'])]:size-4"

function useSlidingIndicator(listRef, enabled) {
  const [box, setBox] = React.useState(null)

  React.useLayoutEffect(() => {
    const list = listRef.current
    if (!enabled || !list) return undefined
    const measure = () => {
      const active = list.querySelector('[role="tab"][data-state="active"]')
      if (!active) {
        setBox(null)
        return
      }
      setBox({ left: active.offsetLeft, width: active.offsetWidth })
    }
    measure()
    const mutations = new MutationObserver(measure)
    mutations.observe(list, { attributes: true, attributeFilter: ["data-state"], subtree: true, childList: true })
    const sizes = typeof ResizeObserver === "undefined" ? null : new ResizeObserver(measure)
    sizes?.observe(list)
    return () => {
      mutations.disconnect()
      sizes?.disconnect()
    }
  }, [listRef, enabled])

  return box
}

const TRIGGER_BY_VARIANT = { line: LINE_TRIGGER, segmented: SEGMENTED_TRIGGER }

function TabsList({
  className,
  variant = "default",
  children,
  ref,
  ...props
}) {
  const listRef = React.useRef(null)
  const segmented = variant === "segmented"
  const box = useSlidingIndicator(listRef, segmented)
  const setRefs = (node) => {
    listRef.current = node
    if (typeof ref === "function") ref(node)
    else if (ref) ref.current = node
  }
  return (
    <TabsVariantContext.Provider value={variant}>
      <TabsPrimitive.List
        ref={setRefs}
        data-slot="tabs-list"
        data-variant={variant}
        className={cn(tabsListVariants({ variant }), className)}
        {...props}>
        {segmented && (
          <span
            aria-hidden="true"
            data-slot="tabs-indicator"
            data-ready={box ? "true" : "false"}
            className="pointer-events-none absolute top-1 bottom-1 left-0 z-0 rounded-control bg-(--seg-indicator-bg) shadow-(--seg-indicator-shadow) transition-[transform,width,opacity] duration-base ease-standard data-[ready=false]:opacity-0"
            style={box ? { width: box.width, transform: `translateX(${box.left}px)` } : undefined} />
        )}
        {children}
      </TabsPrimitive.List>
    </TabsVariantContext.Provider>
  );
}

function TabsTrigger({
  className,
  ...props
}) {
  const variant = React.useContext(TabsVariantContext);
  return (
    <TabsPrimitive.Trigger
      data-slot="tabs-trigger"
      className={cn(TRIGGER_BY_VARIANT[variant] ?? DEFAULT_TRIGGER, className)}
      {...props} />
  );
}

function TabsContent({
  className,
  ...props
}) {
  return (
    <TabsPrimitive.Content
      data-slot="tabs-content"
      className={cn("flex-1 text-sm outline-none", className)}
      {...props} />
  );
}

export { Tabs, TabsList, TabsTrigger, TabsContent, tabsListVariants }
