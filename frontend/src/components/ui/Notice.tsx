export function ErrorNotice({ error }: { error: Error | null }) {
  if (!error) {
    return null
  }
  return (
    <p role="alert" className="my-2 text-danger">
      {error.message}
    </p>
  )
}

export function Loading() {
  return (
    <p role="status" className="text-muted">
      Loading…
    </p>
  )
}
