const app=document.getElementById('app'),COL='#e51b2b #0b6cff #ffd21e #2ebd2e #8e24e8 #ff7a00 #ff3d9a #35d8f0 #12127a #0e8c78 #8a4b25 #b9c2d0'.split(' ');
const today=()=>Math.floor((Date.now()-new Date().getTimezoneOffset()*6e4)/864e5);
let P={coins:200,stars:{},saved:null,music:.4,volume:.8,vibrate:true,low:false,symbols:false,showBaby:true,lastLogin:0,streak:0,daily:0,deep:0};
try{Object.assign(P,JSON.parse(localStorage.chromosort))}catch{}
const store=()=>{try{localStorage.chromosort=JSON.stringify(P)}catch{}};
const unlocked=()=>Math.min(Math.max(0,...Object.keys(P.stars).map(Number))+1,3000);

// audio
const music=new Audio('a/lullaby.mp3');music.loop=true;let muted=false;
const playMusic=()=>{music.volume=P.music;P.music&&!muted&&!document.hidden?music.play().catch(()=>{}):music.pause()};
const sfx=n=>{if(!P.volume||muted)return;const a=new Audio(`a/${n}.wav`);a.volume=P.volume;a.play().catch(()=>{})};
addEventListener('pointerdown',playMusic);document.addEventListener('visibilitychange',playMusic);
const buzz=n=>P.vibrate&&navigator.vibrate?.(n);

// Poki
const ADS=false; // videos for undo, +30s and double coins (off)
let playing=false,adBusy=false;
const play=on=>{playing=on};
const canAd=()=>typeof y8Sdk?.showAd==='function';
const mute=()=>{muted=true;playMusic()},unmute=()=>{muted=false;playMusic()};
// All Y8 ad calls go through here. Resolves true only when a rewarded video was watched.
function showAd(type,name){
  if(adBusy)return Promise.resolve(false);
  if(!canAd()){console.warn('Y8 showAd is not available');return Promise.resolve(false)}
  adBusy=true;
  return new Promise(done=>{
    let watched=false,over=false;
    const end=()=>{if(over)return;over=true;clearTimeout(wait);adBusy=false;unmute();done(watched)};
    const wait=setTimeout(end,8000);
    const o={type,name,beforeAd:()=>{clearTimeout(wait);mute()},afterAd:unmute,adBreakDone:end};
    if(type==='reward')Object.assign(o,{beforeReward:show=>show(),adViewed:()=>{watched=true},adDismissed:()=>{}});
    try{y8Sdk.showAd(o)}catch(e){console.warn(e);end()}
  });
}
const commercial=()=>showAd('next','level-complete');
const rewarded=()=>showAd('reward','help');

// worker
const worker=new Worker('engine.js'),waiting={};let jobId=0;
worker.onmessage=e=>{waiting[e.data.id]?.(e.data.out);delete waiting[e.data.id]};
const ask=m=>new Promise(r=>{waiting[++jobId]=r;worker.postMessage({...m,id:jobId})});

// helpers
let cleanup=()=>{};
function el(html){const t=document.createElement('template');t.innerHTML=html.trim();return t.content.firstChild}
function page(html,on={}){cleanup();cleanup=()=>{};play(false);document.body.className=P.low?'calm':'';app.innerHTML=`<div class="page">${html}</div>`;bind(app,on)}
function bind(root,on){root.querySelectorAll('[data-a]').forEach(b=>b.onclick=()=>on[b.dataset.a]?.(b.dataset.v))}
const btn=(a,t,c='',cls='',off=false,v='')=>`<button data-a="${a}" data-v="${v}" class="${cls}" style="${c&&!off?'--c:'+c:''}" ${off?'disabled':''}>${t}</button>`;
const closeModal=()=>app.querySelector('.modal')?.remove();
function modal(html,on){closeModal();const m=el(`<div class="modal"><div class="box">${html}</div></div>`);app.append(m);bind(m,on)}
const clock=s=>`${String(s/60|0).padStart(2,'0')}:${String(s%60).padStart(2,'0')}`;

function lobby(){const d=today();
page(`<div class="row">${btn('set','Settings')}<b class="gold">🪙 ${P.coins}</b>${btn('help','Help')}</div><img class="logo" src="a/logo.webp" alt="Chromosort">
<div class="row mascots"><img src="a/splashy.webp"><h1>LET’S PLAY!</h1><img src="a/bubbly.webp"></div>
${btn('solo',`<span class="gold">SOLO ADVENTURE ▶</span><small>Level ${unlocked()} · ★ ${Object.values(P.stars).reduce((a,b)=>a+b,0)}</small>`,'','big')}
${btn('multi','PLAY WITH FRIENDS','#1db954','big')}
${btn('daily',`DAILY CHALLENGE<small>${P.daily===d?'Completed today. Replay for fun':'Win 100 coins'}</small>`,'#922fff','big')}
${btn('deep',`DEEP TUBES: 10 LAYERS<small>${P.deep===d?'Completed today. Replay for fun':'Win 150 coins'}</small>`,'#f22ebb','big')}
${btn('claim',P.lastLogin>=d?`Daily reward claimed · ${P.streak} day streak`:'Claim daily reward','#1db954','',P.lastLogin>=d)}
<b class="gold">Every drop counts. Every second matters!</b>`,{
solo:()=>levels((unlocked()-1)/20|0),daily:()=>open(0),deep:()=>open(-1),set:settings,multi:()=>window.multi(),
help:()=>modal(`<h2 class="gold">How to play</h2><p>Tap a tube, then another, or drag between them. You can pour onto the same colour or into an empty tube. Fill each tube with a single colour to win.</p>${btn('ok','GOT IT','#1db954')}`,{ok:closeModal}),
claim:()=>{P.streak=P.lastLogin===d-1?P.streak+1:1;P.coins+=40+10*Math.min(P.streak,7);P.lastLogin=d;store();lobby()}})}
function levels(pg){const u=unlocked();let h='';for(let n=pg*20+1;n<=pg*20+20;n++){const c=catOf(n),s=P.stars[n]||0;h+=btn('go',`${n>u?'🔒 ':''}${n}<small class="gold">${'★'.repeat(s)}${'☆'.repeat(3-s)}</small>${c?`<small>${CATS[c][0]}</small>`:''}`,CATS[c][2],n===u?'now':'',n>u,n)}
page(`<div class="row">${btn('back','Back')}<b>Levels ${pg*20+1}–${pg*20+20}</b>${btn('last','Latest')}</div><div class="grid">${h}</div><div class="row eq">${btn('p','◀','','',!pg)}${btn('n','▶','','',pg===149)}</div>`,{back:lobby,last:()=>levels((u-1)/20|0),p:()=>levels(pg-1),n:()=>levels(pg+1),go:n=>open(+n)})}
function settings(){const s=(k,t)=>`<label>${t}<input type="range" min="0" max="1" step=".05" data-k="${k}" value="${P[k]}"></label>`,c=(k,t)=>`<label>${t}<input type="checkbox" data-k="${k}" ${P[k]?'checked':''}></label>`;
page(`${btn('back','Back')}<h2>Settings</h2><div class="panel page" style="height:auto;flex:none">${s('music','Music volume')}${s('volume','Sound effects volume')}${c('vibrate','Vibration')}${c('low','Low graphics')}${c('symbols','Colour symbols')}${c('showBaby','Show baby')}</div>`,{back:lobby});
app.querySelectorAll('[data-k]').forEach(i=>i.onchange=()=>{P[i.dataset.k]=i.type==='checkbox'?i.checked:+i.value;store();playMusic();document.body.className=P.low?'calm':''})}

// game
let G=null,opening=0;
async function open(n,race){const token=++opening,day=n<=0?today():0;page('<h2 style="margin:auto">Mixing colours…</h2>');
const L=await ask({n,day});if(token!==opening)return;
const s=!race&&P.saved?.n===n&&P.saved.day===day?P.saved:null;
G={n,day,race,L,b:L.board,hist:[],extra:false,seen:null,secs:0,bonus:0,sel:null,anim:null,hint:null,msg:'',won:false,ads:0};
if(L.cat===HIDDEN)G.seen=L.board.tubes.map(t=>t.length-run(t));
if(s)for(const k of['b','hist','extra','seen','secs','bonus'])G[k]=s[k];
screen()}
const limit=()=>G.L.cat===LIMIT?G.L.par+Math.max(2,G.L.par*Math.max(5,20-(G.n/200|0))/100|0):0;
const left=()=>G.L.cat!==TIMED||G.race?null:Math.max(0,(G.n<600?G.L.par*3:G.L.par*5/2|0)+20+G.bonus-G.secs);
const stars=()=>{const p=G.L.par,x=G.L.cat===HIDDEN?(p/3|0)+2:0,m=G.hist.length,s=m<=p+2+x?3:m<=p+(p/3|0)+3+x?2:1;return G.extra?Math.min(s,2):s};
function save(){if(G.race||G.won)return;const{n,day,b,hist,extra,seen,secs,bonus}=G;P.saved={n,day,b,hist,extra,seen,secs,bonus};store()}
const busy=()=>!G||G.anim||G.won||adBusy||left()===0||app.querySelector('.modal');
function screen(){const c=G.L.cat;
page(`<div class="row"><b>${G.n===0?'DAILY':G.n<0?'DEEP 10':'LEVEL '+G.n}<small class="gold">${CATS[c][0]}</small></b><b class="gold">🪙 <span id="coins"></span></b>${btn('pause','❚❚')}</div><div class="panel row"><span id="info"></span><b id="stars" class="gold"></b></div><div id="msg" class="gold"></div>${P.showBaby?'<img id="baby" src="a/baby.webp">':''}<canvas></canvas>
<div class="row eq">${btn('undo','↶<small>UNDO</small>')}${btn('again','⟳<small>RESTART</small>','#1db954')}${G.race?'':btn('hint','💡<small id="hl"></small>','#c98f00')+btn('tube','🧪<small id="tl"></small>','#922fff')}</div>`,{
pause,undo:()=>{if(busy()||!G.hist.length||c===NOUNDO)return;G.race?undo():offer('Undo','undo',30,undo)},again:restart,
hint:()=>{if(busy()||G.hint)return;freeHint()?hint():offer('Hint','a hint',60,hint)},
tube:()=>{if(busy()||G.extra)return;offer('Extra tube',`extra tube (video ${G.ads+1} of 2)`,0,()=>{if(ADS&&++G.ads<2)return hud();G.extra=true;const add=b=>({...b,tubes:[...b.tubes,[]]});G.b=add(G.b);G.hist=G.hist.map(add);G.seen?.push(0);save();hud()})}});
const cv=app.querySelector('canvas'),x=cv.getContext('2d');let rects=[],drag=null,raf,last=0;
const at=e=>{const r=cv.getBoundingClientRect();return[e.clientX-r.left,e.clientY-r.top]};
const hit=([px,py])=>rects.findIndex(r=>px>r.x-r.w*.15&&px<r.x+r.w*1.15&&py>r.y-r.w*.5&&py<r.y+r.h+r.w*.15);
cv.onpointerdown=e=>{if(busy())return;const p=at(e),i=hit(p);if(i<0)return;cv.setPointerCapture(e.pointerId);drag={i,p,q:p}};
cv.onpointermove=e=>{if(drag)drag.q=at(e)};cv.onpointercancel=()=>drag=null;
cv.onpointerup=e=>{if(!drag)return;const{i,p,q}=drag;drag=null;const j=hit(at(e));if(Math.hypot(q[0]-p[0],q[1]-p[1])<10)tap(i);else if(j>=0&&j!==i)tryPour(i,j)};
const timer=setInterval(()=>{if(busy()||document.hidden)return;G.secs++;hud();if(left()===0)timeUp()},1000);
cleanup=()=>{cancelAnimationFrame(raf);clearInterval(timer)};
function draw(now){raf=requestAnimationFrame(draw);if(P.low&&now-last<30)return;last=now;
const d=devicePixelRatio||1,W=cv.clientWidth,H=cv.clientHeight;if(cv.width!==(W*d|0)||cv.height!==(H*d|0)){cv.width=W*d;cv.height=H*d}
x.setTransform(d,0,0,d,0,0);x.clearRect(0,0,W,H);
const n=G.b.tubes.length,rows=n<=5?1:n<=12?2:3,per=Math.ceil(n/rows),as=G.b.cap>4?4.8:3.2,w=Math.min(W/(per*1.3),H/(rows*(as+.9)+1.2)),h=w*as,gap=w*.9,top=w*1.2+(H-w*1.2-rows*h-(rows-1)*gap)/2;
rects=G.b.tubes.map((_,i)=>{const row=i/per|0,c=Math.min(per,n-row*per);return{x:(W-c*w*1.3)/2+(i%per)*w*1.3+w*.15,y:top+row*(h+gap),w,h}});
const a=G.anim,t=a?Math.min(1,(now-a.t0)/(P.low?550:1100)):1,flow=Math.max(0,Math.min(1,(t-.25)/.5)),go=t<.25?t*4:t>.75?(1-t)*4:1;
const moving=a?a.f:drag?.i;
[...rects.keys()].sort((p,q)=>(p===moving)-(q===moving)).forEach(i=>{const r=rects[i];let u=G.b.tubes[i],amt=u.length,hid=G.seen?.[i]||0;
if(a&&i===a.f){u=a.before.tubes[i];hid=a.seen?.[i]||0;amt=u.length-a.n*flow}else if(a&&i===a.to)amt=u.length-a.n*(1-flow);
x.save();
if(a&&i===a.f){const D=rects[a.to],dir=D.x>=r.x?1:-1,px=r.x+w/2+dir*w/2,py=r.y;x.translate(px+(D.x+w/2-px)*go,py+(D.y-w*.45-py)*go);x.rotate(dir*1.22*go);x.translate(-px,-py)}
else if(drag?.i===i&&G.b.tubes[i].length&&!lockLeft(G.b,i))x.translate(drag.q[0]-drag.p[0],drag.q[1]-drag.p[1]);
else if(G.sel===i)x.translate(0,-w*.45);
const uh=h*.88/G.b.cap,rad=Math.min(w/2,uh),glass=new Path2D();glass.roundRect(r.x,r.y,w,h,[0,0,rad,rad]);
x.fillStyle='#fff1';x.fill(glass);x.save();x.clip(glass);x.textAlign='center';x.font=`bold ${uh*.5}px system-ui`;
u.forEach((c,k)=>{const f=Math.min(1,amt-k);if(f<=0)return;const y=r.y+h-uh*(k+f)-(1-Math.PI/4)*rad;x.fillStyle=k<hid?'#2b3559':COL[c];x.fillRect(r.x,y,w,(k?uh*f:h)+1);
if((k<hid||P.symbols)&&f>.6){x.fillStyle='#fff';x.fillText(k<hid?'?':'ABCDEFGHIJKL'[c],r.x+w/2,y+uh*.68)}});x.restore();
x.lineWidth=G.sel===i||G.hint?.includes(i)?4:2;x.strokeStyle=G.sel===i?'#20ddf5':G.hint?.includes(i)?'#ffc928':'#fffb';x.stroke(glass);x.strokeRect(r.x-w*.08,r.y-w*.06,w*1.16,w*.1);
const l=lockLeft(G.b,i);if(l){x.fillStyle='#061b4988';x.fill(glass);x.fillStyle='#ffc928';x.font=`${w*.5}px system-ui`;x.fillText('🔒'+l,r.x+w/2,r.y+h/2)}
if(a?.shine===undefined&&G.shine?.i===i&&now-G.shine.t<1100){x.fillStyle='#ffc928';x.font=`${w*.4}px system-ui`;for(let k=0;k<8;k++)x.fillText('✦',r.x+(k*.618%1)*w,r.y+h-(k*.379%1)*h-(now-G.shine.t)/1100*w)}
x.restore()});
if(a&&flow>0&&flow<1){const D=rects[a.to];x.strokeStyle=COL[a.before.tubes[a.f].at(-1)];x.lineWidth=w*.12;x.beginPath();x.moveTo(D.x+w/2,D.y-w*.45);x.lineTo(D.x+w/2,D.y+D.h-(G.b.tubes[a.to].length-a.n*(1-flow))*D.h*.88/G.b.cap);x.stroke()}
if(a&&t>=1)poured()}
raf=requestAnimationFrame(draw);G.msg||=G.race?'':CATS[c][1];hud();if(left()===0)timeUp()}
function hud(){const $=s=>app.querySelector(s);if(!$('#info'))return;const l=left(),m=limit();$('#coins').textContent=P.coins;$('#msg').textContent=G.msg||' ';
$('#info').textContent=`Moves ${G.hist.length}${m?' / '+m:''} · ${l===null?'Time '+clock(G.secs):'Left '+clock(l)}`;$('#stars').textContent='★'.repeat(stars())+'☆'.repeat(3-stars());
if($('#tl'))$('#tl').textContent=G.extra?'USED':'VIDEO';if($('#hl'))$('#hl').textContent=freeHint()?'1 FREE':'VIDEO';$('[data-a=undo]').disabled=G.L.cat===NOUNDO||!G.hist.length}
const say=m=>{G.msg=m;sfx('invalid');buzz(60);hud()};
function tap(i){const l=lockLeft(G.b,i);if(G.sel===null){if(l)return say(`Sealed: complete ${l} more`);if(G.b.tubes[i].length){G.sel=i;sfx('select');buzz(10)}}else if(G.sel===i)G.sel=null;else tryPour(G.sel,i)}
function tryPour(f,to){G.sel=null;const m=limit();if(m&&G.hist.length>=m)return say('Out of moves: undo or restart');const b=pour(G.b,f,to);if(!b)return say(G.b.strict&&amount({...G.b,strict:false},f,to)?'The whole colour must fit':'That pour isn’t allowed');
play(true);G.anim={f,to,n:amount(G.b,f,to),before:G.b,seen:G.seen,t0:performance.now()};G.hist.push(G.b);G.b=b;if(G.seen)G.seen=G.seen.map((s,i)=>Math.min(s,b.tubes[i].length-run(b.tubes[i])));G.msg='';G.hint=null;sfx('pour');buzz(20);save();window.report?.();hud()}
function poured(){const{to}=G.anim;G.anim=null;if(full(G.b,to)){G.shine={i:to,t:performance.now()};sfx('sparkle');const baby=app.querySelector('#baby');if(baby){baby.className='';baby.offsetWidth;baby.className='hop';sfx('clap');if(!solved(G.b))setTimeout(()=>sfx('cheer'),800)}}
if(solved(G.b))return finish();const m=limit();if(m&&G.hist.length>=m)G.msg='Out of moves: undo or restart';else if(!moves(G.b).length)G.msg='No moves left: undo or restart';hud()}
function finish(){G.won=true;play(false);const g=G,s=stars(),old=P.stars[g.n]||0,d=g.day;let coins=g.race?0:g.n===0?(P.daily===d?0:100):g.n<0?(P.deep===d?0:150):old?10*Math.max(0,s-old):20+10*s;
if(!g.race){P.coins+=coins;if(g.n>0)P.stars[g.n]=Math.max(s,old);if(g.n===0)P.daily=d;if(g.n<0)P.deep=d;P.saved=null;store()}
window.report?.();sfx('win');setTimeout(()=>sfx('yay'),900);if(!P.low)for(let i=0;i<80;i++){const c=el('<i class="confetti"></i>');c.style.cssText=`left:${Math.random()*100}%;background:${COL[i%8]};animation-delay:${Math.random()}s`;document.body.append(c);setTimeout(()=>c.remove(),3600)}
setTimeout(()=>{if(G!==g)return;if(g.race)return window.results();
const next=g.n>0&&g.n<3000,leave=f=>async()=>{closeModal();await commercial();f()};
const show=dbl=>modal(`<h1 class="gold">SORTED!</h1><h1 class="gold">${'★'.repeat(s)}${'☆'.repeat(3-s)}</h1><div>Moves ${g.hist.length} · Time ${clock(g.secs)}</div><h2 class="gold">+${coins} 🪙</h2>${coins&&!dbl&&(!ADS||canAd())?btn('dbl',ADS?'▶ WATCH VIDEO: DOUBLE COINS':'DOUBLE COINS','#922fff'):''}${next?btn('next','NEXT LEVEL','#1db954'):''}<div class="row eq">${btn('re','REPLAY')}${btn('out','EXIT')}</div>`,{
dbl:async()=>{if(!ADS||await rewarded()){P.coins+=coins;coins*=2;store();hud();show(true)}},next:leave(()=>open(g.n+1)),re:leave(()=>open(g.n)),out:leave(()=>g.n>0?levels((g.n-1)/20|0):lobby())});show()},1200)}
function offer(title,what,price,give){if(title==='Undo')return give();play(false);const g=G,done=()=>{closeModal();if(G===g)give()};
modal(`<h2 class="gold">${title}</h2><p>Watch a video for ${what}?</p><p id="noad">${canAd()?'':'No video is available right now.'}</p>${price?btn('coin',`USE ${price} COINS (you have ${P.coins})`,'#c98f00','',P.coins<price):''}<div class="row eq">${btn('no','NO THANKS')}${btn('yes','▶ WATCH','#1db954','',!canAd())}</div>`,{
no:closeModal,coin:()=>{P.coins-=price;store();done()},yes:async()=>{if(await rewarded()){if(G===g)done()}else{const p=app.querySelector('#noad');if(p)p.textContent='No video was completed. Try again shortly.'}}})}
function undo(){G.b=G.hist.pop();G.msg='';G.hint=null;G.sel=null;save();hud()}
const freeHint=()=>!(P.hints||[]).includes(`${G.n}:${G.day}`);
async function hint(){const g=G,b=G.b;G.msg='Thinking…';hud();const m=await ask({board:b});if(G!==g||G.b!==b)return;if(m&&freeHint())P.hints=[...(P.hints||[]),`${G.n}:${G.day}`],store();G.hint=m||null;G.msg=m?'':'No solution found: undo or restart';hud()}
function restart(){if(G.anim||G.won)return;closeModal();G.b=G.L.board;G.hist=[];G.extra=false;G.hint=G.sel=null;G.msg='';if(!G.race)G.secs=G.bonus=0;if(G.seen)G.seen=G.b.tubes.map(t=>t.length-run(t));save();hud()}
function timeUp(){play(false);const add=()=>{G.bonus+=30;closeModal();save();hud()};
modal(`<h2 class="gold">Out of Time</h2>${btn('ad',ADS?'▶ WATCH +30s':'+30s FREE','#1db954','',ADS&&!canAd())}${ADS?btn('coin','+30s FOR 60 COINS','#c98f00','',P.coins<60):''}<div class="row eq">${btn('re','RESTART')}${btn('out','EXIT')}</div>`,{ad:async()=>{if(!ADS||await rewarded())add()},coin:()=>{P.coins-=60;store();add()},re:restart,out:lobby})}
function pause(){if(G.won)return;play(false);modal(`<h2 class="gold">${G.race?'Leave the race?':'Paused'}</h2><p>${G.race?'The clock keeps running.':'Your puzzle is saved.'}</p><div class="row eq">${btn('out','EXIT')}${btn('ok','RESUME','#1db954')}</div>`,{ok:closeModal,out:()=>{save();G.race?window.leaveRoom():lobby()}})}

(async()=>{page('<img class="logo" src="a/logo.webp" style="margin:auto"><div class="row mascots"><img src="a/splashy.webp"><img src="a/bubbly.webp"></div>');
setTimeout(lobby,600)})();
