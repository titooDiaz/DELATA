# Reglas del Juego, Fórmulas y Eventos — DELATA

## Máquina de estados
`LOBBY → CONFIGURING ↔ LOBBY → STARTING → WRITING → SELECTING → PRESENTING → VOTING → SUSPENSE → REVEALING → (PRESENTING | CYCLE_RESULTS) → (WRITING/SELECTING | FINISHED)`

## Eventos especiales (reglas objetivas)
- **UNANIMIDAD (`UNANIMIDAD`):** Todos los votos válidos (mín. 3) coinciden en 1 jugador.
- **GRUPO DIVIDIDO (`SPLIT_GROUP`):** 2 o más jugadores empatan en el máximo de votos.
- **DOBLE DELACIÓN (`DOUBLE_DELATION`):** El mismo jugador es único más votado 2 rondas consecutivas.
- **CASI UNÁNIME (`ALMOST_UNANIMOUS`):** Mín. 4 votos y solo 1 voto disidente.
- **RONDA CAÓTICA (`CHAOTIC_ROUND`):** Mín. 4 votos, ≥3 objetivos distintos y entropía de Shannon normalizada `>= 0.88`.
- **GIRO INESPERADO (`UNEXPECTED_TWIST`):** Tras ≥3 rondas previas, gana alguien que tenía 0 victorias previas.
- **NADIE LO VIO VENIR (`NOBODY_SAW_COMING`):** Mín. 3 predicciones y 0 aciertos.
- **SIN VOTOS (`NO_VOTES`):** 0 votos válidos emitidos (no se fabrica ganador).

## Premios coleccionables (12)
1. **El Sospechoso Habitual:** Más rondas como único más votado (desempate: votos acumulados, luego orden de llegada).
2. **El Inocente del Grupo:** Menor cantidad de votos recibidos (mín. 2 rondas).
3. **El Detective:** Mayor proporción de predicciones acertadas (mín. 2 predicciones y ≥1 acierto).
4. **El Contreras:** Más votos contra la mayoría (solo cuando los votos son visibles).
5. **Mente Colmena:** Más coincidencias con la mayoría (solo cuando los votos son visibles).
6. **El Fantasma:** Más rondas válidas con 0 votos recibidos (mín. 2).
7. **El Creador del Caos:** Autor cuyas preguntas tuvieron mayor entropía promedio (`>= 0.50`).
8. **El Rey del Drama:** Autor cuyas preguntas generaron más reacciones (mín. 2).
9. **El Casi Unánime:** Más victorias por unanimidad o casi unanimidad.
10. **El Impredecible:** Mayor desviación estándar de votos recibidos (mín. 3 rondas, `>= 0.8`).
11. **El Objetivo Favorito:** Mayor suma total de votos recibidos (mín. 2).
12. **El Comodín:** Premio humorístico de respaldo cuando hay pocos premios activos.
