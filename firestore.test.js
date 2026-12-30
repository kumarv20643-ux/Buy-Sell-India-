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
const CHARLIE_UID = "charlie_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validListingPayload(sellerId, overrides = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    sellerId,
    sellerName: "Aarav Mehta",
    sellerCity: "Mumbai",
    sellerEmailVerified: true,
    title: "iPhone 15 Pro 256GB",
    brand: "Apple",
    category: "MOBILES",
    condition: "LIKE_NEW",
    priceInr: 78500,
    city: "Mumbai",
    locality: "Bandra West",
    description: "Indian retail unit with GST bill and original box.",
    negotiable: true,
    featured: true,
    status: "ACTIVE",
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("listings").where("status", "==", "ACTIVE").get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("offers").where("buyerId", "==", ALICE_UID).get());
  await assertFails(db.collection("listings").doc("list_1").set(validListingPayload(ALICE_UID)));
});

test("UserProfile is strictly private to owner and blocks ghost fields/PII leaks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Sharma",
      email: "alice@example.com",
      phone: "9876543210",
      city: "Mumbai",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user read & write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ city: "Delhi NCR", updatedAt: new Date(Date.now() - 500) }));

  // Owner partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      city: "Pune",
      phone: "9988776655",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field & immutable createdAt overwrite
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Listings create/update/delete, status queries, and spoofing protection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email_verified: false }).firestore();

  // Valid create succeeds
  await assertSucceeds(
    aliceDb.collection("listings").doc("list_1").set(validListingPayload(ALICE_UID))
  );

  // Reject spoofing sellerId or email_verified badge
  await assertFails(
    bobDb.collection("listings").doc("list_2").set(validListingPayload(ALICE_UID))
  );
  await assertFails(
    bobDb.collection("listings").doc("list_3").set(validListingPayload(BOB_UID, { sellerEmailVerified: true }))
  );
  // Reject @DocumentId 'id' inside document body
  await assertFails(
    aliceDb.collection("listings").doc("list_4").set(validListingPayload(ALICE_UID, { id: "list_4" }))
  );
  // Reject future timestamp
  await assertFails(
    aliceDb.collection("listings").doc("list_5").set(validListingPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Active listing query succeeds for buyer Bob; unfiltered list fails
  await assertSucceeds(bobDb.collection("listings").where("status", "==", "ACTIVE").get());
  await assertFails(bobDb.collection("listings").get());

  // Bob cannot update or delete Alice's listing
  await assertFails(
    bobDb.collection("listings").doc("list_1").update({ priceInr: 10, updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(bobDb.collection("listings").doc("list_1").delete());

  // Owner Alice marks listing SOLD; seller query still reads it, Bob cannot get SOLD listing
  await assertSucceeds(
    aliceDb.collection("listings").doc("list_1").update({
      status: "SOLD",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(aliceDb.collection("listings").where("sellerId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("listings").doc("list_1").get());
});

test("Wishlist subcollection strictly scoped to owner and requires existing listing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email_verified: true }).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("listings").doc("list_w1").set(validListingPayload(ALICE_UID))
  );

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("wishlist").doc("list_w1").set({
      listingId: "list_w1",
      title: "iPhone 15 Pro 256GB",
      priceInr: 78500,
      city: "Mumbai",
      category: "MOBILES",
      condition: "LIKE_NEW",
      createdAt: ts,
    })
  );

  // Non-existent listing rejected
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).collection("wishlist").doc("missing_99").set({
      listingId: "missing_99",
      title: "Ghost",
      priceInr: 100,
      city: "Mumbai",
      category: "MOBILES",
      condition: "LIKE_NEW",
      createdAt: ts,
    })
  );

  // Cross-user wishlist list/read fails; owner list succeeds
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("wishlist").get());
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).collection("wishlist").get());
});

test("Offers enforce participant privacy, valid sellerId, and terminal state locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email_verified: true }).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID, { email_verified: true }).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("listings").doc("list_o1").set(validListingPayload(ALICE_UID))
  );

  // Valid offer from Bob to Alice
  await assertSucceeds(
    bobDb.collection("offers").doc("off_1").set({
      listingId: "list_o1",
      listingTitle: "iPhone 15 Pro 256GB",
      buyerId: BOB_UID,
      buyerName: "Bob Verma",
      sellerId: ALICE_UID,
      sellerName: "Aarav Mehta",
      offeredPriceInr: 74000,
      askingPriceInr: 78500,
      message: "Can pick up today in Bandra",
      offerType: "OFFER",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Self-offer rejected
  await assertFails(
    aliceDb.collection("offers").doc("off_self").set({
      listingId: "list_o1",
      listingTitle: "iPhone 15 Pro 256GB",
      buyerId: ALICE_UID,
      buyerName: "Aarav Mehta",
      sellerId: ALICE_UID,
      sellerName: "Aarav Mehta",
      offeredPriceInr: 78500,
      askingPriceInr: 78500,
      message: "Self offer",
      offerType: "BUY_REQUEST",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Charlie cannot read Bob's offer or list all offers
  await assertFails(charlieDb.collection("offers").doc("off_1").get());
  await assertFails(charlieDb.collection("offers").get());

  // Bob queries sent offers; Alice queries received offers
  await assertSucceeds(bobDb.collection("offers").where("buyerId", "==", BOB_UID).get());
  await assertSucceeds(aliceDb.collection("offers").where("sellerId", "==", ALICE_UID).get());

  // Buyer Bob cannot accept own offer
  await assertFails(
    bobDb.collection("offers").doc("off_1").update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Seller Alice accepts offer
  await assertSucceeds(
    aliceDb.collection("offers").doc("off_1").update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal state lock: seller cannot change ACCEPTED back to DECLINED
  await assertFails(
    aliceDb.collection("offers").doc("off_1").update({
      status: "DECLINED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});
