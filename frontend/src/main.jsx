// The starting point of the app, like the part under if __name__ == "__main__": in Python.
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import App from './App.jsx'
// Importing a CSS file looks strange in Python terms. Vite sees it and adds the styles to the page.
import './index.css'

// Find the empty element in index.html and let React fill it with our App component.
//
// StrictMode helps to find mistakes and shows nothing on the page. While we develop, it runs every
// effect twice on purpose: start, clean up, start again. WHY: an effect that does not clean up
// after itself then causes trouble at once, and not only later. So the health request appears twice
// in the backend log. That is expected, and it does not happen in the built version.
createRoot(document.getElementById('root')).render(
  <StrictMode>
    <App />
  </StrictMode>,
)
