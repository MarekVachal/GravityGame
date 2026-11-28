"use strict";

const { createHash } = require("node:crypto");

function playerCode(uid) {
  return createHash("sha256").update(uid).digest("hex").slice(0, 12).toUpperCase();
}

const achievementCatalog = [
  ["firstBattle", "battles", 1],
  ["veteran", "battles", 10],
  ["fleetCommander", "battles", 50],
  ["firstVictory", "wins", 1],
  ["ace", "wins", 10],
  ["draw", "draws", 1],
  ["shipHunter", "shipsDestroyed", 25],
  ["conqueror", "scoredWins", 1],
  ["dominion", "scoredWins", 5],
  ["empireFirstTurn", "empireTurns", 1],
  ["empire25Turns", "empireTurns", 25],
  ["empire100Turns", "empireTurns", 100],
  ["empireSecondPlanet", "planets", 2],
  ["empireRocketScience", "rocketScience", 1],
  ["empireSpaceTravel", "spaceTravel", 1],
];

function battleTotals() {
  return {
    battles: 0, battleTurns: 0, wins: 0, losses: 0, draws: 0,
    shipsLost: 0, shipsDestroyed: 0, scoredWins: 0,
  };
}

function achievementProgress(totals) {
  return achievementCatalog.map(([id, metric, target]) => ({
    id, target, progress: Math.min(target, totals[metric]),
  }));
}

function addBattle(totals, data) {
  const { result, turn, myShipLost, enemyShipDestroyed, gameType } = data;
  if (!["WIN", "LOSE", "DRAW"].includes(result) ||
      ![turn, myShipLost, enemyShipDestroyed].every(isCount)) return;
  totals.battles++;
  totals.battleTurns += turn;
  totals.shipsLost += myShipLost;
  totals.shipsDestroyed += enemyShipDestroyed;
  if (result === "WIN") {
    totals.wins++;
    if (gameType === "SCORED") totals.scoredWins++;
  } else if (result === "LOSE") {
    totals.losses++;
  } else {
    totals.draws++;
  }
}

function empireTotals(empire) {
  return {
    planets: isCount(empire?.planetsCount) ? empire.planetsCount : 0,
    empireTurns: isCount(empire?.turns) ? empire.turns : 0,
    rocketScience: Number(empire?.technologies?.ROCKET_SCIENCE?.state === "FINISHED"),
    spaceTravel: Number(empire?.technologies?.SPACE_TRAVELLING?.state === "FINISHED"),
  };
}

async function collectAchievements(streamBattles, empire) {
  const totals = { ...battleTotals(), ...empireTotals(empire) };
  for await (const document of streamBattles()) addBattle(totals, document.data());
  return achievementProgress(totals);
}

function isCount(value) {
  return Number.isSafeInteger(value) && value >= 0;
}

async function collectGlobalStatistics({ listUsers, streamEmpires, streamBattles }) {
  const players = new Map();
  let pageToken;
  do {
    const page = await listUsers(1000, pageToken);
    for (const { uid, displayName, providerData } of page.users) {
      const googleName = providerData?.find(provider => provider.providerId === "google.com")?.displayName;
      players.set(uid, {
        playerCode: playerCode(uid),
        displayName: displayName?.trim() || googleName?.trim() || null,
        ...empireTotals(),
        ...battleTotals(),
      });
    }
    pageToken = page.pageToken;
  } while (pageToken);

  async function readEmpires() {
    for await (const document of streamEmpires()) {
      const player = players.get(document.id);
      if (!player) continue;
      Object.assign(player, empireTotals(document.data()));
    }
  }

  async function readBattles() {
    for await (const document of streamBattles()) {
      const [collection, uid, subcollection, , ...rest] = document.ref.path.split("/");
      if (collection !== "users" || subcollection !== "battleResults" || rest.length) continue;
      const player = players.get(uid);
      if (!player) continue;
      addBattle(player, document.data());
    }
  }

  await Promise.all([readEmpires(), readBattles()]);
  return Array.from(players.values(), ({ battleTurns, scoredWins, rocketScience, spaceTravel, ...player }) => ({
    ...player,
    achievementIds: achievementProgress({ ...player, scoredWins, rocketScience, spaceTravel })
      .filter(({ progress, target }) => progress >= target)
      .map(({ id }) => id),
    averageBattleTurns: player.battles ? Math.floor(battleTurns / player.battles) : 0,
  }));
}

function cacheStatistics(load, ttlMs) {
  let cached;
  let expires = 0;
  let pending;
  return async () => {
    if (Date.now() < expires) return cached;
    if (!pending) {
      pending = load().then(data => {
        cached = data;
        expires = Date.now() + ttlMs;
        return data;
      }).finally(() => { pending = undefined; });
    }
    return pending;
  };
}

module.exports = { collectGlobalStatistics, collectAchievements, cacheStatistics };
