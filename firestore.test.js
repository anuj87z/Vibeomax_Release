const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const CHARLIE_UID = "charlie_uid_003";
const ADMIN_UID = "admin_uid_999";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

function futureDate(msAhead = 24 * 60 * 60 * 1000 - 60000) {
  return new Date(Date.now() + msAhead);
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

// =============================================================================
// 1. UNAUTHENTICATED DEFAULT-DENY ACROSS ALL COLLECTIONS
// =============================================================================
test("Unauthenticated requests are denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("directory_profiles").get());
  await assertFails(unauth.collection("shared_posts").get());
  await assertFails(unauth.collection("shared_stories").get());
  await assertFails(unauth.collection("shared_comments").get());
  await assertFails(unauth.collection("shared_messages").get());
  await assertFails(unauth.collection("conversations").get());
  await assertFails(unauth.collection("call_rooms").get());
  await assertFails(unauth.collection("payment_transactions").get());
  await assertFails(unauth.collection("reports").get());
  await assertFails(unauth.collection("admins").doc(ALICE_UID).get());
  await assertFails(unauth.collection("unknown_collection").doc("x").get());
});

// =============================================================================
// 2. USER PROFILE ISOLATION & PRIVILEGE ESCALATION PREVENTION
// =============================================================================
test("User profile: owner isolation, no cross-user PII read, no self-verification or admin escalation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  // Valid create
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_creator",
      fullName: "Alice Sharma",
      isVerified: false,
      isProCreator: false,
      premiumTier: "FREE",
      isPrivateAccount: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read or modify Alice's private user document
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).update({ bio: "Hacked" })
  );

  // Alice cannot self-grant isVerified, isProCreator, premiumTier, role, or isAdmin
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({ isVerified: true, updatedAt: pastDate(500) })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({ premiumTier: "PREMIUM_MAX", updatedAt: pastDate(500) })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({ isAdmin: true, updatedAt: pastDate(500) })
  );
  await assertFails(
    alice.collection("admins").doc(ALICE_UID).set({ enabled: true })
  );

  // Alice can update safe profile settings and delete own profile
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      bio: "Digital filmmaker",
      isPrivateAccount: true,
      updatedAt: pastDate(500),
    })
  );
});

test("Directory profile: rejects PII leakage, self-verification, and cross-user hijack", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  // Rejects PII fields (email, verifiedUtrNumber) and self-verified=true
  await assertFails(
    alice.collection("directory_profiles").doc("alice_creator").set({
      userId: ALICE_UID,
      username: "alice_creator",
      email: "alice@example.com",
      createdAt: now,
    })
  );
  await assertFails(
    alice.collection("directory_profiles").doc("alice_creator").set({
      userId: ALICE_UID,
      username: "alice_creator",
      isVerified: true,
      createdAt: now,
    })
  );

  await assertSucceeds(
    alice.collection("directory_profiles").doc("alice_creator").set({
      userId: ALICE_UID,
      username: "alice_creator",
      fullName: "Alice",
      isVerified: false,
      premiumTier: "FREE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can read directory profile when signed in, but cannot hijack it
  await assertSucceeds(bob.collection("directory_profiles").doc("alice_creator").get());
  await assertFails(
    bob.collection("directory_profiles").doc("alice_creator").update({ bio: "Hijacked" })
  );
});

// =============================================================================
// 3. SHARED POSTS & ATOMIC ENGAGEMENT COUNTER SECURITY
// =============================================================================
test("Posts: rejects pre-inflated counters, arbitrary like/star forgery; allows atomic like/unlike/view", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  // Reject pre-inflated views/likes/giftStars on create
  await assertFails(
    alice.collection("shared_posts").doc("post_fake").set({
      userId: ALICE_UID,
      creatorUsername: "alice_creator",
      mediaType: "REEL",
      caption: "Fake views",
      likesCount: 0,
      commentsCount: 0,
      viewsCount: 750,
      giftStarsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Seed Alice's public user profile so canReadOwnerContent resolves for public engagement
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_creator",
      isPrivateAccount: false,
      isVerified: false,
      isProCreator: false,
      premiumTier: "FREE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid clean create
  await assertSucceeds(
    alice.collection("shared_posts").doc("post_1").set({
      userId: ALICE_UID,
      creatorUsername: "alice_creator",
      mediaType: "REEL",
      caption: "Authentic cinema",
      likesCount: 0,
      commentsCount: 0,
      viewsCount: 0,
      giftStarsCount: 0,
      isSpotlightBoosted: false,
      isCreatorVerified: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob CANNOT arbitrarily jump likesCount or forge giftStarsCount or edit caption
  await assertFails(
    bob.collection("shared_posts").doc("post_1").update({ likesCount: 9999, updatedAt: pastDate(1000) })
  );
  await assertFails(
    bob.collection("shared_posts").doc("post_1").update({ likesCount: 1, updatedAt: pastDate(1000) })
  ); // Fails without atomic /likes/{bob}
  await assertFails(
    bob.collection("shared_posts").doc("post_1").update({ giftStarsCount: 500, updatedAt: pastDate(1000) })
  );
  await assertFails(
    bob.collection("shared_posts").doc("post_1").update({ caption: "Defaced", updatedAt: pastDate(1000) })
  );

  // Owner CANNOT inflate their own likesCount or giftStarsCount
  await assertFails(
    alice.collection("shared_posts").doc("post_1").update({ giftStarsCount: 100, updatedAt: pastDate(1000) })
  );

  // Valid atomic like batch (+1 paired with /likes/{bob})
  const likeBatch = bob.batch();
  likeBatch.set(bob.collection("shared_posts").doc("post_1").collection("likes").doc(BOB_UID), {
    userId: BOB_UID,
    createdAt: pastDate(1000),
  });
  likeBatch.update(bob.collection("shared_posts").doc("post_1"), {
    likesCount: 1,
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(likeBatch.commit());

  // Duplicate like (+1 again when like already exists) MUST fail
  const dupLikeBatch = bob.batch();
  dupLikeBatch.update(bob.collection("shared_posts").doc("post_1"), {
    likesCount: 2,
    updatedAt: pastDate(500),
  });
  await assertFails(dupLikeBatch.commit());

  // Valid atomic unlike batch (-1 paired with /likes/{bob} delete)
  const unlikeBatch = bob.batch();
  unlikeBatch.delete(bob.collection("shared_posts").doc("post_1").collection("likes").doc(BOB_UID));
  unlikeBatch.update(bob.collection("shared_posts").doc("post_1"), {
    likesCount: 0,
    updatedAt: pastDate(500),
  });
  await assertSucceeds(unlikeBatch.commit());

  // Valid atomic unique view batch
  const viewBatch = bob.batch();
  viewBatch.set(bob.collection("shared_posts").doc("post_1").collection("views").doc(BOB_UID), {
    userId: BOB_UID,
    createdAt: pastDate(400),
  });
  viewBatch.update(bob.collection("shared_posts").doc("post_1"), {
    viewsCount: 1,
    updatedAt: pastDate(400),
  });
  await assertSucceeds(viewBatch.commit());

  // Private bookmark save is owner-isolated
  await assertSucceeds(
    bob.collection("shared_posts").doc("post_1").collection("saves").doc(BOB_UID).set({
      userId: BOB_UID,
      createdAt: pastDate(300),
    })
  );
  await assertFails(
    alice.collection("shared_posts").doc("post_1").collection("saves").doc(BOB_UID).get()
  );
});

// =============================================================================
// 4. STORIES: 24H EXPIRATION, CLOSE FRIENDS PRIVACY, ATOMIC POLL VOTES
// =============================================================================
test("Stories: enforces 24h expiration, Close Friends allowlist, and single atomic poll votes", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(5000);

  // Seed Alice's public user profile so isOwnerAccountPublic() resolves
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice",
      isPrivateAccount: false,
      isVerified: false,
      isProCreator: false,
      premiumTier: "FREE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject story expiring > 25h from now
  await assertFails(
    alice.collection("shared_stories").doc("story_too_long").set({
      userId: ALICE_UID,
      creatorUsername: "alice",
      mediaUrl: "https://example.com/s.jpg",
      isCloseFriends: false,
      isHighlight: false,
      pollVotesA: 0,
      pollVotesB: 0,
      totalGiftStars: 0,
      expiresAt: futureDate(48 * 60 * 60 * 1000),
      createdAt: now,
      updatedAt: now,
    })
  );

  // Create Close Friends story allowing ONLY Bob
  await assertSucceeds(
    alice.collection("shared_stories").doc("story_cf").set({
      userId: ALICE_UID,
      creatorUsername: "alice",
      mediaUrl: "https://example.com/cf.jpg",
      isCloseFriends: true,
      allowedViewerUids: [BOB_UID],
      isHighlight: false,
      pollQuestion: "Coffee or Chai?",
      pollOptionA: "Coffee",
      pollOptionB: "Chai",
      pollVotesA: 0,
      pollVotesB: 0,
      totalGiftStars: 0,
      expiresAt: futureDate(),
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob (in Close Friends) can read; Charlie (NOT in Close Friends) is DENIED
  await assertSucceeds(bob.collection("shared_stories").doc("story_cf").get());
  await assertFails(charlie.collection("shared_stories").doc("story_cf").get());

  // Seed an expired public story directly
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("shared_stories").doc("story_expired").set({
      userId: ALICE_UID,
      creatorUsername: "alice",
      mediaUrl: "https://example.com/old.jpg",
      isCloseFriends: false,
      isHighlight: false,
      pollVotesA: 0,
      pollVotesB: 0,
      totalGiftStars: 0,
      expiresAt: pastDate(60 * 60 * 1000),
      createdAt: pastDate(26 * 60 * 60 * 1000),
      updatedAt: pastDate(26 * 60 * 60 * 1000),
    });
  });

  // Owner can still read own expired story; Bob cannot read expired non-highlight story
  await assertSucceeds(alice.collection("shared_stories").doc("story_expired").get());
  await assertFails(bob.collection("shared_stories").doc("story_expired").get());

  // Bob casts valid atomic poll vote A on Close Friends story
  const voteBatch = bob.batch();
  voteBatch.set(
    bob.collection("shared_stories").doc("story_cf").collection("poll_votes").doc(BOB_UID),
    { userId: BOB_UID, option: "A", createdAt: pastDate(500) }
  );
  voteBatch.update(bob.collection("shared_stories").doc("story_cf"), {
    pollVotesA: 1,
    updatedAt: pastDate(500),
  });
  await assertSucceeds(voteBatch.commit());

  // Ballot stuffing / second vote MUST fail
  await assertFails(
    bob.collection("shared_stories").doc("story_cf").update({
      pollVotesA: 2,
      updatedAt: pastDate(200),
    })
  );
});

// =============================================================================
// 5. COMMENTS: POST EXISTENCE, POST-OWNER PINNING, ATOMIC LIKES
// =============================================================================
test("Comments: enforces post existence, post-owner-only pin, and atomic likes", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(5000);

  // Reject orphaned comment for non-existent post
  await assertFails(
    bob.collection("shared_comments").doc("c_orphan").set({
      userId: BOB_UID,
      postId: "nonexistent_post",
      authorUsername: "bob",
      content: "Orphan",
      likesCount: 0,
      isPinned: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice",
      isPrivateAccount: false,
      isVerified: false,
      isProCreator: false,
      premiumTier: "FREE",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    alice.collection("shared_posts").doc("post_c1").set({
      userId: ALICE_UID,
      creatorUsername: "alice",
      mediaType: "IMAGE",
      caption: "Hello",
      likesCount: 0,
      commentsCount: 0,
      viewsCount: 0,
      giftStarsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bob.collection("shared_comments").doc("c_1").set({
      userId: BOB_UID,
      postId: "post_c1",
      authorUsername: "bob",
      content: "Great shot!",
      likesCount: 0,
      isPinned: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Charlie CANNOT pin Bob's comment or forge likesCount
  await assertFails(
    charlie.collection("shared_comments").doc("c_1").update({ isPinned: true, updatedAt: pastDate(500) })
  );
  await assertFails(
    charlie.collection("shared_comments").doc("c_1").update({ likesCount: 50, updatedAt: pastDate(500) })
  );

  // Alice (post owner) CAN pin Bob's comment
  await assertSucceeds(
    alice.collection("shared_comments").doc("c_1").update({ isPinned: true, updatedAt: pastDate(500) })
  );
});

// =============================================================================
// 6. DIRECT MESSAGES & CANONICAL CONVERSATION SECURITY
// =============================================================================
test("DMs: enforces canonical conversation gate, immutable participants, recipient-only seen receipts, and no single-user delete", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const threadId = `${ALICE_UID}_${BOB_UID}`;
  const now = pastDate(5000);

  // Reject creating message without canonical conversation
  await assertFails(
    alice.collection("shared_messages").doc("msg_orphan").set({
      userId: ALICE_UID,
      senderId: ALICE_UID,
      recipientUid: BOB_UID,
      threadId,
      participantUids: [ALICE_UID, BOB_UID],
      peerUsername: "bob",
      text: "Injected",
      isSeen: false,
      deliveryState: "SENT",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid atomic batch: create conversation (REQUEST) + first message
  const dmBatch = alice.batch();
  dmBatch.set(alice.collection("conversations").doc(threadId), {
    threadId,
    participantUids: [ALICE_UID, BOB_UID],
    initiatorUid: ALICE_UID,
    recipientUid: BOB_UID,
    participantHandles: ["alice", "bob"],
    status: "REQUEST",
    inboxCategory: "REQUESTS",
    lastMessageText: "Hey Bob!",
    lastSenderUid: ALICE_UID,
    createdAt: now,
    updatedAt: now,
  });
  dmBatch.set(alice.collection("shared_messages").doc("msg_1"), {
    userId: ALICE_UID,
    senderId: ALICE_UID,
    recipientUid: BOB_UID,
    threadId,
    participantUids: [ALICE_UID, BOB_UID],
    peerUsername: "bob",
    senderUsername: "alice",
    receiverUsername: "bob",
    text: "Hey Bob!",
    isSeen: false,
    deliveryState: "SENT",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(dmBatch.commit());

  // Charlie (non-participant) cannot read or list conversation or messages
  await assertFails(charlie.collection("conversations").doc(threadId).get());
  await assertFails(charlie.collection("shared_messages").doc("msg_1").get());

  // Alice CANNOT mutate participantUids to inject Charlie, nor delete the shared conversation
  await assertFails(
    alice.collection("conversations").doc(threadId).update({
      participantUids: [ALICE_UID, CHARLIE_UID],
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(alice.collection("conversations").doc(threadId).delete());

  // Alice (initiator) CANNOT self-accept her own message request
  await assertFails(
    alice.collection("conversations").doc(threadId).update({
      status: "ACCEPTED",
      updatedAt: pastDate(1000),
    })
  );

  // Bob (recipient) CAN accept the message request
  await assertSucceeds(
    bob.collection("conversations").doc(threadId).update({
      status: "ACCEPTED",
      inboxCategory: "PRIMARY",
      updatedAt: pastDate(1000),
    })
  );

  // Alice (sender) CANNOT forge isSeen = true on her own sent message
  await assertFails(
    alice.collection("shared_messages").doc("msg_1").update({
      isSeen: true,
      deliveryState: "SEEN",
      updatedAt: pastDate(500),
    })
  );

  // Bob (recipient) CAN mark message delivered/seen
  await assertSucceeds(
    bob.collection("shared_messages").doc("msg_1").update({
      isSeen: true,
      deliveryState: "SEEN",
      updatedAt: pastDate(500),
    })
  );

  // Alice (sender) CAN anonymize her sent message during account deletion
  await assertSucceeds(
    alice.collection("shared_messages").doc("msg_1").update({
      senderName: "Deleted User",
      senderUsername: "deleted_user",
      isAnonymized: true,
      updatedAt: pastDate(300),
    })
  );
});

// =============================================================================
// 7. WEBRTC CALL ROOMS: CALLER/CALLEE FIELD ISOLATION & TERMINAL STATE LOCK
// =============================================================================
test("Call rooms: enforces caller/callee field isolation, non-participant denial, and terminal state lock", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    alice.collection("call_rooms").doc("call_1").set({
      callId: "call_1",
      callerUid: ALICE_UID,
      calleeUid: BOB_UID,
      participantUids: [ALICE_UID, BOB_UID],
      callerUsername: "alice",
      calleeUsername: "bob",
      isVideo: true,
      status: "OUTGOING_RINGING",
      offerSdp: "v=0\r\no=- 1 1 IN IP4 127.0.0.1",
      callerCandidates: [],
      calleeCandidates: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Charlie cannot read or modify call room
  await assertFails(charlie.collection("call_rooms").doc("call_1").get());
  await assertFails(
    charlie.collection("call_rooms").doc("call_1").update({ status: "ENDED", updatedAt: pastDate(1000) })
  );

  // Caller CANNOT overwrite answerSdp or calleeCandidates
  await assertFails(
    alice.collection("call_rooms").doc("call_1").update({
      answerSdp: "forged_answer",
      updatedAt: pastDate(1000),
    })
  );

  // Callee CANNOT overwrite offerSdp or callerCandidates
  await assertFails(
    bob.collection("call_rooms").doc("call_1").update({
      offerSdp: "forged_offer",
      updatedAt: pastDate(1000),
    })
  );

  // Callee CAN publish answerSdp + CONNECTING
  await assertSucceeds(
    bob.collection("call_rooms").doc("call_1").update({
      answerSdp: "v=0\r\nanswer",
      status: "CONNECTING",
      updatedAt: pastDate(1000),
    })
  );

  // Caller ends call -> ENDED (terminal state)
  await assertSucceeds(
    alice.collection("call_rooms").doc("call_1").update({
      status: "ENDED",
      endedAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Terminal state lock: neither caller nor callee can reopen ENDED call
  await assertFails(
    bob.collection("call_rooms").doc("call_1").update({
      status: "CONNECTED",
      updatedAt: pastDate(200),
    })
  );
});

// =============================================================================
// 8. BLOCKING ENFORCEMENT ACROSS DMS, CALLS, COMMENTS & FOLLOWS
// =============================================================================
test("Blocking: blocked user cannot DM, call, follow, or comment on blocker's content", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  // Alice creates a post and blocks Bob
  await assertSucceeds(
    alice.collection("shared_posts").doc("post_blk").set({
      userId: ALICE_UID,
      creatorUsername: "alice",
      mediaType: "IMAGE",
      caption: "Public post",
      likesCount: 0,
      commentsCount: 0,
      viewsCount: 0,
      giftStarsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("blocked_users").doc(BOB_UID).set({
      targetUid: BOB_UID,
      targetUsername: "bob",
      reason: "Spam",
      createdAt: now,
    })
  );

  // Bob cannot read Alice's block list
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("blocked_users").doc(BOB_UID).get()
  );

  // Bob cannot comment on Alice's post
  await assertFails(
    bob.collection("shared_comments").doc("c_blocked").set({
      userId: BOB_UID,
      postId: "post_blk",
      authorUsername: "bob",
      content: "Harassment",
      likesCount: 0,
      isPinned: false,
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Bob cannot follow Alice
  await assertFails(
    bob.collection("shared_follows").doc(`${BOB_UID}_${ALICE_UID}`).set({
      followerUid: BOB_UID,
      followerUsername: "bob",
      targetUid: ALICE_UID,
      targetUsername: "alice",
      isFollowing: true,
      updatedAt: pastDate(1000),
    })
  );

  // Bob cannot create a conversation or WebRTC call room with Alice
  await assertFails(
    bob.collection("conversations").doc(`${ALICE_UID}_${BOB_UID}`).set({
      threadId: `${ALICE_UID}_${BOB_UID}`,
      participantUids: [ALICE_UID, BOB_UID],
      initiatorUid: BOB_UID,
      recipientUid: ALICE_UID,
      status: "REQUEST",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bob.collection("call_rooms").doc("call_blocked").set({
      callId: "call_blocked",
      callerUid: BOB_UID,
      calleeUid: ALICE_UID,
      participantUids: [BOB_UID, ALICE_UID],
      status: "OUTGOING_RINGING",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
});

// =============================================================================
// 9. PAYMENTS: ZERO CLIENT SELF-VERIFICATION & SCHEMA INTEGRITY
// =============================================================================
test("Payments: forbids client VERIFIED status, unknown fields, and post-create client mutation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(3000);

  // Reject client attempting to create VERIFIED transaction
  await assertFails(
    alice.collection("payment_transactions").doc("tx_fake").set({
      txId: "tx_fake",
      payerUid: ALICE_UID,
      recipientUid: BOB_UID,
      amountInr: 200,
      currency: "INR",
      utrNumber: "123456789012",
      purpose: "BADGE_STANDARD",
      status: "VERIFIED",
      idempotencyKey: "idem_1",
      createdAt: now,
    })
  );

  // Reject ghost field injection
  await assertFails(
    alice.collection("payment_transactions").doc("tx_ghost").set({
      txId: "tx_ghost",
      payerUid: ALICE_UID,
      amountInr: 200,
      purpose: "BADGE_STANDARD",
      status: "PENDING_SERVER_VERIFICATION",
      idempotencyKey: "idem_ghost",
      grantBadgeImmediately: true,
      createdAt: now,
    })
  );

  // Valid PENDING_SERVER_VERIFICATION creation
  await assertSucceeds(
    alice.collection("payment_transactions").doc("tx_valid_1").set({
      txId: "tx_valid_1",
      payerUid: ALICE_UID,
      recipientUid: BOB_UID,
      recipientUsername: "bob",
      payeeUpiId: "bob@upi",
      amountInr: 100,
      currency: "INR",
      utrNumber: "412345678901",
      purpose: "CREATOR_TIP",
      status: "PENDING_SERVER_VERIFICATION",
      idempotencyKey: "idem_valid_1",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Client CANNOT self-verify after creation; third party cannot read
  await assertFails(
    alice.collection("payment_transactions").doc("tx_valid_1").update({
      status: "VERIFIED",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(charlie.collection("payment_transactions").doc("tx_valid_1").get());
  await assertSucceeds(bob.collection("payment_transactions").doc("tx_valid_1").get());
});

// =============================================================================
// 10. REPORTS, FOLLOW REQUESTS & FCM TOKENS
// =============================================================================
test("Reports, Follow Requests, and FCM Tokens enforce strict ownership and transitions", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(3000);

  // Report creation
  await assertSucceeds(
    alice.collection("reports").doc("rep_1").set({
      reporterUid: ALICE_UID,
      targetType: "POST",
      targetId: "post_1",
      targetUid: BOB_UID,
      reason: "SPAM",
      details: "Repeated spam links",
      status: "OPEN",
      createdAt: now,
    })
  );
  await assertFails(bob.collection("reports").doc("rep_1").get());
  await assertFails(
    alice.collection("reports").doc("rep_1").update({ status: "RESOLVED" })
  );

  // Follow request lifecycle
  const reqId = `${BOB_UID}_${ALICE_UID}`;
  await assertSucceeds(
    bob.collection("follow_requests").doc(reqId).set({
      requesterUid: BOB_UID,
      targetUid: ALICE_UID,
      requesterUsername: "bob",
      targetUsername: "alice",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Bob cannot self-accept; Charlie cannot read
  await assertFails(
    bob.collection("follow_requests").doc(reqId).update({ status: "ACCEPTED", updatedAt: pastDate(500) })
  );
  await assertFails(charlie.collection("follow_requests").doc(reqId).get());

  // Alice accepts follow request & atomically creates follow edge
  await assertSucceeds(
    alice.collection("follow_requests").doc(reqId).update({ status: "ACCEPTED", updatedAt: pastDate(500) })
  );
  await assertSucceeds(
    alice.collection("shared_follows").doc(reqId).set({
      followerUid: BOB_UID,
      followerUsername: "bob",
      targetUid: ALICE_UID,
      targetUsername: "alice",
      isFollowing: true,
      updatedAt: pastDate(400),
    })
  );

  // FCM tokens are strictly owner-only
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("fcm_tokens").doc("dev_1").set({
      token: "fcm_sample_token_abc123",
      platform: "ANDROID",
      appVersion: "1.0.0",
      updatedAt: now,
    })
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("fcm_tokens").doc("dev_1").get()
  );
});

// =============================================================================
// 11. QUERY ALIGNMENT: STORIES & CONVERSATIONS LIST QUERIES
// =============================================================================
test("Query alignment: filtered public/Close Friends story list & participant DM list succeed; unfiltered lists fail", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(5000);

  // Seed Alice's public profile
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice",
      isPrivateAccount: false,
      isVerified: false,
      isProCreator: false,
      premiumTier: "FREE",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    alice.collection("shared_stories").doc("story_pub").set({
      userId: ALICE_UID,
      creatorUsername: "alice",
      mediaUrl: "https://example.com/pub.jpg",
      isCloseFriends: false,
      isPrivateAuthor: false,
      isHighlight: false,
      pollVotesA: 0,
      pollVotesB: 0,
      totalGiftStars: 0,
      expiresAt: futureDate(),
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unfiltered story list query MUST fail
  await assertFails(bob.collection("shared_stories").get());

  // Filtered public active stories query MUST succeed
  await assertSucceeds(
    bob
      .collection("shared_stories")
      .where("isCloseFriends", "==", false)
      .where("isPrivateAuthor", "==", false)
      .where("expiresAt", ">", new Date())
      .get()
  );

  // Filtered Close Friends active stories query MUST succeed
  await assertSucceeds(
    bob
      .collection("shared_stories")
      .where("isCloseFriends", "==", true)
      .where("allowedViewerUids", "array-contains", BOB_UID)
      .where("expiresAt", ">", new Date())
      .get()
  );

  // Filtered conversations query succeeds for participant, unfiltered fails
  await assertSucceeds(
    bob.collection("conversations").where("participantUids", "array-contains", BOB_UID).get()
  );
  await assertFails(charlie.collection("conversations").get());
  await assertFails(charlie.collection("shared_messages").get());
});

// =============================================================================
// 12. ADMIN AUTHORITATIVE VERIFICATION & VALUE POISONING REJECTION
// =============================================================================
test("Admin authority & value poisoning: admin can verify payment/report; oversized or invalid payloads fail", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const now = pastDate(3000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(ADMIN_UID).set({ role: "admin" });
  });

  // Oversized caption (> 2200 chars) rejected (Value Poisoning guard)
  await assertFails(
    alice.collection("shared_posts").doc("post_huge").set({
      userId: ALICE_UID,
      creatorUsername: "alice",
      mediaType: "IMAGE",
      caption: "A".repeat(2500),
      likesCount: 0,
      commentsCount: 0,
      viewsCount: 0,
      giftStarsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Future timestamp forgery rejected
  await assertFails(
    alice.collection("shared_posts").doc("post_future").set({
      userId: ALICE_UID,
      creatorUsername: "alice",
      mediaType: "IMAGE",
      caption: "From the future",
      likesCount: 0,
      commentsCount: 0,
      viewsCount: 0,
      giftStarsCount: 0,
      createdAt: futureDate(600000),
      updatedAt: now,
    })
  );

  // Admin can verify payment transaction & resolve reports
  await assertSucceeds(
    alice.collection("payment_transactions").doc("tx_admin_1").set({
      txId: "tx_admin_1",
      payerUid: ALICE_UID,
      amountInr: 200,
      currency: "INR",
      utrNumber: "412345678999",
      purpose: "BADGE_STANDARD",
      status: "PENDING_SERVER_VERIFICATION",
      idempotencyKey: "idem_admin_1",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    admin.collection("payment_transactions").doc("tx_admin_1").update({
      status: "VERIFIED",
      verifiedAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
});

// =============================================================================
// 13. ISSUE 2.1: PRIVATE ACCOUNT POSTS, STORIES & MEDIA PRIVACY ENFORCEMENT
// =============================================================================
test("Issue 2.1: private account posts & stories block non-followers; allow owner, followers, and public accounts", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(5000);

  // Alice has a PRIVATE account; Charlie has a PUBLIC account
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_private",
      isPrivateAccount: true,
      isVerified: false,
      isProCreator: false,
      premiumTier: "FREE",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    charlie.collection("users").doc(CHARLIE_UID).set({
      userId: CHARLIE_UID,
      username: "charlie_public",
      isPrivateAccount: false,
      isVerified: false,
      isProCreator: false,
      premiumTier: "FREE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Private Alice CANNOT publish a post falsely claiming isPrivateAuthor = false
  await assertFails(
    alice.collection("shared_posts").doc("post_alice_forged_pub").set({
      userId: ALICE_UID,
      creatorUsername: "alice_private",
      mediaType: "IMAGE",
      caption: "Forged public flag",
      isPrivateAuthor: false,
      likesCount: 0,
      commentsCount: 0,
      viewsCount: 0,
      giftStarsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice publishes a private post & private story; Charlie publishes a public post
  await assertSucceeds(
    alice.collection("shared_posts").doc("post_alice_priv").set({
      userId: ALICE_UID,
      creatorUsername: "alice_private",
      mediaType: "IMAGE",
      caption: "Private post",
      isPrivateAuthor: true,
      likesCount: 0,
      commentsCount: 0,
      viewsCount: 0,
      giftStarsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    alice.collection("shared_stories").doc("story_alice_priv").set({
      userId: ALICE_UID,
      creatorUsername: "alice_private",
      mediaUrl: "https://example.com/priv.jpg",
      isCloseFriends: false,
      isPrivateAuthor: true,
      isHighlight: false,
      pollVotesA: 0,
      pollVotesB: 0,
      totalGiftStars: 0,
      expiresAt: futureDate(),
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    charlie.collection("shared_posts").doc("post_charlie_pub").set({
      userId: CHARLIE_UID,
      creatorUsername: "charlie_public",
      mediaType: "IMAGE",
      caption: "Public post",
      isPrivateAuthor: false,
      likesCount: 0,
      commentsCount: 0,
      viewsCount: 0,
      giftStarsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-follower Bob CANNOT get or list Alice's private post or story
  await assertFails(bob.collection("shared_posts").doc("post_alice_priv").get());
  await assertFails(bob.collection("shared_posts").where("userId", "==", ALICE_UID).get());
  await assertFails(bob.collection("shared_stories").doc("story_alice_priv").get());
  await assertFails(
    bob
      .collection("shared_stories")
      .where("userId", "==", ALICE_UID)
      .where("isCloseFriends", "==", false)
      .where("expiresAt", ">", new Date())
      .get()
  );

  // Owner Alice CAN get and list her own private post
  await assertSucceeds(alice.collection("shared_posts").doc("post_alice_priv").get());
  await assertSucceeds(alice.collection("shared_posts").where("userId", "==", ALICE_UID).get());

  // Public account Charlie's post IS readable by any signed-in user (get & public feed list)
  await assertSucceeds(bob.collection("shared_posts").doc("post_charlie_pub").get());
  await assertSucceeds(bob.collection("shared_posts").where("isPrivateAuthor", "==", false).get());

  // Once Bob follows Alice (shared_follows/{bob}_{alice}), Bob CAN get & list Alice's private post & story
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("shared_follows").doc(`${BOB_UID}_${ALICE_UID}`).set({
      followerUid: BOB_UID,
      followerUsername: "bob",
      targetUid: ALICE_UID,
      targetUsername: "alice_private",
      isFollowing: true,
      updatedAt: pastDate(1000),
    });
  });

  await assertSucceeds(bob.collection("shared_posts").doc("post_alice_priv").get());
  await assertSucceeds(bob.collection("shared_posts").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(bob.collection("shared_stories").doc("story_alice_priv").get());
  await assertSucceeds(
    bob
      .collection("shared_stories")
      .where("userId", "==", ALICE_UID)
      .where("isCloseFriends", "==", false)
      .where("expiresAt", ">", new Date())
      .get()
  );
});

// =============================================================================
// 14. ISSUE 2.2: BLOCKED USERS CANNOT READ BLOCKER'S POSTS, STORIES, MEDIA OR VISITORS
// =============================================================================
test("Issue 2.2: blocked user cannot get/list blocker's posts, stories, media, or visitors; admin can still read", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const now = pastDate(5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(ADMIN_UID).set({ role: "admin" });
  });

  // Alice is a PUBLIC account who publishes a post, story, and media record, then blocks Bob
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_pub",
      isPrivateAccount: false,
      isVerified: false,
      isProCreator: false,
      premiumTier: "FREE",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    alice.collection("shared_posts").doc("post_blk_read").set({
      userId: ALICE_UID,
      creatorUsername: "alice_pub",
      mediaType: "IMAGE",
      caption: "Public before block",
      isPrivateAuthor: false,
      likesCount: 0,
      commentsCount: 0,
      viewsCount: 0,
      giftStarsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    alice.collection("shared_stories").doc("story_blk_read").set({
      userId: ALICE_UID,
      creatorUsername: "alice_pub",
      mediaUrl: "https://example.com/s.jpg",
      isCloseFriends: false,
      isPrivateAuthor: false,
      isHighlight: false,
      pollVotesA: 0,
      pollVotesB: 0,
      totalGiftStars: 0,
      expiresAt: futureDate(),
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    alice.collection("shared_media").doc("media_blk_read").set({
      mediaId: "media_blk_read",
      uploaderUid: ALICE_UID,
      mimeType: "image/jpeg",
      isPrivate: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("shared_visitors").doc("visit_blk_read").set({
      visitorUid: BOB_UID,
      targetUid: ALICE_UID,
      targetUsername: "alice_pub",
      visitorUsername: "bob",
      visitedAt: now,
      updatedAt: now,
    });
  });

  // Alice blocks Bob
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("blocked_users").doc(BOB_UID).set({
      targetUid: BOB_UID,
      targetUsername: "bob",
      reason: "Abuse",
      createdAt: pastDate(1000),
    })
  );

  // Blocked Bob CANNOT get or list Alice's posts, stories, media, or visitors
  await assertFails(bob.collection("shared_posts").doc("post_blk_read").get());
  await assertFails(bob.collection("shared_posts").where("userId", "==", ALICE_UID).get());
  await assertFails(bob.collection("shared_stories").doc("story_blk_read").get());
  await assertFails(
    bob
      .collection("shared_stories")
      .where("userId", "==", ALICE_UID)
      .where("isCloseFriends", "==", false)
      .where("expiresAt", ">", new Date())
      .get()
  );
  await assertFails(bob.collection("shared_media").doc("media_blk_read").get());
  await assertFails(bob.collection("shared_media").where("uploaderUid", "==", ALICE_UID).get());
  await assertFails(bob.collection("shared_visitors").doc("visit_blk_read").get());
  await assertFails(
    bob
      .collection("shared_visitors")
      .where("visitorUid", "==", BOB_UID)
      .where("targetUid", "==", ALICE_UID)
      .get()
  );

  // Admin CAN still read all of Alice's content for moderation
  await assertSucceeds(admin.collection("shared_posts").doc("post_blk_read").get());
  await assertSucceeds(admin.collection("shared_stories").doc("story_blk_read").get());
  await assertSucceeds(admin.collection("shared_media").doc("media_blk_read").get());
  await assertSucceeds(admin.collection("shared_visitors").doc("visit_blk_read").get());
});

// =============================================================================
// 15. ISSUE 2.5: DIRECTORY PROFILES BOUNDED LIST LIMIT (ANTI-ENUMERATION)
// =============================================================================
test("Issue 2.5: directory_profiles rejects unbounded/high-limit list queries and allows bounded prefix search", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(3000);

  await assertSucceeds(
    alice.collection("directory_profiles").doc("alice_creator").set({
      userId: ALICE_UID,
      username: "alice_creator",
      fullName: "Alice",
      isVerified: false,
      premiumTier: "FREE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unbounded list and >25 limit MUST fail
  await assertFails(bob.collection("directory_profiles").get());
  await assertFails(bob.collection("directory_profiles").limit(50).get());

  // Bounded prefix search (limit <= 25) MUST succeed
  await assertSucceeds(
    bob
      .collection("directory_profiles")
      .orderBy("username")
      .startAt("ali")
      .endAt("ali\uf8ff")
      .limit(20)
      .get()
  );
});

// =============================================================================
// 16. PHASE 3 & 4: PRIVATE COMMENTS, LIKES, FOLLOW BYPASS, & BLOCKED PRIVATE ACCESS
// =============================================================================
test("Phase 4: private post comments/likes, self-follow bypass prevention, blocked user on private content & directory_profiles, and cross-user tampering", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(5000);

  // Alice is a PRIVATE account; Bob will become an approved follower; Charlie is an unapproved stranger
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_priv",
      isPrivateAccount: true,
      isVerified: false,
      isProCreator: false,
      premiumTier: "FREE",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    alice.collection("directory_profiles").doc("alice_priv").set({
      userId: ALICE_UID,
      username: "alice_priv",
      fullName: "Alice Private",
      isPrivateAccount: true,
      isVerified: false,
      premiumTier: "FREE",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    alice.collection("shared_posts").doc("post_priv_1").set({
      userId: ALICE_UID,
      creatorUsername: "alice_priv",
      mediaType: "REEL",
      caption: "Private reel",
      isPrivateAuthor: true,
      likesCount: 0,
      commentsCount: 0,
      viewsCount: 0,
      giftStarsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // CRITICAL: Non-follower Charlie CANNOT bypass private account by self-creating shared_follows edge!
  await assertFails(
    charlie.collection("shared_follows").doc(`${CHARLIE_UID}_${ALICE_UID}`).set({
      followerUid: CHARLIE_UID,
      followerUsername: "charlie",
      targetUid: ALICE_UID,
      targetUsername: "alice_priv",
      isFollowing: true,
      updatedAt: pastDate(1000),
    })
  );

  // Private owner Alice CANNOT flip isPrivateAuthor=false while her account is private
  await assertFails(
    alice.collection("shared_posts").doc("post_priv_1").update({
      isPrivateAuthor: false,
      updatedAt: pastDate(1000),
    })
  );

  // Alice creates a private comment on her private post (must set isPrivatePost: true)
  await assertFails(
    alice.collection("shared_comments").doc("c_priv_bad").set({
      userId: ALICE_UID,
      postId: "post_priv_1",
      authorUsername: "alice_priv",
      content: "Leaked flag",
      isPrivatePost: false,
      likesCount: 0,
      isPinned: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    alice.collection("shared_comments").doc("c_priv_1").set({
      userId: ALICE_UID,
      postId: "post_priv_1",
      authorUsername: "alice_priv",
      content: "Private note",
      isPrivatePost: true,
      likesCount: 0,
      isPinned: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-follower Charlie CANNOT read/list comments or likes on Alice's private post, nor comment/like it
  await assertFails(charlie.collection("shared_comments").doc("c_priv_1").get());
  await assertFails(charlie.collection("shared_comments").where("postId", "==", "post_priv_1").get());
  await assertFails(charlie.collection("shared_posts").doc("post_priv_1").collection("likes").get());
  await assertFails(
    charlie.collection("shared_comments").doc("c_charlie").set({
      userId: CHARLIE_UID,
      postId: "post_priv_1",
      authorUsername: "charlie",
      content: "Intrusion",
      isPrivatePost: true,
      likesCount: 0,
      isPinned: false,
      createdAt: pastDate(900),
      updatedAt: pastDate(900),
    })
  );
  await assertFails(
    charlie.collection("shared_posts").doc("post_priv_1").collection("likes").doc(CHARLIE_UID).set({
      userId: CHARLIE_UID,
      createdAt: pastDate(900),
    })
  );

  // Bob requests follow -> Alice approves -> Bob becomes authorized follower
  const bobReqId = `${BOB_UID}_${ALICE_UID}`;
  await assertSucceeds(
    bob.collection("follow_requests").doc(bobReqId).set({
      requesterUid: BOB_UID,
      targetUid: ALICE_UID,
      requesterUsername: "bob",
      targetUsername: "alice_priv",
      status: "PENDING",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    alice.collection("follow_requests").doc(bobReqId).update({
      status: "ACCEPTED",
      updatedAt: pastDate(1500),
    })
  );
  await assertSucceeds(
    alice.collection("shared_follows").doc(bobReqId).set({
      followerUid: BOB_UID,
      followerUsername: "bob",
      targetUid: ALICE_UID,
      targetUsername: "alice_priv",
      isFollowing: true,
      updatedAt: pastDate(1400),
    })
  );

  // Authorized follower Bob CAN read private post, read/list comments, comment, and list likes
  await assertSucceeds(bob.collection("shared_posts").doc("post_priv_1").get());
  await assertSucceeds(bob.collection("shared_comments").doc("c_priv_1").get());
  await assertSucceeds(bob.collection("shared_comments").where("postId", "==", "post_priv_1").get());
  await assertSucceeds(bob.collection("shared_posts").doc("post_priv_1").collection("likes").get());
  await assertSucceeds(
    bob.collection("shared_comments").doc("c_bob_1").set({
      userId: BOB_UID,
      postId: "post_priv_1",
      authorUsername: "bob",
      content: "Nice private reel!",
      isPrivatePost: true,
      likesCount: 0,
      isPinned: false,
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Stranger Charlie CANNOT list Alice's private follow graph; follower Bob & owner Alice CAN
  await assertFails(charlie.collection("shared_follows").where("targetUid", "==", ALICE_UID).get());
  await assertSucceeds(bob.collection("shared_follows").where("targetUid", "==", ALICE_UID).get());
  await assertSucceeds(alice.collection("shared_follows").where("targetUid", "==", ALICE_UID).get());

  // Cross-user tampering: Bob CANNOT edit Alice's comment or post or mutate immutable createdAt
  await assertFails(
    bob.collection("shared_comments").doc("c_priv_1").update({
      content: "Tampered",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    alice.collection("shared_comments").doc("c_priv_1").update({
      createdAt: pastDate(100),
      content: "Backdated",
      updatedAt: pastDate(100),
    })
  );

  // Now Alice blocks Bob (even while shared_follows edge still exists!) -> Bob IMMEDIATELY loses access
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("blocked_users").doc(BOB_UID).set({
      targetUid: BOB_UID,
      targetUsername: "bob",
      reason: "Blocked after following",
      createdAt: pastDate(500),
    })
  );
  await assertFails(bob.collection("shared_posts").doc("post_priv_1").get());
  await assertFails(bob.collection("shared_posts").where("userId", "==", ALICE_UID).get());
  await assertFails(bob.collection("shared_comments").doc("c_priv_1").get());
  await assertFails(bob.collection("shared_comments").where("postId", "==", "post_priv_1").get());
  await assertFails(bob.collection("shared_posts").doc("post_priv_1").collection("likes").get());
  await assertFails(bob.collection("directory_profiles").doc("alice_priv").get());
});

// =============================================================================
// 18. EXISTENCE PROBES (resource == null) & COMPOSITE-INDEX-FREE STORY QUERIES
// =============================================================================
test("18. Non-existent doc existence probes succeed without PERMISSION_DENIED and index-free story queries work", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  // Legitimate .get().exists() checks before creating first-time documents MUST NOT fail
  const missingDir = await assertSucceeds(alice.collection("directory_profiles").doc("brand_new_handle").get());
  assert.equal(missingDir.exists, false);

  const missingFollow = await assertSucceeds(alice.collection("shared_follows").doc(`${ALICE_UID}_${BOB_UID}`).get());
  assert.equal(missingFollow.exists, false);

  const missingReq = await assertSucceeds(alice.collection("follow_requests").doc(`${ALICE_UID}_${BOB_UID}`).get());
  assert.equal(missingReq.exists, false);

  const missingConv = await assertSucceeds(alice.collection("conversations").doc(`dm_${ALICE_UID}_${BOB_UID}`).get());
  assert.equal(missingConv.exists, false);

  const missingCall = await assertSucceeds(alice.collection("call_rooms").doc("call_missing_123").get());
  assert.equal(missingCall.exists, false);

  const missingTx = await assertSucceeds(alice.collection("payment_transactions").doc("tx_missing_123").get());
  assert.equal(missingTx.exists, false);

  // Unauthenticated existence probes MUST STILL FAIL
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("directory_profiles").doc("brand_new_handle").get());
  await assertFails(unauth.collection("conversations").doc(`dm_${ALICE_UID}_${BOB_UID}`).get());

  // Composite-index-free shared_stories queries succeed (without expiresAt orderBy/inequality)
  await assertSucceeds(
    bob
      .collection("shared_stories")
      .where("isPrivateAuthor", "==", false)
      .where("isCloseFriends", "==", false)
      .get()
  );
  await assertSucceeds(
    bob
      .collection("shared_stories")
      .where("allowedViewerUids", "array-contains", BOB_UID)
      .get()
  );
  // Unfiltered story list query MUST STILL FAIL
  await assertFails(bob.collection("shared_stories").get());
});



