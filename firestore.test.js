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

function validAnalysisPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    inputText: "قِفَا نَبْكِ مِنْ ذِكْرَى حَبِيبٍ وَمَنْزِلِ * بِسِقْطِ اللِّوَى بَيْنَ الدَّخُولِ فَحَوْمَلِ",
    harakatText: "قِفَا نَبْكِ مِنْ ذِكْرَى حَبِيبٍ وَمَنْزِلِ * بِسِقْطِ اللِّوَى بَيْنَ الدَّخُولِ فَحَوْمَلِ",
    aiHarakatUsed: false,
    mode: "bayt",
    bahrArabic: "الطويل",
    bahrTranslit: "Thawīl",
    variantLabel: "تام",
    arudLabel: "مقبوضة",
    darbLabel: "مقبوض",
    ramzSummary: "ا ا ه ا ه  ا ا ه ا ه ا ه  ا ا ه ا ه  ا ا ه ا ا ه",
    kitabahSummary: "قِفَاْ نَبْكِ مِنْ ذِكْرَىْ حَبِيْبِنْ وَمَنْزِلِيْ",
    tafilahSummary: "فَعُوْلُنْ - مَفَاْعِيْلُنْ - فَعُوْلُنْ - مَفَاْعِلُنْ",
    qafiyahSummary: "ل (مطلقة)",
    matched: true,
    baytCount: 1,
    clientCreatedAtMillis: Date.now() - 2000,
    favorite: false,
    createdAt: now,
    updatedAt: now,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: cannot read or write analyses", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("analyses").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("analyses").doc("a_1").set(
      validAnalysisPayload(ALICE_UID)
    )
  );
});

test("Authenticated owner: valid create, list, partial update, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("analyses");

  await assertSucceeds(col.doc("analysis_1").set(validAnalysisPayload(ALICE_UID)));
  await assertSucceeds(col.orderBy("clientCreatedAtMillis", "desc").get());
  await assertSucceeds(
    col.doc("analysis_1").update({
      favorite: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(col.doc("analysis_1").delete());
});

test("Rejects ghost fields, @DocumentId 'id' field, future timestamps, and immutable field mutation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("analyses");

  await assertFails(col.doc("bad_id").set(validAnalysisPayload(ALICE_UID, { id: "bad_id" })));
  await assertFails(col.doc("bad_ghost").set(validAnalysisPayload(ALICE_UID, { isAdmin: true })));
  await assertFails(
    col.doc("bad_future").set(validAnalysisPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  await assertSucceeds(col.doc("analysis_2").set(validAnalysisPayload(ALICE_UID)));
  await assertFails(
    col.doc("analysis_2").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's analyses", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore()
      .collection("users").doc(ALICE_UID).collection("analyses").doc("alice_1")
      .set(validAnalysisPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceColAsBob = bobDb.collection("users").doc(ALICE_UID).collection("analyses");

  await assertFails(aliceColAsBob.get());
  await assertFails(aliceColAsBob.doc("alice_1").get());
  await assertFails(aliceColAsBob.doc("bob_inject").set(validAnalysisPayload(BOB_UID)));
  await assertFails(aliceColAsBob.doc("alice_1").update({ favorite: true, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(aliceColAsBob.doc("alice_1").delete());
});
