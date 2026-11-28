"use strict";

const INACTIVITY_LIMIT_MS = 7 * 24 * 60 * 60 * 1000;

function isInactiveGuest(user, cutoff) {
  const providers = user.providerData;
  if (!Array.isArray(providers) || providers.length !== 0 ||
      user.email || user.phoneNumber || user.displayName || user.photoURL ||
      user.disabled || user.multiFactor?.enrolledFactors?.length ||
      Object.keys(user.customClaims ?? {}).length !== 0) {
    return false;
  }

  const metadata = user.metadata ?? {};
  if (!metadata.creationTime) return false;
  const activity = [metadata.creationTime, metadata.lastSignInTime, metadata.lastRefreshTime]
    .filter(Boolean)
    .map(value => Date.parse(value));
  return activity.every(time => Number.isFinite(time) && time <= cutoff);
}

async function cleanUpAnonymousAccounts(auth, now = Date.now()) {
  const cutoff = now - INACTIVITY_LIMIT_MS;
  let deleted = 0;
  let pageToken;

  do {
    const page = await auth.listUsers(1000, pageToken);
    for (const user of page.users) {
      if (!isInactiveGuest(user, cutoff)) continue;
      try {
        // Recheck before deleting in case the guest signed in or linked a provider.
        const current = await auth.getUser(user.uid);
        if (!isInactiveGuest(current, cutoff)) continue;
        // Individual deletions emit Auth deletion events for existing data cleanup.
        await auth.deleteUser(user.uid);
        deleted++;
      } catch (error) {
        if (error.code !== "auth/user-not-found") throw error;
      }
    }
    pageToken = page.pageToken;
  } while (pageToken);

  return deleted;
}

module.exports = { cleanUpAnonymousAccounts };
