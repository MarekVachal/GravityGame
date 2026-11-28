"use strict";

const assert = require("node:assert/strict");
const { test } = require("node:test");
const { cleanUpAnonymousAccounts } = require("./anonymous-account-cleanup");

test("deletes only guests inactive for 7 days across all pages", async () => {
  const now = Date.parse("2026-11-24T12:00:00Z");
  const guest = uid => ({
    uid,
    providerData: [],
    metadata: { creationTime: "2026-11-17T12:00:00Z" },
  });
  const active = { ...guest("active"), metadata: {
    ...guest("active").metadata,
    lastRefreshTime: "2026-11-17T12:00:01Z",
  } };
  const registered = uid => ({ ...guest(uid), providerData: [{ providerId: "google.com" }] });
  const deleted = [];
  const auth = {
    listUsers: async (_, token) => token
      ? { users: [guest("second-page")] }
      : { users: [guest("boundary"), active, registered("registered"), guest("just-linked")], pageToken: "next" },
    getUser: async uid => uid === "just-linked" ? registered(uid) : guest(uid),
    deleteUser: async uid => { deleted.push(uid); },
  };

  assert.equal(await cleanUpAnonymousAccounts(auth, now), 2);
  assert.deepEqual(deleted, ["boundary", "second-page"]);
});
