const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore, FieldValue, Timestamp } = require("firebase-admin/firestore");
const { onCall, onRequest, HttpsError } = require("firebase-functions/v2/https");
const { defineSecret, defineBoolean } = require("firebase-functions/params");
const crypto = require("node:crypto");

const PAYSTACK_SECRET_KEY = defineSecret("PAYSTACK_SECRET_KEY");
const VTU_NG_API_KEY = defineSecret("VTU_NG_API_KEY");
const VTU_NG_LIVE_ENABLED = defineBoolean("VTU_NG_LIVE_ENABLED", { default: false });

initializeApp();

const db = getFirestore();
const authAdmin = getAuth();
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


// Wallet balances are server-managed integer minor units: NGN uses kobo; USD uses cents.
// Clients can only retrieve this summary. Credits/debits must be written by trusted payment/provider handlers.
exports.getWalletSummary = onCall(
  { region: REGION, enforceAppCheck: false },
  async (request) => {
    if (!request.auth) throw new HttpsError("unauthenticated", "Sign in to view your wallet.");
    if (request.auth.token.email_verified !== true) {
      throw new HttpsError("permission-denied", "Verify your email before accessing wallet services.");
    }
    const uid = request.auth.uid;
    const accountRef = db.collection("walletAccounts").doc(uid);
    const [accountSnap, entriesSnap] = await Promise.all([
      accountRef.get(),
      accountRef.collection("entries").orderBy("createdAt", "desc").limit(20).get(),
    ]);
    const stored = accountSnap.exists ? (accountSnap.data().balances || {}) : {};
    const balances = {};
    for (const currency of ["NGN", "USD"]) {
      const item = stored[currency] || {};
      const availableMinor = Number.isSafeInteger(item.availableMinor) && item.availableMinor >= 0 ? item.availableMinor : 0;
      const reservedMinor = Number.isSafeInteger(item.reservedMinor) && item.reservedMinor >= 0 ? item.reservedMinor : 0;
      balances[currency] = { availableMinor, reservedMinor };
    }
    const entries = entriesSnap.docs.map((doc) => {
      const item = doc.data();
      return {
        id: doc.id,
        type: item.type || "unknown",
        status: item.status || "unknown",
        currency: item.currency || "NGN",
        amountMinor: Number.isSafeInteger(item.amountMinor) ? item.amountMinor : 0,
        reference: item.reference || doc.id,
        createdAt: item.createdAt?.toDate ? item.createdAt.toDate().toISOString() : null,
      };
    });
    return { balances, entries, walletStatus: accountSnap.exists ? (accountSnap.data().status || "active") : "not_funded" };
  },
);

// Paystack wallet funding. Secret is injected server-side and never sent to the Android app.
exports.initializeWalletTopUp = onCall(
  { region: REGION, secrets: [PAYSTACK_SECRET_KEY], enforceAppCheck: false },
  async (request) => {
    if (!request.auth) throw new HttpsError("unauthenticated", "Sign in to fund your wallet.");
    if (request.auth.token.email_verified !== true || !request.auth.token.email) {
      throw new HttpsError("permission-denied", "A verified email address is required.");
    }
    const amountNaira = Number(request.data?.amountNaira);
    if (!Number.isSafeInteger(amountNaira) || amountNaira < 100 || amountNaira > 1000000) {
      throw new HttpsError("invalid-argument", "Top-up must be between ₦100 and ₦1,000,000.");
    }
    const uid = request.auth.uid;
    const reference = "TAAGC_" + crypto.randomUUID().replace(/-/g, "");
    const paymentRef = db.collection("walletPayments").doc(reference);
    await paymentRef.create({
      uid, reference, amountMinor: amountNaira * 100, currency: "NGN",
      provider: "paystack", status: "initializing",
      createdAt: FieldValue.serverTimestamp(),
    });
    try {
      const response = await fetch("https://api.paystack.co/transaction/initialize", {
        method: "POST",
        headers: {
          Authorization: "Bearer " + PAYSTACK_SECRET_KEY.value(),
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          email: request.auth.token.email,
          amount: amountNaira * 100,
          currency: "NGN",
          reference,
          metadata: { uid, purpose: "wallet_funding", platform: "TAAGC_VTU" },
        }),
      });
      const result = await response.json();
      if (!response.ok || result.status !== true || !result.data?.authorization_url) {
        await paymentRef.update({ status: "initialization_failed", providerResponse: result.message || "Paystack initialization failed", updatedAt: FieldValue.serverTimestamp() });
        throw new HttpsError("unavailable", "Payment initialization failed. No wallet funds were added.");
      }
      await paymentRef.update({
        status: "pending",
        accessCode: result.data.access_code,
        updatedAt: FieldValue.serverTimestamp(),
      });
      return { reference, authorizationUrl: result.data.authorization_url, accessCode: result.data.access_code };
    } catch (error) {
      if (error instanceof HttpsError) throw error;
      await paymentRef.update({ status: "initialization_failed", updatedAt: FieldValue.serverTimestamp() });
      throw new HttpsError("unavailable", "Payment service is temporarily unavailable.");
    }
  },
);

exports.verifyWalletTopUp = onCall(
  { region: REGION, secrets: [PAYSTACK_SECRET_KEY], enforceAppCheck: false },
  async (request) => {
    if (!request.auth) throw new HttpsError("unauthenticated", "Sign in to verify your payment.");
    if (request.auth.token.email_verified !== true) {
      throw new HttpsError("permission-denied", "Verify your email before funding your wallet.");
    }
    const reference = typeof request.data?.reference === "string" ? request.data.reference.trim() : "";
    if (!/^TAAGC_[a-f0-9]{32}$/.test(reference)) {
      throw new HttpsError("invalid-argument", "Invalid payment reference.");
    }
    const paymentRef = db.collection("walletPayments").doc(reference);
    const paymentSnap = await paymentRef.get();
    if (!paymentSnap.exists || paymentSnap.data().uid !== request.auth.uid) {
      throw new HttpsError("not-found", "Payment reference not found.");
    }
    const payment = paymentSnap.data();
    if (payment.status === "success") return { status: "success", reference, message: "Wallet was already credited." };
    const response = await fetch("https://api.paystack.co/transaction/verify/" + encodeURIComponent(reference), {
      headers: { Authorization: "Bearer " + PAYSTACK_SECRET_KEY.value() },
    });
    const result = await response.json();
    if (!response.ok || result.status !== true || !result.data) {
      throw new HttpsError("unavailable", "Unable to verify payment with Paystack.");
    }
    const verified = result.data;
    if (verified.status !== "success") {
      if (["failed", "abandoned"].includes(verified.status)) {
        await paymentRef.update({ status: verified.status, updatedAt: FieldValue.serverTimestamp() });
      }
      return { status: verified.status || "pending", reference, message: "Payment is not yet successful; wallet has not been credited." };
    }
    if (verified.reference !== reference || verified.currency !== "NGN"
        || verified.amount !== payment.amountMinor
        || verified.metadata?.uid !== request.auth.uid
        || verified.metadata?.purpose !== "wallet_funding") {
      await paymentRef.update({ status: "verification_mismatch", updatedAt: FieldValue.serverTimestamp() });
      throw new HttpsError("failed-precondition", "Payment details did not match the pending wallet funding request.");
    }
    const accountRef = db.collection("walletAccounts").doc(request.auth.uid);
    const entryRef = accountRef.collection("entries").doc(reference);
    await db.runTransaction(async (transaction) => {
      const [latestPayment, existingEntry, accountSnap] = await Promise.all([
        transaction.get(paymentRef), transaction.get(entryRef), transaction.get(accountRef),
      ]);
      if (latestPayment.data()?.status === "success" || existingEntry.exists) return;
      const account = accountSnap.exists ? accountSnap.data() : {};
      const balances = account.balances || {};
      const current = balances.NGN || {};
      const availableMinor = Number.isSafeInteger(current.availableMinor) ? current.availableMinor : 0;
      const reservedMinor = Number.isSafeInteger(current.reservedMinor) ? current.reservedMinor : 0;
      const next = availableMinor + payment.amountMinor;
      if (!Number.isSafeInteger(next)) throw new HttpsError("out-of-range", "Wallet balance limit reached.");
      transaction.set(accountRef, {
        status: "active",
        balances: { ...balances, NGN: { availableMinor: next, reservedMinor } },
        updatedAt: FieldValue.serverTimestamp(),
      }, { merge: true });
      transaction.create(entryRef, {
        type: "wallet_funding", status: "completed", currency: "NGN",
        amountMinor: payment.amountMinor, reference,
        provider: "paystack", createdAt: FieldValue.serverTimestamp(),
      });
      transaction.update(paymentRef, {
        status: "success", verifiedAt: FieldValue.serverTimestamp(),
        paystackTransactionId: String(verified.id), updatedAt: FieldValue.serverTimestamp(),
      });
    });
    return { status: "success", reference, amountMinor: payment.amountMinor, currency: "NGN", message: "Payment verified and wallet credited." };
  },
);

const ADMIN_REQUEST_STATUSES = new Set(["pending", "processing", "completed", "failed", "cancelled"]);

const STAFF_ROLES = new Set(["support", "operations", "admin"]);

function staffRoleFromClaims(claims = {}) {
  if (claims.super_admin === true) return "super_admin";
  if (claims.admin === true || claims.staffRole === "admin") return "admin";
  if (claims.staffRole === "operations") return "operations";
  if (claims.staffRole === "support") return "support";
  return null;
}

function requirePermission(request, permission) {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in to continue.");
  const role = staffRoleFromClaims(request.auth.token || {});
  const permissions = {
    support: ["requests:read", "support:reply"],
    operations: ["requests:read", "requests:update"],
    admin: ["requests:read", "requests:update", "staff:read", "support:reply", "withdrawals:read", "withdrawals:review", "pricing:read"],
    super_admin: ["requests:read", "requests:update", "staff:read", "staff:manage", "support:reply", "withdrawals:read", "withdrawals:review", "pricing:read", "pricing:manage"],
  };
  if (!role || !permissions[role].includes(permission)) {
    throw new HttpsError("permission-denied", "Your staff role does not permit this action.");
  }
  return role;
}

const PRICED_SERVICES = ["Airtime", "Mobile data", "Electricity", "TV subscriptions"];

function validateServicePricingRules(data) {
  if (!data || typeof data !== "object" || Array.isArray(data)) {
    throw new HttpsError("invalid-argument", "Service pricing rules are required.");
  }
  const keys = Object.keys(data).sort();
  if (keys.join("|") !== [...PRICED_SERVICES].sort().join("|")) {
    throw new HttpsError("invalid-argument", "Provide pricing rules for all four supported services.");
  }
  const rules = {};
  for (const service of PRICED_SERVICES) {
    const rule = data[service];
    if (!rule || typeof rule !== "object" || Array.isArray(rule)
        || Object.keys(rule).some((key) => !["markupBasisPoints", "fixedFeeMinor", "enabled"].includes(key))) {
      throw new HttpsError("invalid-argument", "Each service needs a valid pricing rule.");
    }
    const { markupBasisPoints, fixedFeeMinor, enabled } = rule;
    if (!Number.isSafeInteger(markupBasisPoints) || markupBasisPoints < 0 || markupBasisPoints > 5000
        || !Number.isSafeInteger(fixedFeeMinor) || fixedFeeMinor < 0 || fixedFeeMinor > 100000
        || typeof enabled !== "boolean") {
      throw new HttpsError("invalid-argument", "Markup, fixed fee, or enabled setting is outside the allowed range.");
    }
    rules[service] = { markupBasisPoints, fixedFeeMinor, enabled };
  }
  return rules;
}

function calculateCustomerPriceMinor(providerCostMinor, rule) {
  if (!Number.isSafeInteger(providerCostMinor) || providerCostMinor <= 0
      || !rule || !Number.isSafeInteger(rule.markupBasisPoints)
      || !Number.isSafeInteger(rule.fixedFeeMinor) || rule.enabled !== true) {
    throw new HttpsError("failed-precondition", "A valid active pricing rule and provider cost are required.");
  }
  const markedUp = Math.ceil(providerCostMinor * (10000 + rule.markupBasisPoints) / 10000);
  const total = markedUp + rule.fixedFeeMinor;
  if (!Number.isSafeInteger(total) || total <= providerCostMinor) {
    throw new HttpsError("failed-precondition", "The calculated customer price is invalid.");
  }
  return total;
}

exports.getAdminServicePricing = onCall(
  { region: REGION, enforceAppCheck: false },
  async (request) => {
    requirePermission(request, "pricing:read");
    const snap = await db.collection("platformConfig").doc("servicePricing").get();
    return {
      configured: snap.exists,
      currency: "NGN",
      rules: snap.exists ? (snap.data().rules || {}) : {},
      updatedAt: snap.exists && snap.data().updatedAt?.toDate
        ? snap.data().updatedAt.toDate().toISOString() : null,
    };
  },
);

exports.saveAdminServicePricing = onCall(
  { region: REGION, enforceAppCheck: false },
  async (request) => {
    requirePermission(request, "pricing:manage");
    const rules = validateServicePricingRules(request.data?.rules);
    await db.collection("platformConfig").doc("servicePricing").set({
      currency: "NGN",
      rules,
      status: "management_approved",
      updatedBy: request.auth.uid,
      updatedAt: FieldValue.serverTimestamp(),
    });
    return { saved: true, currency: "NGN", status: "management_approved", rules };
  },
);

function validateStaffAccess(data) {
  if (!data || typeof data !== "object" || Array.isArray(data)) {
    throw new HttpsError("invalid-argument", "A valid staff access request is required.");
  }
  const uid = typeof data.uid === "string" ? data.uid.trim() : "";
  const role = data.role === null || data.role === "" ? null : data.role;
  if (!uid || uid.length > 128) throw new HttpsError("invalid-argument", "Enter a valid Firebase user ID.");
  if (role !== null && !STAFF_ROLES.has(role)) {
    throw new HttpsError("invalid-argument", "Choose Support, Operations, Admin, or Remove access.");
  }
  return { uid, role };
}

exports.setStaffAccess = onCall(
  { region: REGION, enforceAppCheck: false },
  async (request) => {
    requirePermission(request, "staff:manage");
    const { uid, role } = validateStaffAccess(request.data);
    if (uid === request.auth.uid) throw new HttpsError("failed-precondition", "You cannot change your own staff access.");
    let user;
    try { user = await authAdmin.getUser(uid); }
    catch { throw new HttpsError("not-found", "No Firebase Auth user exists with that UID."); }
    if (user.customClaims?.super_admin === true) {
      throw new HttpsError("failed-precondition", "A super administrator cannot be changed through staff role management.");
    }
    const claims = { ...(user.customClaims || {}) };
    delete claims.admin;
    delete claims.super_admin;
    delete claims.staffRole;
    if (role) claims.staffRole = role;
    await authAdmin.setCustomUserClaims(uid, claims);
    const staffRef = db.collection("staff").doc(uid);
    if (role) {
      await staffRef.set({
        uid, email: user.email || null, displayName: user.displayName || null,
        role, active: true, updatedAt: FieldValue.serverTimestamp(),
        updatedBy: request.auth.uid,
      }, { merge: true });
    } else {
      await staffRef.set({
        uid, email: user.email || null, displayName: user.displayName || null,
        role: null, active: false, updatedAt: FieldValue.serverTimestamp(),
        updatedBy: request.auth.uid,
      }, { merge: true });
    }
    await db.collection("staffAudit").add({
      action: role ? "staff_role_assigned" : "staff_access_removed",
      targetUid: uid, role, actorUid: request.auth.uid,
      createdAt: FieldValue.serverTimestamp(),
    });
    return { uid, role, message: role ? "Staff role updated. Ask the user to sign in again." : "Staff access removed. Ask the user to sign in again." };
  },
);

exports.listStaffAccess = onCall(
  { region: REGION, enforceAppCheck: false },
  async (request) => {
    requirePermission(request, "staff:read");
    const snapshot = await db.collection("staff").orderBy("updatedAt", "desc").limit(100).get();
    return { staff: snapshot.docs.map((doc) => {
      const item = doc.data();
      return { uid: doc.id, email: item.email || null, displayName: item.displayName || null, role: item.role || null, active: item.active === true };
    }) };
  },
);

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
    requirePermission(request, "requests:read");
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
    requirePermission(request, "requests:update");
    const update = validateAdminStatusUpdate(request.data);
    const ref = db.collection("customers").doc(update.uid)
      .collection("serviceRequests").doc(update.requestId);
    const customerNotifications = db.collection("customers").doc(update.uid).collection("notifications");
    const notificationRef = customerNotifications.doc();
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
      const serviceName = current.service || "VTU";
      const message = serviceName + " request " + update.requestId
        + " status updated to " + update.status.replace(/_/g, " ") + "."
        + (update.note ? " Note: " + update.note : "");
      transaction.update(ref, {
        status: update.status,
        statusHistory: [...history, entry],
        updatedAt: FieldValue.serverTimestamp(),
        updatedBy: request.auth.uid,
      });
      transaction.create(notificationRef, {
        type: "service_request_status",
        title: "VTU request status updated",
        message,
        serviceRequestId: update.requestId,
        status: update.status,
        isRead: false,
        createdAt: FieldValue.serverTimestamp(),
      });
    });
    return { requestId: update.requestId, status: update.status, message: "Request status updated and customer notified." };
  },
);


function validateSupportReply(data) {
  if (!data || typeof data !== "object" || Array.isArray(data)) {
    throw new HttpsError("invalid-argument", "A valid support reply is required.");
  }
  const uid = typeof data.uid === "string" ? data.uid.trim() : "";
  const requestId = typeof data.requestId === "string" ? data.requestId.trim() : "";
  const response = typeof data.response === "string" ? data.response.trim() : "";
  if (!uid || uid.length > 128 || !requestId || requestId.length > 150) {
    throw new HttpsError("invalid-argument", "Customer and support request reference are required.");
  }
  if (response.length < 2 || response.length > 2000) {
    throw new HttpsError("invalid-argument", "Reply must be 2–2,000 characters.");
  }
  return { uid, requestId, response };
}

exports.listAdminSupportRequests = onCall(
  { region: REGION, enforceAppCheck: false },
  async (request) => {
    requirePermission(request, "requests:read");
    const snapshot = await db.collectionGroup("supportRequests")
      .orderBy("createdAt", "desc").limit(100).get();
    const items = snapshot.docs.map((doc) => {
      const item = doc.data();
      return {
        requestId: doc.id,
        uid: doc.ref.parent.parent.id,
        email: item.email || null,
        category: item.category || null,
        subject: item.subject || null,
        message: item.message || null,
        status: item.status || "open",
        response: item.response || null,
        createdAt: item.createdAt?.toDate ? item.createdAt.toDate().toISOString() : null,
      };
    });
    return { requests: items };
  },
);

exports.replyAdminSupportRequest = onCall(
  { region: REGION, enforceAppCheck: false },
  async (request) => {
    requirePermission(request, "support:reply");
    const { uid, requestId, response } = validateSupportReply(request.data);
    const ref = db.collection("customers").doc(uid).collection("supportRequests").doc(requestId);
    const snap = await ref.get();
    if (!snap.exists) throw new HttpsError("not-found", "Support request not found.");
    await ref.update({
      response,
      status: "answered",
      respondedAt: FieldValue.serverTimestamp(),
      respondedBy: request.auth.uid,
      updatedAt: FieldValue.serverTimestamp(),
    });
    await db.collection("customers").doc(uid).collection("notifications").add({
      type: "support_reply",
      title: "TAAGC Support replied",
      message: response,
      supportRequestId: requestId,
      isRead: false,
      createdAt: FieldValue.serverTimestamp(),
    });
    return { requestId, status: "answered", message: "Support reply sent to customer." };
  },
);


const WITHDRAWAL_MIN_MINOR = 10000;
const WITHDRAWAL_MAX_MINOR = 100000000;

exports.createWalletWithdrawalRequest = onCall(
  { region: REGION, enforceAppCheck: false },
  async (request) => {
    if (!request.auth) throw new HttpsError("unauthenticated", "Sign in to request a withdrawal.");
    if (request.auth.token.email_verified !== true) {
      throw new HttpsError("permission-denied", "Verify your email before requesting a withdrawal.");
    }
    const amountNaira = Number(request.data?.amountNaira);
    const bankName = typeof request.data?.bankName === "string" ? request.data.bankName.trim() : "";
    const accountName = typeof request.data?.accountName === "string" ? request.data.accountName.trim() : "";
    const accountNumber = typeof request.data?.accountNumber === "string" ? request.data.accountNumber.trim() : "";
    if (!Number.isSafeInteger(amountNaira) || amountNaira * 100 < WITHDRAWAL_MIN_MINOR
        || amountNaira * 100 > WITHDRAWAL_MAX_MINOR) {
      throw new HttpsError("invalid-argument", "Withdrawal must be between ₦100 and ₦1,000,000.");
    }
    if (bankName.length < 2 || bankName.length > 80
        || accountName.length < 2 || accountName.length > 100
        || !/^[0-9]{10}$/.test(accountNumber)) {
      throw new HttpsError("invalid-argument", "Enter a bank name, account name and valid 10-digit account number.");
    }
    const uid = request.auth.uid;
    const amountMinor = amountNaira * 100;
    const accountRef = db.collection("walletAccounts").doc(uid);
    const withdrawalRef = db.collection("walletWithdrawals").doc();
    const entryRef = accountRef.collection("entries").doc("withdrawal_" + withdrawalRef.id);
    await db.runTransaction(async (transaction) => {
      const accountSnap = await transaction.get(accountRef);
      if (!accountSnap.exists) throw new HttpsError("failed-precondition", "Your wallet is not funded yet.");
      const account = accountSnap.data();
      const balances = account.balances || {};
      const ngn = balances.NGN || {};
      const availableMinor = Number.isSafeInteger(ngn.availableMinor) ? ngn.availableMinor : 0;
      const reservedMinor = Number.isSafeInteger(ngn.reservedMinor) ? ngn.reservedMinor : 0;
      if (availableMinor < amountMinor) throw new HttpsError("failed-precondition", "Insufficient available wallet balance.");
      transaction.update(accountRef, {
        "balances.NGN.availableMinor": availableMinor - amountMinor,
        "balances.NGN.reservedMinor": reservedMinor + amountMinor,
        updatedAt: FieldValue.serverTimestamp(),
      });
      transaction.create(withdrawalRef, {
        uid, amountMinor, currency: "NGN", bankName, accountName, accountNumber,
        status: "pending_review", createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      });
      transaction.create(entryRef, {
        type: "withdrawal_reservation", status: "pending_review", currency: "NGN",
        amountMinor: -amountMinor, reference: withdrawalRef.id,
        createdAt: FieldValue.serverTimestamp(),
      });
    });
    return { requestId: withdrawalRef.id, status: "pending_review", message: "Withdrawal request submitted for review. No bank transfer has been made." };
  },
);


exports.listMyWalletWithdrawals = onCall(
  { region: REGION, enforceAppCheck: false },
  async (request) => {
    if (!request.auth) throw new HttpsError("unauthenticated", "Sign in to view withdrawal history.");
    if (request.auth.token.email_verified !== true) {
      throw new HttpsError("permission-denied", "Verify your email to view withdrawal history.");
    }
    const snapshot = await db.collection("walletWithdrawals")
      .where("uid", "==", request.auth.uid)
      .limit(50).get();
    const docs = snapshot.docs.sort((a, b) =>
      (b.data().createdAt?.toMillis?.() || 0) - (a.data().createdAt?.toMillis?.() || 0)
    );
    return { requests: docs.map((doc) => {
      const item = doc.data();
      return {
        requestId: doc.id,
        amountMinor: item.amountMinor,
        currency: item.currency || "NGN",
        bankName: item.bankName || null,
        status: item.status || "pending_review",
        reviewNote: item.reviewNote || null,
        createdAt: item.createdAt?.toDate ? item.createdAt.toDate().toISOString() : null,
        reviewedAt: item.reviewedAt?.toDate ? item.reviewedAt.toDate().toISOString() : null,
      };
    }) };
  },
);

exports.listAdminWalletWithdrawals = onCall(
  { region: REGION, enforceAppCheck: false },
  async (request) => {
    requirePermission(request, "withdrawals:read");
    const snapshot = await db.collection("walletWithdrawals").orderBy("createdAt", "desc").limit(100).get();
    return { requests: snapshot.docs.map((doc) => {
      const item = doc.data();
      return {
        requestId: doc.id, uid: item.uid, amountMinor: item.amountMinor,
        currency: item.currency || "NGN", bankName: item.bankName,
        accountName: item.accountName, accountNumber: item.accountNumber,
        status: item.status,
        createdAt: item.createdAt?.toDate ? item.createdAt.toDate().toISOString() : null,
      };
    }) };
  },
);

exports.reviewAdminWalletWithdrawal = onCall(
  { region: REGION, enforceAppCheck: false },
  async (request) => {
    requirePermission(request, "withdrawals:review");
    const requestId = typeof request.data?.requestId === "string" ? request.data.requestId.trim() : "";
    const decision = typeof request.data?.decision === "string" ? request.data.decision.trim() : "";
    const note = typeof request.data?.note === "string" ? request.data.note.trim() : "";
    if (!requestId || requestId.length > 150 || !["approve", "reject"].includes(decision) || note.length > 500) {
      throw new HttpsError("invalid-argument", "A valid withdrawal reference and approve/reject decision are required.");
    }
    const withdrawalRef = db.collection("walletWithdrawals").doc(requestId);
    await db.runTransaction(async (transaction) => {
      const withdrawalSnap = await transaction.get(withdrawalRef);
      if (!withdrawalSnap.exists) throw new HttpsError("not-found", "Withdrawal request not found.");
      const withdrawal = withdrawalSnap.data();
      if (withdrawal.status !== "pending_review") {
        throw new HttpsError("failed-precondition", "This withdrawal has already been reviewed.");
      }
      const accountRef = db.collection("walletAccounts").doc(withdrawal.uid);
      const accountSnap = await transaction.get(accountRef);
      if (!accountSnap.exists) throw new HttpsError("failed-precondition", "Wallet account not found.");
      if (decision === "reject") {
        const account = accountSnap.data();
        const balances = account.balances || {};
        const ngn = balances.NGN || {};
        const availableMinor = Number.isSafeInteger(ngn.availableMinor) ? ngn.availableMinor : 0;
        const reservedMinor = Number.isSafeInteger(ngn.reservedMinor) ? ngn.reservedMinor : 0;
        if (reservedMinor < withdrawal.amountMinor) throw new HttpsError("failed-precondition", "Reserved balance is inconsistent; manual reconciliation is required.");
        transaction.update(accountRef, {
          "balances.NGN.availableMinor": availableMinor + withdrawal.amountMinor,
          "balances.NGN.reservedMinor": reservedMinor - withdrawal.amountMinor,
          updatedAt: FieldValue.serverTimestamp(),
        });
        transaction.create(accountRef.collection("entries").doc("release_" + requestId), {
          type: "withdrawal_released", status: "completed", currency: "NGN",
          amountMinor: withdrawal.amountMinor, reference: requestId,
          createdAt: FieldValue.serverTimestamp(),
        });
      }
      transaction.update(withdrawalRef, {
        status: decision === "approve" ? "approved_pending_payout" : "rejected",
        reviewNote: note, reviewedBy: request.auth.uid,
        reviewedAt: FieldValue.serverTimestamp(), updatedAt: FieldValue.serverTimestamp(),
      });
      transaction.create(db.collection("customers").doc(withdrawal.uid).collection("notifications").doc(), {
        type: "wallet_withdrawal_update",
        title: decision === "approve" ? "Withdrawal approved for payout" : "Withdrawal request rejected",
        message: decision === "approve"
          ? "Your withdrawal request is approved for payout processing. A bank transfer has not yet been confirmed."
          : "Your withdrawal request was rejected and reserved funds have been returned to your available wallet balance.",
        withdrawalRequestId: requestId, isRead: false, createdAt: FieldValue.serverTimestamp(),
      });
    });
    return { requestId, status: decision === "approve" ? "approved_pending_payout" : "rejected" };
  },
);


exports.completeAdminWalletWithdrawal = onCall(
  { region: REGION, enforceAppCheck: false },
  async (request) => {
    requirePermission(request, "withdrawals:review");
    const requestId = typeof request.data?.requestId === "string" ? request.data.requestId.trim() : "";
    const outcome = typeof request.data?.outcome === "string" ? request.data.outcome.trim() : "";
    const transferReference = typeof request.data?.transferReference === "string"
      ? request.data.transferReference.trim() : "";
    const note = typeof request.data?.note === "string" ? request.data.note.trim() : "";
    if (!requestId || requestId.length > 150 || !["paid", "failed"].includes(outcome)
        || transferReference.length > 120 || note.length > 500
        || (outcome === "paid" && transferReference.length < 3)) {
      throw new HttpsError("invalid-argument",
        "Provide a valid request, payout result, and transfer reference for completed payments.");
    }
    const withdrawalRef = db.collection("walletWithdrawals").doc(requestId);
    await db.runTransaction(async (transaction) => {
      const withdrawalSnap = await transaction.get(withdrawalRef);
      if (!withdrawalSnap.exists) throw new HttpsError("not-found", "Withdrawal request not found.");
      const withdrawal = withdrawalSnap.data();
      if (withdrawal.status !== "approved_pending_payout") {
        throw new HttpsError("failed-precondition", "Only approved withdrawals awaiting payout can be settled.");
      }
      if (!Number.isSafeInteger(withdrawal.amountMinor) || withdrawal.amountMinor <= 0
          || typeof withdrawal.uid !== "string" || !withdrawal.uid) {
        throw new HttpsError("failed-precondition", "Withdrawal data is invalid; manual reconciliation is required.");
      }
      const accountRef = db.collection("walletAccounts").doc(withdrawal.uid);
      const accountSnap = await transaction.get(accountRef);
      if (!accountSnap.exists) throw new HttpsError("failed-precondition", "Wallet account not found.");
      const account = accountSnap.data();
      const ngn = account.balances?.NGN || {};
      const availableMinor = Number.isSafeInteger(ngn.availableMinor) ? ngn.availableMinor : 0;
      const reservedMinor = Number.isSafeInteger(ngn.reservedMinor) ? ngn.reservedMinor : 0;
      if (reservedMinor < withdrawal.amountMinor) {
        throw new HttpsError("failed-precondition", "Reserved balance is inconsistent; manual reconciliation is required.");
      }
      const failed = outcome === "failed";
      transaction.update(accountRef, {
        "balances.NGN.availableMinor": failed ? availableMinor + withdrawal.amountMinor : availableMinor,
        "balances.NGN.reservedMinor": reservedMinor - withdrawal.amountMinor,
        updatedAt: FieldValue.serverTimestamp(),
      });
      transaction.create(accountRef.collection("entries").doc((failed ? "payout_failed_" : "payout_paid_") + requestId), {
        type: failed ? "withdrawal_payout_failed_release" : "withdrawal_paid",
        status: failed ? "released" : "completed",
        currency: "NGN",
        amountMinor: failed ? withdrawal.amountMinor : -withdrawal.amountMinor,
        reference: requestId,
        transferReference: failed ? null : transferReference,
        createdAt: FieldValue.serverTimestamp(),
      });
      transaction.update(withdrawalRef, {
        status: failed ? "payout_failed" : "paid",
        payoutNote: note,
        transferReference: failed ? null : transferReference,
        payoutCompletedBy: request.auth.uid,
        payoutCompletedAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      });
      transaction.create(db.collection("customers").doc(withdrawal.uid).collection("notifications").doc(), {
        type: "wallet_withdrawal_update",
        title: failed ? "Withdrawal payout failed" : "Withdrawal paid",
        message: failed
          ? "The bank payout could not be completed. Reserved funds have been returned to your available wallet balance."
          : "Your withdrawal has been marked paid. Transfer reference: " + transferReference,
        withdrawalRequestId: requestId,
        isRead: false,
        createdAt: FieldValue.serverTimestamp(),
      });
    });
    return { requestId, status: outcome === "paid" ? "paid" : "payout_failed" };
  },
);


// VTU.ng catalogue reads. Secret keys stay in Firebase Functions Secret Manager.
// A vtu_sk_test_ key can only reach sandbox; a vtu_sk_live_ key can only reach live.
const VTU_NG_DATA_NETWORKS = new Set(["mtn", "airtel", "glo", "t2mobile", "smile"]);

function getVtuNgApiConfig(apiKey, allowLive = false) {
  if (typeof apiKey !== "string") {
    throw new HttpsError("failed-precondition", "VTU.ng API key is not configured.");
  }
  const key = apiKey.trim();
  if (key.startsWith("vtu_sk_test_")) {
    return { baseUrl: "https://sandbox.vtu.ng/v1", environment: "sandbox" };
  }
  if (key.startsWith("vtu_sk_live_")) {
    if (allowLive !== true) {
      throw new HttpsError("failed-precondition", "Live VTU processing is disabled. Sandbox remains the default until production approval.");
    }
    return { baseUrl: "https://api.vtu.ng/v1", environment: "live" };
  }
  throw new HttpsError("failed-precondition", "VTU.ng API key format is invalid. Configure a secret test or live key.");
}

function validateVtuNgDataNetwork(value) {
  const network = typeof value === "string" ? value.trim().toLowerCase() : "";
  if (!VTU_NG_DATA_NETWORKS.has(network)) {
    throw new HttpsError("invalid-argument", "Choose a supported data network.");
  }
  return network;
}

async function getVtuNgReadData(path, cacheKey) {
  const apiKey = VTU_NG_API_KEY.value();
  const config = getVtuNgApiConfig(apiKey, VTU_NG_LIVE_ENABLED.value());
  const cacheRef = db.collection("providerCache").doc("vtu_ng_" + config.environment + "_" + cacheKey);
  const cached = await cacheRef.get();
  if (cached.exists) {
    const item = cached.data();
    if (item.expiresAt?.toMillis && item.expiresAt.toMillis() > Date.now()) {
      return { data: item.data, environment: config.environment, cached: true };
    }
  }

  let response;
  try {
    response = await fetch(config.baseUrl + path, {
      method: "GET",
      headers: { Authorization: "Bearer " + apiKey, Accept: "application/json" },
      signal: AbortSignal.timeout(8000),
    });
  } catch {
    throw new HttpsError("unavailable", "VTU.ng is temporarily unreachable. Please try again.");
  }
  let payload;
  try { payload = await response.json(); }
  catch { throw new HttpsError("unavailable", "VTU.ng returned an unreadable response."); }
  if (!response.ok) {
    const code = payload?.error?.code || "provider_error";
    const message = code === "invalid_scope"
      ? "The VTU.ng API key needs the bills:read permission."
      : code === "authentication_failed" || code === "authentication_required"
        ? "VTU.ng rejected the configured API key."
        : "VTU.ng could not provide the requested catalogue.";
    throw new HttpsError("unavailable", message, { providerCode: code, httpStatus: response.status });
  }
  if (!Object.prototype.hasOwnProperty.call(payload || {}, "data")) {
    throw new HttpsError("unavailable", "VTU.ng catalogue response is missing its data field.");
  }
  await cacheRef.set({
    data: payload.data,
    environment: config.environment,
    fetchedAt: FieldValue.serverTimestamp(),
    expiresAt: Timestamp.fromMillis(Date.now() + 10 * 60 * 1000),
  });
  return { data: payload.data, environment: config.environment, cached: false };
}

function requireVerifiedCustomer(request) {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in to continue.");
  if (request.auth.token.email_verified !== true) {
    throw new HttpsError("permission-denied", "Verify your email before accessing VTU services.");
  }
}

exports.getVtuNgCatalog = onCall(
  { region: REGION, secrets: [VTU_NG_API_KEY], enforceAppCheck: false },
  async (request) => {
    requireVerifiedCustomer(request);
    const result = await getVtuNgReadData("/bills/catalog", "catalog");
    return { catalog: result.data, environment: result.environment, cached: result.cached };
  },
);

exports.getVtuNgDataPlans = onCall(
  { region: REGION, secrets: [VTU_NG_API_KEY], enforceAppCheck: false },
  async (request) => {
    requireVerifiedCustomer(request);
    const network = validateVtuNgDataNetwork(request.data?.network);
    const result = await getVtuNgReadData(
      "/bills/data-plans?network=" + encodeURIComponent(network),
      "data_plans_" + network,
    );
    return { network, plans: result.data, environment: result.environment, cached: result.cached };
  },
);

exports._test = { validateServiceRequest, validateAdminStatusUpdate, validateStaffAccess, validateSupportReply, staffRoleFromClaims, getVtuNgApiConfig, validateVtuNgDataNetwork, validateServicePricingRules, calculateCustomerPriceMinor };


// Paystack webhook: authenticate the exact raw request body before processing events.
// This complements the customer-return verification flow so delayed browser returns do not
// leave successful payments uncredited. The Firestore ledger write is idempotent by reference.
exports.paystackWebhook = onRequest(
  { region: REGION, secrets: [PAYSTACK_SECRET_KEY], cors: false },
  async (req, res) => {
    if (req.method !== "POST") {
      res.set("Allow", "POST").status(405).send("Method not allowed");
      return;
    }
    const signature = req.get("x-paystack-signature") || "";
    const rawBody = req.rawBody;
    if (!Buffer.isBuffer(rawBody) || !signature) {
      res.status(400).send("Invalid webhook request");
      return;
    }
    const expected = crypto.createHmac("sha512", PAYSTACK_SECRET_KEY.value())
      .update(rawBody)
      .digest("hex");
    const suppliedBuffer = Buffer.from(signature, "hex");
    const expectedBuffer = Buffer.from(expected, "hex");
    if (suppliedBuffer.length !== expectedBuffer.length
        || !crypto.timingSafeEqual(suppliedBuffer, expectedBuffer)) {
      res.status(401).send("Invalid signature");
      return;
    }

    const event = req.body;
    if (!event || event.event !== "charge.success" || !event.data) {
      res.status(200).send("Event ignored");
      return;
    }

    const charge = event.data;
    const reference = typeof charge.reference === "string" ? charge.reference : "";
    if (!/^TAAGC_[a-f0-9]{32}$/.test(reference)) {
      res.status(200).send("Unknown reference");
      return;
    }

    try {
      const paymentRef = db.collection("walletPayments").doc(reference);
      const paymentSnap = await paymentRef.get();
      if (!paymentSnap.exists) {
        res.status(200).send("Payment not found");
        return;
      }
      const payment = paymentSnap.data();
      if (payment.provider !== "paystack"
          || charge.status !== "success"
          || charge.reference !== reference
          || charge.currency !== "NGN"
          || charge.amount !== payment.amountMinor
          || charge.metadata?.uid !== payment.uid
          || charge.metadata?.purpose !== "wallet_funding") {
        await paymentRef.update({
          status: "verification_mismatch",
          updatedAt: FieldValue.serverTimestamp(),
        });
        res.status(200).send("Payment details mismatch");
        return;
      }

      const accountRef = db.collection("walletAccounts").doc(payment.uid);
      const entryRef = accountRef.collection("entries").doc(reference);
      await db.runTransaction(async (transaction) => {
        const [latestPayment, existingEntry, accountSnap] = await Promise.all([
          transaction.get(paymentRef),
          transaction.get(entryRef),
          transaction.get(accountRef),
        ]);
        if (!latestPayment.exists) return;
        const latestStatus = latestPayment.data().status;
        if (latestStatus === "success" || existingEntry.exists) return;
        if (!["pending", "initializing"].includes(latestStatus)) return;

        const account = accountSnap.exists ? accountSnap.data() : {};
        const balances = account.balances || {};
        const current = balances.NGN || {};
        const availableMinor = Number.isSafeInteger(current.availableMinor) ? current.availableMinor : 0;
        const reservedMinor = Number.isSafeInteger(current.reservedMinor) ? current.reservedMinor : 0;
        const next = availableMinor + payment.amountMinor;
        if (!Number.isSafeInteger(next)) throw new Error("Wallet balance limit reached");

        transaction.set(accountRef, {
          status: "active",
          balances: { ...balances, NGN: { availableMinor: next, reservedMinor } },
          updatedAt: FieldValue.serverTimestamp(),
        }, { merge: true });
        transaction.create(entryRef, {
          type: "wallet_funding",
          status: "completed",
          currency: "NGN",
          amountMinor: payment.amountMinor,
          reference,
          provider: "paystack",
          createdAt: FieldValue.serverTimestamp(),
        });
        transaction.update(paymentRef, {
          status: "success",
          verifiedAt: FieldValue.serverTimestamp(),
          paystackTransactionId: String(charge.id || ""),
          updatedAt: FieldValue.serverTimestamp(),
        });
      });
      res.status(200).send("Webhook processed");
    } catch (error) {
      console.error("Paystack webhook processing failed", error);
      res.status(500).send("Webhook processing failed");
    }
  },
);
