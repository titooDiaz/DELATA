// Run via: cd firebase && npm install && npm run test:rules
import assert from "node:assert/strict";
import fs from "node:fs";
import { initializeTestEnvironment, assertFails, assertSucceeds } from "@firebase/rules-unit-testing";
import { ref, get, set } from "firebase/database";

const rules = fs.readFileSync("database.rules.json", "utf8");
const env = await initializeTestEnvironment({
  projectId: "delata-spark-dev",
  database: { rules }
});

const CODE = "D7K4P";

try {
  await env.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.database();
    await set(ref(db, `rooms/${CODE}/public/metadata`), {
      roomCode: CODE,
      hostUid: "host1",
      status: "OPEN",
      locked: false,
      schemaVersion: 1
    });
    await set(ref(db, `rooms/${CODE}/public/settings`), {
      writingSec: 30,
      readingSec: 5,
      votingSec: 15,
      suspenseSec: 3,
      resultsSec: 10,
      maxPlayers: 10,
      minPlayers: 3,
      intensity: 2,
      allowSelfVote: false,
      allowVoteChange: false,
      predictionsEnabled: true,
      reactionsEnabled: true,
      voteVisibility: "SECRET"
    });
    await set(ref(db, `rooms/${CODE}/public/players/host1`), {
      uid: "host1", name: "Host", avatarId: "fox", isHost: true, isReady: true, isConnected: true, isKicked: false
    });
    await set(ref(db, `rooms/${CODE}/public/players/p2`), {
      uid: "p2", name: "Ana", avatarId: "cat", isHost: false, isReady: true, isConnected: true, isKicked: false
    });
    await set(ref(db, `rooms/${CODE}/public/players/kicked1`), {
      uid: "kicked1", name: "Out", avatarId: "ghost", isHost: false, isReady: false, isConnected: false, isKicked: true
    });
    await set(ref(db, `rooms/${CODE}/public/gameState`), {
      phase: "VOTING", version: 5, cycle: 1, roundIndex: 0, totalQuestionsInCycle: 3, phaseEndsAt: Date.now() + 15000, coordinatorUid: "host1"
    });
  });

  // 1. Unauthenticated cannot read or write
  const anon = env.unauthenticatedContext().database();
  await assertFails(get(ref(anon, `rooms/${CODE}/public`)));
  await assertFails(set(ref(anon, `rooms/${CODE}/public/players/anon`), { uid: "anon", name: "X" }));

  // 2. Global rooms list is forbidden
  const p2 = env.authenticatedContext("p2").database();
  await assertFails(get(ref(p2, "rooms")));

  // 3. Valid vote works, self-vote fails, duplicate vote fails when allowVoteChange=false
  await assertFails(set(ref(p2, `rooms/${CODE}/private/votes/c1_r0/p2`), { targetUid: "p2" }));
  await assertSucceeds(set(ref(p2, `rooms/${CODE}/private/votes/c1_r0/p2`), { targetUid: "host1" }));
  await assertFails(set(ref(p2, `rooms/${CODE}/private/votes/c1_r0/p2`), { targetUid: "host1" }));

  // 4. Host cannot read other player's vote DURING VOTING phase
  const host = env.authenticatedContext("host1").database();
  await assertFails(get(ref(host, `rooms/${CODE}/private/votes/c1_r0`)));

  // 5. Kicked player cannot vote
  const kicked = env.authenticatedContext("kicked1").database();
  await assertFails(set(ref(kicked, `rooms/${CODE}/private/votes/c1_r0/kicked1`), { targetUid: "host1" }));

  // 6. Writing submission outside WRITING phase fails
  await assertFails(set(ref(p2, `rooms/${CODE}/private/submissions/1/p2`), { authorUid: "p2", text: "¿Quién es más probable que...?" }));

  // 7. Non-host cannot overwrite room settings
  await assertFails(set(ref(p2, `rooms/${CODE}/public/settings/votingSec`), 45));

  // 8. Host CAN read votes once phase transitions to SUSPENSE
  await assertSucceeds(set(ref(host, `rooms/${CODE}/public/gameState/phase`), "SUSPENSE"));
  await assertSucceeds(get(ref(host, `rooms/${CODE}/private/votes/c1_r0`)));
  // Non-host still cannot read SECRET votes during SUSPENSE
  await assertFails(get(ref(p2, `rooms/${CODE}/private/votes/c1_r0`)));

  console.log("ALL DELATA SECURITY RULES CHECKS PASSED");
} finally {
  await env.cleanup();
}
