/** The original text with every quoted requirement highlighted. */
export function PostingSource({ text, quotes }: { text: string; quotes: string[] }) {
  const patterns = [...quotes]
    .sort((a, b) => b.length - a.length)
    .map((quote) => quote.replace(/[.*+?^${}()|[\]\\]/g, '\\$&').replace(/ /g, '\\s+'))

  if (patterns.length === 0) {
    return <p className="max-h-[32rem] overflow-y-auto whitespace-pre-wrap">{text}</p>
  }
  // A capturing group makes split() return the matches at the odd positions.
  const parts = text.split(new RegExp(`(${patterns.join('|')})`, 'gi'))
  return (
    <p className="max-h-[32rem] overflow-y-auto whitespace-pre-wrap">
      {parts.map((part, index) =>
        index % 2 === 1 ? (
          <mark key={index} className="rounded-sm bg-mark px-0.5 text-ink">
            {part}
          </mark>
        ) : (
          part
        ),
      )}
    </p>
  )
}
