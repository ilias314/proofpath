export function PageHeader({ title, subtitle }: { title: string; subtitle?: string }) {
  return (
    <header className="mb-5">
      <h1 className="text-2xl leading-tight font-bold break-words hyphens-auto md:text-3xl">
        {title}
      </h1>
      {subtitle !== undefined && subtitle !== '' && (
        <p className="mt-1 max-w-[70ch] text-muted">{subtitle}</p>
      )}
    </header>
  )
}
