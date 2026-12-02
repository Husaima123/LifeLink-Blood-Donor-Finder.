"use strict";

const admin = require("firebase-admin");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { onSchedule } = require("firebase-functions/v2/scheduler");
const {
  onDocumentCreated,
  onDocumentUpdated
} = require("firebase-functions/v2/firestore");

admin.initializeApp();
const db = admin.firestore();
const auth = admin.auth();
const PAGE_SIZE = 100;
const WRITE_BATCH_SIZE = 450;

const notificationSetting = {
  matching_request: "matchingRequests",
  donor_response: "donorResponses",
  request_fulfilled: "requestFulfilled",
  donation_reminder: "donationReminders"
};

function isAlreadyExists(error) {
  return error.code === 6 || error.code === "already-exists";
}

async function getNotificationPreferences(type, uid) {
  const [settingsSnapshot, userSnapshot] = await Promise.all([
    db.doc("settings/app").get(),
    db.doc(`users/${uid}`).get()
  ]);
  const settings = settingsSnapshot.exists ? settingsSnapshot.data() : {};
  const user = userSnapshot.exists ? userSnapshot.data() : {};
  const settingName = notificationSetting[type];
  return user.accountStatus !== "suspended"
    && user.notificationsEnabled !== false
    && settings.notificationsEnabled !== false
    && (!settingName || settings[settingName] !== false);
}

async function sendPush(uid, notificationId, notification) {
  if (!await getNotificationPreferences(notification.type, uid)) {
    await db.doc(`notifications/${notificationId}`).set({
      pushSkippedAt: admin.firestore.FieldValue.serverTimestamp()
    }, { merge: true });
    return;
  }

  const tokenSnapshot = await db.collection(`users/${uid}/fcmTokens`).get();
  const tokenDocuments = tokenSnapshot.docs.filter(document =>
    typeof document.data().token === "string" && document.data().token.length > 0);
  if (tokenDocuments.length === 0) {
    await db.doc(`notifications/${notificationId}`).set({
      pushSkippedAt: admin.firestore.FieldValue.serverTimestamp()
    }, { merge: true });
    return;
  }

  const fields = {
    notificationId,
    type: notification.type,
    requestId: notification.requestId || "",
    title: notification.title,
    body: notification.body
  };
  for (let offset = 0; offset < tokenDocuments.length; offset += 500) {
    const tokenPage = tokenDocuments.slice(offset, offset + 500);
    const response = await admin.messaging().sendEachForMulticast({
      tokens: tokenPage.map(document => document.data().token),
      data: fields,
      android: { priority: "high" }
    });

    const invalidTokens = [];
    response.responses.forEach((result, index) => {
      if (!result.success && result.error
          && ["messaging/invalid-registration-token",
            "messaging/registration-token-not-registered"].includes(result.error.code)) {
        invalidTokens.push(tokenPage[index].ref);
      }
    });
    const transientFailureCount = response.failureCount - invalidTokens.length;
    if (transientFailureCount > 0) {
      throw new Error(`FCM delivery failed for ${transientFailureCount} device token(s).`);
    }
    for (let deleteOffset = 0; deleteOffset < invalidTokens.length;
      deleteOffset += WRITE_BATCH_SIZE) {
      const batch = db.batch();
      invalidTokens.slice(deleteOffset, deleteOffset + WRITE_BATCH_SIZE)
        .forEach(reference => batch.delete(reference));
      await batch.commit();
    }
  }

  await db.doc(`notifications/${notificationId}`).set({
    pushSentAt: admin.firestore.FieldValue.serverTimestamp()
  }, { merge: true });
}

async function createNotification(notificationId, data) {
  const reference = db.doc(`notifications/${notificationId}`);
  try {
    await reference.create({
      ...data,
      read: false,
      createdAt: admin.firestore.FieldValue.serverTimestamp()
    });
  } catch (error) {
    if (!isAlreadyExists(error)) throw error;
  }

  const snapshot = await reference.get();
  if (!snapshot.exists || snapshot.get("pushSentAt") || snapshot.get("pushSkippedAt")) {
    return false;
  }
  await sendPush(data.toUid, notificationId, data);
  return true;
}

async function sendMatchingRequestNotifications(requestId, request) {
  if (request.status !== "open" || !request.bloodGroup || !request.city) return;

  let cursor = null;
  do {
    let query = db.collection("donors")
      .where("bloodGroup", "==", request.bloodGroup)
      .where("district", "==", request.city)
      .where("isAvailable", "==", true)
      .where("isVerified", "==", true)
      .orderBy("lastDonation", "asc")
      .limit(PAGE_SIZE);
    if (cursor) query = query.startAfter(cursor);
    const page = await query.get();
    const jobs = page.docs
      .filter(donor => donor.id !== (request.seekerUid || request.requesterId))
      .map(donor => {
        const notificationId = `request_${requestId}_${donor.id}`;
        return createNotification(notificationId, {
          toUid: donor.id,
          fromUid: request.seekerUid || request.requesterId,
          type: "matching_request",
          title: "A matching blood request",
          body: `${request.urgency || "Normal"} request for ${request.bloodGroup} at ${request.hospital} (${request.city}).`,
          requestId
        });
      });
    await Promise.all(jobs);
    cursor = page.size === PAGE_SIZE ? page.docs[page.docs.length - 1] : null;
  } while (cursor);
}

exports.notifyMatchingDonors = onDocumentCreated(
  { document: "bloodRequests/{requestId}", retry: true },
  async event => {
    const request = event.data && event.data.data();
    if (!request) return;
    await sendMatchingRequestNotifications(event.params.requestId, request);
  }
);

exports.notifySeekerOnDonorResponse = onDocumentCreated(
  { document: "donorResponses/{requestId}/donors/{donorUid}", retry: true },
  async event => {
    const response = event.data && event.data.data();
    if (!response) return;
    const requestSnapshot = await db.doc(`bloodRequests/${event.params.requestId}`).get();
    if (!requestSnapshot.exists) return;
    const request = requestSnapshot.data();
    const seekerUid = request.seekerUid || request.requesterId;
    if (!seekerUid) return;

    await createNotification(`response_${event.params.requestId}_${event.params.donorUid}`, {
      toUid: seekerUid,
      fromUid: event.params.donorUid,
      type: "donor_response",
      title: "A donor can help",
      body: `${response.donorName || "A donor"} (${response.bloodGroup || "blood group not set"}) responded to your blood request.`,
      requestId: event.params.requestId
    });
  }
);

exports.notifyOnRequestFulfilled = onDocumentUpdated(
  { document: "bloodRequests/{requestId}", retry: true },
  async event => {
    const before = event.data.before.data();
    const after = event.data.after.data();
    if (before.status === "fulfilled" || after.status !== "fulfilled") return;

    const requestId = event.params.requestId;
    const responseSnapshot = await db.collection(`donorResponses/${requestId}/donors`).get();
    const recipients = new Map();
    const seekerUid = after.seekerUid || after.requesterId;
    const fulfilledBy = after.fulfilledBy || seekerUid;
    if (seekerUid && seekerUid !== fulfilledBy) {
      recipients.set(seekerUid, "Your blood request was marked fulfilled.");
    }
    responseSnapshot.docs.forEach(document => {
      const donorUid = document.get("donorUid") || document.id;
      if (donorUid && donorUid !== fulfilledBy) {
        recipients.set(donorUid, `The ${after.bloodGroup || ""} blood request you responded to was fulfilled.`);
      }
    });

    await Promise.all(Array.from(recipients, ([uid, body]) =>
      createNotification(`fulfilled_${requestId}_${uid}`, {
        toUid: uid,
        fromUid: fulfilledBy || "system",
        type: "request_fulfilled",
        title: "Request fulfilled",
        body,
        requestId
      })));
  }
);

exports.sendDonationReminders = onSchedule(
  { schedule: "0 9 * * *", timeZone: "Asia/Colombo", retryCount: 3 },
  async () => {
    const appSettings = await db.doc("settings/app").get();
    const configuredDays = Number(appSettings.get("donationReminderAfterDays"));
    const reminderDays = Number.isInteger(configuredDays)
        && configuredDays >= 60 && configuredDays <= 365 ? configuredDays : 120;
    const reminderCutoff = Date.now() - reminderDays * 24 * 60 * 60 * 1000;
    const monthKey = new Intl.DateTimeFormat("en-CA", {
      timeZone: "Asia/Colombo",
      year: "numeric",
      month: "2-digit"
    }).format(new Date());
    let cursor = null;
    do {
      let query = db.collection("donors")
        .where("isVerified", "==", true)
        .where("lastDonation", "<=", reminderCutoff)
        .orderBy("lastDonation", "asc")
        .limit(PAGE_SIZE);
      if (cursor) query = query.startAfter(cursor);
      const page = await query.get();
      await Promise.all(page.docs.map(donor => createNotification(
        `reminder_${donor.id}_${monthKey}`,
        {
          toUid: donor.id,
          fromUid: "system",
          type: "donation_reminder",
          title: "Donation reminder",
          body: "Consider donating when you are eligible. Check with a local blood center for current donation guidance.",
          requestId: ""
        }
      )));
      cursor = page.size === PAGE_SIZE ? page.docs[page.docs.length - 1] : null;
    } while (cursor);

    let neverDonatedCursor = null;
    do {
      let neverDonatedQuery = db.collection("donors")
        .where("isVerified", "==", true)
        .where("lastDonation", "==", null)
        .limit(PAGE_SIZE);
      if (neverDonatedCursor) neverDonatedQuery = neverDonatedQuery.startAfter(neverDonatedCursor);
      const neverDonated = await neverDonatedQuery.get();
      await Promise.all(neverDonated.docs.map(donor => createNotification(
        `reminder_${donor.id}_${monthKey}`,
        {
          toUid: donor.id,
          fromUid: "system",
          type: "donation_reminder",
          title: "Donation reminder",
          body: "Consider donating when you are eligible. Check with a local blood center for current donation guidance.",
          requestId: ""
        }
      )));
      neverDonatedCursor = neverDonated.size === PAGE_SIZE
        ? neverDonated.docs[neverDonated.docs.length - 1] : null;
    } while (neverDonatedCursor);
  }
);

async function requireAdmin(request) {
  if (!request.auth || !request.auth.uid) {
    throw new HttpsError("unauthenticated", "Sign in with an administrator account.");
  }
  const adminUser = await db.doc(`users/${request.auth.uid}`).get();
  if (!adminUser.exists || adminUser.get("role") !== "admin") {
    throw new HttpsError("permission-denied", "Administrator access is required.");
  }
  return request.auth.uid;
}

exports.setDonorStatus = onCall(async request => {
  const adminUid = await requireAdmin(request);
  const { donorUid, action } = request.data || {};
  if (typeof donorUid !== "string" || !donorUid || !["verify", "suspend"].includes(action)) {
    throw new HttpsError("invalid-argument", "Choose a donor and valid action.");
  }
  const userReference = db.doc(`users/${donorUid}`);
  const donorReference = db.doc(`donors/${donorUid}`);
  const userSnapshot = await userReference.get();
  if (!userSnapshot.exists || userSnapshot.get("role") !== "donor") {
    throw new HttpsError("not-found", "Donor account not found.");
  }

  if (action === "verify") {
    const authUser = await auth.getUser(donorUid);
    if (!authUser.emailVerified) {
      throw new HttpsError("failed-precondition", "The donor must verify their email first.");
    }
    await donorReference.update({
      isVerified: true,
      updatedAt: admin.firestore.FieldValue.serverTimestamp()
    });
    return { success: true };
  }

  const suspensionBatch = db.batch();
  suspensionBatch.update(userReference, {
    accountStatus: "suspended",
    isAvailable: false,
    suspendedAt: admin.firestore.FieldValue.serverTimestamp(),
    suspendedBy: adminUid
  });
  suspensionBatch.update(donorReference, {
    isAvailable: false,
    available: false,
    updatedAt: admin.firestore.FieldValue.serverTimestamp()
  });
  await suspensionBatch.commit();
  await auth.updateUser(donorUid, { disabled: true });
  return { success: true };
});

async function deleteQuery(query) {
  let cursor = null;
  do {
    let pageQuery = query.limit(WRITE_BATCH_SIZE);
    if (cursor) pageQuery = pageQuery.startAfter(cursor);
    const page = await pageQuery.get();
    if (page.empty) return;
    const batch = db.batch();
    page.docs.forEach(document => batch.delete(document.ref));
    await batch.commit();
    cursor = page.size === WRITE_BATCH_SIZE ? page.docs[page.docs.length - 1] : null;
  } while (cursor);
}

exports.deleteDonor = onCall(async request => {
  await requireAdmin(request);
  const { donorUid } = request.data || {};
  if (typeof donorUid !== "string" || !donorUid) {
    throw new HttpsError("invalid-argument", "Donor ID is required.");
  }
  const userReference = db.doc(`users/${donorUid}`);
  const donorReference = db.doc(`donors/${donorUid}`);
  const userSnapshot = await userReference.get();
  if (!userSnapshot.exists || userSnapshot.get("role") !== "donor") {
    throw new HttpsError("not-found", "Donor account not found.");
  }

  await auth.updateUser(donorUid, { disabled: true });
  await Promise.all([
    db.recursiveDelete(userReference),
    db.recursiveDelete(donorReference),
    deleteQuery(db.collectionGroup("donors").where("donorUid", "==", donorUid)),
    deleteQuery(db.collection("notifications").where("toUid", "==", donorUid)),
    deleteQuery(db.collection("notifications").where("fromUid", "==", donorUid))
  ]);
  await auth.deleteUser(donorUid);
  return { success: true };
});

exports.approveRequest = onCall(async request => {
  const adminUid = await requireAdmin(request);
  const { requestId } = request.data || {};
  if (typeof requestId !== "string" || !requestId) {
    throw new HttpsError("invalid-argument", "Request ID is required.");
  }
  const reference = db.doc(`bloodRequests/${requestId}`);
  await db.runTransaction(async transaction => {
    const snapshot = await transaction.get(reference);
    if (!snapshot.exists) throw new HttpsError("not-found", "Blood request not found.");
    if (snapshot.get("status") !== "open") {
      throw new HttpsError("failed-precondition", "Only open requests can be approved.");
    }
    transaction.update(reference, {
      reviewStatus: "approved",
      reviewedBy: adminUid,
      reviewedAt: admin.firestore.FieldValue.serverTimestamp()
    });
  });
  return { success: true };
});

exports.updateRequestStatusAsAdmin = onCall(async request => {
  const adminUid = await requireAdmin(request);
  const { requestId, status } = request.data || {};
  if (typeof requestId !== "string" || !requestId
      || !["closed", "fulfilled"].includes(status)) {
    throw new HttpsError("invalid-argument", "Choose a request and valid status.");
  }
  const reference = db.doc(`bloodRequests/${requestId}`);
  await db.runTransaction(async transaction => {
    const snapshot = await transaction.get(reference);
    if (!snapshot.exists) throw new HttpsError("not-found", "Blood request not found.");
    if (snapshot.get("status") !== "open") {
      throw new HttpsError("failed-precondition", "Only open requests can be updated.");
    }
    const data = {
      status,
      statusUpdatedAt: admin.firestore.FieldValue.serverTimestamp(),
      statusUpdatedBy: adminUid
    };
    if (status === "fulfilled") data.fulfilledBy = adminUid;
    else data.closedBy = adminUid;
    transaction.update(reference, data);
  });
  return { success: true };
});
