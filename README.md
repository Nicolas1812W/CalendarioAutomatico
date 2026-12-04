# Turnos · Calendario Laboral

Calendario de turnos para Android hecho con React y TypeScript, en el formato de **Google AI Studio (Build)**.
Pautas 4x4, 5x2, 6x1, 7x7, 14x14 y personalizadas. Turnos de día y de noche, descansos adicionales, turnos extra y colores personalizables. Todo se guarda solo y se puede instalar como app.

## Qué hay en cada archivo
| Archivo | Para qué sirve |
|---|---|
| `index.html` | Página base. Carga la fuente Roboto Flex y React. |
| `index.tsx`, `App.tsx` | Arranque y pantalla principal. |
| `types.ts` | Tipos de datos (turnos, pautas, días especiales). |
| `lib/` | Motor de turnos, fechas, colores, guardado e instalación. |
| `components/` | Calendario deslizable, hojas inferiores, ajustes y avisos. |
| `styles.ts` | Diseño Material 3 con animaciones suaves y modo oscuro negro puro. |
| `metadata.json` | Nombre y descripción para AI Studio. |
| `public/` | Ícono, `manifest.webmanifest` y `sw.js` (instalación y uso sin internet). |
| `.github/workflows/deploy.yml` | Publica la app en GitHub Pages de forma automática. |

## Abrirla en Google AI Studio
1. Entra en **aistudio.google.com** y abre **Build**.
2. Importa el proyecto: sube el `.zip` o crea los archivos con la misma estructura de carpetas.
3. La vista previa se abre sola. Para tener un enlace propio, usa **Deploy app** (publica en Google Cloud Run).

## Publicarla gratis en GitHub Pages
1. Sube todo el contenido de esta carpeta al repositorio, incluida la carpeta `.github`.
2. En GitHub: **Settings → Pages → Source: GitHub Actions**.
3. Espera 1 o 2 minutos. La dirección aparece en la pestaña **Actions** o en **Settings → Pages**.

## Instalar en el teléfono Android
1. Abre la dirección publicada en **Chrome**.
2. Menú **⋮ → Instalar app** (o *Agregar a pantalla principal*). También aparece el botón **Instalar app** en Ajustes → Datos.
3. Se abre desde el ícono **Turnos**, a pantalla completa y sin internet.

## Probar en un computador
```bash
npm install
npm run dev
```

## Tus datos
Se guardan en el teléfono. Para respaldarlos o pasarlos a otro teléfono: **Ajustes → Datos → Exportar / Importar**.
Los respaldos de la versión anterior también se pueden importar.

## Versión Android

La versión nativa para Android (Kotlin + Jetpack Compose) está en la carpeta [`android/`](android/). Ábrela con Android Studio.
