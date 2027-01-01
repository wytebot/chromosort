const CATS=[['Master the Colors','',"#087dff"],['Tight Lab','Only one spare tube.','#f22ebb'],['Move Limit','Finish before your moves run out.','#ff7a00'],['Deep Tubes','Taller tubes with more layers.','#922fff'],['Mystery Lab','? layers show their colour once uncovered.','#455a64'],['Sealed Tubes','Complete tubes to break the padlocks.','#8d5a3b'],['All-or-Nothing','The whole top colour must fit to pour.','#d32f2f'],['Beat the Clock','Sort everything before time runs out.','#00897b'],['Steady Hands','No undo on this level.','#3949ab']];
const [CLASSIC,TIGHT,LIMIT,DEEP,HIDDEN,LOCKED,STRICT,TIMED,NOUNDO]=[0,1,2,3,4,5,6,7,8];
const run=t=>{let n=t.length?1:0;while(n&&n<t.length&&t[t.length-1-n]===t.at(-1))n++;return n};
const full=(b,i)=>b.tubes[i].length===b.cap&&run(b.tubes[i])===b.cap;
const lockLeft=(b,i)=>b.locks[i]?Math.max(0,b.locks[i]-b.tubes.filter((_,j)=>j!==i&&full(b,j)).length):0;
function amount(b,f,t){const s=b.tubes[f],d=b.tubes[t];if(f===t||!s.length||d.length>=b.cap||lockLeft(b,f)||lockLeft(b,t)||(d.length&&d.at(-1)!==s.at(-1)))return 0;const r=run(s),sp=b.cap-d.length;return b.strict&&r>sp?0:Math.min(r,sp)}
function pour(b,f,t){const n=amount(b,f,t);if(!n)return null;const x=b.tubes.slice();x[f]=x[f].slice(0,-n);x[t]=x[t].concat(Array(n).fill(b.tubes[f].at(-1)));return{...b,tubes:x}}
const solved=b=>b.tubes.every((t,i)=>!t.length||full(b,i));
const moves=b=>b.tubes.flatMap((_,f)=>b.tubes.map((_,t)=>[f,t]).filter(m=>amount(b,...m)));
function solve(start,max=60000,w=3){
const h=b=>{let n=0;const base={};for(const t of b.tubes){if(!t.length)continue;for(let i=1;i<t.length;i++)if(t[i]!==t[i-1])n++;base[t[0]]=(base[t[0]]||0)+1}for(const c in base)n+=base[c]-1;return n};
const key=b=>b.tubes.map((t,i)=>String.fromCharCode(48+(b.locks[i]||0),...t.map(c=>65+c))).sort().join();
const q=[],push=x=>{let i=q.push(x)-1;while(i){const p=(i-1)>>1;if(q[p].p<=x.p)break;q[i]=q[p];i=p}q[i]=x};
const pop=()=>{const top=q[0],x=q.pop();if(q.length){let i=0;for(;;){let c=2*i+1;if(c>=q.length)break;if(c+1<q.length&&q[c+1].p<q[c].p)c++;if(q[c].p>=x.p)break;q[i]=q[c];i=c}q[i]=x}return top};
const seen=new Set([key(start)]);push({b:start,d:0,p:0});
for(let n=0;q.length&&n<max;n++){const node=pop(),b=node.b;if(solved(b)){const out=[];for(let x=node;x.m;x=x.up)out.unshift(x.m);return out}
for(const m of moves(b)){if(!b.tubes[m[1]].length&&run(b.tubes[m[0]])===b.tubes[m[0]].length)continue;const nb=pour(b,...m),k=key(nb);if(!seen.has(k)){seen.add(k);push({b:nb,m,up:node,d:node.d+1,p:node.d+1+w*h(nb)})}}}
return null}
function rng(seed){let s=BigInt(seed);const u=x=>BigInt.asUintN(64,x);return n=>{s=u(s+0x9E3779B97F4A7C15n);let z=s;z=u((z^(z>>30n))*0xBF58476D1CE4E5B9n);z=u((z^(z>>27n))*0x94D049BB133111EBn);z^=z>>31n;return Number((z>>1n)%BigInt(n))}}
function shuffle(a,r){for(let i=a.length-1;i>0;i--){const j=r(i+1);[a[i],a[j]]=[a[j],a[i]]}return a}
const catOf=n=>{const e=n<200?4:3;return n<=3||n%e?CLASSIC:[HIDDEN,NOUNDO,TIMED,STRICT,TIGHT,LOCKED,LIMIT,DEEP][(n/e-1)%8]};
function generate(seed,colors,empties,num,cat,pool=1,cap=4,needs=[]){const r=rng(seed);let best=null,found=0;
for(let a=0;a<2000;a++){if(a>=300&&best)break;const units=shuffle(Array.from({length:colors*cap},(_,i)=>i/cap|0),r);const tubes=[];for(let i=0;i<units.length;i+=cap)tubes.push(units.slice(i,i+cap));for(let i=0;i<empties;i++)tubes.push([]);shuffle(tubes,r);
const locks=tubes.map(()=>0);if(needs.length){const free=tubes.map((t,i)=>t.length?i:-1).filter(i=>i>=0);for(const n of needs)locks[free.splice(r(free.length),1)[0]]=n}
const board={tubes,cap,locks,strict:cat===STRICT};if(tubes.some((_,i)=>full(board,i)))continue;const s=solve(board,20000);if(s){if(!best||s.length>best.par)best={num,board,par:s.length,cat};if(++found===pool)break}}
return best}
function makeLevel(n,day){
if(n===0)return generate(day*1000003,9,2,0,CLASSIC,4);
if(n===-1)return generate(day*999983,7,2,-1,DEEP,6,10);
const cat=catOf(n),cap=n<=300?4:n<=600?5:n<=1000?6:n<=1500?7:n<=2100?8:n<=2600?9:10;
if(cat===DEEP)return generate(n*7919,Math.min(9,5+(n/300|0)),2,n,cat,4,Math.min(12,Math.max(6,cap+2)));
const cf=n<=3?5:n<=10?6:n<=25?7:n<=60?8:n<=150?9:n<=300?10:n<=500?11:12,gentle=cat!==CLASSIC&&n<20;
const colors=cat===TIGHT?(cap>=9?4:Math.min(cf,Math.max(5,11-cap))):cat===STRICT||cat===LOCKED?Math.min(cf-1,Math.max(5,13-cap)):gentle?cf-1:cf;
const pool=gentle?1:Math.min(6,(cat===CLASSIC?1:4)+(n/200|0));
const needs=cat!==LOCKED?[]:n<300||cap>=9?[1]:n<600?[2]:[1,2];
return generate(n*7919,colors,cat===TIGHT?1:2,n,cat,pool,cap,needs)}
if(typeof window==='undefined'&&typeof self!=='undefined')onmessage=e=>{const d=e.data;postMessage({id:d.id,out:d.board?(solve(d.board)||solve(d.board,120000,12)||[])[0]:makeLevel(d.n,d.day)})};
