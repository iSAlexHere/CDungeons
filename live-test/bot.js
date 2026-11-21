// Live smoke test: two real protocol clients against a Paper server running the plugin.
const mineflayer = require('mineflayer');
const fs = require('fs');
const FIFO = process.argv[2];
const consoleCmd = c => fs.appendFileSync(FIFO, c + '\n');
const wait = ms => new Promise(r => setTimeout(r, ms));
const log = (...a) => console.log('BOT', ...a);
const mk = name => new Promise((res, rej) => {
  const b = mineflayer.createBot({ host: '127.0.0.1', port: 25599, username: name, version: '1.21.11' });
  b.actionBars = []; b.chatLog = [];
  b.on('actionBar', m => b.actionBars.push(m.toString()));
  b.on('message', (m, pos) => { if (pos === 'game_info') b.actionBars.push(m.toString()); else b.chatLog.push(m.toString()); });
  b.raw = {};
  b._client.on('packet', (d, meta) => { if (/action_bar|scoreboard|boss_bar|open_window|system_chat/.test(meta.name)) { b.raw[meta.name] = (b.raw[meta.name] || 0) + 1; if (meta.name === 'action_bar' || meta.name === 'set_action_bar_text') b.lastBar = JSON.stringify(d).slice(0, 300); if (meta.name === 'scoreboard_score') b.lastScore = JSON.stringify(d).slice(0, 300); } });
  b.once('spawn', () => res(b)); b.once('error', rej); b.on('kicked', r => log(name, 'KICKED', JSON.stringify(r)));
});
const mobs = b => Object.values(b.entities).filter(e => e !== b.entity && e.type !== 'player' && e.type !== 'object' && e.type !== 'orb' && e.name !== 'item');
const nameOf = e => { try { const m = e.metadata && e.metadata[2]; return m ? JSON.stringify(m).slice(0, 160) : '?'; } catch { return '?'; } };

(async () => {
  const a = await mk('TestBot');
  await wait(3000);
  log('joined; hotbar0 =', a.inventory.slots[36] && a.inventory.slots[36].name, '| customName:', a.inventory.slots[36] && a.inventory.slots[36].customName);
  consoleCmd('op TestBot'); consoleCmd('difficulty easy'); await wait(1500);
  const before = mobs(a).length;
  a.chat('/dcadmin setspawn crypt'); await wait(1000);
  a.chat('/dungeon crypt'); await wait(6000);
  const mine = mobs(a);
  log('entities before entering:', before, '| after entering:', mine.length, '| types:', [...new Set(mine.map(e => e.name))].join(','));
  log('sample mob name:', mine[0] && nameOf(mine[0]));
  log('sidebar:', a.scoreboard.sidebar ? JSON.stringify(a.scoreboard.sidebar.items.map(i => (i.displayName || i.name).toString())) : 'NONE');

  // Second player in the same spot must not see TestBot's mobs.
  const b = await mk('Other'); await wait(1500);
  consoleCmd(`tp Other TestBot`); await wait(4000);
  const seenByOther = mobs(b).filter(e => e.position.distanceTo(a.entity.position) < 12);
  log('mobs near TestBot as seen by TestBot:', mobs(a).filter(e => e.position.distanceTo(a.entity.position) < 12).length, '| as seen by Other:', seenByOther.length);

  // Manual combat.
  consoleCmd('dcadmin setenchant TestBot sharpness 40'); await wait(500);
  a.setQuickBarSlot(0);
  let hits = 0, minHealth = 20;
  a.on('health', () => { minHealth = Math.min(minHealth, a.health); });
  const home = a.entity.position.clone();
  const zoneMobs = () => mobs(a).filter(e => ['zombie', 'skeleton', 'spider'].includes(e.name) && e.position.distanceTo(home) < 10);
  for (let i = 0; i < 80; i++) {
    let t = zoneMobs().filter(e => e.position.distanceTo(a.entity.position) < 2.8)[0];
    if (!t) { const far = zoneMobs()[0]; if (far) { consoleCmd(`tp TestBot ${far.position.x.toFixed(2)} ${far.position.y.toFixed(2)} ${(far.position.z + 1.2).toFixed(2)}`); await wait(400); } t = far; }
    if (t) { await a.lookAt(t.position.offset(0, 1, 0), true); a.attack(t); hits++; }
    await wait(150);
  }
  log('manual hits sent:', hits, '| last action bars:', JSON.stringify(a.actionBars.slice(-3)));
  consoleCmd('dcadmin give TestBot money 0'); await wait(800);
  log('raw packet counts:', JSON.stringify(a.raw));
  log('last action bar packet:', a.lastBar);
  log('last sidebar score packet:', a.lastScore);

  // GUI
  consoleCmd('dcadmin give TestBot money 10K'); await wait(500);
  a.chat('/enchants');
  const win = await new Promise(r => { a.once('windowOpen', r); setTimeout(() => r(null), 3000); });
  if (win) { log('window:', JSON.stringify(win.title).slice(0, 80), 'slots', win.slots.length, 'slot10', win.slots[10] && win.slots[10].name); await a.clickWindow(10, 0, 0).catch(e => log('click err', e.message)); await wait(500); await a.clickWindow(60, 0, 1).catch(e => log('shift-click err', e.message)); await wait(500); a.closeWindow(win); } else log('NO WINDOW');
  consoleCmd('dcadmin give TestBot money 0'); await wait(800);

  // Sword protection: try to drop it.
  const sword = a.inventory.slots[36];
  try { await a.tossStack(sword); } catch (e) { log('toss error', e.message); }
  await wait(1000);
  log('after drop attempt hotbar0 =', a.inventory.slots[36] && a.inventory.slots[36].name);

  // Autofight.
  a.actionBars.length = 0;
  consoleCmd(`tp TestBot ${home.x.toFixed(2)} ${home.y.toFixed(2)} ${home.z.toFixed(2)}`); await wait(600);
  consoleCmd('dcadmin give TestBot money 0'); a.chat('/autofight'); await wait(15000); a.chat('/autofight'); consoleCmd('dcadmin give TestBot money 0'); log('min health seen:', minHealth);
  log('autofight action bars:', a.actionBars.length, JSON.stringify(a.actionBars.slice(-2)));
  log('health/food:', a.health, a.food, '| mobs now:', mobs(a).length);
  consoleCmd('dcadmin give TestBot money 0'); consoleCmd('dcadmin reload'); await wait(2500);
  log('mobs after reload:', mobs(a).length);
  log('chat tail:', JSON.stringify(a.chatLog.slice(-8)));
  consoleCmd('dcadmin give TestBot gems 0'); await wait(800);

  // Relog: balance must persist and the player is put back into the zone.
  a.quit(); await wait(2500);
  const stale = mobs(b).length;
  const a2 = await mk('TestBot'); await wait(7000);
  log('after relog: mobs', mobs(a2).length, '| hotbar0', a2.inventory.slots[36] && a2.inventory.slots[36].name, '| Other still sees', stale);
  consoleCmd('dcadmin give TestBot money 0'); consoleCmd('dtop kills'); consoleCmd('dcadmin info'); await wait(1000);
  a2.quit(); b.quit(); await wait(1500);
  consoleCmd('dcadmin info'); await wait(500);
  process.exit(0);
})().catch(e => { console.log('BOT FATAL', e); process.exit(1); });
