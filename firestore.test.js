const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const CAROL_UID = "carol_uid_003";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, name, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    userId: uid,
    fullName: name,
    gender: "Female",
    lookingFor: "Male",
    age: 27,
    heightCm: 165,
    maritalStatus: "Never Married",
    religion: "Hindu",
    motherTongue: "Hindi",
    community: "",
    education: "M.Tech",
    occupation: "Software Engineer",
    annualIncome: "15-25 LPA",
    city: "Bengaluru",
    state: "Karnataka",
    country: "India",
    diet: "Vegetarian",
    about: "Love books, travel, and home-cooked meals.",
    familyDetails: "Close-knit warm family.",
    hobbies: ["Travel", "Reading"],
    photoDataUri: "",
    prefMinAge: 26,
    prefMaxAge: 33,
    prefReligion: "Any",
    prefCity: "",
    active: true,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write profiles, interests, or chats", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("profiles").where("active", "==", true).get());
  await assertFails(unauth.collection("profiles").doc(ALICE_UID).set(validProfile(ALICE_UID, "Alice")));
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("interests").where("participantUids", "array-contains", ALICE_UID).get());
  await assertFails(unauth.collection("chats").where("participantUids", "array-contains", ALICE_UID).get());
});

test("Private users collection enforces strict owner isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      shortlistedUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(alice.collection("users").get());
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      shortlistedUids: [BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Profiles enforce schema, age bounds, ownership, and filtered list queries", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(alice.collection("profiles").doc(ALICE_UID).set(validProfile(ALICE_UID, "Alice Rao")));
  await assertSucceeds(bob.collection("profiles").doc(BOB_UID).set(validProfile(BOB_UID, "Bob Nair", { gender: "Male", lookingFor: "Female" })));

  // Active filter matches Kotlin query
  await assertSucceeds(alice.collection("profiles").where("active", "==", true).get());
  // Unfiltered list fails
  await assertFails(alice.collection("profiles").get());

  // Cross-user update denied
  await assertFails(alice.collection("profiles").doc(BOB_UID).update({ fullName: "Hijacked" }));
  // Underage denied
  await assertFails(alice.collection("profiles").doc(CAROL_UID).set(validProfile(CAROL_UID, "Young", { age: 17 })));
  // Extra @DocumentId 'id' key rejected
  await assertFails(
    testEnv.authenticatedContext(CAROL_UID).firestore().collection("profiles").doc(CAROL_UID)
      .set({ ...validProfile(CAROL_UID, "Carol"), id: CAROL_UID })
  );
});

test("Interest send, atomic accept + chat creation, and isolated messaging", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const carol = testEnv.authenticatedContext(CAROL_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(alice.collection("profiles").doc(ALICE_UID).set(validProfile(ALICE_UID, "Alice Rao")));
  await assertSucceeds(bob.collection("profiles").doc(BOB_UID).set(validProfile(BOB_UID, "Bob Nair", { gender: "Male", lookingFor: "Female" })));

  const interestId = `${ALICE_UID}_${BOB_UID}`;
  const chatId = `${ALICE_UID}_${BOB_UID}`;

  await assertSucceeds(
    alice.collection("interests").doc(interestId).set({
      fromUid: ALICE_UID,
      toUid: BOB_UID,
      participantUids: [ALICE_UID, BOB_UID],
      fromName: "Alice Rao",
      toName: "Bob Nair",
      fromMeta: "27 • Bengaluru • Software Engineer",
      toMeta: "27 • Bengaluru • Software Engineer",
      status: "PENDING",
      note: "Namaste!",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Carol cannot see or modify Alice-Bob interest
  await assertFails(carol.collection("interests").doc(interestId).get());
  await assertSucceeds(bob.collection("interests").where("participantUids", "array-contains", BOB_UID).get());
  await assertFails(bob.collection("interests").get());

  // Sender cannot self-accept
  await assertFails(
    alice.collection("interests").doc(interestId).update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot create chat before interest is ACCEPTED
  await assertFails(
    bob.collection("chats").doc(chatId).set({
      userA: ALICE_UID,
      userB: BOB_UID,
      participantUids: [ALICE_UID, BOB_UID],
      nameA: "Alice Rao",
      nameB: "Bob Nair",
      metaA: "27 • Bengaluru",
      metaB: "27 • Bengaluru",
      lastMessage: "",
      lastSenderUid: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Atomic batch accept + chat creation succeeds
  const batch = bob.batch();
  batch.update(bob.collection("interests").doc(interestId), {
    status: "ACCEPTED",
    updatedAt: new Date(Date.now() - 1000),
  });
  batch.set(bob.collection("chats").doc(chatId), {
    userA: ALICE_UID,
    userB: BOB_UID,
    participantUids: [ALICE_UID, BOB_UID],
    nameA: "Alice Rao",
    nameB: "Bob Nair",
    metaA: "27 • Bengaluru",
    metaB: "27 • Bengaluru",
    lastMessage: "You matched! Say hello.",
    lastSenderUid: BOB_UID,
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(batch.commit());

  // Alice sends a message
  await assertSucceeds(
    alice.collection("chats").doc(chatId).collection("messages").doc("msg_1").set({
      senderUid: ALICE_UID,
      participantUids: [ALICE_UID, BOB_UID],
      text: "Hi Bob, lovely to connect!",
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Bob reads messages via filtered query; Carol is blocked
  await assertSucceeds(
    bob.collection("chats").doc(chatId).collection("messages")
      .where("participantUids", "array-contains", BOB_UID)
      .get()
  );
  await assertFails(
    carol.collection("chats").doc(chatId).collection("messages")
      .where("participantUids", "array-contains", CAROL_UID)
      .get()
  );
  await assertFails(carol.collection("chats").doc(chatId).get());
});
