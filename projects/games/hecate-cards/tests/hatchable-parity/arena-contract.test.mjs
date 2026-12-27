import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { createHash } from 'node:crypto';

const source = readFileSync(new URL('./fixtures/arena-action.snapshot.js', import.meta.url), 'utf8');
const PINNED_SHA256 = '415ab978df83e5a392ea3dbd71104898bc2b169c91d51af0fe5c6454a2cffd2d';

function parseCards() {
  const block = source.split('const cardBook = {')[1]?.split('\n};\n\nconst evolutionNames')[0];
  assert.ok(block, 'cardBook block must exist in the pinned production snapshot');
  const pattern = /^\s{2}([a-z0-9_]+):\{name:'([^']+)',cost:(\d+),atk:(\d+),hp:(\d+),type:'([^']+)'(?:,effect:'([^']+)')?\},?$/gm;
  return [...block.matchAll(pattern)].map((m) => ({
    id: m[1], name: m[2], cost: Number(m[3]), atk: Number(m[4]),
    hp: Number(m[5]), type: m[6], effect: m[7] ?? null,
  }));
}

const cards = parseCards();
const effects = [...new Set(cards.map((card) => card.effect).filter(Boolean))].sort();

test('fixture is byte-for-byte pinned to the audited Hatchable source', () => {
  assert.equal(createHash('sha256').update(source).digest('hex'), PINNED_SHA256);
});

test('catalog contains 120 unique card IDs', () => {
  assert.equal(cards.length, 120);
  assert.equal(new Set(cards.map((card) => card.id)).size, 120);
});

test('every card has a name, type and positive base stats', () => {
  for (const card of cards) {
    assert.ok(card.name.length > 0, card.id);
    assert.ok(card.type.length > 0, card.id);
    assert.ok(card.cost > 0 && card.atk > 0 && card.hp > 0, card.id);
  }
});

test('all 21 declared effect types have corresponding engine handling', () => {
  assert.equal(effects.length, 21);
  for (const effect of effects) {
    if (effect === 'death') {
      assert.match(source, /cardBook\[unit\.card_id\]\?\.effect==='death'/);
    } else {
      assert.ok(source.includes(`card.effect==='${effect}'`), `missing effect branch: ${effect}`);
    }
  }
});

test('play rejects cards absent from hand and insufficient mana', () => {
  assert.match(source, /if\(!card\|\|index<0\)return res\.status\(400\)/);
  assert.match(source, /if\(mana<card\.cost\)return res\.status\(400\)/);
});

test('board is capped at seven creatures', () => {
  assert.match(source, /next\[own\+'_board'\]\.length>=7/);
});

test('hand size is capped at eight on draw effects and turn draw', () => {
  assert.match(source, /if\(h\.length<8\)/);
  assert.match(source, /if\(hand\.length<8\)/);
});

test('mana growth is capped at ten', () => {
  assert.match(source, /Math\.min\(10,Number\(next\[manaKey\]\|\|0\)\+1\)/);
});

test('summoning sickness and once-per-turn attack guards exist', () => {
  assert.match(source, /attacker\.attacked_turn===match\.turn_number/);
  assert.match(source, /attacker\.summoned_turn===match\.turn_number&&attacker\.charge!==true/);
});

test('direct hero attacks require an empty opposing board', () => {
  assert.match(source, /if\(next\[enemy\+'_board'\]\.length\)return res\.status\(400\)/);
});

test('dead units are removed and death effect triggers last breath', () => {
  assert.match(source, /board\.filter\(u=>u\.hp<=0\)/);
  assert.match(source, /board\.filter\(u=>u\.hp>0\)/);
  assert.match(source, /damageHero\(target,1\)/);
});

test('hero health cannot fall below zero and healing cannot exceed thirty', () => {
  assert.match(source, /Math\.max\(0,Number\(next\[key\]\?\?30\)-amount\)/);
  assert.match(source, /Math\.min\(30,Number\(next\[own\+'_hp'\]\?\?30\)\+heal\)/);
});

test('match update is optimistic and rejects stale concurrent state', () => {
  assert.match(source, /AND state=\$8::jsonb AND status='active'/);
  assert.match(source, /if\(!updated\.rows\[0\]\)return res\.status\(409\)/);
});

test('reward settlement has a durable one-time claim and a five-per-pair daily cap', () => {
  assert.match(source, /rewards_applied = false/);
  assert.match(source, /SET rewards_applied = true/);
  assert.match(source, /reward_count < 5/);
});

test('public match response hides opponent hand and both draw piles', () => {
  assert.match(source, /delete state\[enemy \+ '_hand'\]/);
  assert.match(source, /delete state\.player1_draw/);
  assert.match(source, /delete state\.player2_draw/);
});

test('turn changes only for end_turn and completed state is persisted atomically', () => {
  assert.match(source, /action==='end_turn' \? \(p1\?match\.player2_id:match\.player1_id\)/);
  assert.match(source, /SET state=\$1::jsonb,status=\$2,winner_id=\$3,turn_player_id=\$4/);
});
