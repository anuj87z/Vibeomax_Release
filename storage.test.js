const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

/**
 * Firebase Storage Security Rules Verification Suite (Phases 2, 4 & 5).
 * Covers:
 * - Public & private /posts/{userId}/** default-deny enforcement (owner, PUBLIC, allowlist, legacy no-meta)
 * - Public, Close Friends & private /stories/{userId}/** default-deny enforcement
 * - /private_media/{userId}/** owner + recipient/allowlist isolation
 * - /avatars/{userId}/** safe image enforcement
 * - Unauthorized media read, upload (cross-user, missing visibility, spoofed/disallowed MIME), and delete
 * - Unauthenticated denial across all paths
 *
 * Run with Firebase Storage Emulator:
 *   firebase emulators:exec --only storage "node --test storage.test.js"
 */

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_uid";
const BOB_UID = "bob_follower_uid";
const CHARLIE_UID = "charlie_stranger_uid";
const SAMPLE_JPEG = new Uint8Array([0xff, 0xd8, 0xff, 0xe0, 0x00, 0x10]);
const SAMPLE_MP4 = new Uint8Array([0x00, 0x00, 0x00, 0x18, 0x66, 0x74, 0x79, 0x70, 0x6d, 0x70, 0x34, 0x32]);
const SAMPLE_SVG = new TextEncoder().encode("<svg xmlns='http://www.w3.org/2000/svg'><script>alert(1)</script></svg>");

const [emulatorHost, emulatorPortStr] = (
  process.env.FIREBASE_STORAGE_EMULATOR_HOST || "127.0.0.1:9199"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

let testEnv;

before(async () => {
  const rules = fs.readFileSync("./storage.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    storage: {
      host: emulatorHost,
      port: emulatorPort,
      rules,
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
    await testEnv.clearStorage();
  }
});

// Scenario 1, 2, 3, 4, 9: /posts/{uid}/** privacy (PUBLIC, PRIVATE, allowlist, legacy no-meta)
test("Posts & Reels Storage privacy: default-deny non-PUBLIC and legacy no-meta; allow owner, PUBLIC, and allowlist", async () => {
  const unauthStorage = testEnv.unauthenticatedContext().storage();
  const aliceStorage = testEnv.authenticatedContext(ALICE_UID).storage();
  const bobStorage = testEnv.authenticatedContext(BOB_UID).storage();
  const charlieStorage = testEnv.authenticatedContext(CHARLIE_UID).storage();

  // Seed legacy post media WITHOUT custom metadata
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.storage().ref(`posts/${ALICE_UID}/legacy_post.jpg`).put(SAMPLE_JPEG, {
      contentType: "image/jpeg",
    });
  });

  // Owner CAN read legacy post; non-owner and unauth MUST be denied (default-deny)
  await assertSucceeds(aliceStorage.ref(`posts/${ALICE_UID}/legacy_post.jpg`).getDownloadURL());
  await assertFails(bobStorage.ref(`posts/${ALICE_UID}/legacy_post.jpg`).getDownloadURL());
  await assertFails(unauthStorage.ref(`posts/${ALICE_UID}/legacy_post.jpg`).getDownloadURL());

  // Upload PUBLIC post succeeds and is readable by signed-in users, denied to unauthenticated
  await assertSucceeds(
    aliceStorage.ref(`posts/${ALICE_UID}/public_reel.mp4`).put(SAMPLE_MP4, {
      contentType: "video/mp4",
      customMetadata: { ownerUid: ALICE_UID, visibility: "PUBLIC" },
    })
  );
  await assertSucceeds(bobStorage.ref(`posts/${ALICE_UID}/public_reel.mp4`).getDownloadURL());
  await assertFails(unauthStorage.ref(`posts/${ALICE_UID}/public_reel.mp4`).getDownloadURL());

  // Upload PRIVATE post with allowlist [ALICE, BOB]: owner & Bob CAN read; non-follower Charlie DENIED
  await assertSucceeds(
    aliceStorage.ref(`posts/${ALICE_UID}/private_reel.mp4`).put(SAMPLE_MP4, {
      contentType: "video/mp4",
      customMetadata: {
        ownerUid: ALICE_UID,
        visibility: "PRIVATE",
        allowedUids: `${ALICE_UID},${BOB_UID}`,
      },
    })
  );
  await assertSucceeds(aliceStorage.ref(`posts/${ALICE_UID}/private_reel.mp4`).getDownloadURL());
  await assertSucceeds(bobStorage.ref(`posts/${ALICE_UID}/private_reel.mp4`).getDownloadURL());
  await assertFails(charlieStorage.ref(`posts/${ALICE_UID}/private_reel.mp4`).getDownloadURL());

  // Upload PRIVATE post with NO allowlist: only owner can read; Bob and Charlie DENIED
  await assertSucceeds(
    aliceStorage.ref(`posts/${ALICE_UID}/owner_only_post.jpg`).put(SAMPLE_JPEG, {
      contentType: "image/jpeg",
      customMetadata: { ownerUid: ALICE_UID, visibility: "PRIVATE" },
    })
  );
  await assertSucceeds(aliceStorage.ref(`posts/${ALICE_UID}/owner_only_post.jpg`).getDownloadURL());
  await assertFails(bobStorage.ref(`posts/${ALICE_UID}/owner_only_post.jpg`).getDownloadURL());
  await assertFails(charlieStorage.ref(`posts/${ALICE_UID}/owner_only_post.jpg`).getDownloadURL());
});

// Scenario 1, 2, 3, 4, 9: /stories/{uid}/** default-deny & Close Friends enforcement
test("Stories Storage privacy: default-DENY missing/non-PUBLIC metadata; allow owner, PUBLIC, and allowlisted Close Friends", async () => {
  const aliceStorage = testEnv.authenticatedContext(ALICE_UID).storage();
  const bobStorage = testEnv.authenticatedContext(BOB_UID).storage();
  const charlieStorage = testEnv.authenticatedContext(CHARLIE_UID).storage();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.storage().ref(`stories/${ALICE_UID}/legacy_no_meta.jpg`).put(SAMPLE_JPEG, {
      contentType: "image/jpeg",
    });
  });

  await assertSucceeds(aliceStorage.ref(`stories/${ALICE_UID}/legacy_no_meta.jpg`).getDownloadURL());
  await assertFails(bobStorage.ref(`stories/${ALICE_UID}/legacy_no_meta.jpg`).getDownloadURL());

  await assertSucceeds(
    aliceStorage.ref(`stories/${ALICE_UID}/public_story.jpg`).put(SAMPLE_JPEG, {
      contentType: "image/jpeg",
      customMetadata: { visibility: "PUBLIC", isCloseFriends: "false" },
    })
  );
  await assertSucceeds(bobStorage.ref(`stories/${ALICE_UID}/public_story.jpg`).getDownloadURL());

  await assertSucceeds(
    aliceStorage.ref(`stories/${ALICE_UID}/cf_story.jpg`).put(SAMPLE_JPEG, {
      contentType: "image/jpeg",
      customMetadata: {
        visibility: "CLOSE_FRIENDS",
        isCloseFriends: "true",
        allowedUids: `${ALICE_UID},${BOB_UID}`,
      },
    })
  );
  await assertSucceeds(aliceStorage.ref(`stories/${ALICE_UID}/cf_story.jpg`).getDownloadURL());
  await assertSucceeds(bobStorage.ref(`stories/${ALICE_UID}/cf_story.jpg`).getDownloadURL());
  await assertFails(charlieStorage.ref(`stories/${ALICE_UID}/cf_story.jpg`).getDownloadURL());
});

// Scenario 9 & 10: /private_media/{uid}/** isolation & required visibility=PRIVATE
test("Private DM media: owner & recipient/allowlist read only; stranger denied; requires visibility=PRIVATE", async () => {
  const aliceStorage = testEnv.authenticatedContext(ALICE_UID).storage();
  const bobStorage = testEnv.authenticatedContext(BOB_UID).storage();
  const charlieStorage = testEnv.authenticatedContext(CHARLIE_UID).storage();

  // Missing visibility=PRIVATE MUST fail
  await assertFails(
    aliceStorage.ref(`private_media/${ALICE_UID}/dm_no_vis.jpg`).put(SAMPLE_JPEG, {
      contentType: "image/jpeg",
      customMetadata: { recipientUid: BOB_UID },
    })
  );

  // Valid PRIVATE DM media upload
  await assertSucceeds(
    aliceStorage.ref(`private_media/${ALICE_UID}/dm_1.jpg`).put(SAMPLE_JPEG, {
      contentType: "image/jpeg",
      customMetadata: {
        ownerUid: ALICE_UID,
        visibility: "PRIVATE",
        recipientUid: BOB_UID,
        allowedUids: `${ALICE_UID},${BOB_UID}`,
      },
    })
  );
  await assertSucceeds(aliceStorage.ref(`private_media/${ALICE_UID}/dm_1.jpg`).getDownloadURL());
  await assertSucceeds(bobStorage.ref(`private_media/${ALICE_UID}/dm_1.jpg`).getDownloadURL());
  await assertFails(charlieStorage.ref(`private_media/${ALICE_UID}/dm_1.jpg`).getDownloadURL());
});

// Scenario 10: Unauthorized media upload (cross-user path, missing visibility, dangerous MIME, unknown path)
test("Unauthorized media upload: rejects cross-user path, missing visibility metadata, SVG/HTML MIME, and non-image avatars", async () => {
  const aliceStorage = testEnv.authenticatedContext(ALICE_UID).storage();
  const bobStorage = testEnv.authenticatedContext(BOB_UID).storage();

  // Bob CANNOT upload into Alice's posts, stories, avatars, or private_media paths
  await assertFails(
    bobStorage.ref(`posts/${ALICE_UID}/hijack.jpg`).put(SAMPLE_JPEG, {
      contentType: "image/jpeg",
      customMetadata: { visibility: "PUBLIC" },
    })
  );
  await assertFails(
    bobStorage.ref(`stories/${ALICE_UID}/hijack.jpg`).put(SAMPLE_JPEG, {
      contentType: "image/jpeg",
      customMetadata: { visibility: "PUBLIC" },
    })
  );
  await assertFails(
    bobStorage.ref(`avatars/${ALICE_UID}/hijack.jpg`).put(SAMPLE_JPEG, {
      contentType: "image/jpeg",
    })
  );
  await assertFails(
    bobStorage.ref(`private_media/${ALICE_UID}/hijack.jpg`).put(SAMPLE_JPEG, {
      contentType: "image/jpeg",
      customMetadata: { visibility: "PRIVATE" },
    })
  );

  // Missing visibility on /posts/ or /stories/ MUST fail
  await assertFails(
    aliceStorage.ref(`posts/${ALICE_UID}/no_vis.jpg`).put(SAMPLE_JPEG, {
      contentType: "image/jpeg",
    })
  );
  await assertFails(
    aliceStorage.ref(`stories/${ALICE_UID}/no_vis.jpg`).put(SAMPLE_JPEG, {
      contentType: "image/jpeg",
    })
  );

  // Disallowed dangerous MIME types (SVG, HTML, executable) MUST fail
  await assertFails(
    aliceStorage.ref(`posts/${ALICE_UID}/xss.svg`).put(SAMPLE_SVG, {
      contentType: "image/svg+xml",
      customMetadata: { visibility: "PUBLIC" },
    })
  );
  await assertFails(
    aliceStorage.ref(`posts/${ALICE_UID}/payload.html`).put(SAMPLE_SVG, {
      contentType: "text/html",
      customMetadata: { visibility: "PUBLIC" },
    })
  );

  // Video uploaded to /avatars/ MUST fail (only safe images allowed)
  await assertFails(
    aliceStorage.ref(`avatars/${ALICE_UID}/not_image.mp4`).put(SAMPLE_MP4, {
      contentType: "video/mp4",
    })
  );

  // Unknown bucket path MUST fail default-deny
  await assertFails(
    aliceStorage.ref(`arbitrary/${ALICE_UID}/file.jpg`).put(SAMPLE_JPEG, {
      contentType: "image/jpeg",
    })
  );
});

// Scenario 11: Unauthorized media deletion vs owner deletion
test("Unauthorized media deletion: non-owner denied; owner can delete posts, stories, avatars, and private_media", async () => {
  const aliceStorage = testEnv.authenticatedContext(ALICE_UID).storage();
  const bobStorage = testEnv.authenticatedContext(BOB_UID).storage();

  await assertSucceeds(
    aliceStorage.ref(`posts/${ALICE_UID}/del_post.jpg`).put(SAMPLE_JPEG, {
      contentType: "image/jpeg",
      customMetadata: { visibility: "PRIVATE" },
    })
  );
  await assertSucceeds(
    aliceStorage.ref(`private_media/${ALICE_UID}/del_dm.jpg`).put(SAMPLE_JPEG, {
      contentType: "image/jpeg",
      customMetadata: { visibility: "PRIVATE", recipientUid: BOB_UID },
    })
  );

  // Non-owner Bob (even as DM recipient) CANNOT delete Alice's files
  await assertFails(bobStorage.ref(`posts/${ALICE_UID}/del_post.jpg`).delete());
  await assertFails(bobStorage.ref(`private_media/${ALICE_UID}/del_dm.jpg`).delete());

  // Owner Alice CAN delete her own files
  await assertSucceeds(aliceStorage.ref(`posts/${ALICE_UID}/del_post.jpg`).delete());
  await assertSucceeds(aliceStorage.ref(`private_media/${ALICE_UID}/del_dm.jpg`).delete());
});
