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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write any user collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1").set({
      role: "USER",
      text: "Hey Alexa",
      intentTag: "CHAT",
      language: "EN",
      createdAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's collections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").set({
      title: "Secret Note",
      content: "Voice memo",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").update({
      content: "Tampered",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").delete());
});

test("Messages create succeeds and rejects ghost fields, future timestamps, and updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1").set({
      role: "ALEXA",
      text: "Hello! How can I assist you?",
      intentTag: "GREETING",
      language: "EN",
      createdAt: past,
    })
  );

  // Reject updates on immutable messages
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1").update({
      text: "Edited",
    })
  );

  // Reject extra @DocumentId 'id' field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_2").set({
      id: "msg_2",
      role: "USER",
      text: "Hi",
      intentTag: "CHAT",
      language: "EN",
      createdAt: past,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_3").set({
      role: "USER",
      text: "Future",
      intentTag: "CHAT",
      language: "EN",
      createdAt: new Date(Date.now() + 60000),
    })
  );
});

test("Tasks, reminders, notes, devices, routines, and customResponses follow Kotlin payloads and partial updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  // Tasks
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set({
      title: "Review JARVIS telemetry",
      completed: false,
      priority: "HIGH",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      completed: true,
      updatedAt: updated,
    })
  );
  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reminders
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1").set({
      title: "Morning Briefing",
      timeLabel: "08:00 AM",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Smart Devices
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("devices").doc("dev_1").set({
      name: "Living Room Halo Light",
      deviceType: "LIGHT",
      protocol: "MATTER",
      room: "Living Room",
      powerOn: true,
      level: 80,
      temperature: 22,
      mode: "Warm Cyan",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("devices").doc("dev_1").update({
      powerOn: false,
      level: 40,
      updatedAt: updated,
    })
  );
  // Out of bounds level fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("devices").doc("dev_1").update({
      level: 150,
      updatedAt: updated,
    })
  );

  // Routines
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("routines").doc("rtn_1").set({
      name: "Focus Mode",
      triggerPhrase: "Hey Alexa start focus mode",
      actionSummary: "Dim lights to 35% and turn on fan",
      targetDeviceType: "LIGHT",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Custom Voice Responses
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("customResponses").doc("resp_1").set({
      triggerPhrase: "Who created you",
      responseText: "I am Alexa, your personal AI assistant.",
      language: "EN",
      createdAt: created,
      updatedAt: created,
    })
  );

  // List queries on empty and populated subcollections succeed for owner
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("devices").get());
});
