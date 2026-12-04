# Turnos · Calendario Laboral (Android)

Aplicación nativa de Android desarrollada en **Kotlin** y **Jetpack Compose** para gestionar turnos laborales de forma rápida y sin conexión.

## Funciones principales
- **Pautas de trabajo**: `4x4`, `5x2`, `6x1`, `7x7`, `14x14` y ciclos personalizados `X×Y`.
- **Turnos de día y noche**: cálculo automático de jornadas que cruzan medianoche, avisos de ingreso/salida para hoy y próximo turno.
- **Meses independientes y reinicios**: configura pautas distintas por mes o marca cualquier día como inicio manual de ciclo.
- **Descansos adicionales y turnos extra**: día libre pedido, permiso administrativo, feriado y vacaciones (reemplazo puntual o desplazamiento automático del ciclo), además de turnos extra y notas.
- **Personalización visual**: modo claro, modo oscuro negro AMOLED puro, 4 estilos de color (**Sobrio**, **Pastel**, **Metálico** y **Neón**), color personalizado y 5 tamaños de celda (con gesto de pellizco).
- **Guardado local y respaldos**: persistencia automática en el dispositivo (Jetpack DataStore), exportación e importación de archivos `.json` compatibles con respaldos v3, copiar/pegar JSON y envío de resumen nativo en Android.
