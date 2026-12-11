import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    // Listen on this PC's network address, not only localhost.
    host: true,
    port: 5173,
  },
})
