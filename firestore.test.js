const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_folio_123";
const BOB_UID = "bob_folio_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProjectPayload(uid, overrides = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    userId: uid,
    title: "Autumn Architecture Issue",
    aspectRatio: "PORTRAIT_4_5",
    slideCount: 4,
    backgroundColorHex: "#FAF9F6",
    backgroundTexture: "PAPER_GRAIN",
    templateCategory: "EDITORIAL",
    layers: [
      {
        id: "layer_1",
        type: "TEXT",
        x: 0.1,
        y: 0.15,
        width: 0.8,
        height: 0.2,
        rotationDeg: 0.0,
        opacity: 1.0,
        zIndex: 1,
        text: "QUIET FORMS",
        fontKey: "PLAYFAIR",
        fontSizeSp: 28.0,
        letterSpacingSp: 1.2,
        colorHex: "#161514",
        alignment: "START",
      },
    ],
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated user cannot read or write any carousel projects", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_1")
      .set(validProjectPayload(ALICE_UID))
  );
});

test("Authenticated owner: valid create, list (empty & non-empty), partial update, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const projectsRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("projects");

  // Empty subcollection list succeeds
  await assertSucceeds(projectsRef.orderBy("updatedAt", "desc").get());

  // Valid create mirroring Kotlin CarouselProjectRepository.createProject()
  await assertSucceeds(
    projectsRef.doc("proj_01").set(validProjectPayload(ALICE_UID))
  );

  // Non-empty list succeeds
  await assertSucceeds(projectsRef.orderBy("updatedAt", "desc").get());

  // Partial update mirroring Kotlin CarouselProjectRepository.updateProject()
  await assertSucceeds(
    projectsRef.doc("proj_01").update({
      title: "Winter Architecture Issue",
      slideCount: 5,
      caption: "Quiet light across travertine stone. #minimalism #editorial",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Delete succeeds
  await assertSucceeds(projectsRef.doc("proj_01").delete());
});

test("Cross-user isolation: Alice cannot read, list, update, or delete Bob's projects", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("projects")
      .doc("bob_proj")
      .set(validProjectPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobProjectsRef = aliceDb
    .collection("users")
    .doc(BOB_UID)
    .collection("projects");

  await assertFails(bobProjectsRef.get());
  await assertFails(bobProjectsRef.doc("bob_proj").get());
  await assertFails(
    bobProjectsRef.doc("bob_proj").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobProjectsRef.doc("bob_proj").delete());
  await assertFails(
    bobProjectsRef.doc("spoofed").set(validProjectPayload(ALICE_UID))
  );
});

test("Hardened schema validation blocks shadow fields, @DocumentId leakage, invalid enums, future timestamps, and immutable mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const projectsRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("projects");

  // Reject @DocumentId 'id' field in payload
  await assertFails(
    projectsRef
      .doc("proj_with_id")
      .set(validProjectPayload(ALICE_UID, { id: "proj_with_id" }))
  );

  // Reject ghost/shadow field
  await assertFails(
    projectsRef
      .doc("proj_ghost")
      .set(validProjectPayload(ALICE_UID, { isVerified: true }))
  );

  // Reject invalid aspectRatio enum
  await assertFails(
    projectsRef
      .doc("proj_bad_ratio")
      .set(validProjectPayload(ALICE_UID, { aspectRatio: "WIDE_16_9" }))
  );

  // Reject out-of-bounds slideCount
  await assertFails(
    projectsRef
      .doc("proj_bad_slides")
      .set(validProjectPayload(ALICE_UID, { slideCount: 15 }))
  );

  // Reject tampered future timestamp
  await assertFails(
    projectsRef
      .doc("proj_future")
      .set(
        validProjectPayload(ALICE_UID, {
          createdAt: new Date(Date.now() + 60000),
        })
      )
  );

  // Create valid doc then verify immutable createdAt & userId cannot be altered
  await assertSucceeds(
    projectsRef.doc("proj_immut").set(validProjectPayload(ALICE_UID))
  );
  await assertFails(
    projectsRef.doc("proj_immut").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    projectsRef.doc("proj_immut").update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
