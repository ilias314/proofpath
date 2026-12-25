export const panel = 'rounded-xl border border-border bg-surface p-4 md:p-5'
export const heading = 'text-xl font-semibold'
export const list = 'divide-y divide-border'

export const control =
  'min-h-11 rounded-lg border border-border bg-surface px-3 text-text placeholder:text-muted'

const block =
  'inline-flex min-h-11 cursor-pointer items-center justify-center rounded-lg px-5 font-semibold disabled:cursor-default disabled:opacity-45'
export const primaryButton = `${block} bg-accent text-surface hover:bg-accent/85`
export const button = `${block} border border-border bg-surface text-text hover:border-accent hover:text-accent`
/** A text-only action, for rows that would otherwise fill up with buttons. */
export const linkButton =
  'inline-flex min-h-11 cursor-pointer items-center text-accent underline-offset-4 hover:underline disabled:cursor-default disabled:opacity-45'
