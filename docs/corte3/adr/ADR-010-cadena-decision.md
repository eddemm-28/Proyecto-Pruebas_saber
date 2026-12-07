# ADR-010 · Cadena de reglas de decisión

**Estado.** Aceptada.

**Contexto.** RF-20 da prioridad a criterios críticos y contempla rondas que requieren intervención administrativa.

**Decisión.** Aplicar Chain of Responsibility en `DecisionChain`: criterio crítico, rechazo unánime, mayoría y umbral, desempate administrativo. La primera regla aplicable entrega resultado, motivo y regla.

**Alternativas.** Condicional centralizado o motor externo de reglas.

**Consecuencias.** Las reglas se prueban por separado. El orden de la cadena es parte del comportamiento y debe preservarse al agregar una regla.
