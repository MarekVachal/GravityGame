"use strict";

const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore } = require("firebase-admin/firestore");
const { getDatabaseWithUrl } = require("firebase-admin/database");
const { getMessaging } = require("firebase-admin/messaging");
const { region } = require("firebase-functions/v1");
const { onValueUpdated } = require("firebase-functions/v2/database");
const { HttpsError, onCall } = require("firebase-functions/v2/https");
const { onSchedule } = require("firebase-functions/v2/scheduler");
const { defineString } = require("firebase-functions/params");
const { cleanUpAnonymousAccounts } = require("./anonymous-account-cleanup");
const { notifyOpponentFound } = require("./opponent-found");
const { collectGlobalStatistics, collectAchievements, cacheStatistics } = require("./global-statistics");

initializeApp(); // Runtime identity (ADC); no private key file.
const databaseInstance = defineString("MATCH_DATABASE_INSTANCE");
const databaseRegion = defineString("MATCH_DATABASE_REGION");

const battleFields = ["result", "turn", "myShipLost", "enemyShipDestroyed", "gameType"];
const empireFields = ["planetsCount", "turns", "technologies.ROCKET_SCIENCE.state", "technologies.SPACE_TRAVELLING.state"];

const loadGlobalStatistics = cacheStatistics(() => {
  const firestore = getFirestore();
  return collectGlobalStatistics({
    listUsers: (limit, pageToken) => getAuth().listUsers(limit, pageToken),
    streamEmpires: () => firestore.collection("empires").select(...empireFields).stream(),
    streamBattles: () => firestore.collectionGroup("battleResults")
      .select(...battleFields).stream(),
  });
}, 5 * 60 * 1000);

exports.getGlobalStatistics = onCall(
  { region: "us-central1", maxInstances: 2 },
  async request => {
    if (!request.auth) throw new HttpsError("unauthenticated", "Sign in to view statistics.");
    if (request.data?.scope === "achievements") {
      const firestore = getFirestore();
      const uid = request.auth.uid;
      const results = firestore.collection("users").doc(uid).collection("battleResults");
      const [empire] = await firestore.getAll(firestore.collection("empires").doc(uid), { fieldMask: empireFields });
      const achievements = await collectAchievements(
        () => results.select(...battleFields).stream(),
        empire.data(),
      );
      return { achievements };
    }
    return { players: await loadGlobalStatistics() };
  },
);

exports.cleanupAnonymousAccounts = onSchedule(
  {
    schedule: "0 3 * * 1",
    timeZone: "Europe/Prague",
    region: "us-central1",
    maxInstances: 1,
    concurrency: 1,
    timeoutSeconds: 540,
  },
  async () => {
    const deleted = await cleanUpAnonymousAccounts(getAuth());
    console.info("Anonymous account cleanup finished", { deleted });
  },
);

exports.deleteAccountData = region("europe-west1")
  .runWith({ failurePolicy: true })
  .auth.user().onDelete(async ({ uid }) => {
    const database = getDatabaseWithUrl(
      `https://${databaseInstance.value()}.${databaseRegion.value()}.firebasedatabase.app`,
    );
    await Promise.all([
      getFirestore().collection("fcmTokens").doc(uid).delete(),
      database.ref("players").child(uid).remove(),
    ]);
  });

exports.notifyOpponentFound = onValueUpdated(
  {
    ref: "/rooms/{roomId}",
    instance: databaseInstance,
    region: databaseRegion,
    retry: false,
    maxInstances: 5,
  },
  async event => {
    const root = event.data.after.ref.root;
    await notifyOpponentFound(
      event.data.before.val(),
      event.data.after.val(),
      event.params.roomId,
      {
        readRoom: async roomId => (await root.child("rooms").child(roomId).get()).val(),
        readPlayerState: async uid =>
          (await root.child("players").child(uid).child("state").get()).val(),
        readRegistration: async uid =>
          (await getFirestore().collection("fcmTokens").doc(uid).get()).data(),
        send: message => getMessaging().send(message),
      },
    );
  },
);
