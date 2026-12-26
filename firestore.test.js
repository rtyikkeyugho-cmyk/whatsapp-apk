const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot access user profiles, chats, messages, statuses, calls, channels, or call_links", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("chats").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("channels").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("call_links").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_1").set({
      userId: ALICE_UID,
      peerName: "Maya",
      chatType: "DIRECT",
      lastMessage: "Hi",
      lastSenderName: "Maya",
      unreadCount: 0,
      pinned: false,
      muted: false,
      archived: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("statuses").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("calls").get());
});

test("Owner can create, read, and update own UserProfile; cross-user and list denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      about: "Hey there! I am using WhatsApp.",
      email: "alice@example.com",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice M.",
      about: "Available",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(aliceDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      about: "Hi",
      isAdmin: true,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Chat threads, text messages, and captioned photo/video media messages follow ownership and schema rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const chatRef = aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_1");

  await assertSucceeds(
    chatRef.set({
      userId: ALICE_UID,
      peerName: "Design Team",
      peerAbout: "Group · Maya, Devon, You",
      chatType: "GROUP",
      lastMessage: "Welcome to the team chat!",
      lastSenderName: "You",
      unreadCount: 0,
      pinned: true,
      muted: false,
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Text message
  await assertSucceeds(
    chatRef.collection("messages").doc("msg_text").set({
      userId: ALICE_UID,
      senderName: "You",
      text: "Let's ship today!",
      outgoing: true,
      status: "READ",
      mediaType: "TEXT",
      createdAt: created,
    })
  );

  // Photo message WITH caption
  await assertSucceeds(
    chatRef.collection("messages").doc("msg_photo").set({
      userId: ALICE_UID,
      senderName: "You",
      text: "Sunset from the terrace",
      outgoing: true,
      status: "READ",
      mediaType: "PHOTO",
      mediaUri: "content://media/picker/0/com.android.providers.media.photopicker/media/1001",
      mediaName: "sunset.jpg",
      createdAt: created,
    })
  );

  // Video message WITHOUT caption (allowed when mediaType is VIDEO)
  await assertSucceeds(
    chatRef.collection("messages").doc("msg_video").set({
      userId: ALICE_UID,
      senderName: "You",
      text: "",
      outgoing: true,
      status: "READ",
      mediaType: "VIDEO",
      mediaUri: "content://media/picker/0/com.android.providers.media.photopicker/media/2002",
      mediaName: "clip.mp4",
      createdAt: created,
    })
  );

  // Reject empty text message without media
  await assertFails(
    chatRef.collection("messages").doc("msg_empty").set({
      userId: ALICE_UID,
      senderName: "You",
      text: "",
      outgoing: true,
      status: "SENT",
      mediaType: "TEXT",
      createdAt: created,
    })
  );

  // Reject invalid mediaType
  await assertFails(
    chatRef.collection("messages").doc("msg_bad_media").set({
      userId: ALICE_UID,
      senderName: "You",
      text: "Bad",
      outgoing: true,
      status: "SENT",
      mediaType: "AUDIO_EXE",
      createdAt: created,
    })
  );

  // Reject cross-user media message read
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_1").collection("messages").get()
  );
});

test("User channels and call links enforce ownership, schema bounds, and immutability", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const channelRef = aliceDb.collection("users").doc(ALICE_UID).collection("channels").doc("ch_1");
  await assertSucceeds(
    channelRef.set({
      userId: ALICE_UID,
      name: "Weekend Photography",
      description: "Sharing favorite shots every Sunday.",
      category: "Lifestyle",
      accentHex: "#008069",
      followersCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("channels").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("channels").get());

  // Reject invalid hex color
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("channels").doc("ch_bad").set({
      userId: ALICE_UID,
      name: "Bad",
      description: "Desc",
      category: "Tech",
      accentHex: "blue",
      followersCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Channel messages: text, photo with caption, video without caption
  const chMsgCol = channelRef.collection("messages");
  await assertSucceeds(
    chMsgCol.doc("cmsg_text").set({
      userId: ALICE_UID,
      senderName: "Weekend Photography",
      text: "Welcome to our Sunday photo broadcast!",
      outgoing: true,
      status: "READ",
      mediaType: "TEXT",
      createdAt: now,
    })
  );
  await assertSucceeds(
    chMsgCol.doc("cmsg_photo").set({
      userId: ALICE_UID,
      senderName: "Weekend Photography",
      text: "Golden hour by the pier",
      outgoing: true,
      status: "READ",
      mediaType: "PHOTO",
      mediaUri: "content://media/picker/0/com.android.providers.media.photopicker/media/5005",
      mediaName: "pier.jpg",
      createdAt: now,
    })
  );
  await assertSucceeds(
    chMsgCol.doc("cmsg_video").set({
      userId: ALICE_UID,
      senderName: "Weekend Photography",
      text: "",
      outgoing: true,
      status: "READ",
      mediaType: "VIDEO",
      mediaUri: "content://media/picker/0/com.android.providers.media.photopicker/media/6006",
      mediaName: "timelapse.mp4",
      createdAt: now,
    })
  );

  // Update channel lastMessage & updatedAt
  await assertSucceeds(
    channelRef.update({
      lastMessage: "Video · timelapse.mp4",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject empty text-only channel message
  await assertFails(
    chMsgCol.doc("cmsg_empty").set({
      userId: ALICE_UID,
      senderName: "Weekend Photography",
      text: "",
      outgoing: true,
      status: "SENT",
      mediaType: "TEXT",
      createdAt: now,
    })
  );

  // Channel messages are immutable
  await assertFails(chMsgCol.doc("cmsg_text").update({ text: "Edited post" }));

  // Cross-user channel message access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("channels").doc("ch_1").collection("messages").get());

  // Call links
  const linkRef = aliceDb.collection("users").doc(ALICE_UID).collection("call_links").doc("link_1");
  await assertSucceeds(
    linkRef.set({
      userId: ALICE_UID,
      linkCode: "abc123def456",
      callType: "VIDEO",
      url: "https://call.whatsapp.chat/abc123def456",
      createdAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("call_links").get());
  await assertFails(linkRef.update({ callType: "VOICE" }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("call_links").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("call_links").doc("link_bad").set({
      userId: ALICE_UID,
      linkCode: "x",
      callType: "VIDEO",
      url: "https://call.whatsapp.chat/x",
      createdAt: now,
    })
  );
});

test("Statuses and Call logs enforce owner isolation, valid colors, and immutability", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Text status
  const statusRef = aliceDb.collection("users").doc(ALICE_UID).collection("statuses").doc("st_1");
  await assertSucceeds(
    statusRef.set({
      userId: ALICE_UID,
      authorName: "Alice",
      caption: "Building something awesome today!",
      bgColorHex: "#005C4B",
      mediaType: "TEXT",
      targetType: "PERSONAL",
      createdAt: now,
    })
  );
  await assertFails(statusRef.update({ caption: "Edited" }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("statuses").get());

  // Photo status for a GROUP (with caption)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("statuses").doc("st_group_photo").set({
      userId: ALICE_UID,
      authorName: "Alice",
      caption: "Team lunch photo!",
      bgColorHex: "#008069",
      mediaType: "PHOTO",
      mediaUri: "content://media/picker/0/com.android.providers.media.photopicker/media/3003",
      mediaName: "lunch.jpg",
      targetType: "GROUP",
      targetId: "chat_1",
      targetName: "Design Team",
      createdAt: now,
    })
  );

  // Video status for a CHANNEL (caption optional when VIDEO)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("statuses").doc("st_channel_video").set({
      userId: ALICE_UID,
      authorName: "Alice",
      caption: "",
      bgColorHex: "#1E4B6E",
      mediaType: "VIDEO",
      mediaUri: "content://media/picker/0/com.android.providers.media.photopicker/media/4004",
      mediaName: "demo.mp4",
      targetType: "CHANNEL",
      targetId: "ch_1",
      targetName: "Weekend Photography",
      createdAt: now,
    })
  );

  // Reject empty text-only status
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("statuses").doc("st_empty").set({
      userId: ALICE_UID,
      authorName: "Alice",
      caption: "",
      bgColorHex: "#005C4B",
      mediaType: "TEXT",
      targetType: "PERSONAL",
      createdAt: now,
    })
  );

  // Reject invalid status targetType
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("statuses").doc("st_bad_target").set({
      userId: ALICE_UID,
      authorName: "Alice",
      caption: "Hi",
      bgColorHex: "#005C4B",
      targetType: "PUBLIC_BROADCAST",
      createdAt: now,
    })
  );

  // Profile, Group, and Channel socialLinks map (up to 36) + photoUrl
  const validLinks = {};
  for (let i = 1; i <= 36; i++) {
    validLinks[`platform_${i}`] = `https://example.com/${i}`;
  }
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      about: "Creator",
      photoUrl: "content://media/picker/0/avatar.jpg",
      socialLinks: validLinks,
      createdAt: now,
      updatedAt: now,
    })
  );
  const tooManyLinks = { ...validLinks, platform_37: "https://example.com/37" };
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      socialLinks: tooManyLinks,
      updatedAt: now,
    })
  );

  // Call logs
  const callRef = aliceDb.collection("users").doc(ALICE_UID).collection("calls").doc("call_1");
  await assertSucceeds(
    callRef.set({
      userId: ALICE_UID,
      peerName: "Maya Lin",
      callType: "VIDEO",
      direction: "OUTGOING",
      durationSec: 245,
      createdAt: now,
    })
  );
  await assertFails(callRef.update({ durationSec: 10 }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("calls").get());
});

