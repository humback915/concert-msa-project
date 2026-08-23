import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    port: 3000,
    proxy: {
      '/api/auth':               { target: 'http://localhost:8081', changeOrigin: true },
      '/api/concerts':           { target: 'http://localhost:8082', changeOrigin: true },
      '/api/concert-categories': { target: 'http://localhost:8082', changeOrigin: true },
      '/api/venues':             { target: 'http://localhost:8082', changeOrigin: true },
      '/api/seats':              { target: 'http://localhost:8082', changeOrigin: true },
      '/api/reservations':       { target: 'http://localhost:8083', changeOrigin: true },
      '/api/orders':             { target: 'http://localhost:8083', changeOrigin: true },
      '/api/coupons':            { target: 'http://localhost:8083', changeOrigin: true },
      '/api/payments':           { target: 'http://localhost:8084', changeOrigin: true },
    },
  },
})
