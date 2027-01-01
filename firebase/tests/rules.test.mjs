// Run via: cd firebase && npm install && npm run test:rules
import fs from "node:fs";
import { initializeTestEnvironment, assertFails, assertSucceeds } from "@firebase/rules-unit-testing";
import { ref, get, set, update, serverTimestamp } from "firebase/database";

const rules = fs.readFileSync("database.rules.json", "utf8");
const env = await initializeTestEnvironment({
  projectId: "delata-spark-dev",
  database: { rules }
});

const CODE = "D7K4P";
const JOINED_HOST = 1700000001000;
const JOINED_P2 = 1700000002000;
const JOINED_P3 = 1700000003000;

try {
  await env.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.database();
    await set(ref(db, `rooms/${CODE}/public/metadata`), {
      roomCode: CODE,
      hostUid: "host1",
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
    await set(ref(db, `rooms/${CODE}/public/players/host1`), {
      uid: "host1", name: "Host", avatarId: "fox", isHost: true, isReady: true, isConnected: true, isKicked: false, hasLeft: false, joinedAt: JOINED_HOST, lastSeenAt: JOINED_HOST
    });
    await set(ref(db, `rooms/${CODE}/public/players/p2`), {
      uid: "p2", name: "Ana", avatarId: "cat", isHost: false, isReady: true, isConnected: true, isKicked: false, hasLeft: false, joinedAt: JOINED_P2, lastSeenAt: JOINED_P2
    });
    await set(ref(db, `rooms/${CODE}/public/players/p3`), {
      uid: "p3", name: "Leo", avatarId: "bear", isHost: false, isReady: true, isConnected: true, isKicked: false, hasLeft: false, joinedAt: JOINED_P3, lastSeenAt: JOINED_P3
    });
    await set(ref(db, `rooms/${CODE}/public/players/kicked1`), {
      uid: "kicked1", name: "Out", avatarId: "ghost", isHost: false, isReady: false, isConnected: false, isKicked: true, hasLeft: false, joinedAt: JOINED_P3 + 1000, lastSeenAt: JOINED_P3 + 1000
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
      coordinatorUid: "host1",
      lastEventType: "",
      activeRoundKey: "c1_r0"
    });
  });

  const anon = env.unauthenticatedContext().database();
  const host = env.authenticatedContext("host1").database();
  const p2 = env.authenticatedContext("p2").database();
  const p3 = env.authenticatedContext("p3").database();
  const kicked = env.authenticatedContext("kicked1").database();
  const outsider = env.authenticatedContext("newbie1").database();

  // 1. Unauthenticated cannot read or write
  await assertFails(get(ref(anon, `rooms/${CODE}/public`)));
  await assertFails(set(ref(anon, `rooms/${CODE}/public/players/anon`), { uid: "anon", name: "X" }));

  // 2. Global rooms list is forbidden
  await assertFails(get(ref(p2, "rooms")));

  // 3. Kicked player loses public/ read, can still read own player record, and cannot vote
  await assertFails(get(ref(kicked, `rooms/${CODE}/public`)));
  await assertSucceeds(get(ref(kicked, `rooms/${CODE}/public/players/kicked1`)));
  await assertFails(set(ref(kicked, `rooms/${CODE}/private/votes/c1_r0/kicked1`), { targetUid: "host1", votedAt: serverTimestamp() }));

  // 4. Valid vote works, self-vote fails, duplicate vote fails when allowVoteChange=false
  await assertFails(set(ref(p2, `rooms/${CODE}/private/votes/c1_r0/p2`), { targetUid: "p2", votedAt: serverTimestamp() }));
  // allowPassVote=false must reject __PASS__
  await assertFails(set(ref(p2, `rooms/${CODE}/private/votes/c1_r0/p2`), { targetUid: "__PASS__", votedAt: serverTimestamp() }));
  // Wrong roundKey must fail
  await assertFails(set(ref(p2, `rooms/${CODE}/private/votes/c1_r99/p2`), { targetUid: "host1", votedAt: serverTimestamp() }));
  // Valid vote succeeds
  await assertSucceeds(set(ref(p2, `rooms/${CODE}/private/votes/c1_r0/p2`), { targetUid: "host1", votedAt: serverTimestamp() }));
  await assertFails(set(ref(p2, `rooms/${CODE}/private/votes/c1_r0/p2`), { targetUid: "p3", votedAt: serverTimestamp() }));

  // 5. Predictions bound to activeRoundKey & valid target
  await assertFails(set(ref(p2, `rooms/${CODE}/private/predictions/c1_r9/p2`), { targetUid: "host1", createdAt: serverTimestamp() }));
  await assertFails(set(ref(p2, `rooms/${CODE}/private/predictions/c1_r0/p2`), { targetUid: "kicked1", createdAt: serverTimestamp() }));
  await assertSucceeds(set(ref(p2, `rooms/${CODE}/private/predictions/c1_r0/p2`), { targetUid: "host1", createdAt: serverTimestamp() }));

  // 6. Host cannot read other player's votes/predictions DURING VOTING
  await assertFails(get(ref(host, `rooms/${CODE}/private/votes/c1_r0`)));
  await assertFails(get(ref(host, `rooms/${CODE}/private/predictions/c1_r0`)));

  // 7. Non-host cannot overwrite room settings, mutate joinedAt, or kick self
  await assertFails(set(ref(p2, `rooms/${CODE}/public/settings/votingSec`), 45));
  await assertFails(set(ref(p2, `rooms/${CODE}/public/players/p2/joinedAt`), 1));
  await assertFails(set(ref(p2, `rooms/${CODE}/public/players/p2/isKicked`), true));

  // 8. Voluntary leave via hasLeft works and rejoining while OPEN & unlocked succeeds
  await assertSucceeds(update(ref(p3, `rooms/${CODE}/public/players/p3`), { hasLeft: true, isConnected: false, lastSeenAt: serverTimestamp() }));
  await assertSucceeds(update(ref(p3, `rooms/${CODE}/public/players/p3`), { hasLeft: false, isConnected: true, lastSeenAt: serverTimestamp() }));

  // 9. Locked room blocks new player creation & rejoin after hasLeft
  await assertSucceeds(set(ref(host, `rooms/${CODE}/public/metadata/locked`), true));
  await assertFails(set(ref(outsider, `rooms/${CODE}/public/players/newbie1`), {
    uid: "newbie1", name: "New", avatarId: "owl", isHost: false, isReady: true, isConnected: true, isKicked: false, hasLeft: false, joinedAt: serverTimestamp(), lastSeenAt: serverTimestamp()
  }));
  await assertSucceeds(update(ref(p3, `rooms/${CODE}/public/players/p3`), { hasLeft: true, isConnected: false }));
  await assertFails(update(ref(p3, `rooms/${CODE}/public/players/p3`), { hasLeft: false, isConnected: true }));
  await assertSucceeds(set(ref(host, `rooms/${CODE}/public/metadata/locked`), false));
  await assertSucceeds(update(ref(p3, `rooms/${CODE}/public/players/p3`), { hasLeft: false, isConnected: true }));

  // 10. allowPassVote=true allows __PASS__
  await assertSucceeds(set(ref(host, `rooms/${CODE}/public/settings/allowPassVote`), true));
  await assertSucceeds(set(ref(p3, `rooms/${CODE}/private/votes/c1_r0/p3`), { targetUid: "__PASS__", votedAt: serverTimestamp() }));

  // 11. Writing multi-submissions: rejected outside WRITING
  await assertFails(set(ref(p2, `rooms/${CODE}/private/submissions/1/p2/0`), {
    id: "q_p2_0", authorUid: "p2", text: "¿Quién es más probable que...?", category: "HUMOR", createdAt: serverTimestamp()
  }));

  // 12. Online host cannot be taken over
  await assertFails(update(ref(p2, `rooms/${CODE}/public/metadata`), { hostUid: "p2" }));

  // 13. Fallback escalation blocked: non-host cannot hijack coordinatorUid past phaseEndsAt + 4500ms
  await env.withSecurityRulesDisabled(async (ctx) => {
    await update(ref(ctx.database(), `rooms/${CODE}/public/gameState`), {
      phaseEndsAt: Date.now() - 10000
    });
  });
  await assertFails(update(ref(p2, `rooms/${CODE}/public/gameState`), {
    phase: "SUSPENSE",
    version: 6,
    coordinatorUid: "p2"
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
  await assertFails(set(ref(p2, `rooms/${CODE}/private/submissions/1/p2/0`), {
    id: "q_old", authorUid: "p2", text: "¿Quién se queda dormido?", category: "HUMOR", createdAt: serverTimestamp()
  }));
  // Valid indexes 0 and 1 succeed (questionsPerPlayer == 2)
  await assertSucceeds(set(ref(p2, `rooms/${CODE}/private/submissions/2/p2/0`), {
    id: "q_0", authorUid: "p2", text: "¿Quién se queda dormido en el cine?", category: "HUMOR", createdAt: serverTimestamp()
  }));
  await assertSucceeds(set(ref(p2, `rooms/${CODE}/private/submissions/2/p2/1`), {
    id: "q_1", authorUid: "p2", text: "¿Quién pierde las llaves cada semana?", category: "VIDA_COTIDIANA", createdAt: serverTimestamp()
  }));
  // Index 2 fails (exceeds questionsPerPlayer == 2)
  await assertFails(set(ref(p2, `rooms/${CODE}/private/submissions/2/p2/2`), {
    id: "q_2", authorUid: "p2", text: "¿Quién canta en la ducha?", category: "HUMOR", createdAt: serverTimestamp()
  }));
  // Extra unknown field fails ($other: false)
  await assertFails(set(ref(p3, `rooms/${CODE}/private/submissions/2/p3/0`), {
    id: "q_bad", authorUid: "p3", text: "¿Quién usa WiFi del vecino?", category: "HUMOR", createdAt: serverTimestamp(), spam: "x"
  }));
  // Host CANNOT read submissions during WRITING
  await assertFails(get(ref(host, `rooms/${CODE}/private/submissions/2`)));

  // 16. Reactions create + host purge
  await assertSucceeds(set(ref(p2, `rooms/${CODE}/public/reactions/rx1`), {
    uid: "p2", emoji: "🔥", roundKey: "c2_r0", timestamp: serverTimestamp()
  }));
  await assertFails(set(ref(p2, `rooms/${CODE}/public/reactions`), null));
  await assertSucceeds(set(ref(host, `rooms/${CODE}/public/reactions`), null));

  // 17. Offline host takeover succeeds while host is disconnected
  await env.withSecurityRulesDisabled(async (ctx) => {
    await set(ref(ctx.database(), `rooms/${CODE}/public/players/host1/isConnected`), false);
  });
  await assertSucceeds(update(ref(p2, `rooms/${CODE}/public/metadata`), { hostUid: "p2" }));

  // 18. Private purge blocked while OPEN, allowed once FINISHED by current host (p2)
  await assertFails(set(ref(p2, `rooms/${CODE}/private`), null));
  await assertSucceeds(update(ref(p2, `rooms/${CODE}/public/metadata`), { status: "FINISHED", locked: true }));
  await assertFails(set(ref(p3, `rooms/${CODE}/private`), null));
  await assertSucceeds(set(ref(p2, `rooms/${CODE}/private`), null));

  console.log("ALL DELATA SECURITY RULES CHECKS PASSED");
} finally {
  await env.cleanup();
}
