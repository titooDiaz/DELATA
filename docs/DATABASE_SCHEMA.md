# Esquema de Base de Datos (Firebase Realtime Database)

```text
rooms/
  {roomCode}/                         # Código de 5 caracteres sin 0/O/1/I
    public/                           # Lectura: auth != null
      metadata/
        roomCode, hostUid, status ("OPEN"|"CLOSED"|"FINISHED"), locked, createdAt, schemaVersion
      settings/
        preset, gameMode, writingSec, readingSec, votingSec, suspenseSec, resultsSec,
        questionsPerPlayer, maxCycles, authorVisibility, voteVisibility,
        allowSelfVote, allowVoteChange, allowPassVote, lateJoinMode,
        autoSuggestions, predictionsEnabled, reactionsEnabled,
        intensity, revealStyle, maxPlayers, minPlayers
      players/{uid}/
        uid, name, avatarId, isHost, isReady, isConnected, isKicked, joinedAt, lastSeenAt
      gameState/
        phase, version, cycle, roundIndex, totalQuestionsInCycle,
        phaseStartedAt, phaseEndsAt, activeQuestionId, activeQuestionText,
        activeQuestionAuthorUid, activeQuestionCategory, coordinatorUid, lastEventType
      progress/
        eligibleCount, submittedUids/{uid}: true, votedUids/{uid}: true, predictedUids/{uid}: true
      currentResult/
        roundKey, cycle, roundIndex, questionId, questionText, authorUid,
        totalVotes, eligibleCount, abstentions, counts/{uid}, winnerUids[],
        specialEvent, revealedVotes/{voterUid}, predictionHits/{uid},
        reactionCount, dispersionScore, durationMs
      history/{roundKey}/             # Resumen compacto para estadísticas y premios
      reactions/{reactionId}/         # uid, emoji, roundKey, timestamp (rate-limit cliente 550ms)
    private/
      submissions/{cycle}/{uid}/      # Solo legible por su autor o por host/coordinador FUERA de WRITING
      questionQueue/{cycle}/{idx}/    # Cola determinística oculta para los demás jugadores
      votes/{roundKey}/{uid}/         # Solo legible por su autor durante VOTING; host/coordinador al cerrar
      predictions/{roundKey}/{uid}/   # Solo legible por su autor durante VOTING; host/coordinador al cerrar
    presence/{uid}/                   # state ("online"|"offline"), lastChanged (ServerValue.TIMESTAMP)
```

## Decisiones de privacidad y transferencia
- **Separación `public/` vs `private/`**: Impide descargar preguntas ajenas o votos secretos en los listeners públicos.
- **Limpieza manual y límites:** Sin Cloud Functions no existe un cron en servidor para borrar salas abandonadas. Al finalizar una sala se marca `status: "FINISHED"` y `locked: true`. Una mejora futura con backend o acción manual de purga puede eliminar nodos antiguos.
