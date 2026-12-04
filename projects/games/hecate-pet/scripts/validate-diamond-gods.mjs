import fs from "node:fs";
import assert from "node:assert/strict";

const path = new URL("../data/diamond-gods-deck.json", import.meta.url);
const deck = JSON.parse(fs.readFileSync(path, "utf8"));

assert.equal(deck.deckId, "gods-diamond");
assert.equal(deck.acquisition.channel, "store-only");
assert.deepEqual(deck.acquisition.paymentMethods, ["card"]);
assert.equal(deck.acquisition.freeDrops, false);
assert.deepEqual(deck.rules.evolutionLevels, [30, 60, 90]);
assert.equal(deck.rules.maxLevel, 100);
assert.ok(deck.gods.length >= 13, "Expected the Olympian roster plus Thor crossover");

const ids = new Set();
for (const god of deck.gods) {
  assert.ok(!ids.has(god.id), `Duplicate god id: ${god.id}`);
  ids.add(god.id);
  assert.ok(["dragon", "wolf"].includes(god.form), `Invalid form for ${god.id}`);
  assert.equal(god.evolutions.length, 3, `${god.id} must have exactly three evolutions`);
  assert.deepEqual(god.evolutions.map(e => e.requiredLevel), [30, 60, 90]);
  assert.ok(god.evolutions.every(e => e.skill && e.skill.id && e.skill.power > 1));
  assert.ok(god.shopSku.startsWith("diamond-god-"));
  assert.ok(god.entitlement.startsWith("owns_"));
}

console.log(`Diamond Gods catalog valid: ${deck.gods.length} gods, ${deck.gods.length * 3} evolutions, card-only shop entitlement.`);
