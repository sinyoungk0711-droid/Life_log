const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("posts").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("posts")
      .doc("post_1")
      .set({
        userId: ALICE_UID,
        title: "Unauthorized",
        content: "Body",
        mood: "CALM",
        tags: [],
        createdAt: past,
        updatedAt: past,
      })
  );
});

test("UserProfile: owner create, partial daily prompt update, and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyPromptCache: "오늘 하루 가장 기억에 남는 소소한 순간은 무엇이었나요?",
      dailyPromptDate: "2026-11-30",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Sync cloud draft & handoff from mobile to PC
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeDraftTitle: "모바일에서 쓰던 글",
      activeDraftContent: "퇴근길 노을이 예뻐서 PC에서 마저 정리하려 합니다.",
      activeDraftMood: "CALM",
      activeDraftTags: ["퇴근길", "노을"],
      activeDraftSourceMode: "MOBILE",
      lastViewedPostId: "post_1",
      lastSyncedDeviceLabel: "모바일 앱",
      lastSyncAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid draft source mode rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeDraftSourceMode: "UNKNOWN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user PII read/write must fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field & future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("BlogPost: Kotlin-mirrored create, content update, AI feedback update, and security bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Create without optional null keys (mirrors filterValues { it != null })
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("posts")
      .doc("post_1")
      .set({
        userId: ALICE_UID,
        title: "겨울 아침의 산책",
        content: "차가운 공기 속에서 따뜻한 커피 한 잔을 마셨다.",
        mood: "CALM",
        tags: ["아침산책", "커피"],
        promptUsed: "오늘 나를 미소 짓게 한 작은 순간",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Branch A: Edit content & title
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("posts")
      .doc("post_1")
      .update({
        title: "겨울 아침의 고요한 산책",
        content: "차가운 공기 속에서 따뜻한 커피 한 잔의 여유를 느꼈다.",
        mood: "GRATEFUL",
        tags: ["아침산책", "커피", "감사"],
        updatedAt: new Date(Date.now() - 2000),
      })
  );

  // Branch B: Attach AI personalized feedback
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("posts")
      .doc("post_1")
      .update({
        aiEmpathyComment: "바쁜 일상 속에서도 작은 온기를 놓치지 않으셨네요.",
        aiReflectionQuestion: "내일 아침에도 이어가고 싶은 나만의 루틴이 있나요?",
        aiSummaryLine: "차가운 겨울 아침, 커피 한 잔으로 찾은 고요한 감사",
        aiKeywords: ["여유", "아침루틴", "온기"],
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // List query matching Kotlin repository (.orderBy("createdAt", DESC))
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("posts")
      .orderBy("createdAt", "desc")
      .get()
  );

  // Cross-user isolation
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("posts")
      .doc("post_1")
      .get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("posts").get()
  );

  // Reject `@DocumentId` `id` field inside payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("posts")
      .doc("post_2")
      .set({
        id: "post_2",
        userId: ALICE_UID,
        title: "Invalid ID Field",
        content: "Body",
        mood: "CALM",
        tags: [],
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject invalid mood enum & immutable createdAt overwrite
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("posts")
      .doc("post_1")
      .update({
        mood: "INVALID_MOOD",
        updatedAt: new Date(Date.now() - 500),
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("posts")
      .doc("post_1")
      .update({
        createdAt: new Date(Date.now() - 500),
        updatedAt: new Date(Date.now() - 500),
      })
  );
});

test("WeeklyReport & AgentMessage: valid lifecycle and strict constraints", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("weeklyReports")
      .doc("rep_1")
      .set({
        userId: ALICE_UID,
        weekLabel: "2026년 11월 4주차",
        periodSummary: "차분한 아침 루틴과 감사가 돋보인 한 주였습니다.",
        dominantMood: "CALM",
        topKeywords: ["산책", "커피", "회고"],
        highlights: ["주 3회 이상 아침 기록 작성"],
        nextWeekPrompt: "다음 주에는 나에게 힘을 준 사람에 대해 적어볼까요?",
        postCount: 3,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("weeklyReports")
      .orderBy("createdAt", "desc")
      .get()
  );

  // Negative postCount rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("weeklyReports")
      .doc("rep_bad")
      .set({
        userId: ALICE_UID,
        weekLabel: "2026년 11월 4주차",
        periodSummary: "요약",
        dominantMood: "CALM",
        topKeywords: [],
        highlights: [],
        nextWeekPrompt: "프롬프트",
        postCount: -1,
        createdAt: created,
        updatedAt: created,
      })
  );

  // AgentMessage create, list, update-denied, delete
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("agentMessages")
      .doc("msg_1")
      .set({
        userId: ALICE_UID,
        role: "user",
        text: "이번 주 내 글들의 전반적인 분위기가 어때?",
        createdAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("agentMessages")
      .orderBy("createdAt", "asc")
      .get()
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("agentMessages")
      .doc("msg_1")
      .update({ text: "Tampered" })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("agentMessages")
      .doc("msg_1")
      .delete()
  );
});

test("Admin & EditorialConfig: verified bootstrap admin, spoofed email denial, and non-admin isolation", async () => {
  const adminUid = "admin_sinyoung";
  const adminDb = testEnv.authenticatedContext(adminUid, {
    email: "sinyoung.k0711@gmail.com",
    email_verified: true,
  }).firestore();

  const spoofedDb = testEnv.authenticatedContext("spoof_uid", {
    email: "sinyoung.k0711@gmail.com",
    email_verified: false,
  }).firestore();

  const regularDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();

  const created = new Date(Date.now() - 10000);

  // Spoofed (unverified) admin email MUST be rejected
  await assertFails(
    spoofedDb.collection("appConfig").doc("editorial").set({
      noticeActive: true,
      noticeTitle: "Spoofed Notice",
      noticeBody: "Should fail",
      defaultPromptPool: ["Prompt 1"],
      agentPersonaNote: "Note",
      updatedBy: "spoof_uid",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(spoofedDb.collection("admins").get());

  // Regular user cannot write editorial config or list admins
  await assertFails(
    regularDb.collection("appConfig").doc("editorial").set({
      noticeActive: true,
      noticeTitle: "Unauthorized",
      noticeBody: "Should fail",
      defaultPromptPool: [],
      agentPersonaNote: "",
      updatedBy: BOB_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(regularDb.collection("admins").get());

  // Verified admin creates and updates editorial config
  await assertSucceeds(
    adminDb.collection("appConfig").doc("editorial").set({
      noticeActive: true,
      noticeTitle: "12월 연말 회고 주간",
      noticeBody: "올 한 해 가장 고마웠던 순간을 기록해 보세요.",
      defaultPromptPool: ["올해 나에게 가장 큰 변화를 준 경험은?"],
      agentPersonaNote: "따뜻하고 사려 깊은 매거진 톤을 유지하세요.",
      updatedBy: adminUid,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    adminDb.collection("appConfig").doc("editorial").update({
      noticeActive: false,
      noticeTitle: "업데이트된 공지",
      noticeBody: "공지 본문",
      defaultPromptPool: ["오늘 나를 웃게 만든 작은 일은?"],
      agentPersonaNote: "명확하고 담백하게 답하세요.",
      updatedBy: adminUid,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Regular signed-in user CAN read editorial config (get only), NOT list
  await assertSucceeds(regularDb.collection("appConfig").doc("editorial").get());
  await assertFails(regularDb.collection("appConfig").get());

  // Admin can add and remove secondary admin member, and secondary admin gains access
  await assertSucceeds(
    adminDb.collection("admins").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: "alice@example.com",
      note: "공동 에디터",
      addedBy: adminUid,
      createdAt: created,
    })
  );
  await assertSucceeds(adminDb.collection("admins").get());

  const promotedAliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    promotedAliceDb.collection("appConfig").doc("editorial").update({
      noticeActive: true,
      noticeTitle: "공동 에디터 공지",
      noticeBody: "정상 반영",
      defaultPromptPool: ["새 글감"],
      agentPersonaNote: "친절한 어조",
      updatedBy: ALICE_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(adminDb.collection("admins").doc(ALICE_UID).delete());
});

