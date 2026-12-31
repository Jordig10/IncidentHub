# Cómo hemos usado la IA

Usamos Claude Code dentro de Visual Studio Code. Para actualizar el DFD y comparar librerías de diseño usamos también Claude en el navegador.

## Método

1. Escribimos un prompt para cada tarea con CONTEXTO, REQUERIMIENTOS, LIMITACIONES y ENTREGABLES. Están todos en [decisions.md](decisions.md).
2. La IA trabaja en una rama `feature/*`: primero escribe las pruebas, después el código, y guarda las salidas en [evidencias/](evidencias/).
3. Revisamos el resultado antes de integrarlo en `develop`.

> **Por completar por el equipo:** qué partes ha hecho la IA y cuáles nosotros, incluido cómo se han hecho los commits, las issues y las PR.

## Qué hicimos con las propuestas

| Propuesta | Qué hicimos | Resultado |
|---|---|---|
| Comparar Spring Security Crypto, Google Tink y un HMAC para proteger los archivos | Aceptamos la primera y descartamos las otras dos | AES-256-GCM con Spring Security Crypto |
| DFD actualizado con el almacén D4 | Cambiado | Se añadió después que los ficheros van cifrados y la leyenda del nivel 2 |
| Mantine para el diseño de la web | Aceptada, después de comparar capturas de cuatro librerías | Todas las pantallas usan Mantine |
| Buscador global y gráficos en la web (salían en las capturas de ejemplo) | Descartados | No los pide el enunciado |
| Que las tarjetas de resumen filtren la lista (nosotros solo queríamos que crecieran) | Aceptada | Al pulsar una tarjeta se ven solo esos incidentes |
| Dejar fuera la foto de perfil, que era una idea nuestra | Aceptada | Se ven las iniciales |
| Pasos para hacer a mano la prueba de XSS | Cambiado | Pedimos a la IA que hiciera la prueba y la captura |

> **Por completar por el equipo:** por qué, y otras propuestas que recordéis (por ejemplo, Nimbus en lugar de jjwt, o responder 403 en lugar de 404).

## Capturas

> **Por completar por el equipo:** guardar las capturas en `docs/evidencias/capturas/uso-de-la-ia/` y enlazarlas aquí.
