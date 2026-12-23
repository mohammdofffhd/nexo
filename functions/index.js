"use strict";

const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { defineString } = require("firebase-functions/params");
const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const crypto = require("crypto");

initializeApp();
const db = getFirestore();
const webApiKey = defineString("NEXO_FIREBASE_WEB_API_KEY");

function normalizeUsername(value) {
  return String(value || "").trim().toLowerCase();
}
function validUsername(username) {
  return /^[a-z0-9_]{4,20}$/.test(username);
}
function emailFor(username) {
  return username + "@accounts.nexo.invalid";
}
function hashDevice(deviceId) {
  return crypto.createHash("sha256").update(deviceId).digest("hex");
}
function validateInput(username, password, deviceId) {
  if (!validUsername(username)) {
    throw new HttpsError("invalid-argument", "اسم المستخدم يجب أن يكون 4-20 حرفًا إنجليزيًا أو رقمًا أو _");
  }
  if (typeof password !== "string" || password.length < 10 || password.length > 128) {
    throw new HttpsError("invalid-argument", "كلمة المرور يجب أن تكون 10 أحرف على الأقل");
  }
  if (typeof deviceId !== "string" || deviceId.length < 32 || deviceId.length > 256) {
    throw new HttpsError("invalid-argument", "تعذر التحقق من هوية الجهاز");
  }
}
async function claimDevice(uid, username, deviceId) {
  const ref = db.collection("deviceLocks").doc(uid);
  const digest = hashDevice(deviceId);
  await db.runTransaction(async (tx) => {
    const snap = await tx.get(ref);
    if (snap.exists && snap.get("deviceHash") !== digest) {
      throw new HttpsError("permission-denied", "هذا الحساب مرتبط بجهاز آخر");
    }
    if (!snap.exists) {
      tx.create(ref, {
        uid,
        username,
        deviceHash: digest,
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp()
      });
    } else {
      tx.update(ref, { updatedAt: FieldValue.serverTimestamp() });
    }
  });
}
async function passwordSignIn(username, password) {
  const key = webApiKey.value();
  if (!key) throw new HttpsError("failed-precondition", "إعداد Firebase Web API Key غير مكتمل");
  const response = await fetch(
    "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=" + encodeURIComponent(key),
    {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ email: emailFor(username), password, returnSecureToken: true })
    }
  );
  const data = await response.json();
  if (!response.ok) {
    throw new HttpsError("unauthenticated", "اسم المستخدم أو كلمة المرور غير صحيحة");
  }
  return data;
}

exports.registerUsername = onCall({ enforceAppCheck: true, maxInstances: 10 }, async (request) => {
  const username = normalizeUsername(request.data && request.data.username);
  const password = request.data && request.data.password;
  const deviceId = request.data && request.data.deviceId;
  validateInput(username, password, deviceId);

  const usernameRef = db.collection("usernames").doc(username);
  await db.runTransaction(async (tx) => {
    const existing = await tx.get(usernameRef);
    if (existing.exists) {
      throw new HttpsError("already-exists", "اسم المستخدم مستخدم بالفعل");
    }
    tx.create(usernameRef, {
      username,
      status: "provisioning",
      createdAt: FieldValue.serverTimestamp()
    });
  });

  let user;
  try {
    user = await getAuth().createUser({
      email: emailFor(username),
      password,
      displayName: username,
      disabled: false
    });
  } catch (e) {
    await usernameRef.delete().catch(() => {});
    if (e.code === "auth/email-already-exists") {
      throw new HttpsError("already-exists", "اسم المستخدم مستخدم بالفعل");
    }
    throw new HttpsError("internal", "تعذر إنشاء الحساب");
  }

  try {
    await usernameRef.update({ uid: user.uid, status: "active" });
    await claimDevice(user.uid, username, deviceId);
    const result = await passwordSignIn(username, password);
    return {
      uid: user.uid,
      username,
      idToken: result.idToken,
      refreshToken: result.refreshToken,
      expiresIn: result.expiresIn
    };
  } catch (e) {
    await getAuth().deleteUser(user.uid).catch(() => {});
    await usernameRef.delete().catch(() => {});
    await db.collection("deviceLocks").doc(user.uid).delete().catch(() => {});
    if (e instanceof HttpsError) throw e;
    throw new HttpsError("internal", "تعذر إكمال إنشاء الحساب");
  }
});

exports.loginUsername = onCall({ enforceAppCheck: true, maxInstances: 20 }, async (request) => {
  const username = normalizeUsername(request.data && request.data.username);
  const password = request.data && request.data.password;
  const deviceId = request.data && request.data.deviceId;
  validateInput(username, password, deviceId);

  const result = await passwordSignIn(username, password);
  try {
    await claimDevice(result.localId, username, deviceId);
  } catch (e) {
    // Reject the new device without revoking the legitimate device session.
    if (e instanceof HttpsError) throw e;
    throw new HttpsError("permission-denied", "تعذر اعتماد هذا الجهاز");
  }
  return {
    uid: result.localId,
    username,
    idToken: result.idToken,
    refreshToken: result.refreshToken,
    expiresIn: result.expiresIn
  };
});
