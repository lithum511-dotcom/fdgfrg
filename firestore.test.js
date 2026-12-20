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
const ADMIN_EMAIL = "lithum5020@gmail.com";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function baseUser(uid, email = `${uid}@example.com`) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Kasun Perera",
    email,
    emailVerified: true,
    language: "en",
    role: "USER",
    accountStatus: "ACTIVE",
    vipStatus: "NONE",
    vipExpiresAtMs: 0,
    notificationsEnabled: true,
    matchAlertsEnabled: true,
    vipAlertsEnabled: true,
    deletionRequested: false,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("matches").where("published", "==", true).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(baseUser(ALICE_UID)));
});

test("User profile isolation and privilege escalation protection", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set(baseUser(ALICE_UID)));
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      vipStatus: "ACTIVE",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      language: "si",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Payment anti-fraud: users can only submit PENDING LKR 50 payments, only admins approve", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const admin = testEnv
    .authenticatedContext("admin_uid", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 2000);

  const validPayment = {
    userId: ALICE_UID,
    userName: "Kasun Perera",
    userEmail: "alice@example.com",
    planId: "BLUE_PAY_VIP_30D",
    amountLkr: 50,
    currency: "LKR",
    method: "RECEIPT_UPLOAD",
    referenceCode: "BP-2026-1001",
    status: "PENDING",
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(alice.collection("payments").doc("pay_1").set(validPayment));
  await assertFails(
    alice.collection("payments").doc("pay_cheat").set({ ...validPayment, status: "SUCCESS" })
  );
  await assertFails(
    alice.collection("payments").doc("pay_amount").set({ ...validPayment, amountLkr: 10 })
  );
  await assertFails(
    alice.collection("payments").doc("pay_1").update({
      status: "SUCCESS",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    alice.collection("payments").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(alice.collection("payments").get());
  await assertSucceeds(
    admin.collection("payments").doc("pay_1").update({
      status: "SUCCESS",
      adminNote: "Receipt verified",
      reviewedBy: ADMIN_EMAIL,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Unverified email cannot spoof admin privileges", async () => {
  const spoof = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  await assertFails(spoof.collection("users").get());
});
