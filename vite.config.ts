import path from 'path';
import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig(({ mode }) => {
    // Load env file based on `mode` in the current working directory.
    // process.cwd() is safer than '.' for varying build environments like GitHub Actions.
    const env = loadEnv(mode, process.cwd(), '');

    return {
      server: {
        port: 3000,
        host: '0.0.0.0',
      },
      plugins: [react()],
      define: {
        // 1. CI/CD FALLBACK: This is the critical fix.
        // It checks the local .env file first. If missing (like in GitHub Actions),
        // it securely falls back to the system/repo secrets.
        'process.env.API_KEY': JSON.stringify(env.GEMINI_API_KEY || process.env.GEMINI_API_KEY),
        'process.env.GEMINI_API_KEY': JSON.stringify(env.GEMINI_API_KEY || process.env.GEMINI_API_KEY),
        
        // 2. GOOGLE CLIENT ID: Injected here so it is available globally.
        // This is strictly required for the Capacitor Google Auth plugin to function.
        'process.env.GOOGLE_CLIENT_ID': JSON.stringify(env.GOOGLE_CLIENT_ID || '221260963346-du8d160s6vndpn6fc5rhg5r3ffqcdpvj.apps.googleusercontent.com'),
      },
      resolve: {
        alias: {
          // Maps '@' to the root directory (Correct since your App.tsx is in the root)
          '@': path.resolve(__dirname, '.'),
        }
      }
    };
});
