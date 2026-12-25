export const navItemAriaLabel = (item) => (item.count > 0 ? `${item.label}, ${item.count} ${item.count === 1 ? 'nuevo' : 'nuevos'}` : undefined);
