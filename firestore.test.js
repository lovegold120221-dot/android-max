const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write notes or routines", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").set({
      userId: ALICE_UID,
      text: "Hello",
      category: "general",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("routines").get());
});

test("Owner can create, update, list, and delete valid CloudNote", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const noteRef = aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1");

  await assertSucceeds(
    noteRef.set({
      userId: ALICE_UID,
      text: "Prefers concise Taglish updates",
      category: "preference",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Empty/non-empty list query succeeds for owner
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("notes").get());

  // Partial update preserves userId and createdAt
  await assertSucceeds(
    noteRef.update({
      text: "Prefers short updates",
      category: "preference",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt change
  await assertFails(
    noteRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject shadow/ghost field or @DocumentId `id`
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_bad_id").set({
      id: "note_bad_id",
      userId: ALICE_UID,
      text: "Invalid extra id field",
      category: "general",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_future").set({
      userId: ALICE_UID,
      text: "Future clock",
      category: "general",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject invalid category or oversized text
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_bad_cat").set({
      userId: ALICE_UID,
      text: "Test",
      category: "secret",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_too_big").set({
      userId: ALICE_UID,
      text: "x".repeat(501),
      category: "general",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(noteRef.delete());
});

test("Cross-user access to notes and routines is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const ts = new Date(Date.now() - 10000);
    await ctx.firestore().collection("users").doc(BOB_UID).collection("notes").doc("bob_note").set({
      userId: BOB_UID,
      text: "Bob private note",
      category: "fact",
      createdAt: ts,
      updatedAt: ts,
    });
    await ctx.firestore().collection("users").doc(BOB_UID).collection("routines").doc("bob_routine").set({
      userId: BOB_UID,
      name: "Morning brief",
      steps: ["Open calendar"],
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("notes").doc("bob_note").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("notes").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("notes").doc("bob_note").delete());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("routines").doc("bob_routine").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("notes").doc("spoof").set({
      userId: BOB_UID,
      text: "Spoofed",
      category: "general",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, update with AI summary, and delete valid CloudRoutine", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const routineRef = aliceDb.collection("users").doc(ALICE_UID).collection("routines").doc("morning_1");

  await assertSucceeds(
    routineRef.set({
      userId: ALICE_UID,
      name: "Morning Check",
      steps: ["Open Messages", "Check weather"],
      description: "Starts the day",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    routineRef.update({
      aiSummary: "Checks urgent messages and today's forecast.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject oversized steps array (>25)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("routines").doc("too_many").set({
      userId: ALICE_UID,
      name: "Huge",
      steps: Array.from({ length: 26 }, (_, i) => `Step ${i}`),
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject default-deny root collection
  await assertFails(aliceDb.collection("notes").get());

  await assertSucceeds(routineRef.delete());
});
