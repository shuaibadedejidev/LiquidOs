<!doctype html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>LiquidOS prototype</title>
<style>
*{box-sizing:border-box;margin:0;padding:0;user-select:none;-webkit-user-select:none}
body{background:#14181f;color:#fff;font:15px -apple-system,"Segoe UI",Roboto,sans-serif;display:flex;gap:28px;justify-content:center;align-items:center;flex-wrap:wrap;min-height:100vh;padding:12px}
#fit{position:relative}
#phone{width:390px;height:844px;position:relative;overflow:hidden;border-radius:56px;box-shadow:0 0 0 3px #b9b6b0,0 0 0 11px #07080a,0 0 0 13px #8d8a85,0 30px 70px #0009;transform-origin:0 0;touch-action:none;background:#0767b5}
.abs,.g,.screen,#wall,#veil,#dim{position:absolute}
#wall,#veil,#dim{inset:0}
#wall{background-size:cover;background-position:center}
.screen{inset:0;visibility:hidden}.screen.on{visibility:visible;animation:in .35s cubic-bezier(.2,.8,.2,1)}
@keyframes in{from{transform:scale(1.05)}}
/* The glass material. Everything glass uses this one class. */
.g{background:linear-gradient(145deg,#ffffff30,#ffffff0d 45%,#ffffff1f);backdrop-filter:blur(4px) saturate(1.6);border-radius:34px;box-shadow:inset 1px 1px 1px #ffffffb0,inset -1px -1px 1px #ffffff80,inset 0 0 14px #ffffff26,0 8px 22px #00000024;cursor:pointer;transition:transform .15s}
.g:active{transform:scale(.95)}
.c{border-radius:50%;display:grid;place-items:center}
svg{width:28px;height:28px;fill:none;stroke:currentColor;stroke-width:2;stroke-linecap:round;stroke-linejoin:round}
svg.f{fill:currentColor;stroke:none}
.t{position:absolute;white-space:nowrap}.mut{opacity:.6}
.b{position:absolute;border:0;background:none;color:#fff;border-radius:50%;display:grid;place-items:center;cursor:pointer}
.on-blue{background:#0a6cff!important}.on-white{background:#fffffff0!important;color:#e5533d}
#island{position:absolute;left:134px;top:12px;width:122px;height:35px;border-radius:20px;background:#000;z-index:9}
#veil{visibility:hidden;backdrop-filter:blur(16px) brightness(.9);background:#00427018}
.cc #veil{visibility:visible}
#dim{background:#000;opacity:0;pointer-events:none;z-index:8}
.slider{width:66px;height:150px;top:var(--y);overflow:hidden;touch-action:none}
.slider i{position:absolute;left:0;right:0;bottom:0;background:#fffffff2}
.slider svg{position:absolute;left:19px;bottom:22px;z-index:1}
.note{left:16px;width:358px;height:72px;border-radius:26px;touch-action:none}
.note b,.note span{left:66px;font-size:14px}
.ic{position:absolute;left:14px;top:15px;width:42px;height:42px;border-radius:11px;background:#fff;display:grid;place-items:center;color:#222}
.app{position:absolute;width:64px;text-align:center;font-size:12px;cursor:pointer}
.app div{width:62px;height:62px;border-radius:16px;display:grid;place-items:center;margin-bottom:5px;box-shadow:inset 1px 1px 1px #fff9,inset -1px -1px 1px #fff5}
#panel{display:flex;flex-direction:column;gap:9px;width:200px}
#panel button{padding:11px;border-radius:12px;border:1px solid #ffffff30;background:#ffffff12;color:#fff;font:inherit;cursor:pointer}
#panel p{font-size:13px;opacity:.7;line-height:1.5}
button:focus-visible{outline:2px solid #fff}
@media(prefers-reduced-motion:reduce){*{animation:none!important;transition:none!important}}
</style></head><body>
<svg id="defs" style="position:absolute;width:0;height:0"></svg>
<div id="fit"><div id="phone">
 <div id="wall"></div>
 <div class="screen under on" id="lock"></div>
 <div class="screen under" id="home"></div>
 <div id="veil"></div>
 <div class="screen" id="cc"></div>
 <div id="dim"></div><div id="island"></div>
</div></div>
<div id="panel">
 <button data-go="lock">Lock screen</button>
 <button data-go="cc">Control Centre</button>
 <button data-go="home">Home screen</button>
 <button id="bg">Change wallpaper</button>
 <button id="pick">Use my own photo</button><input id="file" type="file" accept="image/*" hidden>
 <button id="lens">Edge bending: on</button>
 <p>On the phone: swipe down from the top right for Control Centre. Swipe up to unlock or close. Swipe a notification left to remove it.</p>
</div>
<script>
const $=s=>document.querySelector(s), phone=$('#phone');
const P={
 plane:'M21 12c0-1-1-1.5-2-1.5h-5L9 3H7l2.500 7.500H5L3.5 8.500H2L3 12l-1 3.500h1.500L5 13.500h4.500L7 21h2l5-7.500h5c1 0 2-.5 2-1.500z',
 wifi:'M3 9c5-5 13-5 18 0M6.500 12.500c3-3 8-3 11 0M12 17.500v.1',
 bt:'M7 7l10 10-5 4V3l5 4L7 17',
 bars:'M4 19v-3M9 19v-7M14 19V9M19 19V5',
 drop:'M12 12v.1M8.500 15.500a5 5 0 1 1 7 0M5.500 18.500a9 9 0 1 1 13 0',
 lock:'M7 11h10v8H7zM9 11V8a3 3 0 0 1 6-1',
 bell:'M6 17v-6a6 6 0 0 1 12 0v6l2 1H4zM10 21h4',
 moon:'M20 14A8.500 8.500 0 0 1 10 4a8.500 8.500 0 1 0 10 10z',
 sun:'M12 8a4 4 0 1 0 .1 0M12 2v2M12 20v2M2 12h2M20 12h2M5 5l1.500 1.500M17.500 17.500L19 19M19 5l-1.500 1.500M6.500 17.500L5 19',
 vol:'M4 9h4l5-4v14l-5-4H4zM16 9a4 4 0 0 1 0 6M18.500 6.500a8 8 0 0 1 0 11',
 torch:'M8 3h8v3l-2 4v11h-4V10L8 6zM12 13v2',
 cam:'M3 8h4l2-3h6l2 3h4v11H3zM12 10a3.500 3.500 0 1 0 .1 0',
 timer:'M12 6a8 8 0 1 0 .1 0M12 10v4l3 2M9 3h6',
 calc:'M6 3h12v18H6zM9 7h6M9 12v.1M12 12v.1M15 12v.1M9 16v.1M12 16v.1M15 16v.1',
 phone:'M8 3h8v18H8zM11 18h2',plus:'M12 5v14M5 12h14',power:'M12 3v8M7 6a8 8 0 1 0 10 0',
 msg:'M4 5h16v11H10l-5 4v-4H4z',cal:'M4 6h16v14H4zM4 10h16M8 3v4M16 3v4',
 gear:'M12 8a4 4 0 1 0 .1 0M12 2v4M12 18v4M2 12h4M18 12h4M5 5l3 3M16 16l3 3M19 5l-3 3M8 16l-3 3',
 img:'M4 5h16v14H4zM4 17l5-5 4 4 3-3 4 4',note:'M9 18V5l11-2v13M6 18a3 2 0 1 0 .1 0M17 16a3 2 0 1 0 .1 0',
 play:'M7 4l13 8-13 8z',pause:'M7 5h4v14H7zM14 5h4v14h-4z',next:'M2 6l10 6-10 6zM12 6l10 6-10 6z',prev:'M22 6l-10 6 10 6zM12 6L2 12l10 6z'};
const I=(n,c='',s=28)=>`<svg class="${c}" style="width:${s}px;height:${s}px" viewBox="0 0 24 24"><path d="${P[n]}"/></svg>`;
const box=(x,y,w,h,extra='')=>`left:${x}px;top:${y}px;width:${w}px;height:${h}px;${extra}`;
const txt=(x,y,t,st='')=>`<span class="t" style="left:${x}px;top:${y}px;${st}">${t}</span>`;
const btn=(cx,cy,d,html,cls='',st='')=>`<button class="b ${cls}" style="${box(cx-d/2,cy-d/2,d,d,st)}">${html}</button>`;
const circle=(x,y,n,d=66,a='')=>`<div class="g c" data-toggle="on-white" ${a} style="${box(x,y,d,d,'border-radius:50%')}">${I(n)}</div>`;
const art=(x,y,d)=>`<div class="abs" style="${box(x,y,d,d,'border-radius:12px;background:linear-gradient(#8fb3cf 55%,#8a6a45 56%);display:grid;place-items:center')}">${I('note')}</div>`;
const playBtn=(cx,cy)=>btn(cx,cy,42,I('play','f'),'play');
const skip=(a,b,y)=>btn(a,y,42,I('prev','f'))+btn(b,y,42,I('next','f'));

/* Lock screen */
const notes=[['cal','Time sensitive','Grab groceries for brunch','Today, 9:25 AM'],['bell','Reminder','Brunch date with Cindy','Today at 10:30 AM'],['msg','Christine','Excited about our run tomorrow','at the park?']];
$('#lock').innerHTML=txt(0,78,'','width:390px;text-align:center;font-size:22px;font-weight:600').replace('class="t"','class="t" id="date"')
+'<svg id="clock" viewBox="0 0 250 120" preserveAspectRatio="none" style="position:absolute;left:45px;top:116px;width:300px;height:165px;stroke:none"></svg>'
+`<div class="g" style="${box(16,321,358,157,'border-radius:32px')}">${art(16,16,54)}${txt(82,22,'Backseat Driver','font-weight:600;font-size:17px')}${txt(82,45,'Kane Brown','font-size:16px;opacity:.65')}
<div class="abs" style="${box(20,86,318,7,'border-radius:4px;background:#fff4')}"><div id="prog" style="height:7px;width:4%;border-radius:4px;background:#fff"></div></div>${playBtn(179,125)}${skip(107,251,125)}</div>`
+`<button class="b" id="clear" style="${box(150,731,90,16,'border-radius:9px;font-size:12px;display:none')}">Clear all</button>`
+notes.map((n,i)=>`<div class="g note" style="top:${489+i*83}px"><div class="ic">${I(n[0])}</div>${txt(66,10,n[1],'font-size:12px;opacity:.7')}${txt(66,28,n[2],'font-weight:600;font-size:14px')}${txt(66,48,n[3],'font-size:13px')}</div>`).join('')
+circle(43,747,'torch',52)+circle(294,747,'cam',52)+`<div class="abs" style="${box(130,825,130,5,'background:#fff;border-radius:3px')}"></div>`;

/* Control Centre: positions measured from your reference screenshot */
const mini=(cx,cy,d,n,bg)=>btn(cx,cy,d,I(n,'',d*.65),'tog',`background:${bg}`);
let h=btn(40,39,40,I('plus'))+btn(350,39,40,I('power'))+txt(38,90,I('bars','',22)+' '+I('wifi','',22))+txt(285,93,'100% 🔋','font-size:17px');
h+=`<div class="g" style="${box(37,128,150,150)}">${mini(40,41,55,'plane','#ffffff30')}${mini(109,41,55,'drop','#0a6cff')}${mini(40,110,55,'wifi','#0a6cff')}${mini(93,95,25,'bars','#22c55e')}${mini(124,95,25,'bt','#0a6cff')}${mini(93,124,25,'timer','#ffffff30')}${mini(124,124,25,'gear','#ffffff30')}</div>`;
h+=`<div class="g" style="${box(203,128,150,150)}">${art(14,14,52)}${btn(118,33,38,I('phone','',20),'','background:#ffffff28')}${txt(16,72,'Backseat Driver','font-weight:600;font-size:14px')}${txt(16,91,'Kane Brown','font-size:14px;opacity:.65')}${playBtn(77,126)}${skip(33,118,126)}</div>`;
h+=circle(37,294,'lock')+circle(120,294,'bell');
h+=`<div class="g" data-toggle="on-blue" style="${box(37,377,150,66)}"><div class="abs c" style="${box(11,11,44,44,'background:#ffffff26')}">${I('moon','f')}</div>${txt(65,23,'Focus ⌃⌄','font-weight:600;letter-spacing:-.3px')}</div>`;
const slider=(x,n,v,col)=>`<div class="g slider" data-kind="${n}" style="left:${x}px;--y:294px"><i style="height:${v}%"></i><span style="color:${col}">${I(n)}</span></div>`;
h+=slider(203,'sun',63,'#f5b800')+slider(286,'vol',49,'#2497d6');
h+=['torch','timer','calc','cam'].map((n,i)=>circle(37+i*83,460,n)).join('');
$('#cc').innerHTML=h;

/* Home screen (my design: you sent no reference for it) */
const app=(n,label,col,x,y)=>`<div class="app" style="left:${x}px;top:${y}px"><div style="background:${col}">${I(n,'',32)}</div>${label}</div>`;
let a=`<div class="g" style="${box(24,70,163,150)}">${txt(18,18,'Today','font-weight:600')}<span class="t" id="day" style="left:18px;top:38px;font-size:68px;font-weight:200"></span></div><div class="g" style="${box(203,70,163,150)}">${txt(18,18,'Battery','font-weight:600')}${txt(18,48,'82%','font-size:48px;font-weight:200')}</div>`;
[['msg','Messages','#2fc65a'],['cal','Calendar','#f0554a'],['cam','Camera','#667'],['img','Photos','#e0912f'],['gear','Settings','#7b8494'],['calc','Calculator','#333a'],['timer','Clock','#111c'],['note','Music','#e8366b']].forEach((p,i)=>a+=app(p[0],p[1],p[2],28+(i%4)*90,246+Math.floor(i/4)*98));
a+=`<div class="g" style="${box(145,684,100,34,'border-radius:20px')}">${txt(27,7,'Search','font-size:14px')}</div><div class="g" style="${box(16,734,358,94)}">`;
[['phone','#2fc65a'],['msg','#0a84ff'],['img','#e0912f'],['note','#e8366b']].forEach((p,i)=>a+=app(p[0],'',p[1],18+i*86,16));
$('#home').innerHTML=a+'</div>';

/* Clock: tall digits drawn as strokes, so they look the same on every device */
const D=['M20 8C3 8 6 30 6 50S3 92 20 92S34 70 34 50S37 8 20 8','M12 20L24 8V92','M7 25C8 3 34 3 33 27C33 45 7 75 7 92H34','M8 18C16 2 33 8 32 28C31 44 22 48 15 48C40 46 37 92 20 92Q10 92 6 82','M28 92V8L5 66H36','M32 8H10L8 46C20 34 34 43 34 66C34 96 10 98 6 82','M30 12C12 0 6 35 6 62C6 100 34 100 34 68C34 40 12 42 7 58','M6 8H34L14 92','M20 8C4 8 4 46 20 48C38 52 38 92 20 92S2 52 20 48C36 46 36 8 20 8','M33 42C28 58 6 60 6 32C6 0 34 0 34 38C34 65 28 100 10 88'];
function clock(){
 const t=new Date(), s=(t.getHours()%12||12)+':'+String(t.getMinutes()).padStart(2,'0');
 let x=(250-(s.length-1)*54-18)/2, d='';
 for(const ch of s){
  if(ch===':'){d+=`<path d="M${x+9} 40v.1M${x+9} 72v.1"/>`;x+=18}
  else{d+=`<path transform="translate(${x+7} 10)" d="${D[ch]}"/>`;x+=54}
 }
 const g=(c,w)=>`<g fill="none" stroke="${c}" stroke-width="${w}" stroke-linecap="round" stroke-linejoin="round">${d}</g>`;
 $('#clock').innerHTML=`<mask id="rim" maskUnits="userSpaceOnUse" x="0" y="0" width="250" height="120">${g('#fff',14)}${g('#000',11.5)}</mask>${g('#ffffff66',14)}<rect width="250" height="120" fill="#fff" mask="url(#rim)"/>`;
 $('#date').textContent=t.toLocaleDateString('en-US',{weekday:'short',month:'short',day:'numeric'});
 $('#day').textContent=t.getDate();
}
clock();setInterval(clock,10000);

/* LIQUID LENS: bends the background at the edge of each glass shape, like real glass.
   For every pixel near an edge we store "which way to pull" as a colour (red = x, green = y). */
let lens=true;const made={};
function lensFor(w,h,r){
 const id=`l${w}_${h}_${r}`; if(made[id])return id;
 const c=document.createElement('canvas');c.width=w;c.height=h;
 const x=c.getContext('2d'),im=x.createImageData(w,h),edge=Math.min(18,w/3,h/3);
 for(let j=0;j<h;j++)for(let i=0;i<w;i++){
  const dx=i-w/2,dy=j-h/2,qx=Math.abs(dx)-(w/2-r),qy=Math.abs(dy)-(h/2-r);
  let dist,nx=0,ny=0;
  if(qx>0&&qy>0){const l=Math.hypot(qx,qy);dist=r-l;nx=qx/l;ny=qy/l}else{dist=r-Math.max(qx,qy);qx>qy?nx=1:ny=1}
  const s=dist<edge&&dist>0?(1-dist/edge)**2:0,k=(j*w+i)*4;
  im.data[k]=128-nx*Math.sign(dx)*s*127;im.data[k+1]=128-ny*Math.sign(dy)*s*127;im.data[k+2]=128;im.data[k+3]=255;
 }
 x.putImageData(im,0,0);
 $('#defs').insertAdjacentHTML('beforeend',`<filter id="${id}" x="0" y="0" width="${w}" height="${h}" filterUnits="userSpaceOnUse" color-interpolation-filters="sRGB"><feImage href="${c.toDataURL()}" width="${w}" height="${h}" result="m"/><feGaussianBlur in="SourceGraphic" stdDeviation="2.5" result="b"/><feDisplacementMap in="b" in2="m" scale="44" xChannelSelector="R" yChannelSelector="G"/><feColorMatrix type="saturate" values="1.6"/></filter>`);
 return made[id]=id;
}
function applyLens(){
 document.querySelectorAll('.g').forEach(e=>{
  const w=e.offsetWidth,h=e.offsetHeight,br=getComputedStyle(e).borderRadius,r=Math.round(Math.min(br.includes('%')?w/2:parseFloat(br),w/2,h/2));
  e.style.backdropFilter=lens?`url(#${lensFor(w,h,r)})`:'';
 });
}
applyLens();

/* Wallpapers (drawn in code, so no internet needed) */
const walls=[
 'radial-gradient(ellipse 130px 170px at 50% 47%,#c9a6d8 60%,#0000 62%),radial-gradient(circle at 50% 27%,#7a4a38 62px,#0000 64px),radial-gradient(ellipse 260px 90px at 45% 86%,#f2c230 60%,#0000 62%),linear-gradient(#0a78dc,#4aa8e8 55%,#0d5570 72%,#27333a)',
 'radial-gradient(circle at 80% 20%,#ff9ad5,#0000 35%),radial-gradient(circle at 15% 65%,#ff8a3d,#0000 40%),repeating-linear-gradient(125deg,#2a1038 0 60px,#6b2257 60px 120px)',
 'radial-gradient(circle at 30% 30%,#8fe3c8 90px,#0000 92px),radial-gradient(circle at 75% 70%,#ffd66b 130px,#0000 133px),linear-gradient(160deg,#123b4a,#1d6b62,#0b1d33)'];
let wi=0;const setWall=v=>$('#wall').style.background=v;setWall(walls[0]);
$('#bg').onclick=()=>setWall(walls[++wi%walls.length]);
$('#pick').onclick=()=>$('#file').click();
$('#file').onchange=e=>{const f=e.target.files[0];if(f)setWall(`center/cover url(${URL.createObjectURL(f)})`)};
$('#lens').onclick=e=>{lens=!lens;e.target.textContent='Edge bending: '+(lens?'on':'off');applyLens()};

/* Navigation */
let base='lock';
function go(s){
 const cc=s==='cc';if(!cc)base=s;
 phone.classList.toggle('cc',cc);
 ['lock','home','cc'].forEach(id=>$('#'+id).classList.toggle('on',id===base||(cc&&id==='cc')));
}
document.querySelectorAll('[data-go]').forEach(b=>b.onclick=()=>go(b.dataset.go));

/* Touch: sliders, notification swipe, screen swipes */
let start=null,moved=false,playing=null,p=4;
function setSlider(el,y){
 const r=el.getBoundingClientRect(),v=Math.max(0,Math.min(100,(r.bottom-y)/r.height*100));
 el.querySelector('i').style.height=v+'%';
 if(el.dataset.kind==='sun')$('#dim').style.opacity=(100-v)/160;
}
phone.onpointerdown=e=>{
 const r=phone.getBoundingClientRect();
 start={x:e.clientX,y:e.clientY,right:e.clientX>r.left+r.width/2,top:e.clientY<r.top+r.height*.2,slider:e.target.closest('.slider'),note:e.target.closest('.note')};
 moved=false;if(start.slider)setSlider(start.slider,e.clientY);
};
addEventListener('pointermove',e=>{
 if(!start)return;
 const dx=e.clientX-start.x;
 if(Math.hypot(dx,e.clientY-start.y)>10)moved=true;
 if(start.slider)setSlider(start.slider,e.clientY);
 else if(start.note&&dx<0)start.note.style.transform=`translateX(${dx}px)`;
});
addEventListener('pointerup',e=>{
 if(!start)return;
 const s=start,dx=e.clientX-s.x,dy=e.clientY-s.y;start=null;
 if(s.slider)return;
 if(s.note){if(dx<-90){s.note.remove();restack()}else s.note.style.transform='';if(Math.abs(dx)>Math.abs(dy))return}
 if(s.top&&dy>60&&!$('#drawer').classList.contains('on'))go(s.right?'cc':'lock');
 else swipe(dx,dy);
});
addEventListener('pointercancel',()=>start=null);
function restack(){const n=document.querySelectorAll('.note');n.forEach((e,i)=>e.style.top=489+i*83+'px');$('#clear').style.display=n.length?'block':'none'}
$('#clear').onclick=()=>{document.querySelectorAll('.note').forEach(e=>e.remove());restack()};
restack();
phone.onclick=e=>{
 if(moved)return;
 if(e.target.closest('.play')){
  if(playing){clearInterval(playing);playing=null}else playing=setInterval(()=>$('#prog').style.width=(p=(p+.5)%100)+'%',1000);
  document.querySelectorAll('.play').forEach(b=>b.innerHTML=I(playing?'pause':'play','f'));return;
 }
 const tog=e.target.closest('.tog');if(tog){tog.style.opacity=tog.style.opacity?'':'.4';return}
 const t=e.target.closest('[data-toggle]');if(t)t.classList.toggle(t.dataset.toggle);
};

/* Shrink the phone to fit your window */
function fit(){
 const k=Math.min(1,(innerHeight-40)/870,(innerWidth-40)/420);
 phone.style.transform=`scale(${k})`;phone.style.margin='13px';
 $('#fit').style.cssText=`width:${390*k+26}px;height:${844*k+26}px`;
}
addEventListener('resize',fit);fit();
</script>
<style>
.g::after{content:"";position:absolute;inset:0;border-radius:inherit;padding:1.5px;pointer-events:none;background:linear-gradient(140deg,#fff,#fff1 30%,#fff0 65%,#fffc);-webkit-mask:linear-gradient(#000 0 0) content-box,linear-gradient(#000 0 0);-webkit-mask-composite:xor;mask-composite:exclude}
.g{background:radial-gradient(140px at var(--mx,30%) var(--my,10%),#ffffff2e,#0000),linear-gradient(145deg,#ffffff24,#ffffff08 50%,#ffffff1a)}
.light .g{background:#ffffff8c;color:#14161c}.light .g .b{color:#14161c}.light .g .on-blue,.light .on-blue{color:#fff}
.frost .g{background-color:#10182866}.light.frost .g{background-color:#ffffffc0}
.app div{position:relative;border-radius:15px;overflow:hidden;box-shadow:inset 0 1px 1px #fffc,inset 0 -1px 1px #fff6,0 6px 14px #0004}
.app div::before{content:"";position:absolute;inset:0 0 52%;background:linear-gradient(#fff6,#fff1)}
.app svg{position:relative;stroke-width:1.8;color:#fff}.app{text-shadow:0 1px 4px #000a;transition:left .25s,top .25s}
.edit .app{animation:jig .28s infinite alternate}@keyframes jig{from{rotate:-2.5deg}to{rotate:2.5deg}}
#track{position:absolute;inset:0;transition:transform .35s cubic-bezier(.2,.8,.2,1)}
#island{cursor:pointer;transition:all .4s cubic-bezier(.3,1.4,.4,1);overflow:hidden;display:flex;align-items:center;justify-content:space-between;padding:0 9px}
#island.live{left:95px;width:200px}#island.big{left:14px;width:362px;height:150px;border-radius:44px;padding:22px;flex-wrap:wrap}
.eq{display:flex;gap:3px;height:16px;align-items:center}.eq i{width:3px;height:100%;background:#5ee08a;animation:eq .5s infinite alternate}.eq i:nth-child(2){animation-delay:.2s}@keyframes eq{from{height:4px}}
#orb{left:322px;top:600px;width:52px;height:52px;border-radius:50%;z-index:7;display:grid;place-items:center;touch-action:none}
#menu,#volp,#ban{visibility:hidden;z-index:7}#menu.on,#volp.on,#ban.on{visibility:visible}
#menu{left:95px;top:300px;width:200px;height:232px;padding:8px}#menu button{display:block;width:100%;height:43px;background:none;border:0;color:inherit;font:inherit;cursor:pointer}
#volp{left:14px;top:190px;width:52px;height:170px}#volp svg{left:12px}
#ban{left:14px;top:56px;width:362px;height:74px;padding:14px 18px;line-height:1.5}#ban.on{animation:drop .5s cubic-bezier(.3,1.3,.5,1)}@keyframes drop{from{transform:translateY(-140px)}}
#win{position:absolute;inset:0;z-index:6;visibility:hidden;transform:scale(.15);transition:transform .35s cubic-bezier(.2,.8,.2,1),visibility .35s;padding:70px 22px;background:#f2f
