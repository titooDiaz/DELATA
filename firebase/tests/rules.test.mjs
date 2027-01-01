// Run via: cd firebase && npm install && npm run test:rules
import assert from "node:assert/strict";
import fs from "node:fs";
import { initializeTestEnvironment, assertFails, assertSucceeds } from "@firebase/rules-unit-testing";
import { ref, get, set, update, serverTimestamp } from "firebase/database";

const rules = fs.readFileSync("database.rules.json", "utf8");
const env = await initializeTestEnvironment({
  projectId: "delata-spark-dev",
  database: { rules }
});

const CODE = "D7K4P";
const HOST_UID = "host1";
const P2_UID = "player2";
const P3_UID = "player3";
const KICKED_UID = "kicked1";
const OUTSIDER_UID = "newbie1";
const SHORT_UID = "ab";
const JOINED_HOST = 1700000001000;
const JOINED_P2 = 1700000002000;
const JOINED_P3 = 1700000003000;

try {
  await env.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.database();
    await set(ref(db, `rooms/${CODE}/public/metadata`), {
      roomCode: CODE,
      hostUid: HOST_UID,
      status: "OPEN",
      locked: false,
      createdAt: JOINED_HOST,
      schemaVersion: 1
    });
    await set(ref(db, `rooms/${CODE}/public/settings`), {
      preset: "NORMAL",
      gameMode: "CLASSIC",
      writingSec: 30,
      readingSec: 5,
      votingSec: 15,
      suspenseSec: 3,
      resultsSec: 10,
      questionsPerPlayer: 2,
      maxCycles: 3,
      authorVisibility: "HIDDEN",
      voteVisibility: "SECRET",
      allowSelfVote: false,
      allowVoteChange: false,
      allowPassVote: false,
      lateJoinMode: "BETWEEN_CYCLES",
      autoSuggestions: true,
      predictionsEnabled: true,
      reactionsEnabled: true,
      intensity: 2,
      revealStyle: "DRAMATIC",
      maxPlayers: 10,
      minPlayers: 3
    });
    await set(ref(db, `rooms/${CODE}/public/players/${HOST_UID}`), {
      uid: HOST_UID, name: "Host", avatarId: "fox", isHost: true, isReady: true, isConnected: true, isKicked: false, hasLeft: false, joinedAt: JOINED_HOST, lastSeenAt: JOINED_HOST
    });
    await set(ref(db, `rooms/${CODE}/public/players/${P2_UID}`), {
      uid: P2_UID, name: "Ana", avatarId: "cat", isHost: false, isReady: true, isConnected: true, isKicked: false, hasLeft: false, joinedAt: JOINED_P2, lastSeenAt: JOINED_P2
    });
    await set(ref(db, `rooms/${CODE}/public/players/${P3_UID}`), {
      uid: P3_UID, name: "Leo", avatarId: "bear", isHost: false, isReady: true, isConnected: true, isKicked: false, hasLeft: false, joinedAt: JOINED_P3, lastSeenAt: JOINED_P3
    });
    await set(ref(db, `rooms/${CODE}/public/players/${KICKED_UID}`), {
      uid: KICKED_UID, name: "Out", avatarId: "ghost", isHost: false, isReady: false, isConnected: false, isKicked: true, hasLeft: false, joinedAt: JOINED_P3 + 1000, lastSeenAt: JOINED_P3 + 1000
    });
    await set(ref(db, `rooms/${CODE}/public/gameState`), {
      phase: "VOTING",
      version: 5,
      cycle: 1,
      roundIndex: 0,
      totalQuestionsInCycle: 3,
      phaseStartedAt: Date.now() - 2000,
      phaseEndsAt: Date.now() + 15000,
      activeQuestionId: "q1",
      activeQuestionText: "¿Quién es más probable que llegue tarde?",
      activeQuestionAuthorUid: "",
      activeQuestionCategory: "HUMOR",
      coordinatorUid: HOST_UID,
      lastEventType: "",
      activeRoundKey: "c1_r0"
    });
  });

  const anon = env.unauthenticatedContext().database();
  const host = env.authenticatedContext(HOST_UID).database();
  const p2 = env.authenticatedContext(P2_UID).database();
  const p3 = env.authenticatedContext(P3_UID).database();
  const kicked = env.authenticatedContext(KICKED_UID).database();
  const outsider = env.authenticatedContext(OUTSIDER_UID).database();
  const shortUser = env.authenticatedContext(SHORT_UID).database();

  // 1. Unauthenticated cannot read or write
  await assertFails(get(ref(anon, `rooms/${CODE}/public`)));
  await assertFails(set(ref(anon, `rooms/${CODE}/public/players/anon`), { uid: "anon", name: "X" }));

  // 2. Global rooms list is forbidden
  await assertFails(get(ref(p2, "rooms")));

  // 3. Kicked player loses public/ read, cannot reconnect (isRoomReconnectable / reconnectRoom), and cannot vote
  await assertFails(get(ref(kicked, `rooms/${CODE}/public`)));
  const kickedSelfSnap = await assertSucceeds(get(ref(kicked, `rooms/${CODE}/public/players/${KICKED_UID}`)));
  assert.equal(kickedSelfSnap.val()?.isKicked, true);
  await assertFails(get(ref(kicked, `rooms/${CODE}/public/metadata`)));
  await assertFails(update(ref(kicked), {
    [`rooms/${CODE}/public/players/${KICKED_UID}/isConnected`]: true,
    [`rooms/${CODE}/public/players/${KICKED_UID}/lastSeenAt`]: serverTimestamp()
  }));
  await assertFails(set(ref(kicked, `rooms/${CODE}/private/votes/c1_r0/${KICKED_UID}`), { targetUid: HOST_UID, votedAt: serverTimestamp() }));

  // 4. Valid vote works, self-vote fails, duplicate vote fails when allowVoteChange=false
  await assertFails(set(ref(p2, `rooms/${CODE}/private/votes/c1_r0/${P2_UID}`), { targetUid: P2_UID, votedAt: serverTimestamp() }));
  // allowPassVote=false must reject __PASS__
  await assertFails(set(ref(p2, `rooms/${CODE}/private/votes/c1_r0/${P2_UID}`), { targetUid: "__PASS__", votedAt: serverTimestamp() }));
  // Wrong roundKey must fail
  await assertFails(set(ref(p2, `rooms/${CODE}/private/votes/c1_r99/${P2_UID}`), { targetUid: HOST_UID, votedAt: serverTimestamp() }));
  // Valid vote succeeds
  await assertSucceeds(set(ref(p2, `rooms/${CODE}/private/votes/c1_r0/${P2_UID}`), { targetUid: HOST_UID, votedAt: serverTimestamp() }));
  await assertFails(set(ref(p2, `rooms/${CODE}/private/votes/c1_r0/${P2_UID}`), { targetUid: P3_UID, votedAt: serverTimestamp() }));

  // 5. Predictions bound to activeRoundKey & valid target
  await assertFails(set(ref(p2, `rooms/${CODE}/private/predictions/c1_r9/${P2_UID}`), { targetUid: HOST_UID, createdAt: serverTimestamp() }));
  await assertFails(set(ref(p2, `rooms/${CODE}/private/predictions/c1_r0/${P2_UID}`), { targetUid: KICKED_UID, createdAt: serverTimestamp() }));
  await assertSucceeds(set(ref(p2, `rooms/${CODE}/private/predictions/c1_r0/${P2_UID}`), { targetUid: HOST_UID, createdAt: serverTimestamp() }));

  // 6. Host cannot read other player's votes/predictions DURING VOTING
  await assertFails(get(ref(host, `rooms/${CODE}/private/votes/c1_r0`)));
  await assertFails(get(ref(host, `rooms/${CODE}/private/predictions/c1_r0`)));

  // 7. Non-host cannot overwrite room settings, mutate joinedAt, or kick self
  await assertFails(set(ref(p2, `rooms/${CODE}/public/settings/votingSec`), 45));
  await assertFails(set(ref(p2, `rooms/${CODE}/public/players/${P2_UID}/joinedAt`), 1));
  await assertFails(set(ref(p2, `rooms/${CODE}/public/players/${P2_UID}/isKicked`), true));

  // 8. Voluntary leave via hasLeft works and rejoining while OPEN & unlocked succeeds
  await assertSucceeds(update(ref(p3, `rooms/${CODE}/public/players/${P3_UID}`), { hasLeft: true, isConnected: false, lastSeenAt: serverTimestamp() }));
  await assertSucceeds(update(ref(p3, `rooms/${CODE}/public/players/${P3_UID}`), { hasLeft: false, isConnected: true, lastSeenAt: serverTimestamp() }));

  // 9. Locked room blocks new player creation & rejoin after hasLeft, while active player reconnect still succeeds
  await assertSucceeds(set(ref(host, `rooms/${CODE}/public/metadata/locked`), true));
  const p3SelfSnap = await assertSucceeds(get(ref(p3, `rooms/${CODE}/public/players/${P3_UID}`)));
  assert.equal(p3SelfSnap.val()?.isKicked, false);
  assert.equal(p3SelfSnap.val()?.hasLeft, false);
  await assertSucceeds(get(ref(p3, `rooms/${CODE}/public/metadata`)));
  await assertSucceeds(update(ref(p3), {
    [`rooms/${CODE}/public/players/${P3_UID}/isConnected`]: true,
    [`rooms/${CODE}/public/players/${P3_UID}/lastSeenAt`]: serverTimestamp()
  }));
  await assertFails(set(ref(outsider, `rooms/${CODE}/public/players/${OUTSIDER_UID}`), {
    uid: OUTSIDER_UID, name: "New", avatarId: "owl", isHost: false, isReady: true, isConnected: true, isKicked: false, hasLeft: false, joinedAt: serverTimestamp(), lastSeenAt: serverTimestamp()
  }));
  await assertSucceeds(update(ref(p3, `rooms/${CODE}/public/players/${P3_UID}`), { hasLeft: true, isConnected: false }));
  await assertFails(update(ref(p3, `rooms/${CODE}/public/players/${P3_UID}`), { hasLeft: false, isConnected: true }));
  await assertSucceeds(set(ref(host, `rooms/${CODE}/public/metadata/locked`), false));
  await assertSucceeds(update(ref(p3, `rooms/${CODE}/public/players/${P3_UID}`), { hasLeft: false, isConnected: true }));

  // 10. allowPassVote=true allows __PASS__
  await assertSucceeds(set(ref(host, `rooms/${CODE}/public/settings/allowPassVote`), true));
  await assertSucceeds(set(ref(p3, `rooms/${CODE}/private/votes/c1_r0/${P3_UID}`), { targetUid: "__PASS__", votedAt: serverTimestamp() }));

  // 11. Writing multi-submissions: rejected outside WRITING
  await assertFails(set(ref(p2, `rooms/${CODE}/private/submissions/1/${P2_UID}/0`), {
    id: "q_p2_0", authorUid: P2_UID, text: "¿Quién es más probable que...?", category: "HUMOR", createdAt: serverTimestamp()
  }));

  // 12. Online host cannot be taken over (valid-length UID >= 4 proves authz block, not length validation)
  await assertFails(update(ref(p2, `rooms/${CODE}/public/metadata`), { hostUid: P2_UID }));

  // 13. Fallback escalation blocked: non-host cannot hijack coordinatorUid past phaseEndsAt + 4500ms
  await env.withSecurityRulesDisabled(async (ctx) => {
    await update(ref(ctx.database(), `rooms/${CODE}/public/gameState`), {
      phaseEndsAt: Date.now() - 10000
    });
  });
  await assertFails(update(ref(p2, `rooms/${CODE}/public/gameState`), {
    phase: "SUSPENSE",
    version: 6,
    coordinatorUid: P2_UID
  }));
  // Valid non-host fallback advancing phase & version without changing coordinatorUid succeeds
  await assertSucceeds(update(ref(p2, `rooms/${CODE}/public/gameState`), {
    phase: "SUSPENSE",
    version: 6
  }));

  // 14. Host CAN read votes during SUSPENSE; non-host still cannot read SECRET votes
  await assertSucceeds(get(ref(host, `rooms/${CODE}/private/votes/c1_r0`)));
  await assertFails(get(ref(p2, `rooms/${CODE}/private/votes/c1_r0`)));

  // 15. Multi-submission bounds, cycle binding & privacy in WRITING
  await env.withSecurityRulesDisabled(async (ctx) => {
    await update(ref(ctx.database(), `rooms/${CODE}/public/gameState`), {
      phase: "WRITING",
      cycle: 2,
      roundIndex: 0,
      version: 7,
      activeRoundKey: "c2_r0",
      phaseEndsAt: Date.now() + 30000
    });
  });
  // Wrong cycle fails
  await assertFails(set(ref(p2, `rooms/${CODE}/private/submissions/1/${P2_UID}/0`), {
    id: "q_old", authorUid: P2_UID, text: "¿Quién se queda dormido?", category: "HUMOR", createdAt: serverTimestamp()
  }));
  // Valid indexes 0 and 1 succeed (questionsPerPlayer == 2)
  await assertSucceeds(set(ref(p2, `rooms/${CODE}/private/submissions/2/${P2_UID}/0`), {
    id: "q_0", authorUid: P2_UID, text: "¿Quién se queda dormido en el cine?", category: "HUMOR", createdAt: serverTimestamp()
  }));
  await assertSucceeds(set(ref(p2, `rooms/${CODE}/private/submissions/2/${P2_UID}/1`), {
    id: "q_1", authorUid: P2_UID, text: "¿Quién pierde las llaves cada semana?", category: "VIDA_COTIDIANA", createdAt: serverTimestamp()
  }));
  // Index 2 fails (exceeds questionsPerPlayer == 2)
  await assertFails(set(ref(p2, `rooms/${CODE}/private/submissions/2/${P2_UID}/2`), {
    id: "q_2", authorUid: P2_UID, text: "¿Quién canta en la ducha?", category: "HUMOR", createdAt: serverTimestamp()
  }));
  // Extra unknown field fails ($other: false)
  await assertFails(set(ref(p3, `rooms/${CODE}/private/submissions/2/${P3_UID}/0`), {
    id: "q_bad", authorUid: P3_UID, text: "¿Quién usa WiFi del vecino?", category: "HUMOR", createdAt: serverTimestamp(), spam: "x"
  }));
  // Host CANNOT read submissions during WRITING
  await assertFails(get(ref(host, `rooms/${CODE}/private/submissions/2`)));

  // 16. Reactions create + host purge
  await assertSucceeds(set(ref(p2, `rooms/${CODE}/public/reactions/rx1`), {
    uid: P2_UID, emoji: "🔥", roundKey: "c2_r0", timestamp: serverTimestamp()
  }));
  await assertFails(set(ref(p2, `rooms/${CODE}/public/reactions`), null));
  await assertSucceeds(set(ref(host, `rooms/${CODE}/public/reactions`), null));

  // 17. Hito 5 skipQuestion flow (PRESENTING/VOTING -> PRESENTING/CYCLE_RESULTS)
  await env.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.database();
    await set(ref(db, `rooms/${CODE}/private/questionQueue/1/0`), {
      id: "q1", authorUid: HOST_UID, text: "¿Quién llega siempre tarde?", category: "HUMOR"
    });
    await set(ref(db, `rooms/${CODE}/private/questionQueue/1/1`), {
      id: "q2", authorUid: P2_UID, text: "¿Quién pierde las llaves siempre?", category: "HUMOR"
    });
    await set(ref(db, `rooms/${CODE}/public/reactions/rx_skip`), {
      uid: P2_UID, emoji: "😂", roundKey: "c1_r0", timestamp: Date.now()
    });
    await set(ref(db, `rooms/${CODE}/public/gameState`), {
      phase: "PRESENTING",
      version: 10,
      cycle: 1,
      roundIndex: 0,
      totalQuestionsInCycle: 2,
      phaseStartedAt: Date.now() - 1000,
      phaseEndsAt: Date.now() + 15000,
      activeQuestionId: "q1",
      activeQuestionText: "¿Quién llega siempre tarde?",
      activeQuestionAuthorUid: "",
      activeQuestionCategory: "HUMOR",
      coordinatorUid: HOST_UID,
      lastEventType: "",
      activeRoundKey: "c1_r0"
    });
  });

  // 17a. Non-host blocked from skipQuestion during PRESENTING
  await assertFails(get(ref(p2, `rooms/${CODE}/private/questionQueue/1/1`)));
  await assertFails(set(ref(p2, `rooms/${CODE}/public/gameState`), {
    phase: "PRESENTING",
    version: 11,
    cycle: 1,
    roundIndex: 1,
    totalQuestionsInCycle: 2,
    phaseStartedAt: Date.now(),
    phaseEndsAt: Date.now() + 5000,
    activeQuestionId: "q2",
    activeQuestionText: "¿Quién pierde las llaves siempre?",
    activeQuestionAuthorUid: "",
    activeQuestionCategory: "HUMOR",
    coordinatorUid: HOST_UID,
    lastEventType: "",
    activeRoundKey: "c1_r1"
  }));
  await assertFails(set(ref(p2, `rooms/${CODE}/public/gameState`), {
    phase: "CYCLE_RESULTS",
    version: 11,
    cycle: 1,
    roundIndex: 0,
    totalQuestionsInCycle: 2,
    phaseStartedAt: Date.now(),
    phaseEndsAt: 0,
    activeQuestionId: "q1",
    activeQuestionText: "¿Quién llega siempre tarde?",
    activeQuestionAuthorUid: "",
    activeQuestionCategory: "HUMOR",
    coordinatorUid: HOST_UID,
    lastEventType: "",
    activeRoundKey: "c1_r0"
  }));
  await assertFails(set(ref(p2, `rooms/${CODE}/public/progress`), { eligibleCount: 3 }));
  await assertFails(set(ref(p2, `rooms/${CODE}/public/reactions`), null));

  // 17b. Host skipQuestion: PRESENTING -> PRESENTING (next question)
  await assertSucceeds(get(ref(host, `rooms/${CODE}/private/questionQueue/1/1`)));
  await assertSucceeds(set(ref(host, `rooms/${CODE}/public/gameState`), {
    phase: "PRESENTING",
    version: 11,
    cycle: 1,
    roundIndex: 1,
    totalQuestionsInCycle: 2,
    phaseStartedAt: Date.now(),
    phaseEndsAt: Date.now() + 5000,
    activeQuestionId: "q2",
    activeQuestionText: "¿Quién pierde las llaves siempre?",
    activeQuestionAuthorUid: "",
    activeQuestionCategory: "HUMOR",
    coordinatorUid: HOST_UID,
    lastEventType: "",
    activeRoundKey: "c1_r1"
  }));
  await assertSucceeds(set(ref(host, `rooms/${CODE}/public/progress`), { eligibleCount: 3 }));
  await assertSucceeds(set(ref(host, `rooms/${CODE}/public/reactions`), null));

  // 17c. Host skipQuestion: PRESENTING -> CYCLE_RESULTS (last question)
  await assertSucceeds(set(ref(host, `rooms/${CODE}/public/gameState`), {
    phase: "CYCLE_RESULTS",
    version: 12,
    cycle: 1,
    roundIndex: 1,
    totalQuestionsInCycle: 2,
    phaseStartedAt: Date.now(),
    phaseEndsAt: 0,
    activeQuestionId: "q2",
    activeQuestionText: "¿Quién pierde las llaves siempre?",
    activeQuestionAuthorUid: "",
    activeQuestionCategory: "HUMOR",
    coordinatorUid: HOST_UID,
    lastEventType: "",
    activeRoundKey: "c1_r1"
  }));

  // 17d. skipQuestion from VOTING (round 0 -> PRESENTING round 1)
  await env.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.database();
    await set(ref(db, `rooms/${CODE}/public/reactions/rx_skip_v1`), {
      uid: P2_UID, emoji: "🔥", roundKey: "c1_r0", timestamp: Date.now()
    });
    await update(ref(db, `rooms/${CODE}/public/gameState`), {
      phase: "VOTING",
      version: 13,
      cycle: 1,
      roundIndex: 0,
      totalQuestionsInCycle: 2,
      phaseStartedAt: Date.now() - 1000,
      phaseEndsAt: Date.now() + 15000,
      activeQuestionId: "q1",
      activeQuestionText: "¿Quién llega siempre tarde?",
      activeQuestionAuthorUid: "",
      activeQuestionCategory: "HUMOR",
      coordinatorUid: HOST_UID,
      lastEventType: "",
      activeRoundKey: "c1_r0"
    });
  });
  await assertFails(get(ref(p2, `rooms/${CODE}/private/questionQueue/1/1`)));
  await assertFails(set(ref(p2, `rooms/${CODE}/public/gameState`), {
    phase: "PRESENTING",
    version: 14,
    cycle: 1,
    roundIndex: 1,
    totalQuestionsInCycle: 2,
    phaseStartedAt: Date.now(),
    phaseEndsAt: Date.now() + 5000,
    activeQuestionId: "q2",
    activeQuestionText: "¿Quién pierde las llaves siempre?",
    activeQuestionAuthorUid: "",
    activeQuestionCategory: "HUMOR",
    coordinatorUid: HOST_UID,
    lastEventType: "",
    activeRoundKey: "c1_r1"
  }));
  await assertFails(set(ref(p2, `rooms/${CODE}/public/gameState`), {
    phase: "CYCLE_RESULTS",
    version: 14,
    cycle: 1,
    roundIndex: 0,
    totalQuestionsInCycle: 2,
    phaseStartedAt: Date.now(),
    phaseEndsAt: 0,
    activeQuestionId: "q1",
    activeQuestionText: "¿Quién llega siempre tarde?",
    activeQuestionAuthorUid: "",
    activeQuestionCategory: "HUMOR",
    coordinatorUid: HOST_UID,
    lastEventType: "",
    activeRoundKey: "c1_r0"
  }));
  await assertSucceeds(get(ref(host, `rooms/${CODE}/private/questionQueue/1/1`)));
  await assertSucceeds(set(ref(host, `rooms/${CODE}/public/gameState`), {
    phase: "PRESENTING",
    version: 14,
    cycle: 1,
    roundIndex: 1,
    totalQuestionsInCycle: 2,
    phaseStartedAt: Date.now(),
    phaseEndsAt: Date.now() + 5000,
    activeQuestionId: "q2",
    activeQuestionText: "¿Quién pierde las llaves siempre?",
    activeQuestionAuthorUid: "",
    activeQuestionCategory: "HUMOR",
    coordinatorUid: HOST_UID,
    lastEventType: "",
    activeRoundKey: "c1_r1"
  }));
  await assertSucceeds(set(ref(host, `rooms/${CODE}/public/progress`), { eligibleCount: 3 }));
  await assertSucceeds(set(ref(host, `rooms/${CODE}/public/reactions`), null));

  // 17e. skipQuestion from VOTING (last question -> CYCLE_RESULTS)
  await env.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.database();
    await set(ref(db, `rooms/${CODE}/public/reactions/rx_skip_v2`), {
      uid: P3_UID, emoji: "😱", roundKey: "c1_r1", timestamp: Date.now()
    });
    await update(ref(db, `rooms/${CODE}/public/gameState`), {
      phase: "VOTING",
      version: 15,
      cycle: 1,
      roundIndex: 1,
      totalQuestionsInCycle: 2,
      phaseStartedAt: Date.now() - 1000,
      phaseEndsAt: Date.now() + 15000,
      activeRoundKey: "c1_r1"
    });
  });
  await assertFails(set(ref(p2, `rooms/${CODE}/public/gameState`), {
    phase: "CYCLE_RESULTS",
    version: 16,
    cycle: 1,
    roundIndex: 1,
    totalQuestionsInCycle: 2,
    phaseStartedAt: Date.now(),
    phaseEndsAt: 0,
    activeQuestionId: "q2",
    activeQuestionText: "¿Quién pierde las llaves siempre?",
    activeQuestionAuthorUid: "",
    activeQuestionCategory: "HUMOR",
    coordinatorUid: HOST_UID,
    lastEventType: "",
    activeRoundKey: "c1_r1"
  }));
  await assertSucceeds(set(ref(host, `rooms/${CODE}/public/gameState`), {
    phase: "CYCLE_RESULTS",
    version: 16,
    cycle: 1,
    roundIndex: 1,
    totalQuestionsInCycle: 2,
    phaseStartedAt: Date.now(),
    phaseEndsAt: 0,
    activeQuestionId: "q2",
    activeQuestionText: "¿Quién pierde las llaves siempre?",
    activeQuestionAuthorUid: "",
    activeQuestionCategory: "HUMOR",
    coordinatorUid: HOST_UID,
    lastEventType: "",
    activeRoundKey: "c1_r1"
  }));
  await assertSucceeds(set(ref(host, `rooms/${CODE}/public/reactions`), null));

  // 18. Offline host takeover (tryClaimHostIfOffline): short UID still blocked; valid UID succeeds step 1 + step 2
  await env.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.database();
    await set(ref(db, `rooms/${CODE}/public/players/${HOST_UID}/isConnected`), false);
    await set(ref(db, `rooms/${CODE}/public/players/${SHORT_UID}`), {
      uid: SHORT_UID, name: "Short", avatarId: "fox", isHost: false, isReady: true, isConnected: true, isKicked: false, hasLeft: false, joinedAt: JOINED_P3 + 2000, lastSeenAt: JOINED_P3 + 2000
    });
  });
  await assertFails(update(ref(shortUser, `rooms/${CODE}/public/metadata`), { hostUid: SHORT_UID }));
  await assertSucceeds(update(ref(p2, `rooms/${CODE}/public/metadata`), { hostUid: P2_UID }));
  await assertSucceeds(update(ref(p2), {
    [`rooms/${CODE}/public/players/${HOST_UID}/isHost`]: false,
    [`rooms/${CODE}/public/players/${P2_UID}/isHost`]: true,
    [`rooms/${CODE}/public/gameState/coordinatorUid`]: P2_UID
  }));

  // 19. finishAndCloseRoom: private purge blocked while OPEN, non-host blocked, host step 1 + step 2 allowed
  await assertFails(set(ref(p2, `rooms/${CODE}/private`), null));
  await assertFails(update(ref(p3), {
    [`rooms/${CODE}/public/metadata/status`]: "FINISHED",
    [`rooms/${CODE}/public/metadata/locked`]: true,
    [`rooms/${CODE}/public/gameState/phase`]: "FINISHED",
    [`rooms/${CODE}/public/reactions`]: null
  }));
  await assertSucceeds(update(ref(p2), {
    [`rooms/${CODE}/public/metadata/status`]: "FINISHED",
    [`rooms/${CODE}/public/metadata/locked`]: true,
    [`rooms/${CODE}/public/gameState/phase`]: "FINISHED",
    [`rooms/${CODE}/public/reactions`]: null
  }));
  await assertFails(set(ref(p3, `rooms/${CODE}/private`), null));
  await assertSucceeds(set(ref(p2, `rooms/${CODE}/private`), null));

  // 20. createRoom + joinRoom real multi-step flow on a fresh room
  const NEW_CODE = "NEW99";
  const CREATOR_UID = "creator1";
  const creator = env.authenticatedContext(CREATOR_UID).database();
  await assertSucceeds(set(ref(creator, `rooms/${NEW_CODE}/public/metadata`), {
    roomCode: NEW_CODE,
    hostUid: CREATOR_UID,
    status: "OPEN",
    locked: false,
    createdAt: serverTimestamp(),
    schemaVersion: 1
  }));
  await assertSucceeds(update(ref(creator), {
    [`rooms/${NEW_CODE}/public/settings`]: {
      preset: "NORMAL",
      gameMode: "CLASSIC",
      writingSec: 30,
      readingSec: 5,
      votingSec: 15,
      suspenseSec: 3,
      resultsSec: 10,
      questionsPerPlayer: 1,
      maxCycles: 3,
      authorVisibility: "HIDDEN",
      voteVisibility: "SECRET",
      allowSelfVote: false,
      allowVoteChange: false,
      allowPassVote: true,
      lateJoinMode: "BETWEEN_CYCLES",
      autoSuggestions: true,
      predictionsEnabled: true,
      reactionsEnabled: true,
      intensity: 2,
      revealStyle: "DRAMATIC",
      maxPlayers: 10,
      minPlayers: 3
    },
    [`rooms/${NEW_CODE}/public/players/${CREATOR_UID}`]: {
      uid: CREATOR_UID,
      name: "Creator",
      avatarId: "fox",
      isHost: true,
      isReady: true,
      isConnected: true,
      isKicked: false,
      hasLeft: false,
      joinedAt: serverTimestamp(),
      lastSeenAt: serverTimestamp()
    }
  }));
  await assertSucceeds(update(ref(creator), {
    [`rooms/${NEW_CODE}/public/gameState`]: {
      phase: "LOBBY",
      version: 1,
      cycle: 1,
      roundIndex: 0,
      totalQuestionsInCycle: 0,
      phaseStartedAt: serverTimestamp(),
      phaseEndsAt: 0,
      activeQuestionId: "",
      activeQuestionText: "",
      activeQuestionAuthorUid: "",
      activeQuestionCategory: "",
      coordinatorUid: CREATOR_UID,
      lastEventType: "",
      activeRoundKey: "c1_r0"
    },
    [`rooms/${NEW_CODE}/public/progress`]: { eligibleCount: 1 }
  }));
  await assertSucceeds(set(ref(p2, `rooms/${NEW_CODE}/public/players/${P2_UID}`), {
    uid: P2_UID,
    name: "Ana",
    avatarId: "cat",
    isHost: false,
    isReady: true,
    isConnected: true,
    isKicked: false,
    hasLeft: false,
    joinedAt: serverTimestamp(),
    lastSeenAt: serverTimestamp()
  }));

  console.log("ALL DELATA SECURITY RULES CHECKS PASSED");
} finally {
  await env.cleanup();
}
