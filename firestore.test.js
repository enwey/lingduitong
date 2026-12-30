const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_leader_1";
const BOB_UID = "bob_leader_2";
const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validEventPayload(userId, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId,
    title: "莫干山环线轻徒步",
    category: "HIKE",
    eventDate: "2027-01-03 07:30",
    meetingPoint: "人民广场南门集合大巴站",
    leaderPhone: "13800138000",
    capacity: 30,
    tiers: ["早鸟含车位|128|20", "自驾集合位|58|10"],
    disclaimerText: "本工具仅提供报名整理与对账辅助。",
    noticeExtra: "请提前15分钟到达上车点。",
    status: "ACTIVE",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validRegPayload(userId, eventId, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId,
    eventId,
    eventTitle: "莫干山环线轻徒步",
    nickname: "山野阿杰",
    realName: "林杰",
    phone: "13812345678",
    tierName: "早鸟含车位",
    amountYuan: 128,
    status: "PENDING",
    disclaimerAccepted: true,
    checkedIn: false,
    expiresAtMillis: Date.now() + 15 * 60 * 1000,
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validLeadPayload(userId, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId,
    name: "周末去野·阿凯",
    channel: "小红书",
    activityType: "户外徒步",
    frequency: "每周1场/35人",
    currentTool: "群接龙+Excel",
    willingStatus: "WILLING_TRY",
    notes: "同意下一场免费试跑。",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection(`users/${ALICE_UID}/events`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/registrations`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/leads`).get());
  await assertFails(
    unauth.doc(`users/${ALICE_UID}/events/ev_1`).set(validEventPayload(ALICE_UID))
  );
});

test("Owner can create, list, update notice, and block archived edits on events", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/events/ev_1`).set(validEventPayload(ALICE_UID))
  );
  await assertSucceeds(alice.collection(`users/${ALICE_UID}/events`).get());

  // Partial update aligned with ClubRepository.updateEventNotice
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/events/ev_1`).update({
      meetingPoint: "人民广场北门",
      leaderPhone: "13900139000",
      noticeExtra: "请穿防滑徒步鞋",
      disclaimerText: "免责声明已更新",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / @DocumentId id field on create
  await assertFails(
    alice
      .doc(`users/${ALICE_UID}/events/ev_bad`)
      .set(validEventPayload(ALICE_UID, { id: "ev_bad" }))
  );

  // Reject future timestamp
  await assertFails(
    alice
      .doc(`users/${ALICE_UID}/events/ev_future`)
      .set(validEventPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Archive locks subsequent edits
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/events/ev_1`).update({
      status: "ARCHIVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    alice.doc(`users/${ALICE_UID}/events/ev_1`).update({
      meetingPoint: "试图篡改已归档活动",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Registrations require existing parent event and enforce state transitions", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Orphan registration without parent event fails
  await assertFails(
    alice
      .doc(`users/${ALICE_UID}/registrations/reg_orphan`)
      .set(validRegPayload(ALICE_UID, "missing_ev"))
  );

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/events/ev_1`).set(validEventPayload(ALICE_UID))
  );
  await assertSucceeds(
    alice
      .doc(`users/${ALICE_UID}/registrations/reg_1`)
      .set(validRegPayload(ALICE_UID, "ev_1"))
  );

  // PENDING -> PAID
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/registrations/reg_1`).update({
      status: "PAID",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // PAID -> toggle check-in
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/registrations/reg_1`).update({
      checkedIn: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // PAID -> REFUNDED
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/registrations/reg_1`).update({
      status: "REFUNDED",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // REFUNDED is terminal for updates
  await assertFails(
    alice.doc(`users/${ALICE_UID}/registrations/reg_1`).update({
      status: "PAID",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's PII orders or leads", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${ALICE_UID}/events/ev_1`).set(validEventPayload(ALICE_UID));
    await db
      .doc(`users/${ALICE_UID}/registrations/reg_1`)
      .set(validRegPayload(ALICE_UID, "ev_1"));
    await db.doc(`users/${ALICE_UID}/leads/lead_1`).set(validLeadPayload(ALICE_UID));
  });

  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bob.doc(`users/${ALICE_UID}/events/ev_1`).get());
  await assertFails(bob.doc(`users/${ALICE_UID}/registrations/reg_1`).get());
  await assertFails(bob.collection(`users/${ALICE_UID}/registrations`).get());
  await assertFails(bob.doc(`users/${ALICE_UID}/leads/lead_1`).get());
  await assertFails(
    bob.doc(`users/${ALICE_UID}/leads/lead_1`).update({ willingStatus: "DECLINED" })
  );
});

test("Owner can manage OrganizerLead validation logs", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/leads/lead_1`).set(validLeadPayload(ALICE_UID))
  );
  await assertSucceeds(alice.collection(`users/${ALICE_UID}/leads`).get());
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/leads/lead_1`).update({
      willingStatus: "INTERESTED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    alice.doc(`users/${ALICE_UID}/leads/lead_1`).update({
      willingStatus: "INVALID_STATUS",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});
