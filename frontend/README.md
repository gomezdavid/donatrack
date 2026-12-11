# DonaTrack Frontend

Static frontend (plain HTML + CSS + JS) for DonaTrack — Gestión y Trazabilidad de Donaciones.

## Pages

- `index.html` — Landing
- `acceso.html` — Login / Registro

## Running

No build step required. Open `index.html` directly in a browser, or serve the folder:

```
python3 -m http.server 8080
# or
npx serve .
```

Then visit http://localhost:8080.

## Structure

```
frontend/
├── index.html        # Landing page
├── acceso.html       # Login / Register page
├── css/styles.css    # All styles (theme + components)
├── js/main.js        # Interactivity (password toggle, view/entity switching)
└── assets/           # Images
```
