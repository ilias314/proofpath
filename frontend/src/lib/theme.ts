export const themes = ['system', 'light', 'dark'] as const
export type Theme = (typeof themes)[number]

const STORAGE_KEY = 'proofpath.theme'

export function isTheme(value: unknown): value is Theme {
  return themes.includes(value as Theme)
}

export function storedTheme(): Theme {
  const value = localStorage.getItem(STORAGE_KEY)
  return isTheme(value) ? value : 'system'
}

/** "system" removes the attribute so the CSS media query decides. */
export function applyTheme(theme: Theme): void {
  if (theme === 'system') {
    delete document.documentElement.dataset.theme
  } else {
    document.documentElement.dataset.theme = theme
  }
}

export function saveTheme(theme: Theme): void {
  localStorage.setItem(STORAGE_KEY, theme)
  applyTheme(theme)
}
