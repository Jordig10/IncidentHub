import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    // Solo localhost: el servidor de desarrollo no se expone a la red (CVE-2026-39363, ver AA1.1).
    host: '127.0.0.1',
    // React solo habla con la API REST; nunca con las bases de datos ni con el disco.
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})
