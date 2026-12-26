// Settings for Vite. Vite does two jobs:
//   npm run dev    starts a small web server that updates the page as soon as we save a file,
//                  like uvicorn --reload in Python
//   npm run build  packs everything into a few small files in dist/, ready for a real web server
import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// "export default" is what other files get when they import this one. Here, Vite reads it.
export default defineConfig({
  // Browsers do not understand JSX, the HTML-like code in our .jsx files. This plugin turns it into
  // normal JavaScript.
  plugins: [react()],
  server: {
    port: 5173,
    // WHY: if port 5173 is taken, Vite would normally just use the next one. But the backend only
    // allows http://localhost:5173 (see app.cors.allowed-origins), so on another port the browser
    // would refuse every answer. A clear error at the start is better.
    strictPort: true,
  },
})
