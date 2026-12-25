import { Link } from 'react-router'
import { PageHeader } from './PageHeader'
import { primaryButton } from './styles'

interface Props {
  title: string
  description: string
  action?: { to: string; label: string }
}

export function EmptyState({ title, description, action }: Props) {
  return (
    <>
      <PageHeader title={title} subtitle={description} />
      {action && (
        <Link to={action.to} className={primaryButton}>
          {action.label}
        </Link>
      )}
    </>
  )
}
