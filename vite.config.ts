import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// base './' permite publicar en cualquier carpeta (GitHub Pages, Cloud Run, Netlify…)
export default defineConfig({
  base: './',
  plugins: [react()],
  server: { port: 3000, host: '0.0.0.0' },
});
