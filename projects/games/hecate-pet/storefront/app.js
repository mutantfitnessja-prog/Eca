/* HÉCATE PET storefront — front-end preview. No payment is processed here. */
const CHECKOUT_URLS = Object.freeze({
  "pass-premium": "",
  "skin-eclipse": "",
  "crystal-pack": "",
  "emote-moon": ""
});
const CARD_FAMILY_LABELS={ASSAULT:"Asalto",GUARD:"Guardia",BOND:"Vínculo",RITUAL:"Ritual",RELIC:"Reliquia"};
const CARD_RARITY_LABELS={COMMON:"Común",RARE:"Rara",EPIC:"Épica",LEGENDARY:"Legendaria"};
const CARD_EFFECT_LABELS={DAMAGE:"Daño",SHIELD:"Escudo",HEAL:"Curación",POISON:"Veneno",DRAW:"Robo",ENERGY:"Energía"};
const CARD_GLYPHS={ASSAULT:"⚔",GUARD:"⬡",BOND:"♡",RITUAL:"☾",RELIC:"✧"};
let officialCards=[],starterDecks={},deckIds=loadDeck(),cardFamily="ALL";
function loadDeck(){try{const saved=JSON.parse(localStorage.getItem("hecate-card-deck")||"[]");return Array.isArray(saved)?saved.filter(x=>typeof x==="string").slice(0,20):[]}catch{return[]}}
function saveDeck(){localStorage.setItem("hecate-card-deck",JSON.stringify(deckIds));renderDeck();renderCardCatalog();if(authToken&&apiBase)syncDeckToServer()}
function escapeHtml(value){return String(value).replace(/[&<>"']/g,char=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[char]))}
function cardLimit(card){return card.rarity==="LEGENDARY"?1:2}
function deckCount(id){return deckIds.filter(x=>x===id).length}
function renderCardCatalog(){
  if(!officialCards.length)return;
  const query=(byId("cardSearch").value||"").trim().toLocaleLowerCase("es");
  const visible=officialCards.filter(card=>(cardFamily==="ALL"||card.family===cardFamily)&&(!query||[card.id,card.name,card.description,CARD_FAMILY_LABELS[card.family],CARD_EFFECT_LABELS[card.effect]].join(" ").toLocaleLowerCase("es").includes(query)));
  byId("cardCatalogGrid").innerHTML=visible.map(card=>{
    const count=deckCount(card.id),blocked=deckIds.length>=20||count>=cardLimit(card);
    return '<article class="tactical-card rarity-'+card.rarity.toLowerCase()+'"><div class="tactical-card-top"><span>'+CARD_FAMILY_LABELS[card.family]+'</span><span class="card-cost">'+card.cost+' EN</span></div><div class="tactical-glyph">'+CARD_GLYPHS[card.family]+'</div><h3>'+escapeHtml(card.name)+'</h3><p>'+escapeHtml(card.description)+'</p><div class="tactical-card-meta"><span>'+CARD_RARITY_LABELS[card.rarity]+'</span><span>'+CARD_EFFECT_LABELS[card.effect]+' · '+card.value+'</span></div><button data-card-add="'+card.id+'" '+(blocked?"disabled":"")+'>'+(count?"Añadir · "+count+"/"+cardLimit(card):"Añadir al mazo")+'</button></article>';
  }).join("")||'<p class="card-empty">No hay cartas que coincidan con la búsqueda.</p>';
  byId("cardCatalogStatus").textContent=visible.length+" de "+officialCards.length+" cartas oficiales · catálogo sincronizado desde CardCatalog.kt";
}
function renderDeck(){
  const count=deckIds.length,selected=deckIds.map(id=>officialCards.find(card=>card.id===id)).filter(Boolean);
  byId("deckCount").textContent=count;byId("deckMeterFill").style.width=(count/20*100)+"%";
  const average=selected.length?selected.reduce((sum,card)=>sum+card.cost,0)/selected.length:0,damage=selected.filter(card=>["DAMAGE","POISON"].includes(card.effect)).length,defense=selected.filter(card=>card.effect==="SHIELD").length,support=selected.filter(card=>["HEAL","DRAW","ENERGY"].includes(card.effect)).length,style=selected.length===0?"SIN CARTAS":damage>=count*.55?"AGRESIVO":defense>=count*.45?"DEFENSIVO":support>=count*.45?"TÁCTICO":"EQUILIBRADO";
  byId("deckSummary").textContent=(count===20?"Mazo completo":"Faltan "+(20-count)+" cartas")+" · "+style+" · coste medio "+average.toFixed(1)+" de energía.";
  const grouped=selected.reduce((acc,card)=>{acc[card.id]=(acc[card.id]||0)+1;return acc},{});
  byId("deckList").innerHTML=Object.entries(grouped).map(([id,qty])=>{const card=officialCards.find(item=>item.id===id);return '<div class="deck-entry"><span>'+escapeHtml(card.name)+' <small>×'+qty+'</small></span><button data-deck-remove="'+id+'" aria-label="Quitar '+escapeHtml(card.name)+'">−</button></div>'}).join("")||'<p class="card-empty">Tu mazo está vacío.</p>';
}
async function loadOfficialCards(){
  try{
    const [response,starterResponse]=await Promise.all([fetch("./assets/cards.json",{cache:"no-cache"}),fetch("./assets/starter-decks.json",{cache:"no-cache"})]);if(!response.ok||!starterResponse.ok)throw new Error("No se pudo cargar el catálogo o los mazos iniciales.");
    const [data,starterData]=await Promise.all([response.json(),starterResponse.json()]);if(!Array.isArray(data.cards)||data.cards.length!==90||new Set(data.cards.map(card=>card.id)).size!==90)throw new Error("El catálogo no supera la validación de integridad.");
    const validIds=new Set(data.cards.map(card=>card.id));if(!starterData.decks||Object.keys(starterData.decks).length!==4||Object.values(starterData.decks).some(deck=>deck.length!==20||deck.some(id=>!validIds.has(id))))throw new Error("Los mazos iniciales no superan la validación.");
    officialCards=data.cards;starterDecks=starterData.decks;const normalized=[];for(const id of deckIds){const card=officialCards.find(item=>item.id===id);if(card&&normalized.length<20&&normalized.filter(value=>value===id).length<cardLimit(card))normalized.push(id)}const changed=normalized.length!==deckIds.length;deckIds=normalized;if(changed)localStorage.setItem("hecate-card-deck",JSON.stringify(deckIds));renderCardCatalog();renderDeck();
  }catch(error){byId("cardCatalogStatus").textContent=error.message+" Ejecuta la tienda mediante un servidor web local."}
}
function loadStarterDeck(id){const preset=starterDecks[id];if(!preset)return;deckIds=preset.slice();saveDeck();showToast("Mazo "+id+" cargado.");}
function addCardToDeck(id){
  const card=officialCards.find(item=>item.id===id);if(!card)return;
  if(deckIds.length>=20){showToast("El mazo ya tiene 20 cartas.");return}
  if(deckCount(id)>=cardLimit(card)){showToast("Límite de copias alcanzado para esta carta.");return}
  deckIds.push(id);saveDeck();
}
function removeCardFromDeck(id){const index=deckIds.lastIndexOf(id);if(index>=0){deckIds.splice(index,1);saveDeck()}}
byId("cardSearch").addEventListener("input",renderCardCatalog);
byId("cardRarity").addEventListener("change",renderCardCatalog);byId("cardSort").addEventListener("change",renderCardCatalog);
byId("clearDeck").addEventListener("click",()=>{deckIds=[];saveDeck();});
byId("exportDeck").addEventListener("click",async()=>{if(deckIds.length!==20){showToast("Completa las 20 cartas antes de copiar el mazo.");return}try{await navigator.clipboard.writeText(JSON.stringify({version:1,cards:deckIds},null,2));showToast("Mazo copiado.");}catch{showToast("No se pudo acceder al portapapeles en este navegador.");}});
document.addEventListener("click",event=>{
  const family=event.target.closest("[data-card-family]");if(family){cardFamily=family.dataset.cardFamily;document.querySelectorAll(".card-filter").forEach(button=>button.classList.toggle("active",button===family));renderCardCatalog();return}
  const add=event.target.closest("[data-card-add]");if(add){addCardToDeck(add.dataset.cardAdd);return}
  const remove=event.target.closest("[data-deck-remove]");if(remove){removeCardFromDeck(remove.dataset.deckRemove);return}const starter=event.target.closest("[data-starter-deck]");if(starter)loadStarterDeck(starter.dataset.starterDeck);
});
loadOfficialCards();
const products = [
  {id:"pass-premium",name:"Pase Eclipse Premium",category:"pass",price:9.99,label:"TEMPORADA 01",glyph:"☾",description:"Desbloquea la ruta premium y sus recompensas cosméticas."},
  {id:"skin-eclipse",name:"Aspecto Guardián Umbrío",category:"cosmetic",price:6.49,label:"LEGENDARIO",glyph:"♜",description:"Una apariencia ceremonial para tu criatura favorita."},
  {id:"crystal-pack",name:"Saco de cristales lunares",category:"currency",price:3.49,label:"RECURSO",glyph:"◇",description:"Paquete de cristales para contenido de personalización."},
  {id:"emote-moon",name:"Emote Danza Lunar",category:"cosmetic",price:2.49,label:"EXPRESIÓN",glyph:"✧",description:"Celebra tus victorias con una animación especial."}
];
const money = value => new Intl.NumberFormat("es-ES",{style:"currency",currency:"EUR"}).format(value);
const byId = id => document.getElementById(id);
let cart = loadCart();
function loadCart(){try{const saved=JSON.parse(localStorage.getItem("hecate-store-cart")||"[]");return Array.isArray(saved)?saved.filter(x=>products.some(p=>p.id===x.id)&&Number.isInteger(x.qty)&&x.qty>0&&x.qty<20):[]}catch{return[]}}
function saveCart(){localStorage.setItem("hecate-store-cart",JSON.stringify(cart));renderCart()}
function showToast(message){const toast=byId("toast");toast.textContent=message;toast.classList.add("show");clearTimeout(showToast.timer);showToast.timer=setTimeout(()=>toast.classList.remove("show"),2800)}
function renderProducts(filter="all"){
  const list=products.filter(p=>filter==="all"||p.category===filter);
  byId("productGrid").innerHTML=list.map(p=>`<article class="product-card"><div class="product-visual"><span class="product-label">${p.label}</span><span class="product-glyph">${p.glyph}</span></div><div class="product-info"><h3>${p.name}</h3><p>${p.description}</p><div class="product-bottom"><span class="price">${money(p.price)}</span><button class="add-button" data-add="${p.id}" aria-label="Añadir ${p.name} a la cesta">＋</button></div></div></article>`).join("");
}
function renderCart(){
  const count=cart.reduce((sum,item)=>sum+item.qty,0);
  byId("cartCount").textContent=count;
  const total=cart.reduce((sum,item)=>sum+products.find(p=>p.id===item.id).price*item.qty,0);
  byId("cartTotal").textContent=money(total);
  byId("cartItems").innerHTML=cart.length?cart.map(item=>{const p=products.find(x=>x.id===item.id);return `<div class="cart-row"><div><b>${p.name}</b><small>${item.qty} × ${money(p.price)}</small></div><div><b>${money(p.price*item.qty)}</b><button class="remove-item" data-remove="${p.id}" aria-label="Quitar ${p.name}">Quitar</button></div></div>`}).join(""):'<p class="empty-cart">Tu cesta está esperando su primera reliquia.</p>';
}
function setCart(open){byId("cartDrawer").classList.toggle("open",open);byId("cartBackdrop").classList.toggle("open",open);byId("cartDrawer").setAttribute("aria-hidden",String(!open));document.body.style.overflow=open?"hidden":""}
function addToCart(id){const item=cart.find(x=>x.id===id);if(item){if(item.qty>=5){showToast("Máximo de cinco unidades por producto.");return}item.qty++}else cart.push({id,qty:1});saveCart();showToast("Añadido a tu cesta lunar.");}
const API_SEASON = "eclipse-1";
let apiBase = localStorage.getItem("hecate-api-base") || "";
let deckSyncQueue=Promise.resolve();
let authToken = sessionStorage.getItem("hecate-pet-token") || "";
function apiUrl(path){return apiBase.replace(/\/$/,"")+path}
async function apiRequest(path,options={}){
  if(!apiBase)throw new Error("Configura primero la URL del servidor.");
  const headers={"Content-Type":"application/json",...(options.headers||{})};
  if(authToken)headers.Authorization="Bearer "+authToken;
  const response=await fetch(apiUrl(path),{...options,headers});
  const body=await response.json().catch(()=>({detail:"Respuesta no válida del servidor."}));
  if(!response.ok)throw new Error(body.detail||("Error HTTP "+response.status));
  return body;
}
function setAccountStatus(message){byId("accountStatus").textContent=message}
function syncDeckToServer(){const snapshot=deckIds.slice();deckSyncQueue=deckSyncQueue.catch(()=>{}).then(()=>apiRequest("/v1/cards/deck",{method:"PUT",body:JSON.stringify({cardIds:snapshot})}));deckSyncQueue.then(()=>{byId("deckSyncStatus").textContent="Mazo sincronizado con tu cuenta."}).catch(error=>{byId("deckSyncStatus").textContent="Guardado local; error al sincronizar: "+error.message})}
function setSessionControls(active){byId("accountLogin").disabled=active;byId("accountRegister").disabled=active;byId("accountLogout").disabled=!active}
function renderInventory(items){
  if(!items.length){byId("accountInventory").textContent="Inventario vacío. Las recompensas se mostrarán aquí.";return}
  byId("accountInventory").innerHTML="<b>INVENTARIO DEL SERVIDOR</b>"+items.map(item=>'<span class="inventory-item">'+String(item.itemId).replace(/[&<>"]/g,"")+' <strong>× '+Number(item.quantity)+'</strong></span>').join("");
}
function renderRewards(snapshot){
  const xp=Math.max(0,Number(snapshot?.seasonXp)||0),level=Math.max(0,Math.min(100,Number(snapshot?.tier)||0));
  byId("levelValue").textContent=level;byId("xpValue").textContent=new Intl.NumberFormat("es-ES").format(xp);
  const required=tier=>1000*tier+25*(tier-1)*tier,previous=level>0?required(level):0,next=level<100?required(level+1):previous,within=level>=100?100:Math.max(0,Math.min(100,(xp-previous)/Math.max(1,next-previous)*100));byId("progressBar").style.width=within+"%";byId("progressMarker").style.left=within+"%";
  const claimed=new Set(snapshot?.claimedRewardIds||[]),start=Math.min(Math.floor(Math.max(0,level-1)/10)*10+1,91),end=Math.min(start+9,100),rows=[];
  for(let tier=start;tier<=end;tier++){
    const required=1000*tier+25*(tier-1)*tier,rewardId="season_free_tier_"+tier,coins=35+tier*2,milestone=tier%10===0,unlocked=xp>=required,wasClaimed=claimed.has(rewardId);
    const item=milestone?"<small>+ 5 Polvo lunar</small>":"";
    const action=wasClaimed?'<span class="claim-state">RECLAMADA</span>':unlocked?'<button class="claim-reward" data-claim-tier="'+tier+'">Reclamar</button>':'<span class="claim-state">BLOQUEADA</span>';
    rows.push('<article class="reward-card '+(unlocked?"unlocked":"locked")+'"><span class="tier">NIV. '+tier+' · GRATUITO</span><div class="reward-art">'+(milestone?"☾":"✧")+'</div><div class="reward-copy"><b>'+coins+' monedas</b>'+item+action+'</div></article>');
  }
  for(let tier=start;tier<=end;tier++)rows.push('<article class="reward-card premium locked"><span class="tier">NIV. '+tier+' · PREMIUM</span><div class="reward-art">♛</div><div class="reward-copy"><b>Ruta cerrada</b><small>No disponible</small></div></article>');
  byId("rewardGrid").innerHTML=rows.join("");byId("rewardRange").textContent="NIVELES "+start+"–"+end+" DE 100 · DATOS DEL SERVIDOR";
  byId("passStatus").textContent=level>=100?"Nivel máximo alcanzado · ruta premium deshabilitada":"Cuenta conectada · "+Math.max(0,next-xp)+" XP para el siguiente nivel · ruta premium deshabilitada";
}
function renderPvpStats(profile,history){
  const values=[["ELO",profile.rating],["VICTORIAS",profile.wins],["DERROTAS",profile.losses],["PUNTOS PvP",profile.pvpPoints],["PARTIDAS",profile.matchesPlayed]];
  const stats=values.map(([label,value])=>'<div class="pvp-stat"><small>'+label+'</small><strong>'+Number(value||0).toLocaleString("es-ES")+'</strong></div>').join("");
  const matches=(history.matches||[]).map(match=>'<div class="match-history '+(match.result==="WIN"?"win":"loss")+'"><span>'+(match.result==="WIN"?"VICTORIA":"DERROTA")+'</span><b>'+(match.ratingDelta>0?"+":"")+Number(match.ratingDelta)+'</b><small>'+new Date(Number(match.settledAt)*1000).toLocaleDateString("es-ES")+'</small></div>').join("");
  byId("accountPvpStats").innerHTML='<div class="pvp-stat-grid">'+stats+'</div><h4>ÚLTIMOS DUELOS</h4>'+(matches||'<p class="card-empty">Todavía no hay duelos liquidados.</p>');
}
function renderLeaderboard(data){
  const entries=(data.entries||[]).slice(0,5);
  byId("leaderboardPanel").innerHTML='<h4>TOP 5 · CLASIFICACIÓN GLOBAL</h4>'+(entries.length?entries.map(item=>'<div class="leaderboard-row"><span>#'+Number(item.rank)+'</span><b>'+escapeHtml(item.username)+'</b><strong>'+Number(item.rating)+' ELO</strong></div>').join(""):'<p class="card-empty">Todavía no hay jugadores clasificados.</p>');
}
function renderMissions(data){
  const groups=[["daily","DIARIAS"],["weekly","SEMANALES"]];
  byId("missionBoard").innerHTML=groups.map(([period,label])=>'<section class="mission-group"><h4>'+label+'</h4>'+((data[period]?.missions||[]).map(mission=>'<article class="mission-item"><div><b>'+escapeHtml(mission.title)+'</b><small>'+mission.progress+' / '+mission.target+' · '+mission.coins+' monedas</small></div>'+(mission.claimed?'<span class="claim-state">RECLAMADA</span>':mission.completed?'<button data-claim-mission-period="'+period+'" data-claim-mission-id="'+mission.id+'">Reclamar</button>':'<span class="claim-state">EN CURSO</span>')+'</article>').join("")||'<p class="card-empty">Sin misiones disponibles.</p>')+'</section>').join("");
}
async function claimMission(period,missionId){
  try{await apiRequest("/v1/missions/claim",{method:"POST",body:JSON.stringify({period,missionId})});showToast("Recompensa de misión añadida al inventario.");await refreshAccount()}
  catch(error){showToast(error.message)}
}
async function refreshAccount(){
  const identity=await apiRequest("/v1/auth/me");
  const remoteDeck=await apiRequest("/v1/cards/deck");
  if(remoteDeck.saved){deckIds=remoteDeck.cardIds;localStorage.setItem("hecate-card-deck",JSON.stringify(deckIds));byId("deckSyncStatus").textContent="Mazo recuperado de tu cuenta."}
  else if(deckIds.length){await apiRequest("/v1/cards/deck",{method:"PUT",body:JSON.stringify({cardIds:deckIds})});byId("deckSyncStatus").textContent="Mazo local subido a tu cuenta."}
  renderDeck();renderCardCatalog();
  const pass=await apiRequest("/v1/battle-pass/"+API_SEASON);renderRewards(pass);
  const [inventory,profile,history,missions,leaderboard]=await Promise.all([apiRequest("/v1/store/inventory"),apiRequest("/v1/pvp/profile"),apiRequest("/v1/pvp/history?limit=5"),apiRequest("/v1/missions"),apiRequest("/v1/pvp/leaderboard?limit=5")]);
  renderInventory(inventory.items||[]);renderPvpStats(profile,history);renderMissions(missions);renderLeaderboard(leaderboard);
  setAccountStatus("Sesión activa: "+identity.username+" · progreso sincronizado.");setSessionControls(true);
}
async function authenticate(mode){
  apiBase=byId("apiBase").value.trim().replace(/\/$/,"");localStorage.setItem("hecate-api-base",apiBase);
  const username=byId("accountUsername").value.trim(),password=byId("accountPassword").value;
  if(!username||!password){setAccountStatus("Introduce usuario y contraseña.");return}
  try{
    let result=await apiRequest("/v1/auth/"+mode,{method:"POST",body:JSON.stringify({username,password})});
    if(mode==="register")result=await apiRequest("/v1/auth/login",{method:"POST",body:JSON.stringify({username,password})});
    authToken=result.accessToken;sessionStorage.setItem("hecate-pet-token",authToken);await refreshAccount();
  }catch(error){authToken="";sessionStorage.removeItem("hecate-pet-token");setSessionControls(false);setAccountStatus(error.message+" Comprueba URL y CORS del servidor.")}
}
async function claimReward(tier){
  try{await apiRequest("/v1/battle-pass/claim",{method:"POST",body:JSON.stringify({seasonId:API_SEASON,tier,track:"FREE"})});showToast("Recompensa del nivel "+tier+" reclamada.");await refreshAccount()}
  catch(error){showToast(error.message)}
}
byId("apiBase").value=apiBase;
byId("accountLogin").addEventListener("click",()=>authenticate("login"));
byId("accountRegister").addEventListener("click",()=>authenticate("register"));
byId("accountLogout").addEventListener("click",()=>{authToken="";sessionStorage.removeItem("hecate-pet-token");setSessionControls(false);setAccountStatus("Sesión cerrada.");renderInventory([]);byId("accountPvpStats").textContent="Las estadísticas aparecerán al conectar tu cuenta.";byId("leaderboardPanel").textContent="Inicia sesión para consultar la clasificación.";byId("missionBoard").textContent="Las misiones aparecerán al conectar tu cuenta.";byId("deckSyncStatus").textContent="Mazo guardado en este dispositivo; sin sesión de cuenta.";byId("passStatus").textContent="Conecta tu cuenta para cargar el progreso oficial.";byId("levelValue").textContent="—";byId("xpValue").textContent="—";byId("progressBar").style.width="0%";byId("progressMarker").style.left="0%";byId("rewardGrid").innerHTML=""});
if(authToken&&apiBase){refreshAccount().catch(error=>{authToken="";sessionStorage.removeItem("hecate-pet-token");setSessionControls(false);setAccountStatus("No se pudo restaurar la sesión: "+error.message);byId("accountPvpStats").textContent="Inicia sesión para consultar estadísticas.";byId("missionBoard").textContent="Inicia sesión para consultar misiones."})}
else{setSessionControls(false);byId("levelValue").textContent="—";byId("xpValue").textContent="—";byId("rewardGrid").innerHTML="";byId("passStatus").textContent="Vista previa bloqueada: inicia sesión para ver el pase real."}
document.addEventListener("click",event=>{const reward=event.target.closest("[data-claim-tier]");if(reward)claimReward(Number(reward.dataset.claimTier));const mission=event.target.closest("[data-claim-mission-id]");if(mission)claimMission(mission.dataset.claimMissionPeriod,mission.dataset.claimMissionId);});
document.addEventListener("click",event=>{
  const add=event.target.closest("[data-add]");if(add){addToCart(add.dataset.add);return}
  const remove=event.target.closest("[data-remove]");if(remove){cart=cart.filter(x=>x.id!==remove.dataset.remove);saveCart();return}
  const filter=event.target.closest("[data-filter]");if(filter){document.querySelectorAll(".filter").forEach(x=>x.classList.toggle("active",x===filter));renderProducts(filter.dataset.filter);return}
  const productLink=event.target.closest("[data-product]");if(productLink){event.preventDefault();addToCart(productLink.dataset.product);setCart(true)}
});
byId("cartOpen").addEventListener("click",()=>setCart(true));
byId("cartClose").addEventListener("click",()=>setCart(false));
byId("cartBackdrop").addEventListener("click",()=>setCart(false));
byId("checkoutButton").addEventListener("click",()=>{
  if(!cart.length){showToast("Tu cesta está vacía.");return}
  const urls=[...new Set(cart.map(x=>CHECKOUT_URLS[x.id]).filter(Boolean))];
  if(cart.length===1&&urls.length===1){window.open(urls[0],"_blank","noopener,noreferrer");return}
  showToast("Pago desactivado: primero hay que conectar el proveedor y validar la entrega de objetos.");
});

byId("menuToggle").addEventListener("click",()=>{const nav=byId("mainNav");const open=nav.classList.toggle("open");byId("menuToggle").setAttribute("aria-expanded",String(open))});
document.querySelectorAll("#mainNav a").forEach(a=>a.addEventListener("click",()=>{byId("mainNav").classList.remove("open");byId("menuToggle").setAttribute("aria-expanded","false")}));
renderProducts();renderCart();
