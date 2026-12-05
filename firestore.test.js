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

test("Unauthenticated users cannot read or write any JARVIS user data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").set({
      userId: ALICE_UID,
      fact: "Test",
      category: "Preference",
      pinned: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User profile creation, update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Tony Stark",
      email: "tony@stark.io",
      preferredModel: "gemini-4-hydrogen",
      voiceName: "Default",
      darkTheme: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredModel: "gemini-3.5-flash-lite",
      darkTheme: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Conversations and messages CRUD, immutability, and query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").set({
      userId: ALICE_UID,
      title: "Morning Briefing",
      lastMessagePreview: "Systems online.",
      modelUsed: "gemini-4-hydrogen",
      messageCount: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1")
      .collection("messages").doc("msg_1").set({
        userId: ALICE_UID,
        conversationId: "conv_1",
        role: "assistant",
        content: "At your service.",
        modelUsed: "gemini-4-hydrogen",
        citations: ["https://example.com"],
        actionLabel: "Voice Reply",
        createdAt: ts,
      })
  );

  // Reject @DocumentId `id` leakage
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_2").set({
      id: "conv_2",
      userId: ALICE_UID,
      title: "Bad payload",
      lastMessagePreview: "",
      modelUsed: "gemini-4-hydrogen",
      messageCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // List queries succeed for owner, fail for Bob
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("conversations").get());
});

test("Productivity, Automations, Skills, Coding Projects, Reports, and Activity Logs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("productivity").doc("item_1").set({
      userId: ALICE_UID,
      itemType: "reminder",
      title: "Review flight logs",
      details: "Check diagnostics",
      completed: false,
      dueLabel: "Tomorrow 09:00",
      priority: "high",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("automations").doc("auto_1").set({
      userId: ALICE_UID,
      name: "Morning Brief",
      triggerDescription: "When I wake up",
      actionSummary: "Read weather and schedule",
      naturalLanguageRule: "When I wake up, tell me today's weather and schedule.",
      status: "active",
      runCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("skills").doc("skill_1").set({
      userId: ALICE_UID,
      name: "Kotlin Architect",
      category: "Programming",
      description: "Jetpack Compose expert",
      systemPromptAddon: "Prioritize clean MVVM Kotlin.",
      active: true,
      builtin: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").set({
      userId: ALICE_UID,
      name: "FoodShare",
      targetType: "android",
      summary: "Connects surplus food donors with recipients.",
      filesSummary: "MainActivity.kt, FeedScreen.kt",
      primaryCode: "fun main() {}",
      language: "Kotlin",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reports").doc("rep_1").set({
      userId: ALICE_UID,
      reportType: "problem_solver",
      title: "Launch FoodShare App",
      query: "Connect people who need food with extra food",
      summary: "Structured 8-step plan.",
      sources: ["https://example.org"],
      steps: ["1. Define schema", "2. Build UI"],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("activity").doc("log_1").set({
      userId: ALICE_UID,
      actionType: "APP_LAUNCH",
      description: "Opened YouTube after confirmation",
      confirmationRequired: true,
      approved: true,
      createdAt: ts,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_bad").set({
      userId: ALICE_UID,
      fact: "Future timestamp attack",
      category: "General",
      pinned: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
