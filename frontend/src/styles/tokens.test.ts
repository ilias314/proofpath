import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'

const css = readFileSync('src/styles/index.css', 'utf8')

function tokens(selector: string): Record<string, string> {
  const start = css.indexOf(`${selector} {`)
  const block = css.slice(start, css.indexOf('}', start))
  return Object.fromEntries<string>(
    [...block.matchAll(/--([a-z]+): (#[0-9a-f]{6});/g)].map((match) => [
      match[1] ?? '',
      match[2] ?? '',
    ]),
  )
}

function luminance(hex: string): number {
  const [r = 0, g = 0, b = 0] = [1, 3, 5].map((i) => {
    const channel = parseInt(hex.slice(i, i + 2), 16) / 255
    return channel <= 0.03928 ? channel / 12.92 : ((channel + 0.055) / 1.055) ** 2.4
  })
  return 0.2126 * r + 0.7152 * g + 0.0722 * b
}

function contrast(a: string, b: string): number {
  const [light, dark] = [luminance(a), luminance(b)].sort((x, y) => y - x) as [number, number]
  return (light + 0.05) / (dark + 0.05)
}

describe.each([':root', ":root[data-theme='dark']"])('tokens in %s', (selector) => {
  const theme = tokens(selector)

  it.each(['text', 'muted', 'accent', 'positive', 'warning', 'danger'])(
    '%s meets WCAG AA on background and surface',
    (name) => {
      for (const behind of [theme.bg, theme.surface]) {
        expect(contrast(theme[name] ?? '', behind ?? '')).toBeGreaterThanOrEqual(4.5)
      }
    },
  )
})

describe.each([':root', ":root[data-theme='dark']"])('pairs in %s', (selector) => {
  const theme = tokens(selector)

  it.each([
    ['railtext', 'rail'],
    ['ink', 'mark'],
  ])('%s on %s meets WCAG AA', (front, behind) => {
    expect(contrast(theme[front] ?? '', theme[behind] ?? '')).toBeGreaterThanOrEqual(4.5)
  })
})

it('uses the same dark palette for the system setting and the manual override', () => {
  expect(tokens(':root:not([data-theme=\'light\'])')).toEqual(tokens(":root[data-theme='dark']"))
})
