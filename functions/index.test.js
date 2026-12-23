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
  }), { code: "invalid-argument" });
});
