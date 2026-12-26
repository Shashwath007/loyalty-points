import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    // The backend only allows this origin (app.cors.allowed-origins). On another port, the browser
    // would block every answer, so fail at startup instead of using the next free port.
    strictPort: true,
  },
})
