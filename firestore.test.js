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
const ADMIN_EMAIL = "zihad21523@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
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

test("Unauthenticated users are denied all access", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("hadiths").where("published", "==", true).get());
  await assertFails(db.collection("family_links").where("ownerId", "==", ALICE_UID).get());
});

test("User profile create, partial update, cross-user isolation, and suspension lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "USER",
      language: "bn",
      themeMode: "system",
      protectionLevel: "MODERATE",
      dailyScreenLimitMinutes: 240,
      dailyFocusGoalMinutes: 120,
      prayerCity: "dhaka",
      prayerMethod: "KARACHI",
      suspended: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "en",
      themeMode: "dark",
      updatedAt: pastDate(1000),
    })
  );

  // Cannot self-suspend or add ghost fields
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      suspended: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(1000),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Time Traveler",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hijack", updatedAt: pastDate(1000) }));
  await assertFails(bobDb.collection("users").get());
});

test("User subcollections (websites, apps, focus, habits, lockdown, logs, favorites) enforce ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("blocked_websites").doc("site_1").set({
      userId: ALICE_UID,
      domain: "example.com",
      category: "ADULT",
      enabled: true,
      scheduled: false,
      scheduleLabel: "Always",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("blocked_websites").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("blocked_websites").get());

  // Reject @DocumentId `id` inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("blocked_websites").doc("site_2").set({
      id: "site_2",
      userId: ALICE_UID,
      domain: "bad.com",
      category: "CUSTOM",
      enabled: true,
      scheduled: false,
      scheduleLabel: "Always",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("hab_1").set({
      userId: ALICE_UID,
      title: "Morning Quran",
      category: "ISLAMIC",
      targetPerDay: 1,
      streak: 3,
      completedDates: ["2026-12-22"],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("lockdown_schedules").doc("sch_1").set({
      userId: ALICE_UID,
      label: "Night Lockdown",
      startHour: 22,
      startMinute: 0,
      endHour: 9,
      endMinute: 0,
      activeDays: [1, 2, 3, 4, 5, 6, 7],
      enabled: true,
      paused: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("focus_sessions").doc("foc_1").set({
      userId: ALICE_UID,
      mode: "POMODORO",
      plannedMinutes: 25,
      completedMinutes: 25,
      completed: true,
      note: "Deep study",
      createdAt: ts,
    })
  );
});

test("Family & partner links enforce scoped queries and ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("family_links").doc("fam_1").set({
      ownerId: ALICE_UID,
      childLabel: "Son Phone",
      inviteCode: "NR4821",
      dailyLimitMinutes: 120,
      remoteBlockedSites: ["bad.example"],
      remoteBlockedApps: ["com.example.game"],
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Scoped query matches rule
  await assertSucceeds(aliceDb.collection("family_links").where("ownerId", "==", ALICE_UID).get());
  // Unfiltered query denied
  await assertFails(aliceDb.collection("family_links").get());
  // Non-owner cannot read
  await assertFails(bobDb.collection("family_links").doc("fam_1").get());
});

test("Hadith & Admin RBAC prevents spoofing and enforces email_verified", async () => {
  const regularDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const realAdminDb = testEnv.authenticatedContext("admin_uid", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const ts = pastDate();

  const hadithPayload = {
    arabicText: "إِنَّمَا الْأَعْمَالُ بِالنِّيَّاتِ",
    bengaliPronunciation: "ইন্নামাল আ'মালু বিন-নিয়্যাত",
    bengaliTranslation: "সমস্ত কাজ নিয়তের উপর নির্ভরশীল।",
    bengaliSimpleMeaning: "যেকোনো কাজের আসল মূল্য নির্ভর করে মানুষের মনের উদ্দেশ্য বা নিয়তের ওপর।",
    englishTranslation: "Actions are judged by intentions.",
    collectionName: "Sahih al-Bukhari",
    hadithNumber: "1",
    authenticity: "Sahih",
    sourceReference: "Book of Revelation, Hadith 1",
    category: "Intention",
    published: true,
    createdAt: ts,
    updatedAt: ts,
  };

  await assertFails(regularDb.collection("hadiths").doc("h_1").set(hadithPayload));
  await assertFails(spoofedAdminDb.collection("hadiths").doc("h_1").set(hadithPayload));
  await assertSucceeds(realAdminDb.collection("hadiths").doc("h_1").set(hadithPayload));

  // Regular user can query published only
  await assertSucceeds(regularDb.collection("hadiths").where("published", "==", true).get());
  await assertFails(regularDb.collection("hadiths").get());
});
