import { defineConfig } from 'vitepress'
import { withMermaid } from 'vitepress-plugin-mermaid'

// Strona dokumentacji M1. base musi odpowiadać nazwie repozytorium na GitHub Pages:
// https://kosteckhd.github.io/realmadryt/
export default withMermaid(
  defineConfig({
    lang: 'pl-PL',
    title: 'System obsługi kina',
    description:
      'Dokumentacja kamienia milowego M1 — projekt z przedmiotu Technologie obiektowe (AGH).',
    base: '/realmadryt/',
    lastUpdated: true,
    cleanUrls: true,
    head: [['meta', { name: 'theme-color', content: '#007A33' }]],
    themeConfig: {
      nav: [
        { text: 'Start', link: '/' },
        { text: 'Dokumentacja M1', link: '/wprowadzenie' },
        { text: 'API', link: '/api' },
        {
          text: 'Repozytorium',
          link: 'https://github.com/KosteckHD/realmadryt'
        }
      ],
      sidebar: [
        {
          text: 'Dokumentacja M1',
          items: [
            { text: 'Wprowadzenie', link: '/wprowadzenie' },
            { text: 'Technologie i narzędzia', link: '/technologie' },
            { text: 'Architektura', link: '/architektura' },
            { text: 'Model obiektowy', link: '/model' },
            { text: 'Model bazodanowy', link: '/baza-danych' },
            { text: 'Bezpieczeństwo', link: '/bezpieczenstwo' },
            { text: 'Endpointy API', link: '/api' },
            { text: 'Klasy i metody', link: '/klasy-i-metody' },
            { text: 'Rdzeń rezerwacji', link: '/rezerwacje' },
            { text: 'Testy i jakość', link: '/testy' },
            { text: 'Uruchomienie', link: '/uruchomienie' }
          ]
        }
      ],
      socialLinks: [
        { icon: 'github', link: 'https://github.com/KosteckHD/realmadryt' }
      ],
      outline: { level: [2, 3], label: 'Na tej stronie' },
      docFooter: { prev: 'Poprzednia', next: 'Następna' },
      lastUpdatedText: 'Ostatnia aktualizacja',
      darkModeSwitchLabel: 'Motyw',
      returnToTopLabel: 'Do góry',
      sidebarMenuLabel: 'Menu',
      footer: {
        message: 'Dokumentacja — System obsługi kina.'
      }
    },
    // Bez tego w trybie dev mermaid ładuje CJS-owe zależności (np. fastdom)
    // jako ESM i strona jest pusta ("does not provide an export named 'default'").
    vite: {
      optimizeDeps: { include: ['mermaid'] }
    },
    mermaid: {},
    mermaidPlugin: { class: 'mermaid-diagram' }
  })
)
