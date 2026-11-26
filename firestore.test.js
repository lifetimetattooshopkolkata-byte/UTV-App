const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_kasmir";
const ADMIN_EMAIL = "kasmir4970@gmail.com";
const ALICE_UID = "alice_creator";
const BOB_UID = "bob_viewer";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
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
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("videos").where("status", "in", ["PUBLISHED", "LIVE", "ENDED"]).get());
  await assertFails(unauth.collection("channels").get());
  await assertFails(unauth.collection("app_config").doc("public").get());
});

test("Email spoofing with unverified admin email is rejected", async () => {
  const spoofDb = spoofedAdminContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(
    spoofDb.collection("app_config").doc("public").set({
      adminEmail: ADMIN_EMAIL,
      adminMobile: "+8801700000000",
      defaultUploadQuota: 1,
      autoApproveVideos: true,
      latestVersionName: "1.0",
      latestVersionCode: 1,
      updatedAt: now,
    })
  );
  await assertFails(spoofDb.collection("users").get());
});

test("Channel creation enforces initial quota=1, unverified, unblocked; Admin can verify, block, and raise quota", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = adminContext().firestore();
  const now = new Date(Date.now() - 1000);

  // Self-verifying or self-assigning quota=10 must fail
  await assertFails(
    aliceDb.collection("channels").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      channelName: "Alice TV",
      handle: "@alicetv",
      category: "Tech",
      bannerStyle: 1,
      verified: true,
      blocked: false,
      uploadQuota: 10,
      uploadedCount: 0,
      subscriberCount: 0,
      totalViews: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid channel creation with uploadQuota = 1 succeeds
  await assertSucceeds(
    aliceDb.collection("channels").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      channelName: "Alice TV",
      handle: "@alicetv",
      category: "Tech",
      bannerStyle: 1,
      verified: false,
      blocked: false,
      uploadQuota: 1,
      uploadedCount: 0,
      subscriberCount: 0,
      totalViews: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner cannot self-verify via update
  await assertFails(
    aliceDb.collection("channels").doc(ALICE_UID).update({
      verified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can verify channel and increase uploadQuota to 5
  await assertSucceeds(
    adminDb.collection("channels").doc(ALICE_UID).update({
      verified: true,
      uploadQuota: 5,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Upload quota enforcement: 1st video succeeds, 2nd fails until Admin increases quota", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = adminContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("channels").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      channelName: "Alice Studio",
      handle: "@alicestudio",
      category: "Education",
      bannerStyle: 0,
      verified: false,
      blocked: false,
      uploadQuota: 1,
      uploadedCount: 0,
      subscriberCount: 0,
      totalViews: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 1st video succeeds
  await assertSucceeds(
    aliceDb.collection("videos").doc("vid_1").set({
      authorId: ALICE_UID,
      channelId: ALICE_UID,
      channelName: "Alice Studio",
      channelVerified: false,
      title: "First Video",
      category: "Education",
      videoUrl: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
      thumbnailPalette: 1,
      durationLabel: "05:20",
      status: "PUBLISHED",
      shortClip: false,
      liveStream: false,
      viewCount: 0,
      likeCount: 0,
      commentCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Increment channel uploadedCount to 1
  await assertSucceeds(
    aliceDb.collection("channels").doc(ALICE_UID).update({
      uploadedCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 2nd video fails because uploadedCount (1) == uploadQuota (1)
  await assertFails(
    aliceDb.collection("videos").doc("vid_2").set({
      authorId: ALICE_UID,
      channelId: ALICE_UID,
      channelName: "Alice Studio",
      channelVerified: false,
      title: "Second Video",
      category: "Education",
      videoUrl: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
      thumbnailPalette: 2,
      durationLabel: "04:10",
      status: "PUBLISHED",
      shortClip: false,
      liveStream: false,
      viewCount: 0,
      likeCount: 0,
      commentCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin grants quota = 3
  await assertSucceeds(
    adminDb.collection("channels").doc(ALICE_UID).update({
      uploadQuota: 3,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Now 2nd video succeeds!
  await assertSucceeds(
    aliceDb.collection("videos").doc("vid_2").set({
      authorId: ALICE_UID,
      channelId: ALICE_UID,
      channelName: "Alice Studio",
      channelVerified: false,
      title: "Second Video",
      category: "Education",
      videoUrl: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
      thumbnailPalette: 2,
      durationLabel: "04:10",
      status: "PUBLISHED",
      shortClip: false,
      liveStream: false,
      viewCount: 0,
      likeCount: 0,
      commentCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Video query alignment, Admin block control, and PII isolation", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("videos").doc("v_pub").set({
      authorId: ALICE_UID,
      channelId: ALICE_UID,
      channelName: "Alice TV",
      channelVerified: false,
      title: "Public Video",
      category: "Music",
      videoUrl: "https://example.com/1.mp4",
      thumbnailPalette: 0,
      durationLabel: "03:00",
      status: "PUBLISHED",
      shortClip: false,
      liveStream: false,
      viewCount: 0,
      likeCount: 0,
      commentCount: 0,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("videos").doc("v_blk").set({
      authorId: ALICE_UID,
      channelId: ALICE_UID,
      channelName: "Alice TV",
      channelVerified: false,
      title: "Blocked Video",
      category: "Music",
      videoUrl: "https://example.com/2.mp4",
      thumbnailPalette: 0,
      durationLabel: "03:00",
      status: "BLOCKED",
      shortClip: false,
      liveStream: false,
      viewCount: 0,
      likeCount: 0,
      commentCount: 0,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      createdAt: now,
      updatedAt: now,
    });
  });

  // Bob's filtered public query succeeds
  await assertSucceeds(
    bobDb.collection("videos").where("status", "in", ["PUBLISHED", "LIVE", "ENDED"]).get()
  );

  // Bob's unfiltered query on videos fails; Bob reading blocked video fails
  await assertFails(bobDb.collection("videos").get());
  await assertFails(bobDb.collection("videos").doc("v_blk").get());

  // Bob cannot read Alice's user doc (PII isolation)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Alice can query her own videos including blocked
  await assertSucceeds(aliceDb.collection("videos").where("authorId", "==", ALICE_UID).get());

  // Alice cannot unblock her own blocked video
  await assertFails(
    aliceDb.collection("videos").doc("v_blk").update({
      status: "PUBLISHED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can list all videos, list all users, and unblock/publish videos
  await assertSucceeds(adminDb.collection("videos").get());
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(
    adminDb.collection("videos").doc("v_blk").update({
      status: "PUBLISHED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
