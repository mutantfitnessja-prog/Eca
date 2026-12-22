import { db, events } from 'hatchable';
export const access = 'user';

function publicMatch(match, userId) {
  if (!match) return null;
  const own = match.player1_id === userId ? 'player1' : 'player2';
  const enemy = own === 'player1' ? 'player2' : 'player1';
  const state = { ...(match.state || {}) };
  delete state[enemy + '_hand'];
  delete state.player1_draw;
  delete state.player2_draw;
  return { ...match, state };
}
export const methods = ['POST'];

const cardBook = {
  lilith:{name:'Lilith, Reina del Velo',cost:5,atk:6,hp:5,type:'Demonio',effect:'battlecry'},
  kron:{name:'Kron, Lobo Umbrío',cost:4,atk:5,hp:4,type:'Bestia',effect:'pack'},
  morrigan:{name:'Morrigan, Oráculo',cost:3,atk:2,hp:5,type:'Bruja',effect:'draw'},
  bloodknight:{name:'Caballero Carmesí',cost:3,atk:4,hp:3,type:'Guerrero',effect:'charge'},
  raven:{name:'Cuervo de Ceniza',cost:1,atk:1,hp:2,type:'Bestia'},
  witch:{name:'Bruja del Pantano',cost:2,atk:2,hp:3,type:'Bruja',effect:'death'},
  hydra:{name:'Hidra de las Nueve Llagas',cost:7,atk:8,hp:8,type:'Monstruo'},
  assassin:{name:'Daga de Medianoche',cost:2,atk:3,hp:1,type:'Asesino',effect:'assassin'},
  banshee:{name:'Banshee del Lamento',cost:4,atk:3,hp:6,type:'Espectro',effect:'scream'},
  hellhound:{name:'Sabueso de Ceniza',cost:2,atk:3,hp:2,type:'Bestia'},
  necromancer:{name:'Nigromante de la Cripta',cost:4,atk:3,hp:5,type:'Brujo'},
  succubus:{name:'Súcubo de Rubí',cost:3,atk:4,hp:2,type:'Demonio'},
  gargoyle:{name:'Gárgola del Eclipse',cost:5,atk:4,hp:7,type:'Monstruo'},
  plague_doctor:{name:'Médico de la Peste',cost:3,atk:2,hp:4,type:'Brujo'},
  void_serpent:{name:'Serpiente del Vacío',cost:6,atk:6,hp:6,type:'Monstruo'},
  grave_warden:{name:'Guardián de las Tumbas',cost:4,atk:3,hp:6,type:'Guerrero'},
  blood_oracle:{name:'Oráculo Sangriento',cost:5,atk:5,hp:4,type:'Bruja'},
  moon_huntress:{name:'Cazadora Lunar',cost:2,atk:2,hp:3,type:'Asesino'},
  key_keeper:{name:'Dama de las Llaves',cost:2,atk:2,hp:4,type:'Bruja'},
  crypt_stag:{name:'Ciervo de la Cripta',cost:1,atk:2,hp:2,type:'Bestia'},
  ash_widow:{name:'Viuda de Ceniza',cost:4,atk:5,hp:3,type:'Asesino'},
  salt_colossus:{name:'Coloso de Sal Negra',cost:8,atk:7,hp:10,type:'Monstruo'},
  eclipse_nun:{name:'Monja del Eclipse',cost:3,atk:2,hp:5,type:'Bruja'},
  bone_dragon:{name:'Dragón de Hueso',cost:6,atk:7,hp:5,type:'Monstruo'},
  lantern_bearer:{name:'Portador de Faroles',cost:2,atk:2,hp:3,type:'Guerrero'},
  thorn_queen:{name:'Reina de Espinas',cost:7,atk:6,hp:8,type:'Demonio'},
  soul_thief:{name:'Ladrón de Almas',cost:3,atk:4,hp:2,type:'Asesino'},
  crimson_manticore:{name:'Mantícora Carmesí',cost:5,atk:5,hp:5,type:'Bestia'},
  threshold_priest:{name:'Sacerdote del Umbral',cost:2,atk:1,hp:4,type:'Brujo'},
  abyss_kraken:{name:'Kraken del Pozo',cost:9,atk:9,hp:9,type:'Monstruo'},
  night_matriarch:{name:'Matriarca de la Noche',cost:6,atk:5,hp:7,type:'Demonio',effect:'matriarch'},
  rune_stalker:{name:'Acechador de Runas',cost:3,atk:3,hp:3,type:'Asesino',effect:'assassin'},
  mourning_tree:{name:'Árbol de los Lamentos',cost:4,atk:2,hp:7,type:'Bestia',effect:'root'},
  starless_sentinel:{name:'Centinela Sin Estrellas',cost:5,atk:4,hp:6,type:'Guerrero',effect:'ward'},
  cinder_imp:{name:'Diablillo de Pavesa',cost:1,atk:2,hp:1,type:'Demonio',effect:'charge'},
  oracle_of_mist:{name:'Oráculo de la Niebla',cost:4,atk:3,hp:4,type:'Bruja',effect:'draw'},
  wolf_cultist:{name:'Acólito del Lobo',cost:2,atk:2,hp:3,type:'Bestia',effect:'pack'},
  ashen_oracle:{name:'Oráculo de Ceniza',cost:2,atk:1,hp:4,type:'Bruja'},
  moon_veil_harpy:{name:'Arpía del Velo Lunar',cost:3,atk:3,hp:3,type:'Bestia',effect:'charge'},
  widow_of_thorns:{name:'Viuda de Espinas',cost:3,atk:2,hp:5,type:'Demonio',effect:'thorn'},
  obsidian_duelist:{name:'Duelista de Obsidiana',cost:4,atk:4,hp:3,type:'Asesino'},
  rune_golem:{name:'Gólem de Runas Negras',cost:5,atk:4,hp:8,type:'Monstruo'},
  blood_mirror:{name:'Espejo de Sangre',cost:4,atk:3,hp:5,type:'Bruja'},
  gravebell_monarch:{name:'Monarca de la Campana Fúnebre',cost:7,atk:7,hp:7,type:'Brujo',effect:'bell'},
  veil_executioner:{name:'Verdugo del Velo',cost:4,atk:4,hp:3,type:'Asesino',effect:'execute'},
  moon_abbess:{name:'Abadesa de la Luna Muerta',cost:3,atk:2,hp:5,type:'Bruja',effect:'mend'},
  dusk_howler:{name:'Aullador del Ocaso',cost:3,atk:3,hp:2,type:'Bestia',effect:'charge'},
  grave_scribe:{name:'Escriba de las Tumbas',cost:4,atk:3,hp:4,type:'Brujo',effect:'draw'},
  velvet_reaper:{name:'Segadora de Terciopelo',cost:3,atk:4,hp:2,type:'Asesino',effect:'assassin'},
  obsidian_basilisk:{name:'Basilisco de Obsidiana',cost:5,atk:3,hp:8,type:'Monstruo',effect:'petrify'},
  moonfang_alpha:{name:'Alfa Colmillo Lunar',cost:5,atk:5,hp:5,type:'Bestia',effect:'pack'},
  crypt_flame:{name:'Llama de la Cripta',cost:2,atk:3,hp:2,type:'Brujo',effect:'burn'},
  blood_astrologer:{name:'Astróloga de Sangre',cost:4,atk:4,hp:4,type:'Bruja',effect:'draw'},
  iron_mourner:{name:'Plorante de Hierro',cost:4,atk:3,hp:7,type:'Guerrero',effect:'ward'},
  abyssal_matron:{name:'Matrona Abisal',cost:6,atk:6,hp:6,type:'Demonio',effect:'matriarch'},
  star_eater:{name:'Devorador de Estrellas',cost:8,atk:9,hp:7,type:'Monstruo',effect:'starfall'},
  eclipse_stalker:{name:'Acechador del Eclipse',cost:3,atk:3,hp:3,type:'Asesino',effect:'assassin'},
  grave_mother:{name:'Madre de la Cripta',cost:5,atk:4,hp:6,type:'Brujo',effect:'root2'},
  frost_wraith:{name:'Espectro de Escarcha',cost:4,atk:3,hp:4,type:'Espectro',effect:'petrify'},
  crimson_howler:{name:'Aullador Carmesí',cost:4,atk:4,hp:3,type:'Bestia',effect:'charge'},
  soul_broker:{name:'Mercader de Almas',cost:3,atk:2,hp:4,type:'Brujo',effect:'draw'},
  plague_empress:{name:'Emperatriz de la Peste',cost:6,atk:5,hp:5,type:'Demonio',effect:'scream'},
  moon_priestess:{name:'Sacerdotisa Lunar',cost:2,atk:1,hp:5,type:'Bruja',effect:'mend2'},
  void_titan:{name:'Titán del Vacío',cost:9,atk:8,hp:9,type:'Monstruo',effect:'voidfall'},
  raven_matron:{name:'Matrona de los Cuervos',cost:5,atk:4,hp:6,type:'Bruja',effect:'draw'},
  blood_mason:{name:'Cantero de Sangre',cost:3,atk:2,hp:5,type:'Guerrero',effect:'ward'},
  ashen_phantom:{name:'Fantasma de Ceniza',cost:3,atk:3,hp:2,type:'Espectro',effect:'charge'},
  blackthorn_oracle:{name:'Oráculo de Zarzas Negras',cost:4,atk:3,hp:4,type:'Bruja',effect:'thorn'},
  sable_dancer:{name:'Danzante de Sable',cost:2,atk:3,hp:2,type:'Asesino',effect:'assassin'},
  carrion_king:{name:'Rey de la Carroña',cost:7,atk:6,hp:7,type:'Demonio',effect:'scream'},
  lunar_healer:{name:'Sanadora del Umbral',cost:3,atk:2,hp:4,type:'Bruja',effect:'mend2'},
  abyss_howler:{name:'Aullador del Abismo',cost:6,atk:5,hp:5,type:'Bestia',effect:'abyss_blast'},
  hollow_mirror_queen:{name:'Reina del Espejo Hueco',cost:6,atk:5,hp:6,type:'Bruja',effect:'scream'},
  gravewing:{name:'Alaveloz Sepulcral',cost:3,atk:3,hp:2,type:'Bestia',effect:'charge'},
  thorn_covenant:{name:'Pacto de Espinas',cost:4,atk:3,hp:4,type:'Brujo',effect:'thorn'},
  golden_revenant:{name:'Revenante Dorada',cost:4,atk:3,hp:6,type:'Guerrero',effect:'ward'},
  nightglass_assassin:{name:'Asesina de Vidrio Negro',cost:2,atk:3,hp:2,type:'Asesino',effect:'assassin'},
  mourning_bell:{name:'Campana del Duelo',cost:5,atk:4,hp:5,type:'Brujo',effect:'draw'},
  ember_oracle:{name:'Oráculo de Brasas',cost:3,atk:3,hp:3,type:'Bruja',effect:'burn'},
  moonlit_executioner:{name:'Verdugo del Plenilunio',cost:5,atk:5,hp:3,type:'Asesino',effect:'thorn'}
,
  obsidian_seraph:{name:'Serafín de Obsidiana',cost:5,atk:4,hp:7,type:'Espectro',effect:'ward'},
  witchfire_hound:{name:'Sabueso de Fuego Brujo',cost:3,atk:4,hp:2,type:'Bestia',effect:'charge'},
  crimson_oracle:{name:'Oráculo de la Herida Roja',cost:4,atk:3,hp:5,type:'Bruja',effect:'draw'},
  grave_colossus:{name:'Coloso del Sepulcro',cost:6,atk:5,hp:9,type:'Monstruo',effect:'root'},
  moonblade_sister:{name:'Hermana Hoja Lunar',cost:3,atk:4,hp:2,type:'Asesino',effect:'assassin'},
  rift_widow:{name:'Viuda de la Grieta',cost:4,atk:3,hp:5,type:'Demonio',effect:'thorn'},
  ash_crowned_king:{name:'Rey Coronado de Ceniza',cost:6,atk:6,hp:6,type:'Guerrero',effect:'battlecry'},
  veil_banshee:{name:'Banshee del Velo Roto',cost:5,atk:4,hp:6,type:'Espectro',effect:'scream'},
  dusk_archon:{name:'Arconte del Ocaso',cost:7,atk:6,hp:8,type:'Demonio',effect:'matriarch'},
  ember_stalker:{name:'Acechador de Brasas',cost:2,atk:3,hp:2,type:'Asesino',effect:'assassin'},
  bloodmoon_huntress:{name:'Cazadora de la Luna Roja',cost:3,atk:3,hp:2,type:'Asesino',effect:'assassin'},
  cinder_oracle:{name:'Oráculo de la Ceniza Viva',cost:3,atk:3,hp:3,type:'Bruja',effect:'burn'},
  tomb_guardian:{name:'Centinela del Túmulo',cost:4,atk:3,hp:6,type:'Guerrero',effect:'ward'},
  widow_queen:{name:'Reina Viuda del Abismo',cost:5,atk:4,hp:5,type:'Demonio',effect:'thorn'},
  eclipse_drake:{name:'Draco del Eclipse Negro',cost:7,atk:6,hp:7,type:'Monstruo',effect:'starfall'},
  hollow_priest:{name:'Sacerdote de la Luna Hueca',cost:2,atk:1,hp:5,type:'Bruja',effect:'mend2'},
  wolfbane_champion:{name:'Campeón RompeLobos',cost:4,atk:4,hp:4,type:'Bestia',effect:'pack'},
  plague_crawler:{name:'Reptante de la Peste',cost:4,atk:3,hp:5,type:'Monstruo',effect:'root2'},
  night_revenant:{name:'Revenante de Medianoche',cost:3,atk:4,hp:2,type:'Espectro',effect:'charge'},
  astral_seer:{name:'Vidente de los Mil Astros',cost:4,atk:2,hp:5,type:'Bruja',effect:'draw'},
  ashen_duchess:{name:'Duquesa de Ceniza',cost:5,atk:4,hp:6,type:'Demonio',effect:'ward'},
  grave_orchid:{name:'Orquídea Sepulcral',cost:3,atk:2,hp:4,type:'Bruja',effect:'draw'},
  moonfang_matron:{name:'Matrona Colmillo Lunar',cost:4,atk:3,hp:5,type:'Bestia',effect:'pack'},
  obsidian_wyrm:{name:'Sierpe de Obsidiana',cost:7,atk:7,hp:7,type:'Monstruo',effect:'starfall'},
  red_mourner:{name:'Plorante Escarlata',cost:3,atk:3,hp:5,type:'Guerrero',effect:'matriarch'},
  veil_stalker:{name:'Acechador del Velo',cost:2,atk:3,hp:2,type:'Asesino',effect:'assassin'},
  crypt_seraph:{name:'Serafín de la Cripta',cost:5,atk:4,hp:6,type:'Espectro',effect:'mend2'},
  thorn_mauler:{name:'Desgarrador de Espinas',cost:4,atk:4,hp:3,type:'Demonio',effect:'thorn'},
  void_oracle:{name:'Oráculo del Vacío',cost:4,atk:3,hp:4,type:'Bruja',effect:'burn'},
  black_altarist:{name:'Oficiante del Altar Negro',cost:3,atk:2,hp:4,type:'Brujo',effect:'root2'},
  ember_hydra:{name:'Hidra de Brasas',cost:6,atk:6,hp:5,type:'Monstruo',effect:'starfall'},
  raven_knight:{name:'Caballero Cuervo',cost:3,atk:3,hp:4,type:'Guerrero',effect:'charge'},
  soul_lantern:{name:'Farol de Almas',cost:2,atk:1,hp:4,type:'Brujo',effect:'draw'},
  eclipse_huntress:{name:'Cazadora del Eclipse',cost:3,atk:4,hp:2,type:'Asesino',effect:'charge'},
  plague_judge:{name:'Juez de la Peste',cost:5,atk:4,hp:5,type:'Demonio',effect:'scream'},
  blood_crowned_witch:{name:'Bruja de la Corona Sangrienta',cost:6,atk:5,hp:5,type:'Bruja',effect:'battlecry'},
  nightmare_colossus:{name:'Coloso de la Pesadilla',cost:8,atk:8,hp:9,type:'Monstruo',effect:'voidfall'},
  silver_banshee:{name:'Banshee de Plata',cost:4,atk:3,hp:5,type:'Espectro',effect:'scream'},
  rift_warden:{name:'Guardián de la Grieta',cost:4,atk:3,hp:7,type:'Guerrero',effect:'ward'},
  last_moon_drake:{name:'Draco de la Última Luna',cost:7,atk:6,hp:8,type:'Monstruo',effect:'root'},
};

const evolutionNames = {
  lilith:['Lilith, Reina del Velo','Lilith, Madre de la Sangre','Lilith, Emperatriz Carmesí'],
  kron:['Kron, Lobo Umbrío','Kron, Alfa del Eclipse','Kron, Devoralunas'],
  morrigan:['Morrigan, Oráculo','Morrigan, Tejedora del Destino','Morrigan, Reina de los Cuervos'],
  bloodknight:['Caballero Carmesí','Verdugo Carmesí','Santo de la Herida'],
  hydra:['Hidra de las Nueve Llagas','Hidra del Hambre Eterna','Hidra Apocalíptica'],
  banshee:['Banshee del Lamento','Banshee de las Mil Voces','Reina del Último Grito'],
  assassin:['Daga de Medianoche','Verdugo del Eclipse','Sombra Sin Nombre'],
  thorn_queen:['Reina de Espinas','Reina del Bosque Muerto','Diosa de las Zarzas'],
  succubus:['Súcubo de Rubí','Súcubo de la Llama Negra','Lilith, Hambre Eterna'],
  bone_dragon:['Dragón de Hueso','Dragón del Osario','Dragón Devoratumbas'],
  star_eater:['Devorador de Estrellas','Devorador de Constelaciones','Eclipse Viviente'],
  plague_empress:['Emperatriz de la Peste','Matriarca de la Ruina','Dama de las Siete Pestes']
};

export default async function (req, res) {
  const userId = String(req.user.id);
  const matchId = String(req.body?.match_id || '');
  const action = String(req.body?.action || '');
  if (!/^[0-9a-f-]{36}$/i.test(matchId)) return res.status(400).json({error:'Identificador de duelo no válido.'});
  if (!['play','attack','end_turn','surrender'].includes(action)) return res.status(400).json({error:'Acción no válida.'});

  const found = await db.query("SELECT id, player1_id, player2_id, status, turn_number, turn_player_id, state FROM pvp_matches WHERE id = $1 AND (player1_id = $2 OR player2_id = $2) LIMIT 1", [matchId,userId]);
  const match = found.rows[0];
  if (!match) return res.status(404).json({error:'No existe ese duelo.'});
  if (match.status !== 'active') return res.status(409).json({error:'El duelo ya ha terminado.'});
  if (match.turn_player_id !== userId && action !== 'surrender') return res.status(409).json({error:'No es tu turno.'});

  const p1 = match.player1_id === userId;
  const own = p1 ? 'player1' : 'player2';
  const enemy = p1 ? 'player2' : 'player1';
  const state = match.state || {};
  const next = {...state, log:Array.isArray(state.log)?state.log.slice(-29):[]};
  next[own+'_board'] = Array.isArray(next[own+'_board']) ? next[own+'_board'].map(u=>({...u})) : [];
  next[enemy+'_board'] = Array.isArray(next[enemy+'_board']) ? next[enemy+'_board'].map(u=>({...u})) : [];
  let status = 'active';
  let winner = null;

  const damageHero = (side, amount) => { const key=side+'_hp'; next[key]=Math.max(0,Number(next[key]??30)-amount); };
  const removeDead = (side) => {
    const board=next[side+'_board'];
    const dead=board.filter(u=>u.hp<=0);
    next[side+'_board']=board.filter(u=>u.hp>0);
    for(const unit of dead){
      if(cardBook[unit.card_id]?.effect==='death'){const target=side===own?enemy:own;damageHero(target,1);next.log.push(unit.name+' activa su último aliento: 1 de daño al invocador rival.');}
    }
  };
  const finishIfDead = () => {
    if(Number(next[enemy+'_hp']??30)<=0){status='completed';winner=userId;next.log.push('Victoria del invocador.');}
    else if(Number(next[own+'_hp']??30)<=0){status='completed';winner=p1?match.player2_id:match.player1_id;next.log.push('El rival vence el duelo.');}
  };

  if(action==='surrender'){
    status='completed';
    winner=p1?match.player2_id:match.player1_id;
    next.log.push('El invocador se rinde. El rival gana el duelo.');
  } else if(action==='play'){
    const cardId=String(req.body?.card_id||'');
    const baseCard=cardBook[cardId];
    const card=baseCard?{...baseCard}:null;
    if(card){
      const evo=await db.query('SELECT stage FROM evolution_progress WHERE user_id = $1 AND card_id = $2',[userId,cardId]);
      const stage=Number(evo.rows[0]?.stage||0);
      if(stage){
        card.name=evolutionNames[cardId]?.[stage]||card.name;
        card.atk+=stage;
        card.hp+=stage*2;
      }
    }
    const handKey=own+'_hand';
    const hand=Array.isArray(next[handKey])?next[handKey].slice():[];
    const index=hand.indexOf(cardId);
    if(!card||index<0)return res.status(400).json({error:'Esa carta no está en tu mano.'});
    const manaKey=own+'_mana';
    const mana=Number(next[manaKey]||0);
    if(mana<card.cost)return res.status(400).json({error:'No tienes maná suficiente.'});
    if(next[own+'_board'].length>=7)return res.status(400).json({error:'Tu tablero está completo: máximo 7 criaturas.'});
    hand.splice(index,1);next[handKey]=hand;next[manaKey]=mana-card.cost;
    const beastBonus=cardId==='kron'&&next[own+'_board'].some(u=>u.type==='Bestia')?1:0;
    const unit={uid:matchId.slice(0,8)+'-'+match.turn_number+'-'+Math.random().toString(36).slice(2,8)+'-'+cardId,card_id:cardId,name:card.name,type:card.type,atk:card.atk+beastBonus,hp:card.hp,max_hp:card.hp,summoned_turn:match.turn_number,charge:card.effect==='charge',attacked_turn:card.effect==='charge'?match.turn_number-1:match.turn_number};
    next[own+'_board'].push(unit);
    next.log.push(card.name+' entra en el campo.');
    if(card.effect==='battlecry'){
      damageHero(enemy,2);
      next.log.push(card.name+' inflige 2 de daño al invocador rival.');
    }
    if(card.effect==='abyss_blast'){
      damageHero(enemy,1);
      for(const target of next[enemy+'_board']) target.hp-=1;
      next.log.push(card.name+' libera una onda abisal: 1 de daño al invocador y a todas las criaturas enemigas.');
      removeDead(enemy);
    }
    if(card.effect==='draw'){
      const pile=Array.isArray(next[own+'_draw'])?next[own+'_draw'].slice():[];
      if(pile.length){const h=next[handKey].slice();if(h.length<8){h.push(pile.shift());next.log.push(card.name+' revela el destino: robas una carta.');}else{next.log.push('Tu mano está llena: no puedes robar más de 8 cartas.');}next[handKey]=h;next[own+'_draw']=pile;}
    }
    if(card.effect==='scream'){
      next[enemy+'_board']=next[enemy+'_board'].map(u=>({...u,atk:Math.max(0,u.atk-1)}));
      next.log.push(card.name+' debilita a todas las criaturas rivales: -1 ataque.');
    }
    if(card.effect==='assassin'){unit.atk+=1;next.log.push(card.name+' obtiene +1 ataque al entrar.');}
    if(card.effect==='matriarch'){for(const ally of next[own+'_board'])if(ally.uid!==unit.uid){ally.hp+=1;ally.max_hp+=1;}next.log.push('La Matriarca fortalece a las demás criaturas: +1 vida máxima.');}
    if(card.effect==='root'||card.effect==='root2'){const heal=card.effect==='root2'?2:1;for(const ally of next[own+'_board']){ally.hp=Math.min(ally.max_hp,ally.hp+heal);}next.log.push('La cripta sana a tus criaturas: +'+heal+' vida.');}
    if(card.effect==='ward'){for(const ally of next[own+'_board'])if(ally.uid!==unit.uid){ally.hp+=1;ally.max_hp+=1;}next.log.push(card.name+' concede +1 vida máxima a tus otros aliados.');}
    if(card.effect==='pack'&&cardId!=='kron'){for(const ally of next[own+'_board'])if(ally.uid!==unit.uid&&ally.type==='Bestia')ally.atk+=1;next.log.push(card.name+' fortalece a tus otras Bestias: +1 ataque.');}else if(cardId==='kron'&&beastBonus){next.log.push('Kron gana +1 ataque gracias a tu manada.');}
    if(card.effect==='thorn'){const targets=next[enemy+'_board'].slice().sort((a,b)=>a.hp-b.hp);if(targets.length){targets[0].hp-=2;next.log.push(card.name+' hiere por 2 a '+targets[0].name+'.');removeDead(enemy);}else{damageHero(enemy,2);next.log.push('Sin criaturas rivales, las espinas alcanzan al invocador: 2 de daño.');}}
    if(card.effect==='bell'){damageHero(enemy,3);next.log.push('La Campana Fúnebre sentencia al rival: 3 de daño.');}
    if(card.effect==='execute'){const target=next[enemy+'_board'].slice().sort((a,b)=>a.hp-b.hp)[0];if(target){target.hp-=3;next.log.push('El Verdugo del Velo ejecuta a '+target.name+' con 3 de daño.');removeDead(enemy);}else{damageHero(enemy,2);next.log.push('Sin objetivo, el Verdugo golpea al invocador por 2.');}}
    if(card.effect==='mend'||card.effect==='mend2'){const heal=card.effect==='mend2'?2:3;next[own+'_hp']=Math.min(30,Number(next[own+'_hp']??30)+heal);next.log.push(card.name+' restaura '+heal+' puntos de vida a tu invocador.');}
    if(card.effect==='petrify'){const target=next[enemy+'_board'].slice().sort((a,b)=>a.hp-b.hp)[0];if(target){target.atk=Math.max(0,target.atk-2);next.log.push(card.name+' reduce el ataque de '+target.name+': -2.');}}
    if(card.effect==='burn'){damageHero(enemy,2);next.log.push(card.name+' inflige 2 de daño al invocador rival.');}
    if(card.effect==='starfall'||card.effect==='voidfall'){const damage=card.effect==='voidfall'?1:2;for(const target of next[enemy+'_board'])target.hp-=damage;next.log.push(card.name+' desata una lluvia del vacío: '+damage+' de daño a todas las criaturas rivales.');removeDead(enemy);}
    finishIfDead();
  } else if(action==='attack'){
    const board=next[own+'_board'];
    const attacker=board.find(u=>u.uid===String(req.body?.attacker_uid||''));
    if(!attacker)return res.status(400).json({error:'Criatura atacante no encontrada.'});
    if(attacker.attacked_turn===match.turn_number)return res.status(409).json({error:'Esta criatura todavía no puede atacar o ya ha atacado este turno.'});
    if(attacker.summoned_turn===match.turn_number&&attacker.charge!==true)return res.status(409).json({error:'Esta criatura necesita esperar un turno antes de atacar: no tiene Carga.'});
    const targetUid=String(req.body?.target_uid||'');
    if(targetUid){
      const target=next[enemy+'_board'].find(u=>u.uid===targetUid);
      if(!target)return res.status(400).json({error:'Objetivo rival no válido.'});
      const attackPower=attacker.atk;
      const counterPower=target.atk;
      target.hp-=attackPower;attacker.hp-=counterPower;
      next.log.push(attacker.name+' ataca a '+target.name+'.');
      removeDead(own);removeDead(enemy);
    }else{
      if(next[enemy+'_board'].length)return res.status(400).json({error:'Debes atacar primero a las criaturas enemigas.'});
      damageHero(enemy,attacker.atk);
      next.log.push(attacker.name+' golpea directamente al invocador rival por '+attacker.atk+'.');
    }
    const current=next[own+'_board'].find(u=>u.uid===attacker.uid);
    if(current)current.attacked_turn=match.turn_number;
    finishIfDead();
  } else {
    const nextOwn=p1?'player2':'player1';
    const manaKey=nextOwn+'_mana';
    next[manaKey]=Math.min(10,Number(next[manaKey]||0)+1);
    const handKey=nextOwn+'_hand';
    const drawKey=nextOwn+'_draw';
    const drawPile=Array.isArray(next[drawKey])?next[drawKey].slice():[];
    if(drawPile.length){
      const hand=Array.isArray(next[handKey])?next[handKey].slice():[];
      if(hand.length<8){
        hand.push(drawPile.shift());
        next.log.push('El rival roba una carta.');
      } else {
        next.log.push('El rival tiene la mano llena: no puede robar más de 8 cartas.');
      }
      next[handKey]=hand;
      next[drawKey]=drawPile;
    }
    next.log.push('Fin del turno. El rival recupera maná.');
  }

  const nextTurn = action==='end_turn' ? (p1?match.player2_id:match.player1_id) : match.turn_player_id;
  const incrementTurn = action==='end_turn' ? 1 : 0;
  const updated=await db.query(
    "UPDATE pvp_matches SET state=$1::jsonb,status=$2,winner_id=$3,turn_player_id=$4,turn_number=turn_number+$5,updated_at=now(),finished_at=CASE WHEN $2='completed' THEN now() ELSE NULL END WHERE id=$6 AND (turn_player_id=$7 OR $9='surrender') AND state=$8::jsonb AND status='active' RETURNING id,player1_id,player2_id,status,turn_number,turn_player_id,state,winner_id",
    [JSON.stringify(next),status,winner,nextTurn,incrementTurn,matchId,userId,JSON.stringify(state),action]
  );
  if(!updated.rows[0])return res.status(409).json({error:'El estado del duelo cambió. Actualiza la Arena e inténtalo de nuevo.'});
  const result=updated.rows[0];
  let reward = null;
  if(winner){
    const loser=winner===match.player1_id?match.player2_id:match.player1_id;
    // The match row is the durable idempotency gate. A retry after a transient
    // response/database failure cannot grant the same PvP rewards twice.
    const settlement = await db.query(`
      WITH claim AS (
        UPDATE pvp_matches
        SET rewards_applied = true
        WHERE id = $1 AND status = 'completed' AND winner_id = $2
          AND rewards_applied = false
          AND EXISTS (SELECT 1 FROM player_profiles WHERE user_id = $2)
          AND EXISTS (SELECT 1 FROM player_profiles WHERE user_id = $3)
        RETURNING id, player1_id, player2_id
      ),
      pair_limit AS (
        INSERT INTO pvp_pair_reward_limits (pair_key, reward_date, reward_count)
        SELECT LEAST(player1_id,player2_id) || ':' || GREATEST(player1_id,player2_id), CURRENT_DATE, 1
        FROM claim
        ON CONFLICT (pair_key,reward_date)
        DO UPDATE SET reward_count = pvp_pair_reward_limits.reward_count + 1, updated_at = now()
        WHERE pvp_pair_reward_limits.reward_count < 5
        RETURNING reward_count
      ),
      win_profile AS (
        UPDATE player_profiles
        SET wins=wins+1, xp=xp+100, shards=shards+50, rating=rating+25,
            level=LEAST(100,GREATEST(level,FLOOR((xp+100)/500.0)::integer+1)), updated_at=now()
        WHERE user_id=$2 AND EXISTS (SELECT 1 FROM pair_limit)
        RETURNING user_id
      ),
      loss_profile AS (
        UPDATE player_profiles
        SET losses=losses+1, xp=xp+25, rating=GREATEST(0,rating-20),
            level=LEAST(100,GREATEST(level,FLOOR((xp+25)/500.0)::integer+1)), updated_at=now()
        WHERE user_id=$3 AND EXISTS (SELECT 1 FROM pair_limit)
        RETURNING user_id
      ),
      win_audit AS (
        INSERT INTO game_audit_events (user_id,event_type,event_data)
        SELECT $2,'pvp_win',jsonb_build_object('match_id',$1,'reward_shards',50,'reward_xp',100,'rating_delta',25)
        FROM win_profile RETURNING id
      ),
      loss_audit AS (
        INSERT INTO game_audit_events (user_id,event_type,event_data)
        SELECT $3,'pvp_loss',jsonb_build_object('match_id',$1,'reward_xp',25,'rating_delta',-20)
        FROM loss_profile RETURNING id
      ),
      capped_audit AS (
        INSERT INTO game_audit_events (user_id,event_type,event_data)
        SELECT $2,'pvp_pair_reward_capped',jsonb_build_object('match_id',$1,'daily_pair_limit',5)
        FROM claim WHERE NOT EXISTS (SELECT 1 FROM pair_limit)
        RETURNING id
      )
      SELECT (SELECT count(*) FROM claim) AS claimed,
             (SELECT count(*) FROM win_profile) AS winner_updated,
             (SELECT count(*) FROM loss_profile) AS loser_updated
    `,[matchId,winner,loser]);
    if(Number(settlement.rows[0]?.claimed)===1 &&
       Number(settlement.rows[0]?.winner_updated)===1 &&
       Number(settlement.rows[0]?.loser_updated)===1){
      reward={shards:50,xp:100,rating:25,opponent_rating:-20};
    } else if(Number(settlement.rows[0]?.claimed)===1){
      reward={shards:0,xp:0,rating:0,capped:true};
    }
  }
  // Notifications are best-effort: a realtime outage must never block durable reward settlement.
  for (const recipient of [match.player1_id, match.player2_id]) {
    try { await events.publish('user:'+recipient,'pvp.state_changed',{match_id:matchId}); }
    catch (error) { console.warn('PvP state notification failed', { match_id: matchId }); }
  }
  const outcome = reward ? (userId===winner ? {result:'win',capped:reward.capped===true} : {result:'loss',capped:reward.capped===true,xp:reward.capped?0:25,rating:reward.capped?0:-20}) : null;
  return res.json({ok:true,match:publicMatch(result,userId),reward:userId===winner?reward:null,outcome});
}