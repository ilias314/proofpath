import { PageHeader } from './PageHeader'

export function EmptyState({ title, description }: { title: string; description: string }) {
  return (
    <>
      <PageHeader title={title} />
      <p className="max-w-prose text-muted">{description}</p>
    </>
  )
}
