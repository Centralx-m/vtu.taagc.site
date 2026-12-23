const { initializeApp } = require("firebase-admin/app");
const { getFirestore, FieldValue, Timestamp } = require("firebase-admin/firestore");
const { onCall, HttpsError } = require("firebase-functions/v2/https");

initializeApp();

const db = getFirestore();
const REGION = "europe-west1";
const ALLOWED_SERVICES = new Set([
  "Airtime",
  "Mobile data",
  "Electricity",
  "TV subscriptions",
]);
const ALLOWED_NETWORKS = new Set(["MTN", "Airtel", "Glo", "9mobile"]);
const ALLOWED_TV_PROVIDERS = new Set(["DStv", "GOtv", "StarTimes"]);
const ALLOWED_METER_TYPES = new Set(["Prepaid", "Postpaid"]);

function validateServiceRequest(data) {
  if (!data || typeof data !== "object" || Array.isArray(data)) {
    throw new HttpsError("invalid-argument", "A valid request body is required.");
  }

  const service = typeof data.service === "string" ? data.service.trim() : "";
  const recipient = typeof data.recipient === "string" ? data.recipient.trim() : "";
  const amount = Number(data.amount);
  const network = typeof data.network === "string" ? data.network.trim() : "";
  const provider = typeof data.provider === "string" ? data.provider.trim() : "";
  const meterType = typeof data.meterType === "string" ? data.meterType.trim() : "";

  if (!ALLOWED_SERVICES.has(service)) {
    throw new HttpsError("invalid-argument", "Choose a supported service.");
  }
  if (!/^[0-9]{6,24}$/.test(recipient)) {
    throw new HttpsError("invalid-argument", "Recipient or account number is invalid.");
  }
  if (!Number.isSafeInteger(amount) || amount < 50 || amount > 1000000) {
    throw new HttpsError("invalid-argument", "Amount must be a whole naira value between 50 and 1,000,000.");
  }
  if ((service === "Airtime" || service === "Mobile data") && !ALLOWED_NETWORKS.has(network)) {
    throw new HttpsError("invalid-argument", "Choose a supported mobile network.");
  }
  if (service !== "Airtime" && service !== "Mobile data" && network !== "") {
    throw new HttpsError("invalid-argument", "Network must not be supplied for this service.");
  }

  if (service === "TV subscriptions" && !ALLOWED_TV_PROVIDERS.has(provider)) {
    throw new HttpsError("invalid-argument", "Choose a supported TV provider.");
  }
  if (service !== "TV subscriptions" && provider !== "") {
    throw new HttpsError("invalid-argument", "TV provider must not be supplied for this service.");
  }
  if (service === "Electricity" && !ALLOWED_METER_TYPES.has(meterType)) {
    throw new HttpsError("invalid-argument", "Choose a supported electricity meter type.");
  }
  if (service !== "Electricity" && meterType !== "") {
    throw new HttpsError("invalid-argument", "Meter type must not be supplied for this service.");
  }

  return {
    service,
    recipient,
    amount,
    network: network || null,
    provider: provider || null,
    meterType: meterType || null,
  };
}

exports.createTestServiceRequest = onCall(
  { region: REGION, enforceAppCheck: false },
  async (request) => {
    if (!request.auth) {
      throw new HttpsError("unauthenticated", "Sign in before submitting a request.");
    }
    if (request.auth.token.email_verified !== true) {
      throw new HttpsError("permission-denied", "Verify your email address before submitting a service request.");
    }

    const validated = validateServiceRequest(request.data);
    const uid = request.auth.uid;
    const ref = db.collection("customers").doc(uid).collection("serviceRequests").doc();

    await ref.create({
      uid,
      email: request.auth.token.email || null,
      ...validated,
      currency: "NGN",
      status: "received_test_request",
      liveProcessing: false,
      paymentTaken: false,
      providerContacted: false,
      createdAt: FieldValue.serverTimestamp(),
      statusHistory: [{ status: "received_test_request", note: "Request received in test mode.", at: Timestamp.now(), actorUid: "system" }],
    });

    return {
      requestId: ref.id,
      status: "received_test_request",
      message: "Test request recorded. No payment was taken and no provider was contacted.",
    };
  },
);


const ADMIN_REQUEST_STATUSES = new Set(["pending", "processing", "completed", "failed", "cancelled"]);

function requireAdmin(request) {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Sign in to continue.");
  }
  const claims = request.auth.token || {};
  if (claims.admin !== true && claims.super_admin !== true) {
    throw new HttpsError("permission-denied", "Administrator access is required.");
  }
}

function validateAdminStatusUpdate(data) {
  if (!data || typeof data !== "object" || Array.isArray(data)) {
    throw new HttpsError("invalid-argument", "A valid status update is required.");
  }
  const uid = typeof data.uid === "string" ? data.uid.trim() : "";
  const requestId = typeof data.requestId === "string" ? data.requestId.trim() : "";
  const status = typeof data.status === "string" ? data.status.trim() : "";
  const note = data.note == null ? "" : String(data.note).trim();
  if (!uid || uid.length > 128 || !requestId || requestId.length > 150) {
    throw new HttpsError("invalid-argument", "A valid customer and request reference are required.");
  }
  if (!ADMIN_REQUEST_STATUSES.has(status)) {
    throw new HttpsError("invalid-argument", "Choose a supported request status.");
  }
  if (note.length > 500) {
    throw new HttpsError("invalid-argument", "Status note must be 500 characters or fewer.");
  }
  return { uid, requestId, status, note };
}

exports.listAdminServiceRequests = onCall(
  { region: REGION, enforceAppCheck: false },
  async (request) => {
    requireAdmin(request);
    const requestedLimit = Number(request.data?.limit || 40);
    const pageSize = Number.isInteger(requestedLimit) ? Math.min(Math.max(requestedLimit, 1), 100) : 40;
    const statusFilter = typeof request.data?.status === "string" ? request.data.status.trim() : "";
    if (statusFilter && !ADMIN_REQUEST_STATUSES.has(statusFilter) && statusFilter !== "received_test_request") {
      throw new HttpsError("invalid-argument", "Unsupported status filter.");
    }
    const snapshot = await db.collectionGroup("serviceRequests")
      .orderBy("createdAt", "desc")
      .limit(100)
      .get();
    const items = snapshot.docs
      .map((doc) => ({ id: doc.id, uid: doc.ref.parent.parent.id, ...doc.data() }))
      .filter((item) => !statusFilter || item.status === statusFilter)
      .slice(0, pageSize)
      .map((item) => ({
        requestId: item.id,
        uid: item.uid,
        service: item.service || null,
        recipient: item.recipient || null,
        amount: item.amount || 0,
        currency: item.currency || "NGN",
        network: item.network || null,
        provider: item.provider || null,
        meterType: item.meterType || null,
        status: item.status || "unknown",
        createdAt: item.createdAt?.toDate ? item.createdAt.toDate().toISOString() : null,
        updatedAt: item.updatedAt?.toDate ? item.updatedAt.toDate().toISOString() : null,
        statusHistory: Array.isArray(item.statusHistory) ? item.statusHistory.map((entry) => ({
          status: entry.status || null,
          note: entry.note || null,
          at: entry.at?.toDate ? entry.at.toDate().toISOString() : null,
          actorUid: entry.actorUid || null,
        })) : [],
      }));
    return { requests: items };
  },
);

exports.updateAdminServiceRequestStatus = onCall(
  { region: REGION, enforceAppCheck: false },
  async (request) => {
    requireAdmin(request);
    const update = validateAdminStatusUpdate(request.data);
    const ref = db.collection("customers").doc(update.uid)
      .collection("serviceRequests").doc(update.requestId);
    await db.runTransaction(async (transaction) => {
      const snap = await transaction.get(ref);
      if (!snap.exists) {
        throw new HttpsError("not-found", "The service request was not found.");
      }
      const current = snap.data();
      const history = Array.isArray(current.statusHistory) ? current.statusHistory : [];
      const entry = {
        status: update.status,
        note: update.note || null,
        at: Timestamp.now(),
        actorUid: request.auth.uid,
      };
      transaction.update(ref, {
        status: update.status,
        statusHistory: [...history, entry],
        updatedAt: FieldValue.serverTimestamp(),
        updatedBy: request.auth.uid,
      });
    });
    return { requestId: update.requestId, status: update.status, message: "Request status updated." };
  },
);

exports._test = { validateServiceRequest, validateAdminStatusUpdate };
