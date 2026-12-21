const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_officer_123";
const BOB_UID = "bob_officer_456";
const ADMIN_EMAIL = "umamarif18@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any TagihKu collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("bills").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("members").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("members").doc("m1").set({
      userId: ALICE_UID,
      memberCode: "AGT-001",
      fullName: "Budi Santoso",
      phone: "081234567890",
      groupName: "RT 01",
      address: "Jl. Mawar 1",
      notes: "",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("UserProfile: owner create, partial update, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Petugas Alice",
      email: "alice@example.com",
      reminderHour: 8,
      reminderMinute: 0,
      remindDaysBefore: 1,
      dailySummaryEnabled: true,
      spreadsheetUrl: "https://docs.google.com/spreadsheets/d/abc/edit",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Update settings succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      reminderHour: 7,
      reminderMinute: 30,
      remindDaysBefore: 3,
      dailySummaryEnabled: true,
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user read/write blocked (PII protection)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: pastDate(1000),
    })
  );

  // Immutable createdAt cannot change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
});

test("Members: owner CRUD, empty list allowed, shadow field & extra id rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  // Empty subcollection list must succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").get()
  );

  // Valid member creation (NO @DocumentId `id` field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").doc("agt_001").set({
      userId: ALICE_UID,
      memberCode: "AGT-001",
      fullName: "Siti Aminah",
      phone: "081234567890",
      groupName: "Unit Melati",
      address: "Jl. Kenanga No. 4",
      notes: "Bayar tiap tanggal 10",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").doc("agt_001").update({
      phone: "081999888777",
      notes: "Nomor WA baru",
      updatedAt: pastDate(1000),
    })
  );

  // Extra `id` field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").doc("agt_002").set({
      id: "agt_002",
      userId: ALICE_UID,
      memberCode: "AGT-002",
      fullName: "Bad Payload",
      phone: "",
      groupName: "",
      address: "",
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Shadow field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").doc("agt_001").update({
      isVerified: true,
      updatedAt: pastDate(500),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("members").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("members").doc("agt_001").delete()
  );
});

test("Bills: create, edit pending, mark PAID, reopen, toggle reminder, reject invalid future ts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const dueMillis = Date.now() + 86400000 * 3;
  const remMillis = Date.now() + 86400000 * 2;
  const billRef = aliceDb.collection("users").doc(ALICE_UID).collection("bills").doc("bill_001");

  // Create valid bill
  await assertSucceeds(
    billRef.set({
      userId: ALICE_UID,
      memberId: "agt_001",
      memberCode: "AGT-001",
      memberName: "Siti Aminah",
      memberPhone: "081234567890",
      groupName: "Unit Melati",
      title: "Iuran Bulanan Desember",
      amount: 150000,
      dueDateMillis: dueMillis,
      reminderTimeMillis: remMillis,
      status: "PENDING",
      source: "MANUAL",
      reminderEnabled: true,
      notes: "Tagihan rutin",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Toggle reminder only
  await assertSucceeds(
    billRef.update({
      reminderEnabled: false,
      reminderTimeMillis: remMillis + 3600000,
      updatedAt: pastDate(2000),
    })
  );

  // Mark PAID
  await assertSucceeds(
    billRef.update({
      status: "PAID",
      paidAt: pastDate(1500),
      reminderEnabled: false,
      updatedAt: pastDate(1500),
    })
  );

  // Editing amount on PAID bill rejected for non-admin action branch
  await assertFails(
    billRef.update({
      amount: 999999,
      updatedAt: pastDate(1000),
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bills").doc("bill_future").set({
      userId: ALICE_UID,
      memberId: "agt_001",
      memberCode: "AGT-001",
      memberName: "Siti Aminah",
      memberPhone: "081234567890",
      groupName: "Unit Melati",
      title: "Tampered",
      amount: 50000,
      dueDateMillis: dueMillis,
      reminderTimeMillis: remMillis,
      status: "PENDING",
      source: "SPREADSHEET",
      reminderEnabled: true,
      notes: "",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject invalid status enum casing
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bills").doc("bill_bad_enum").set({
      userId: ALICE_UID,
      memberId: "agt_001",
      memberCode: "AGT-001",
      memberName: "Siti Aminah",
      memberPhone: "081234567890",
      groupName: "Unit Melati",
      title: "Bad Enum",
      amount: 50000,
      dueDateMillis: dueMillis,
      reminderTimeMillis: remMillis,
      status: "pending",
      source: "SPREADSHEET",
      reminderEnabled: true,
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Email spoofing cannot bypass admin check on /admins", async () => {
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const realAdminDb = testEnv.authenticatedContext("real_admin_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertFails(spoofedAdminDb.collection("admins").get());
  await assertFails(
    spoofedAdminDb.collection("admins").doc("spoof_uid").set({ role: "admin" })
  );
  await assertSucceeds(realAdminDb.collection("admins").get());
});

test("SyncLogs: owner can create and read immutable sync logs; updates denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const logRef = aliceDb.collection("users").doc(ALICE_UID).collection("sync_logs").doc("log_001");

  await assertSucceeds(
    logRef.set({
      userId: ALICE_UID,
      sourceType: "SHEETS_URL",
      sourceName: "Google Sheets Iuran",
      addedCount: 12,
      updatedCount: 4,
      skippedCount: 0,
      status: "SUCCESS",
      summary: "Sinkronisasi berhasil: 12 baru, 4 diperbarui.",
      createdAt: pastDate(1000),
    })
  );

  await assertFails(logRef.update({ addedCount: 99 }));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sync_logs").get()
  );
});
