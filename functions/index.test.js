const test = require("node:test");
const assert = require("node:assert/strict");
const { _test } = require("./index");

test("accepts a valid airtime request", () => {
  assert.deepEqual(_test.validateServiceRequest({
    service: "Airtime",
    recipient: "08012345678",
    amount: 100,
    network: "MTN",
  }), {
    service: "Airtime",
    recipient: "08012345678",
    amount: 100,
    network: "MTN",
    provider: null,
    meterType: null,
  });
});

test("rejects unknown services", () => {
  assert.throws(() => _test.validateServiceRequest({
    service: "Crypto",
    recipient: "08012345678",
    amount: 100,
  }), { code: "invalid-argument" });
});

test("rejects invalid amounts", () => {
  assert.throws(() => _test.validateServiceRequest({
    service: "Electricity",
    recipient: "123456789",
    amount: 0,
  }), { code: "invalid-argument" });
});

test("requires a network for mobile services", () => {
  assert.throws(() => _test.validateServiceRequest({
    service: "Mobile data",
    recipient: "08012345678",
    amount: 500,
  }), { code: "invalid-argument" });
});

test("rejects non-numeric recipient identifiers", () => {
  assert.throws(() => _test.validateServiceRequest({
    service: "TV subscriptions",
    recipient: "ABC123456",
    amount: 1000,
    provider: "DStv",
    meterType: "",
  }), { code: "invalid-argument" });
});


test("accepts an electricity request with a valid meter type", () => {
  assert.deepEqual(_test.validateServiceRequest({
    service: "Electricity",
    recipient: "1234567890123",
    amount: 2500,
    network: "",
    provider: "",
    meterType: "Prepaid",
  }), {
    service: "Electricity",
    recipient: "1234567890123",
    amount: 2500,
    network: null,
    provider: null,
    meterType: "Prepaid",
  });
});

test("accepts a TV subscription request with an allowlisted provider", () => {
  assert.deepEqual(_test.validateServiceRequest({
    service: "TV subscriptions",
    recipient: "123456789012",
    amount: 5000,
    network: "",
    provider: "GOtv",
    meterType: "",
  }), {
    service: "TV subscriptions",
    recipient: "123456789012",
    amount: 5000,
    network: null,
    provider: "GOtv",
    meterType: null,
  });
});

test("rejects unsupported TV providers", () => {
  assert.throws(() => _test.validateServiceRequest({
    service: "TV subscriptions",
    recipient: "123456789012",
    amount: 5000,
    network: "",
    provider: "Unknown TV",
    meterType: "",
  }), { code: "invalid-argument" });
});

test("rejects electricity requests without a valid meter type", () => {
  assert.throws(() => _test.validateServiceRequest({
    service: "Electricity",
    recipient: "1234567890123",
    amount: 1500,
    network: "",
    provider: "",
    meterType: "Unknown",
  }), { code: "invalid-argument" });
});

test("accepts an allowlisted admin status update", () => {
  assert.deepEqual(_test.validateAdminStatusUpdate({
    uid: "customer-123",
    requestId: "request-456",
    status: "processing",
    note: "Being reviewed",
  }), {
    uid: "customer-123",
    requestId: "request-456",
    status: "processing",
    note: "Being reviewed",
  });
});

test("rejects unsupported admin request statuses", () => {
  assert.throws(() => _test.validateAdminStatusUpdate({
    uid: "customer-123",
    requestId: "request-456",
    status: "paid",
  }), { code: "invalid-argument" });
});

test("rejects oversized admin status notes", () => {
  assert.throws(() => _test.validateAdminStatusUpdate({
    uid: "customer-123",
    requestId: "request-456",
    status: "completed",
    note: "x".repeat(501),
  }), { code: "invalid-argument" });
});


test("accepts supported staff roles", () => {
  assert.deepEqual(_test.validateStaffAccess({ uid: "staff-user-1", role: "operations" }), {
    uid: "staff-user-1",
    role: "operations",
  });
});

test("allows explicit removal of staff access", () => {
  assert.deepEqual(_test.validateStaffAccess({ uid: "staff-user-1", role: null }), {
    uid: "staff-user-1",
    role: null,
  });
});

test("rejects unsupported staff roles", () => {
  assert.throws(() => _test.validateStaffAccess({ uid: "staff-user-1", role: "owner" }), {
    code: "invalid-argument",
  });
});

test("resolves staff permissions from trusted custom claims", () => {
  assert.equal(_test.staffRoleFromClaims({ staffRole: "support" }), "support");
  assert.equal(_test.staffRoleFromClaims({ staffRole: "operations" }), "operations");
  assert.equal(_test.staffRoleFromClaims({ admin: true }), "admin");
  assert.equal(_test.staffRoleFromClaims({ super_admin: true }), "super_admin");
  assert.equal(_test.staffRoleFromClaims({}), null);
});


test("maps VTU.ng sandbox keys to the sandbox API only", () => {
  assert.deepEqual(_test.getVtuNgApiConfig("vtu_sk_test_example"), {
    baseUrl: "https://sandbox.vtu.ng/v1",
    environment: "sandbox",
  });
});

test("blocks VTU.ng live keys unless live mode is explicitly enabled", () => {
  assert.throws(() => _test.getVtuNgApiConfig("vtu_sk_live_example"), {
    code: "failed-precondition",
  });
  assert.deepEqual(_test.getVtuNgApiConfig("vtu_sk_live_example", true), {
    baseUrl: "https://api.vtu.ng/v1",
    environment: "live",
  });
});

test("rejects invalid VTU.ng key prefixes", () => {
  assert.throws(() => _test.getVtuNgApiConfig("not-a-vtu-key"), {
    code: "failed-precondition",
  });
});

test("accepts supported VTU.ng data networks", () => {
  for (const network of ["mtn", "airtel", "glo", "t2mobile", "smile"]) {
    assert.equal(_test.validateVtuNgDataNetwork(network.toUpperCase()), network);
  }
});

test("rejects unsupported VTU.ng data networks", () => {
  assert.throws(() => _test.validateVtuNgDataNetwork("unknown"), {
    code: "invalid-argument",
  });
});

const validPricingRules = {
  "Airtime": { markupBasisPoints: 500, fixedFeeMinor: 100, enabled: true },
  "Mobile data": { markupBasisPoints: 300, fixedFeeMinor: 50, enabled: true },
  "Electricity": { markupBasisPoints: 250, fixedFeeMinor: 100, enabled: false },
  "TV subscriptions": { markupBasisPoints: 400, fixedFeeMinor: 100, enabled: true },
};

test("accepts complete management pricing rules for all VTU services", () => {
  assert.deepEqual(_test.validateServicePricingRules(validPricingRules), validPricingRules);
});

test("rejects incomplete or unexpected service pricing rules", () => {
  const incomplete = { ...validPricingRules };
  delete incomplete["Airtime"];
  assert.throws(() => _test.validateServicePricingRules(incomplete), {
    code: "invalid-argument",
  });
});

test("rejects pricing values outside the configured limits", () => {
  const invalid = {
    ...validPricingRules,
    "Airtime": { markupBasisPoints: 5001, fixedFeeMinor: 100, enabled: true },
  };
  assert.throws(() => _test.validateServicePricingRules(invalid), {
    code: "invalid-argument",
  });
});

test("calculates customer price using provider cost, markup and fixed fee in kobo", () => {
  assert.equal(_test.calculateCustomerPriceMinor(10000, validPricingRules["Airtime"]), 10600);
});

test("refuses to calculate customer price when service pricing is disabled", () => {
  assert.throws(() => _test.calculateCustomerPriceMinor(10000, validPricingRules["Electricity"]), {
    code: "failed-precondition",
  });
});
