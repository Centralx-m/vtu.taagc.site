const { initializeApp } = require("firebase-admin/app");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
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
    });

    return {
      requestId: ref.id,
      status: "received_test_request",
      message: "Test request recorded. No payment was taken and no provider was contacted.",
    };
  },
);

exports._test = { validateServiceRequest };
