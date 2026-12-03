/* HÉCATE PET storefront — front-end preview. No payment is processed here. */
const CHECKOUT_URLS = Object.freeze({
  "pass-premium": "",
  "skin-eclipse": "",
  "crystal-pack": "",
  "emote-moon": ""
});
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
function setSessionControls(active){byId("accountLogin").disabled=active;byId("accountRegister").disabled=active;byId("accountLogout").disabled=!active}
function renderInventory(items){
  if(!items.length){byId("accountInventory").textContent="Inventario vacío. Las recompensas se mostrarán aquí.";return}
  byId("accountInventory").innerHTML="<b>INVENTARIO DEL SERVIDOR</b>"+items.map(item=>'<span class="inventory-item">'+String(item.itemId).replace(/[&<>"]/g,"")+' <strong>× '+Number(item.quantity)+'</strong></span>').join("");
}
function renderRewards(snapshot){
  const xp=Math.max(0,Number(snapshot?.seasonXp)||0),level=Math.max(0,Math.min(100,Number(snapshot?.tier)||0));
  byId("levelValue").textContent=level;byId("xpValue").textContent=new Intl.NumberFormat("es-ES").format(xp);
  byId("progressBar").style.width=level+"%";byId("progressMarker").style.left=level+"%";
  const claimed=new Set(snapshot?.claimedRewardIds||[]),start=Math.min(Math.floor(Math.max(0,level-1)/10)*10+1,91),end=Math.min(start+9,100),rows=[];
  for(let tier=start;tier<=end;tier++){
    const required=1000*tier+25*(tier-1)*tier,rewardId="season_free_tier_"+tier,coins=35+tier*2,milestone=tier%10===0,unlocked=xp>=required,wasClaimed=claimed.has(rewardId);
    const item=milestone?"<small>+ 5 Polvo lunar</small>":"";
    const action=wasClaimed?'<span class="claim-state">RECLAMADA</span>':unlocked?'<button class="claim-reward" data-claim-tier="'+tier+'">Reclamar</button>':'<span class="claim-state">BLOQUEADA</span>';
    rows.push('<article class="reward-card '+(unlocked?"unlocked":"locked")+'"><span class="tier">NIV. '+tier+' · GRATUITO</span><div class="reward-art">'+(milestone?"☾":"✧")+'</div><div class="reward-copy"><b>'+coins+' monedas</b>'+item+action+'</div></article>');
  }
  for(let tier=start;tier<=end;tier++)rows.push('<article class="reward-card premium locked"><span class="tier">NIV. '+tier+' · PREMIUM</span><div class="reward-art">♛</div><div class="reward-copy"><b>Ruta cerrada</b><small>No disponible</small></div></article>');
  byId("rewardGrid").innerHTML=rows.join("");byId("rewardRange").textContent="NIVELES "+start+"–"+end+" DE 100 · DATOS DEL SERVIDOR";
  byId("passStatus").textContent="Cuenta conectada · ruta gratuita activa · premium deshabilitada";
}
async function refreshAccount(){
  const identity=await apiRequest("/v1/auth/me");
  const pass=await apiRequest("/v1/battle-pass/"+API_SEASON);renderRewards(pass);
  const inventory=await apiRequest("/v1/store/inventory");renderInventory(inventory.items||[]);
  setAccountStatus("Sesión activa: "+identity.username+" · progreso sincronizado.");setSessionControls(true);
}
async function authenticate(mode){
  apiBase=byId("apiBase").value.trim().replace(/\/$/,"");localStorage.setItem("hecate-api-base",apiBase);
  const username=byId("accountUsername").value.trim(),password=byId("accountPassword").value;
  if(!username||!password){setAccountStatus("Introduce usuario y contraseña.");return}
  try{
    const result=await apiRequest("/v1/auth/"+mode,{method:"POST",body:JSON.stringify({username,password})});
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
byId("accountLogout").addEventListener("click",()=>{authToken="";sessionStorage.removeItem("hecate-pet-token");setSessionControls(false);setAccountStatus("Sesión cerrada.");renderInventory([]);byId("passStatus").textContent="Conecta tu cuenta para cargar el progreso oficial.";byId("levelValue").textContent="—";byId("xpValue").textContent="—";byId("progressBar").style.width="0%";byId("progressMarker").style.left="0%";byId("rewardGrid").innerHTML=""});
if(authToken&&apiBase){refreshAccount().catch(error=>{authToken="";sessionStorage.removeItem("hecate-pet-token");setSessionControls(false);setAccountStatus("No se pudo restaurar la sesión: "+error.message)})}
else{setSessionControls(false);byId("levelValue").textContent="—";byId("xpValue").textContent="—";byId("rewardGrid").innerHTML="";byId("passStatus").textContent="Vista previa bloqueada: inicia sesión para ver el pase real."}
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
renderProducts();renderCart();renderRewards(12);
