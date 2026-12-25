export function PageHeader({ title, subtitle }: { title: string; subtitle?: string }) {
  return (
    <header className="mb-10 md:mb-14">
      <h1 className="text-4xl font-semibold md:text-5xl">{title}</h1>
      {subtitle !== undefined && subtitle !== '' && (
        <p className="mt-3 max-w-2xl text-lg text-muted md:text-xl">{subtitle}</p>
      )}
    </header>
  )
}
