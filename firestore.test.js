const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "mechanic_alice_01";
const BOB_UID = "mechanic_bob_02";
const CHARLIE_UID = "mechanic_charlie_03";
const ADMIN_UID = "admin_faiz_01";
const ADMIN_EMAIL = "mfaiz8681@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function validPublicUser(uid, overrides = {}) {
  const ts = pastTime();
  return {
    userId: uid,
    fullName: "Rajesh Sharma",
    shopName: "Sharma Mobile Lab",
    state: "Delhi",
    district: "Central Delhi",
    city: "New Delhi",
    pincode: "110005",
    preferredLanguage: "hi",
    role: "REGULAR",
    accountStatus: "ACTIVE",
    approxLat: 28.65,
    approxLng: 77.19,
    geohash: "ttnfv",
    listedCount: 0,
    completedDealsCount: 0,
    buyerRatingSum: 0,
    buyerRatingCount: 0,
    sellerRatingSum: 0,
    sellerRatingCount: 0,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validPrivateAccount(uid, overrides = {}) {
  const ts = pastTime();
  return {
    userId: uid,
    mobileNumber: "9876543210",
    email: "rajesh@example.com",
    shareContactWithBuyers: false,
    blockedUids: [],
    notifyMatchingParts: true,
    notifyPartRequestReplies: true,
    notifyMessages: true,
    notifyModeration: true,
    notifyVerification: true,
    notifySecurity: true,
    deletionRequested: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validListing(sellerId, overrides = {}) {
  const ts = pastTime();
  return {
    sellerId,
    sellerName: "Rajesh Sharma",
    sellerShopName: "Sharma Mobile Lab",
    sellerVerified: false,
    title: "Samsung A52 Original AMOLED Display",
    brand: "Samsung",
    phoneModel: "Galaxy A52",
    categoryId: "mobile_displays",
    subcategory: "Original Display",
    partCondition: "PULL_OUT",
    qualityGrade: "ORIGINAL",
    workingStatus: "TESTED_BY_SELLER",
    testingDetails: "Tested touch and brightness on bench board",
    checklist: ["Flex connector intact without tear"],
    priceInr: 4200,
    negotiable: true,
    quantity: 2,
    deliveryMode: "BOTH",
    description: "Clean service pull-out display from Karol Bagh shop.",
    photoUrls: [],
    city: "New Delhi",
    district: "Central Delhi",
    state: "Delhi",
    pincode: "110005",
    approxLat: 28.65,
    approxLng: 77.19,
    geohash: "ttnfv",
    searchKeywords: ["samsung", "a52", "original", "display"],
    status: "ACTIVE",
    reportCount: 0,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("1. Unauthenticated users are blocked from reading or writing all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("listings").where("status", "==", "ACTIVE").get());
  await assertFails(unauthDb.collection("listings").doc("l_unauth").set(validListing(ALICE_UID)));
  await assertFails(unauthDb.collection("conversations").get());
  await assertFails(unauthDb.collection("adminLogs").get());
});

test("2. Registration, PII isolation, and anti-privilege-escalation checks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Regular mechanic registration succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validPublicUser(ALICE_UID)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("account").set(validPrivateAccount(ALICE_UID))
  );

  // Self-assigning VERIFIED or ADMIN role on create MUST fail
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(validPublicUser(BOB_UID, { role: "VERIFIED" }))
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(validPublicUser(BOB_UID, { role: "ADMIN" }))
  );

  // Self-escalating role on update MUST fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({ role: "VERIFIED", updatedAt: pastTime(1000) })
  );

  // Ghost / shadow field injection MUST fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({ isSuperAdmin: true, updatedAt: pastTime(1000) })
  );

  // PII isolation: Bob can view Alice's public profile, but CANNOT read or write Alice's private PII doc
  await assertSucceeds(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("account").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("account").update({
      mobileNumber: "0000000000",
      updatedAt: pastTime(1000),
    })
  );
});

test("3. Listing ownership, sellerVerified enforcement, terminal SOLD lock, and query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validPublicUser(ALICE_UID)));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(validPublicUser(BOB_UID)));

  // Valid Kotlin-mirrored listing succeeds (NO @DocumentId 'id' field)
  await assertSucceeds(aliceDb.collection("listings").doc("listing_1").set(validListing(ALICE_UID)));

  // Rejects extra 'id' field or forged sellerVerified=true by regular mechanic
  await assertFails(
    aliceDb.collection("listings").doc("listing_bad_id").set(validListing(ALICE_UID, { id: "listing_bad_id" }))
  );
  await assertFails(
    aliceDb.collection("listings").doc("listing_forged_ver").set(validListing(ALICE_UID, { sellerVerified: true }))
  );
  // Rejects future timestamp tampering
  await assertFails(
    aliceDb.collection("listings").doc("listing_future").set(
      validListing(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );

  // Client query alignment: filtered active query succeeds; unfiltered query fails
  await assertSucceeds(bobDb.collection("listings").where("status", "==", "ACTIVE").get());
  await assertSucceeds(aliceDb.collection("listings").where("sellerId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("listings").get());

  // Cross-user price edit or delete MUST fail
  await assertFails(
    bobDb.collection("listings").doc("listing_1").update({ priceInr: 100, updatedAt: pastTime(1000) })
  );
  await assertFails(bobDb.collection("listings").doc("listing_1").delete());

  // Owner can edit price and mark SOLD
  await assertSucceeds(
    aliceDb.collection("listings").doc("listing_1").update({ priceInr: 3900, updatedAt: pastTime(1000) })
  );
  await assertSucceeds(
    aliceDb.collection("listings").doc("listing_1").update({ status: "SOLD", updatedAt: pastTime(500) })
  );

  // Terminal state lock: once SOLD, owner cannot re-edit listing price
  await assertFails(
    aliceDb.collection("listings").doc("listing_1").update({ priceInr: 5000, updatedAt: pastTime(100) })
  );
});

test("4. Chat participant exclusivity, blocked chat guard, dual deal confirmation, and verified reviews", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastTime();

  const convId = "conv_alice_bob_1";
  const convPayload = {
    participantUids: [ALICE_UID, BOB_UID],
    buyerId: ALICE_UID,
    sellerId: BOB_UID,
    buyerName: "Alice",
    sellerName: "Bob",
    listingId: "listing_1",
    listingTitle: "Samsung A52 Display",
    listingPriceInr: 4200,
    lastMessageText: "Is this available?",
    lastSenderId: ALICE_UID,
    unreadByBuyer: 0,
    unreadBySeller: 1,
    buyerConfirmedDeal: false,
    sellerConfirmedDeal: false,
    dealConfirmed: false,
    blockedByUid: "",
    createdAt: ts,
    updatedAt: ts,
  };

  await assertSucceeds(aliceDb.collection("conversations").doc(convId).set(convPayload));

  // Third party Charlie CANNOT read conversation or messages
  await assertFails(charlieDb.collection("conversations").doc(convId).get());
  await assertFails(
    charlieDb.collection("conversations").doc(convId).collection("messages").where("participantUids", "array-contains", CHARLIE_UID).get()
  );

  // Participants can send & read messages
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).collection("messages").doc("msg_1").set({
      conversationId: convId,
      participantUids: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      senderName: "Alice",
      text: "Can I pick up from shop today?",
      readByReceiver: false,
      createdAt: pastTime(2000),
    })
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).collection("messages")
      .where("participantUids", "array-contains", BOB_UID)
      .get()
  );

  // Submitting review BEFORE mutual deal confirmation MUST fail
  await assertFails(
    aliceDb.collection("reviews").doc("rev_early").set({
      conversationId: convId,
      reviewerId: ALICE_UID,
      reviewerName: "Alice",
      revieweeId: BOB_UID,
      reviewRole: "BUYER_TO_SELLER",
      rating: 5,
      comment: "Great display",
      publicVisible: true,
      createdAt: pastTime(1000),
    })
  );

  // Mutual confirmation unlocks review
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).update({
      buyerConfirmedDeal: true,
      dealConfirmed: false,
      updatedAt: pastTime(1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).update({
      sellerConfirmedDeal: true,
      dealConfirmed: true,
      updatedAt: pastTime(500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("reviews").doc("rev_confirmed").set({
      conversationId: convId,
      reviewerId: ALICE_UID,
      reviewerName: "Alice",
      revieweeId: BOB_UID,
      reviewRole: "BUYER_TO_SELLER",
      rating: 5,
      comment: "Genuine pull-out display, tested on spot.",
      publicVisible: true,
      createdAt: pastTime(200),
    })
  );

  // Blocking prevents sending new messages
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).update({
      blockedByUid: BOB_UID,
      updatedAt: pastTime(100),
    })
  );
  await assertFails(
    aliceDb.collection("conversations").doc(convId).collection("messages").doc("msg_blocked").set({
      conversationId: convId,
      participantUids: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      senderName: "Alice",
      text: "Hello after block",
      readByReceiver: false,
      createdAt: pastTime(50),
    })
  );
});

test("5. Admin RBAC, email-spoofing defense, verification approval, and immutable audit logs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validPublicUser(ALICE_UID)));

  // Alice submits verification request
  const ts = pastTime();
  await assertSucceeds(
    aliceDb.collection("verificationRequests").doc("ver_1").set({
      userId: ALICE_UID,
      fullName: "Rajesh Sharma",
      shopName: "Sharma Mobile Lab",
      city: "New Delhi",
      district: "Central Delhi",
      state: "Delhi",
      businessRegNumber: "07AAECS1234F1Z5",
      shopProofNote: "Karol Bagh Gaffar Market shop #42",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Spoofed unverified admin email & regular users MUST be denied admin writes & audit logs
  await assertFails(
    spoofedAdminDb.collection("users").doc(ALICE_UID).update({ role: "VERIFIED", updatedAt: pastTime(1000) })
  );
  await assertFails(aliceDb.collection("adminLogs").get());
  await assertFails(
    aliceDb.collection("categories").doc("micro_ics").set({
      code: "micro_ics",
      name: "Micro ICs",
      iconKey: "parts",
      subcategories: ["PMIC"],
      sortOrder: 10,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Real verified Admin succeeds on verifying mechanic, adding category, and creating audit log
  await assertSucceeds(
    realAdminDb.collection("users").doc(ALICE_UID).update({ role: "VERIFIED", updatedAt: pastTime(1000) })
  );
  await assertSucceeds(
    realAdminDb.collection("categories").doc("micro_ics").set({
      code: "micro_ics",
      name: "Micro ICs",
      iconKey: "parts",
      subcategories: ["PMIC", "Charging IC"],
      sortOrder: 10,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    realAdminDb.collection("adminLogs").doc("log_1").set({
      adminId: ADMIN_UID,
      action: "APPROVE_VERIFICATION",
      targetType: "USER",
      targetId: ALICE_UID,
      summary: "Verified Sharma Mobile Lab",
      createdAt: pastTime(500),
    })
  );

  // Immutable audit logs: even Admin CANNOT update or delete an audit log!
  await assertFails(
    realAdminDb.collection("adminLogs").doc("log_1").update({ summary: "Tampered" })
  );
  await assertFails(realAdminDb.collection("adminLogs").doc("log_1").delete());
});
