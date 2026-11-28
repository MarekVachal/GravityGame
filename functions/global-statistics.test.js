"use strict";

const { test } = require("node:test");
const assert = require("node:assert/strict");
const { collectGlobalStatistics, collectAchievements, cacheStatistics } = require("./global-statistics");

test("joins all Auth pages and exposes game totals, player codes and display names", async () => {
  const document = (id, fields, path) => ({ id, data: () => fields, ref: { path } });
  const result = (uid, kind, turn) => document("result", {
    result: kind, turn, myShipLost: 2, enemyShipDestroyed: 3,
  }, `users/${uid}/battleResults/result`);
  const rows = await collectGlobalStatistics({
    listUsers: async (_, token) => token
      ? { users: [{ uid: "guest" }] }
      : {
          users: [
            {
              uid: "captain",
              email: "captain@example.test",
              displayName: " Captain ",
              providerData: [{ providerId: "google.com", displayName: "Google Captain" }],
            },
            {
              uid: "navigator",
              displayName: " ",
              providerData: [{ providerId: "google.com", displayName: "Navigator" }],
            },
          ],
          pageToken: "next",
        },
    streamEmpires: () => [
      document("captain", { planetsCount: 8, turns: 12, credits: 99, technologies: {
        ROCKET_SCIENCE: { state: "FINISHED" },
        SPACE_TRAVELLING: { state: "SELECTED" },
      } }),
      document("deleted", { planetsCount: 3, turns: 44 }),
    ],
    streamBattles: () => [
      result("captain", "WIN", 7),
      result("captain", "LOSE", 8),
      result("captain", "DRAW", 9),
      result("captain", "INVALID", 1),
      result("deleted", "WIN", 99),
    ],
  });
  assert.equal(rows.length, 3);
  const [captain, navigator, guest] = rows;
  assert.match(captain.playerCode, /^[A-F0-9]{12}$/);
  assert.notEqual(captain.playerCode, guest.playerCode);
  const { playerCode, displayName, achievementIds, ...totals } = captain;
  assert.equal(displayName, "Captain");
  assert.equal(navigator.displayName, "Navigator");
  assert.equal(guest.displayName, null);
  assert.deepEqual(achievementIds, [
    "firstBattle", "firstVictory", "draw", "empireFirstTurn", "empireSecondPlanet", "empireRocketScience",
  ]);
  assert.deepEqual(guest.achievementIds, []);
  assert.deepEqual(totals, {
    planets: 8, empireTurns: 12, battles: 3, averageBattleTurns: 8,
    wins: 1, losses: 1, draws: 1, shipsLost: 6, shipsDestroyed: 9,
  });
  assert.equal(guest.battles, 0);
  assert.equal(guest.planets, 0);
  assert.equal(guest.averageBattleTurns, 0);
});

test("distinguishes scored wins and caps progress at the achievement target", async () => {
  const battle = (result, gameType) => ({
    data: () => ({ result, gameType, turn: 4, myShipLost: 0, enemyShipDestroyed: 3 }),
  });
  const achievements = await collectAchievements(() => [
    ...Array.from({ length: 10 }, () => battle("WIN", "FREE")),
    battle("WIN", "SCORED"),
    battle("LOSE", "SCORED"),
    battle("INVALID", "SCORED"),
  ]);
  const progress = Object.fromEntries(achievements.map(({ id, progress }) => [id, progress]));
  assert.equal(progress.firstBattle, 1);
  assert.equal(progress.veteran, 10);
  assert.equal(progress.fleetCommander, 12);
  assert.equal(progress.ace, 10);
  assert.equal(progress.conqueror, 1);
  assert.equal(progress.dominion, 1);
});

test("calculates progress from saved empire data without requiring battles", async () => {
  const rows = await collectAchievements(() => [], {
    planetsCount: 2, turns: 27, technologies: {
      ROCKET_SCIENCE: { state: "FINISHED" },
      SPACE_TRAVELLING: { state: "FINISHED" },
    },
  });
  const progress = Object.fromEntries(rows.map(({ id, progress }) => [id, progress]));
  assert.equal(progress.firstBattle, 0);
  assert.equal(progress.empire25Turns, 25);
  assert.equal(progress.empire100Turns, 27);
  assert.equal(progress.empireSecondPlanet, 2);
  assert.equal(progress.empireRocketScience, 1);
  assert.equal(progress.empireSpaceTravel, 1);
});

test("shares concurrent loads and retries after an error", async () => {
  let attempts = 0;
  const load = cacheStatistics(async () => {
    if (++attempts === 1) throw new Error("temporary");
    return [1, 2];
  }, 1_000);
  await assert.rejects(load(), /temporary/);
  assert.deepEqual(await Promise.all([load(), load(), load()]), [[1, 2], [1, 2], [1, 2]]);
  assert.deepEqual(await load(), [1, 2]);
  assert.equal(attempts, 2);
});
