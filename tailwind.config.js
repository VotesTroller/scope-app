/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./**/*.{js,ts,jsx,tsx}",
  ],
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        background: '#020617',
        surface: '#0f172a',
        primary: '#3b82f6',
        secondary: '#64748b',
        scopeRed: '#ef4444',
        scopeYellow: '#eab308',
        scopeGreen: '#22c55e',
      },
    }
  },
  plugins: [],
}
