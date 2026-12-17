// The workspace and Monaco share one palette so the two stay in sync.
export const themes = [
  {
    id: 'midnight', name: 'Midnight', scheme: 'dark',
    page: '#0b0f16', panel: '#151d29', canvas: '#0e141e', border: '#2b3749',
    text: '#e4ebf5', muted: '#9baabd', accent: '#7ce0b0', onAccent: '#07150f',
    blue: '#93bcff', green: '#86e1b6', red: '#ff9e9e', keyword: '#a9adff', number: '#ffbe8a',
  },
  {
    id: 'white', name: 'White', scheme: 'light',
    page: '#f5f7fa', panel: '#ffffff', canvas: '#ffffff', border: '#d8dee6',
    text: '#1f2937', muted: '#59677a', accent: '#087653', onAccent: '#ffffff',
    blue: '#145dc0', green: '#08704d', red: '#ba2839', keyword: '#7942bd', number: '#0959b8',
  },
  {
    id: 'gray', name: 'Gray', scheme: 'dark',
    page: '#26282c', panel: '#393c41', canvas: '#303237', border: '#51555d',
    text: '#f1f3f6', muted: '#bcc2cc', accent: '#a6ccff', onAccent: '#12233c',
    blue: '#a6ccff', green: '#a3e1b3', red: '#ffabab', keyword: '#d7b7ff', number: '#ffd099',
  },
  {
    id: 'black', name: 'Black', scheme: 'dark',
    page: '#000000', panel: '#121212', canvas: '#050505', border: '#343434',
    text: '#f5f5f5', muted: '#acacac', accent: '#fafafa', onAccent: '#101010',
    blue: '#93c6ff', green: '#7ee9ae', red: '#ff9393', keyword: '#91c3ff', number: '#f6ca85',
  },
  {
    id: 'dracula', name: 'Dracula', scheme: 'dark',
    page: '#1e1f29', panel: '#313342', canvas: '#282a36', border: '#494c64',
    text: '#f8f8f2', muted: '#b3b8d5', accent: '#bd93f9', onAccent: '#21172f',
    blue: '#8be9fd', green: '#50fa7b', red: '#ff9090', keyword: '#ff79c6', number: '#bd93f9',
  },
  {
    id: 'solarized', name: 'Solarized Light', scheme: 'light',
    page: '#eee8d5', panel: '#f8f3e2', canvas: '#fdf6e3', border: '#d4ceba',
    text: '#073642', muted: '#526971', accent: '#006f68', onAccent: '#ffffff',
    blue: '#17689c', green: '#116858', red: '#b02b32', keyword: '#7553a0', number: '#a3401e',
  },
];

const storageKey = 'minijava-theme';

export function initialTheme() {
  try {
    const saved = localStorage.getItem(storageKey);
    return themes.find(theme => theme.id === saved) ?? themes[0];
  } catch {
    return themes[0];
  }
}

export function applyTheme(theme) {
  const { id, name, scheme, ...colors } = theme;
  const root = document.documentElement;
  root.style.colorScheme = scheme;
  for (const [key, value] of Object.entries(colors)) {
    root.style.setProperty('--' + key, value);
  }
  document.querySelector('meta[name="theme-color"]')?.setAttribute('content', theme.page);
  try {
    localStorage.setItem(storageKey, id);
  } catch {
    // The theme still works when browser storage is unavailable.
  }
}
