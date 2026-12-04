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
function loadCart(){try{const saved=JSON.parse(localStorage.getItem("hecate-store-cart")||"[]");return Array.isArray(saved)?saved.filter(x=>products.some(p=>p.id===x.id)&&Number.isInteger(x.qty)&&x.qty>0&&x.qty<=5):[]}catch{return[]}}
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
  byId("cartItems").innerHTML=cart.length?cart.map(item=>{const p=products.find(x=>x.id===item.id);return `<div class="cart-row"><div><b>${p.name}</b><small>${item.qty} × ${money(p.price)}</small><div class="cart-quantity"><button class="remove-item" data-dec="${p.id}" aria-label="Restar una unidad de ${p.name}">−</button><span aria-label="Cantidad">${item.qty}</span><button class="remove-item" data-inc="${p.id}" aria-label="Añadir una unidad de ${p.name}" ${item.qty>=5?"disabled":""}>＋</button></div></div><div><b>${money(p.price*item.qty)}</b><button class="remove-item" data-remove="${p.id}" aria-label="Quitar ${p.name}">Quitar</button></div></div>`}).join(""):'<p class="empty-cart">Tu cesta está esperando su primera reliquia.</p>';
}
function setCart(open){byId("cartDrawer").classList.toggle("open",open);byId("cartBackdrop").classList.toggle("open",open);byId("cartDrawer").setAttribute("aria-hidden",String(!open));document.body.style.overflow=open?"hidden":""}
function addToCart(id){const item=cart.find(x=>x.id===id);if(item){if(item.qty>=5){showToast("Máximo de cinco unidades por producto.");return}item.qty++}else cart.push({id,qty:1});saveCart();showToast("Añadido a tu cesta lunar.");}
function battlePassReward(tier,premium){
  const milestone=tier%10===0;
  let item=null,quantity=0,glyph=premium?"♛":"✧";
  if(premium&&milestone){item="Reliquia de temporada";quantity=1;glyph="✦"}
  else if(premium&&tier%5===0){item="Fragmento oscuro";quantity=2;glyph="◇"}
  else if(!premium&&milestone){item="Polvo lunar";quantity=5;glyph="☾"}
  const coins=premium?80+tier*4:35+tier*2;
  const pvp=0;
  const xp=premium?30+tier:15+Math.floor(tier/2);
  return {glyph,item,quantity,coins,pvp,xp};
}
function renderRewards(level){
  const start=Math.min(Math.floor(Math.max(0,level-1)/10)*10+1,91);
  const end=Math.min(start+9,100);
  const rows=[];
  for(let tier=start;tier<=end;tier++){
    for(const premium of [false,true]){
      const reward=battlePassReward(tier,premium);
      const unlocked=tier<=level;
      const title=reward.item?reward.item:"Monedas";
      const detail=reward.item?`x${reward.quantity} · ${reward.coins} monedas`:`${reward.coins} monedas`;
      rows.push(`<div class="reward-card ${premium?"premium":""} ${unlocked?"unlocked":"locked"}"><span class="tier">NIV. ${tier} · ${premium?"PREMIUM":"GRATUITO"}</span><div class="reward-art">${reward.glyph}</div><div class="reward-copy"><b>${title}</b><small>${detail} · ${reward.xp} XP${reward.pvp?" · "+reward.pvp+" PVP":""}</small></div></div>`);
    }
  }
  byId("rewardGrid").innerHTML=rows.join("");
  const rangeLabel=byId("rewardRange");
  if(rangeLabel)rangeLabel.textContent=`MOSTRANDO NIVELES ${start}–${end} DE 100`;
}
document.addEventListener("click",event=>{
  const add=event.target.closest("[data-add]");if(add){addToCart(add.dataset.add);return}
  const remove=event.target.closest("[data-remove]");if(remove){cart=cart.filter(x=>x.id!==remove.dataset.remove);saveCart();return}
  const inc=event.target.closest("[data-inc]");if(inc){const item=cart.find(x=>x.id===inc.dataset.inc);if(item&&item.qty<5){item.qty++;saveCart()}return}
  const dec=event.target.closest("[data-dec]");if(dec){const item=cart.find(x=>x.id===dec.dataset.dec);if(item){item.qty--;if(item.qty<=0)cart=cart.filter(x=>x.id!==dec.dataset.dec);saveCart()}return}
  const filter=event.target.closest("[data-filter]");if(filter){document.querySelectorAll(".filter").forEach(x=>x.classList.toggle("active",x===filter));renderProducts(filter.dataset.filter);return}
  const productLink=event.target.closest("[data-product]");if(productLink){event.preventDefault();addToCart(productLink.dataset.product);setCart(true)}
});
byId("cartOpen").addEventListener("click",()=>setCart(true));
byId("cartClose").addEventListener("click",()=>setCart(false));
byId("cartBackdrop").addEventListener("click",()=>setCart(false));
document.addEventListener("keydown",event=>{if(event.key==="Escape")setCart(false)});
byId("checkoutButton").addEventListener("click",()=>{
  if(!cart.length){showToast("Tu cesta está vacía.");return}
  const urls=[...new Set(cart.map(x=>CHECKOUT_URLS[x.id]).filter(Boolean))];
  if(cart.length===1&&urls.length===1){window.open(urls[0],"_blank","noopener,noreferrer");return}
  showToast("Pago desactivado: primero hay que conectar el proveedor y validar la entrega de objetos.");
});
byId("progressDemo").addEventListener("input",event=>{
  const level=Number(event.target.value);byId("levelValue").textContent=level;
  byId("progressBar").style.width=level+"%";document.querySelector(".progress-track i").style.left=level+"%";
  const seasonXp=level===0?0:1000*level+25*(level-1)*level;
  byId("xpValue").textContent=new Intl.NumberFormat("es-ES").format(seasonXp);
  renderRewards(level);
});
byId("menuToggle").addEventListener("click",()=>{const nav=byId("mainNav");const open=nav.classList.toggle("open");byId("menuToggle").setAttribute("aria-expanded",String(open))});
document.querySelectorAll("#mainNav a").forEach(a=>a.addEventListener("click",()=>{byId("mainNav").classList.remove("open");byId("menuToggle").setAttribute("aria-expanded","false")}));

async function renderDiamondRoster(){
  const root=byId("diamondRoster");
  if(!root)return;
  try{
    const response=await fetch("../data/diamond-gods-deck.json",{cache:"no-store"});
    if(!response.ok)throw new Error("No se pudo cargar el catálogo");
    const catalog=await response.json();
    if(!Array.isArray(catalog.gods)||catalog.gods.length!==13)throw new Error("Catálogo incompleto");
    root.replaceChildren();
    for(const god of catalog.gods){
      const card=document.createElement("article");card.className="diamond-god";
      const name=document.createElement("strong");name.textContent=god.name;
      const form=document.createElement("small");form.textContent=(god.form==="dragon"?"Dragón":"Lobo")+" · "+god.element+" · "+god.rarity;
      const evolutions=document.createElement("div");evolutions.className="diamond-evolutions";
      for(const evolution of god.evolutions){
        const line=document.createElement("div");
        const level=document.createElement("span");level.textContent="NIV. "+evolution.requiredLevel+" · ";
        line.append(level,document.createTextNode(evolution.name));
        evolutions.append(line);
      }
      card.append(name,form,evolutions);root.append(card);
    }
  }catch(error){
    root.replaceChildren();
    const message=document.createElement("p");message.className="diamond-error";
    message.textContent="El catálogo de dioses no está disponible en esta vista. Abre la tienda mediante un servidor web para cargar los datos.";
    root.append(message);
  }
}

renderProducts();renderCart();renderRewards(12);renderDiamondRoster();
