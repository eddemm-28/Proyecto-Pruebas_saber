# Escenarios de calidad

| ID | Fuente, estímulo y ambiente | Artefacto y respuesta | Medida y verificación |
|---|---|---|---|
| QA-01 | Cliente envía token vencido o de firma inválida, en operación normal. | El gateway verifica RS256 y rechaza la solicitud antes de enrutar. | HTTP 401 en todos los casos. Verificar con `GatewaySecurityTest`. |
| QA-02 | Estudiante intenta consultar revisiones durante una sesión válida. | Gateway y servicio protegen la operación según rol y selección de recurso. | HTTP 403. Verificar reglas del gateway y autorización del controlador. |
| QA-03 | Broker falla después de persistir una operación que genera evento. | El outbox conserva el evento y el relay reintenta hasta obtener confirmación. | Meta de ensayo local: evento aplicado dentro de 30 s tras recuperar el broker. Medir contra relojes de outbox y consumidor. |
| QA-04 | El administrador cierra una ronda pendiente de decisión. | Revisión registra decisión y auditoría, y Preguntas refleja el resultado por eventos. | Una decisión efectiva por ronda. Meta de ensayo local: actualización visible en 10 s con broker sano. |
| QA-05 | Operador reinicia un gateway en el perfil grande. | Nginx enruta a la instancia disponible cuando detecta el fallo. | Meta de ensayo: una solicitud GET por segundo durante 30 s y recuperación dentro de 10 s. |
| QA-06 | Desarrollador incorpora una regla de decisión. | La regla implementa `DecisionRule` y se enlaza en `DecisionChain`. | Cambio concentrado en la regla, la composición y sus pruebas. Mantener los resultados de los escenarios existentes. |
| QA-07 | Las colas entregan el cierre antes que la apertura de la ronda. | Preguntas registra ambas transiciones en una transacción y tolera la llegada posterior de la apertura. | Estado final aplicado una vez y dos transiciones auditadas. Verificar con `ReviewOutcomeServiceTest`. |

Los límites de tiempo son metas de aceptación. Para reportarlos como resultados, registrar versión, tamaño del despliegue, ambiente, comando, tiempo observado y resultado.

## Verificación local de la entrega

- Los tres perfiles respondieron con salud activa, inicio de sesión de administrador y acceso autenticado al listado de revisiones. En grande se observaron las dos instancias del gateway.
- `scripts/e2e-flujo-asincrono.sh` completó el flujo del perfil pequeño en 16 s. Revisó tres preguntas con dos revisores, generó un simulacro y verificó su calificación de 33,33, el historial, el reporte docente y la actualización del catálogo tras archivar una pregunta.
- La ejecución integral fue una prueba funcional. Las metas de recuperación tras caída del broker y reinicio de un gateway siguen pendientes de medición.
