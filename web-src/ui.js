(function(){
'use strict';
const $=id=>document.getElementById(id);
const root=document.documentElement;
const esc=s=>String(s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const TY={'سبب خفيف':['s','Sabab khafīf'],'سبب ثقيل':['s','Sabab thaqīl'],'وتد مجموع':['w','Watad majmūʿ'],'وتد مفروق':['w','Watad mafrūq'],'فاصلة صغرى':['f','Fāṣilah ṣughrā'],'فاصلة كبرى':['f','Fāṣilah kubrā']};
const EVN={itlaq:'akhir bait dipanjangkan (iṭlāq)',waqf:'akhir bait dibaca waqaf (disukunkan)',alif:'tanwīn fatḥ dibaca alif'};
const PRESETS=[
['الطويل','قِفَا نَبْكِ مِنْ ذِكْرَى حَبِيبٍ وَمَنْزِلِ','بِسِقْطِ اللِّوَى بَيْنَ الدَّخُولِ فَحَوْمَلِ'],
['المديد','يَا لَبَكْرٍ أَنْشِرُوا لِي كُلَيْبًا','يَا لَبَكْرٍ أَيْنَ أَيْنَ الْفِرَارُ'],
['البسيط','إِنَّ الْعُيُونَ الَّتِي فِي طَرْفِهَا حَوَرٌ','قَتَلْنَنَا ثُمَّ لَمْ يُحْيِينَ قَتْلَانَا'],
['الوافر','إِذَا غَامَرْتَ فِي شَرَفٍ مَرُومٍ','فَلَا تَقْنَعْ بِمَا دُونَ النُّجُومِ'],
['الكامل','وَلَقَدْ شَفَى نَفْسِي وَأَبْرَأَ سُقْمَهَا','قِيلُ الْفَوَارِسِ وَيْكَ عَنْتَرَ أَقْدِمِ'],
['الهزج','سَلَامٌ مِنْ سَيَارَاتٍ','تُحَيِّي كُلَّ مَنْ جَاءَ'],
['الرجز','مَا هَاجَ أَحْزَانًا وَشَجْوًا قَدْ شَجَا','مِنْ طَلَلٍ كَالْأُتْحُمِيِّ أَنْهَجَا'],
['الرمل','جَادَكَ الْغَيْثُ إِذَا الْغَيْثُ هَمَى','يَا زَمَانَ الْوَصْلِ بِالْأَنْدَلُسِ'],
['السريع','جَاءَ شَقِيقٌ عَارِضًا رُمْحَهُ','إِنَّ بَنِي عَمِّكَ فِيهِمْ رِمَاحْ'],
['المنسرح','إِنَّ ابْنَ زَيْدٍ لَا زَالَ مُسْتَعْمِلًا','لِلْخَيْرِ يُفْشِي فِي مِصْرِهِ الْعُرُفَا'],
['الخفيف','أَيُّهَا الْمُنْكِحُ الثُّرَيَّا سُهَيْلًا','عَمْرَكَ اللَّهَ كَيْفَ يَلْتَقِيَانِ'],
['المضارع','دَعَانِي إِلَى سُعَادَ','دَوَاعِي هَوَى سُعَادَا'],
['المقتضب','أَقْبَلَتْ فَلَاحَ لَهَا','عَارِضَانِ كَالْبَرَدِ'],
['المجتث','الْبَطْنُ مِنْهَا خَمِيصٌ','وَالْوَجْهُ مِثْلُ الْهِلَالِ'],
['المتقارب','وَمَنْ يَتَهَيَّبْ صُعُودَ الْجِبَالِ','يَعِشْ أَبَدَ الدَّهْرِ بَيْنَ الْحُفَرِ'],
['المتدارك','يَا لَيْلُ الصَّبُّ مَتَى غَدُهُ','أَقِيَامُ السَّاعَةِ مَوْعِدُهُ']
];
/* ---------- storage ---------- */
const mem={};
function sget(k,def){try{const v=localStorage.getItem(k);if(v!==null)return JSON.parse(v);}catch(e){}return k in mem?mem[k]:def;}
function sput(k,v){mem[k]=v;try{localStorage.setItem(k,JSON.stringify(v));}catch(e){}}
const SET=Object.assign({theme:'system',accent:'indigo',relaxed:true,silah:true,ramz:'ah',autoUpd:true,net:'online',gModel:''},sget('taqti.set.v1',{}));
if(SET.accent==='gold')SET.accent='indigo';/* palet lama diganti palet baru */
const LEGACY_KEY=SET.gKey;delete SET.gKey;/* kunci API tidak lagi disimpan di localStorage */
const saveSet=()=>sput('taqti.set.v1',SET);
let HIST=sget('taqti.hist.v1',null);
const saveHist=()=>sput('taqti.hist.v1',HIST);
/* ---------- theme / accent / ramz ---------- */
const hostTheme=root.getAttribute('data-theme');
const PAL={indigo:['Indigo dan kuning','#003f66','#ffb915'],mustard:['Mustard','#8a5a00','#ffd358'],emerald:['Zamrud','#0d6a62','#4fc3b5'],wine:['Anggur','#9d2b4d','#e68aa3']};
const BGC={light:'#e9edf2',dark:'#011b2f'};
function lum(hex){const n=parseInt(hex.slice(1),16);const f=c=>{c/=255;return c<=.03928?c/12.92:Math.pow((c+.055)/1.055,2.4)};return .2126*f(n>>16)+.7152*f(n>>8&255)+.0722*f(n&255);}
const fgFor=h=>lum(h)>.4?'#15130b':'#ffffff';
const NATV=window.TaqtiNative||null;
const SYS={night:null,kb:false,top:0,bottom:0,left:0,right:0};
const REDUCE=(()=>{try{return matchMedia('(prefers-reduced-motion:reduce)').matches;}catch(e){return false;}})();
function applySys(){root.classList.toggle('kb',!!SYS.kb);root.style.setProperty('--sat',SYS.top+'px');root.style.setProperty('--sab',SYS.bottom+'px');root.style.setProperty('--sal',SYS.left+'px');root.style.setProperty('--sar',SYS.right+'px');}
try{if(NATV&&NATV.sys){Object.assign(SYS,JSON.parse(NATV.sys()));applySys();}}catch(e){}
window.__taqtiSys=function(v){try{Object.assign(SYS,typeof v==='string'?JSON.parse(v):v);applySys();applyLook();}catch(e){}};
function resolvedTheme(){
  if(SET.theme!=='system')return SET.theme;
  if(NATV&&SYS.night!==null)return SYS.night?'dark':'light';
  return hostTheme||null;
}
function applyLook(){
  const th=resolvedTheme();
  if(th)root.setAttribute('data-theme',th);else root.removeAttribute('data-theme');
  try{if(NATV&&NATV.setBars){const dk=th?th==='dark':matchMedia('(prefers-color-scheme: dark)').matches;NATV.setBars(dk);if(NATV.setBg)NATV.setBg(BGC[dk?'dark':'light']);}}catch(e){}
  let l,d;
  if(PAL[SET.accent]){l=PAL[SET.accent][1];d=PAL[SET.accent][2];}else{l=d=/^#[0-9a-f]{6}$/i.test(SET.accent)?SET.accent:PAL.indigo[1];}
  root.style.setProperty('--acc-l',l);root.style.setProperty('--acc-d',d);
  root.style.setProperty('--accf-l',fgFor(l));root.style.setProperty('--accf-d',fgFor(d));
  root.setAttribute('data-ramz',SET.ramz);
}
const RA={'1':'ا','0':'ه'};
/* real no-break spaces between letters: browsers ignore letter-spacing on Arabic, and spaces keep ه from joining its neighbours */
const rz=b=>SET.ramz==='01'?b:[...b].map(c=>RA[c]||c).join(' ');
const rzC=b=>SET.ramz==='01'?b:[...b].map(c=>RA[c]||c).join(' ');
const rzs=b=>`<span class="rzv" ${SET.ramz==='ah'?'lang="ar"':''}>${esc(rz(b))}</span>`;
let toastT=null;
function toast(m){const t=$('toast');t.textContent=m;t.hidden=false;clearTimeout(toastT);toastT=setTimeout(()=>{t.hidden=true},2200);}
function copyText(txt){
  const done=()=>toast('Disalin');
  const fb=()=>{try{const ta=document.createElement('textarea');ta.value=txt;ta.style.position='fixed';ta.style.opacity='0';document.body.appendChild(ta);ta.select();const ok=document.execCommand('copy');document.body.removeChild(ta);toast(ok?'Disalin':'Salin manual: teks tidak bisa disalin otomatis');}catch(e){toast('Salin manual: teks tidak bisa disalin otomatis');}};
  try{navigator.clipboard.writeText(txt).then(done,fb);}catch(e){fb();}
}
/* ---------- analyzer ---------- */
let S=[];
function parseInput(txt,mode){
  const lines=txt.split(/\n/).map(s=>s.trim()).filter(Boolean);
  const SEP=/\s*(?:\*+|…|\.{3,}|‖|\|{1,2})\s*/;
  const out=[];
  if(mode==='shatr'){lines.forEach(l=>out.push([l.split(SEP).filter(Boolean).join(' ')]));return out;}
  let pend=null;
  for(const l of lines){
    const p=l.split(SEP).filter(Boolean);
    if(p.length>=2){if(pend){out.push([pend]);pend=null;}out.push([p[0],p.slice(1).join(' ')]);}
    else if(pend){out.push([pend,l]);pend=null;}else pend=l;
  }
  if(pend)out.push([pend]);
  return out;
}
function runOne(lines,kit){
  return kit?analyzeKit(lines,{relaxed:SET.relaxed}):analyze(lines,{relaxed:SET.relaxed,silah:SET.silah});
}
function ramzOfItems(items){return items.filter(i=>i.v!=='O').map(i=>'aui'.includes(i.v)?'1':(i.v==='?'?'?':'0')).join('');}
function candView(c){
  const sides=fullView(c);
  let nz=0,ni=0,ns=0;
  sides.forEach(s=>s.feet.forEach(f=>{if(!f.ops.length)ns++;f.ops.forEach(o=>{if(o.kind==='علة')ni++;else nz++;});}));
  return {sides,nz,ni,ns};
}
function footHTML(f,i,role){
  const hasIl=f.ops.some(o=>o.kind==='علة');
  const comps=f.comps.map(c=>{const t=TY[c.type]||['s',c.type];
    return `<div class="comp ${t[0]}" title="${esc(c.changed.join('، '))}"><span class="ct"><span>${esc(t[1])}</span><span class="cr rzv"${SET.ramz==='ah'?' lang="ar"':''}>${esc(rz(c.ramz))}</span></span><span class="ar" lang="ar">${esc(c.text)}</span></div>`;}).join('');
  const ops=f.ops.map(o=>`<div><span class="pill ${o.kind==='علة'?'il':'zi'}"><span class="ar" lang="ar">${esc(o.kind)} ${esc(o.op)}</span> · ${o.kind==='علة'?'ʿillah':'zihāf'}</span> <span class="d">${esc(o.id)}</span></div>`).join('');
  const asl=f.ops.length?`<div class="fasl">Aṣl: <span class="ar" lang="ar">${esc(f.asl)}</span></div>`:'';
  return `<div class="foot${f.ops.length?' has'+(hasIl?' il':''):''}">
    <div class="ftop"><span class="fno">${i+1}</span>${role?`<span class="role">${role}</span>`:''}</div>
    <div class="fname ar" lang="ar">${esc(f.name)}</div>
    <div class="fchunk ar" lang="ar">${esc(f.text)}</div>
    <div class="framz">${rzs(f.bits)}</div>
    ${asl}
    <div class="comps">${comps}</div>
    ${ops?`<div class="ops">${ops}</div>`:`<div class="ops"><span class="pill ok">Sālim (tanpa perubahan)</span></div>`}
  </div>`;
}
function shatrHTML(c,si,v){
  const side=v.sides[si];const n=side.feet.length;
  const single=!!c.shatr;
  const ttl=single?'Satu syatar':(si===0?'Syatar 1 (ṣadr)':'Syatar 2 (ʿajuz)');
  const ramz=side.feet.map(f=>rz(f.bits)).join(SET.ramz==='ah'?'   ':' ');
  const taf=side.feet.map(f=>f.name).join(' - ');
  const feet=side.feet.map((f,i)=>{let role=null;if(i===n-1){role=single?(c.A?`ʿarūḍ · ${esc(c.A.n)}`:`ḍarb · ${esc(c.D.n)}`):(si===0?`ʿarūḍ · ${esc(c.A.n)}`:`ḍarb · ${esc(c.D.n)}`);}return footHTML(f,i,role);}).join('');
  return `<div class="shatr"><h3>${ttl}</h3>
   <dl class="lines"><dt>Kitābah</dt><dd class="ar" lang="ar">${esc(side.text)}</dd>
   <dt>Ramz</dt><dd><span class="rzv"${SET.ramz==='ah'?' lang="ar"':''}>${esc(ramz)}</span></dd>
   <dt>Taf‘īlah</dt><dd class="ar" lang="ar">${esc(taf)}</dd></dl>
   <div class="feet">${feet}</div></div>`;
}
function qafHTML(c){
  const si=c.items.length-1;const q=qafiya(c.items[si],c.ev[si]);if(!q)return '';
  const it=(k,v)=>v?`<span><b>${k}</b> <span class="ar" lang="ar">${esc(v)}</span></span>`:'';
  return `<div class="qaf"><b>Qāfiyah</b>${it('Rawī',q.rawi)}${it('Waṣl',q.wasl)}${it('Ridf',q.rdf)}${q.tas?`<span><b>Taʾsīs</b> ada</span>`:''}<span class="ar" lang="ar">${esc(q.type)}</span></div>`;
}
function copyOf(k){
  const st=S[k];if(!st)return '';
  const c=st.res.top[st.sel];
  if(!c)return st.lines.join(' * ');
  const v=candView(c);
  const head=`${c.B.ar} (${c.V.lab}) | العروض: ${c.A?c.A.n:'-'} | الضرب: ${c.D?c.D.n:'-'}`;
  const rows=v.sides.map(s=>`Kitābah: ${s.text}\nRamz: ${s.feet.map(f=>rzC(f.bits)).join('   ')}\nTaf‘īlah: ${s.feet.map(f=>f.name).join(' - ')}`);
  return `Bait ${k+1}\nBahr: ${head}\n`+rows.join('\n')+'\n';
}
function noMatchHTML(k,st){
  const items=st.res.itemsDefault;const bayt=st.res.bayt;
  const txt=items.map(it=>wordsTextFromItems(it,[]));
  const near=nearest(items,bayt,true);
  return `<div class="notice">Tidak ada bahr yang cocok dengan syair ini. Periksa harakat, atau ubah kitābah di bagian bawah lalu analisis ulang.</div>
  ${items.map((it,i)=>`<dl class="lines"><dt>Kitābah ${items.length>1?i+1:''}</dt><dd class="ar" lang="ar">${esc(txt[i])}</dd><dt>Ramz</dt><dd>${rzs(ramzOfItems(it))}</dd></dl>`).join('')}
  ${near.length?`<div><div class="hint">Bahr terdekat (selisih jumlah huruf sukun/berharakat)</div><ol class="near">${near.map(n=>`<li><span class="ar" lang="ar">${esc(n.B.ar)}</span> (${esc(n.V.lab)}), selisih ${n.d} dari ${n.len} huruf</li>`).join('')}</ol></div>`:''}`;
}
function cardHTML(k){
  const st=S[k];const r=st.res;const c=r.top[st.sel];
  let body='',head='';
  if(!c){head=`<div class="chead"><div class="bahr"><span class="ar" lang="ar">؟</span><small>Bait ${k+1} · belum cocok</small></div></div>`;body=noMatchHTML(k,st);}
  else{
    const v=candView(c);
    const notes=[];
    c.ev.forEach((e,i)=>{if(e!=='asis')notes.push((c.shatr?'':`syatar ${i+1}: `)+EVN[e]);});
    if(c.ph==='sep')notes.push('ʿajuz dibaca terpisah dari ṣadr (tanpa penyambungan antar syatar)');
    const warn=c.cost>=4?'<span class="pill warn">Banyak variasi, cek alternatif</span>':'<span class="pill ok">Cocok</span>';
    head=`<div class="chead"><div class="bahr"><span class="ar" lang="ar">${esc(c.B.ar)}</span><small>${esc(c.B.id_)} · <span class="ar" lang="ar">${esc(c.V.lab)}</span> · ${c.shatr?'satu syatar':'bait '+(k+1)}</small></div>
      <div class="pills">${warn}<span class="pill">${v.ns} sālim</span><span class="pill zi">${v.nz} zihāf</span><span class="pill il">${v.ni} ʿillah</span></div></div>`;
    body=`${v.sides.map((s,i)=>shatrHTML(c,i,v)).join('')}
      ${notes.length?`<p class="hint">Pembacaan: ${esc(notes.join('; '))}.</p>`:''}
      ${qafHTML(c)}
      ${r.top.length>1?`<div class="alts"><span class="hint">Alternatif:</span>${r.top.map((a,i)=>i===st.sel?'':`<button type="button" class="alt" data-alt="${k}:${i}"><span class="ar" lang="ar">${esc(a.B.ar)}</span><span>${esc(a.V.lab)}</span></button>`).join('')}</div>`:''}`;
  }
  const kitLines=c?candView(c).sides.map(s=>s.text):r.itemsDefault.map(it=>wordsTextFromItems(it,[]));
  const edit=`<details class="edit"><summary>Ubah kitābah secara manual</summary>
    <div class="grid2">${kitLines.map((t,i)=>`<textarea class="kedit" id="ke${k}_${i}" lang="ar" spellcheck="false" aria-label="Kitābah syatar ${i+1}">${esc(t)}</textarea>`).join('')}</div>
    <div class="row"><button type="button" class="btn small" data-re="${k}">Analisis ulang dari kitābah</button>
    ${st.kit?`<button type="button" class="btn small ghost" data-reset="${k}">Kembali ke teks asli</button><span class="hint">Dianalisis dari kitābah yang Anda ubah.</span>`:''}</div></details>`;
  return `<article class="card" id="b${k}">${head}${body}<div class="row"><button type="button" class="btn small ghost" data-copy="${k}">Salin hasil bait ini</button></div>${edit}</article>`;
}
function render(){
  const out=$('out');
  if(!S.length){out.innerHTML='';return;}
  const matched=S.filter(s=>s.res.top[s.sel]);
  const tally={};matched.forEach(s=>{const c=s.res.top[s.sel];tally[c.B.ar]=(tally[c.B.ar]||0)+1;});
  const sum=Object.keys(tally).map(k=>`<span class="pill"><span class="ar" lang="ar">${esc(k)}</span> × ${tally[k]}</span>`).join(' ');
  out.innerHTML=`<div class="sumbar"><h2>${S.length} bait dianalisis</h2><div class="pills">${sum}${S.length>matched.length?`<span class="pill warn">${S.length-matched.length} belum cocok</span>`:''}</div>
    <button type="button" class="btn small ghost" id="copyAll">Salin semua</button></div>
    <div class="legend"><span><i class="s"></i>Sabab</span><span><i class="w"></i>Watad</span><span><i class="f"></i>Fāṣilah</span><span class="hint">Ramz: ${SET.ramz==='ah'?'ا = huruf berharakat, ه = huruf sukun atau mad':'1 = huruf berharakat, 0 = huruf sukun atau mad'}. Taqṭīʿ dibaca dari kanan.</span></div>
    ${S.map((_,k)=>cardHTML(k)).join('')}`;
}
function analyzeAll(save){
  const txt=$('src').value;const kit=$('isKit').checked;
  const w=$('warn');
  const letters=(txt.match(/[ء-ي]/g)||[]).length,harak=(txt.match(/[ً-ْٰ]/g)||[]).length;
  if(letters>8&&harak<letters/3){w.textContent='Teks ini hampir tanpa harakat. Tambahkan harakat agar hasil tepat. ';if(SAMPLE&&!kit){const b=document.createElement('button');b.type='button';b.id='warnAi';b.className='btn small';b.textContent='Tambah harakat dengan AI';w.appendChild(b);}w.hidden=false;}else w.hidden=true;
  const baits=parseInput(txt,$('mode').value).slice(0,40);
  S=baits.map(b=>({lines:b,res:runOne(b,kit),sel:0,kit:false}));
  render();
  if(save)S.forEach(s=>pushHist(s,kit));
}
function buildChips(){
  const box=$('chips');
  PRESETS.forEach((p,i)=>{const b=document.createElement('button');b.type='button';b.className='chip';b.lang='ar';b.textContent=p[0];b.setAttribute('aria-pressed','false');b.dataset.i=i;box.appendChild(b);});
}
function setChip(i){document.querySelectorAll('.chip').forEach(c=>c.setAttribute('aria-pressed',String(c.dataset.i==i)));}
/* ---------- history ---------- */
const strip=s=>String(s).replace(/[ً-ٰٟـ]/g,'');
function entryFrom(lines,mode,kit,res,ex,ts){
  const c=res.top[0];
  return {id:ts+'-'+Math.random().toString(36).slice(2,7),ts,text:lines.join(' * '),mode,kit,bahrAr:c?c.B.ar:'؟',bahrId:c?c.B.id_:'belum cocok',varLab:c?c.V.lab:'',fav:false,ex:!!ex};
}
function pushHist(s,kit){
  const text=s.lines.join(' * ');
  const old=HIST.findIndex(h=>h.text===text&&h.kit===kit);
  let fav=false;if(old>=0){fav=HIST[old].fav;HIST.splice(old,1);}
  const e=entryFrom(s.lines,$('mode').value,kit,s.res,false,Date.now());e.fav=fav;
  HIST.unshift(e);if(HIST.length>200)HIST.length=200;saveHist();renderHist();
}
function seedHist(){
  const now=Date.now();
  HIST=[0,4,7].map((pi,k)=>{const p=PRESETS[pi];const lines=[p[1],p[2]];return entryFrom(lines,'bayt',false,runOne(lines,false),true,now-(k+1)*3600e3);});
  saveHist();
}
let favOnly=false;
function renderHist(){
  const q=$('hq').value.trim().toLowerCase();const qa=strip(q);
  const list=HIST.filter(h=>(!favOnly||h.fav)&&(!q||strip(h.text).includes(qa)||h.bahrId.toLowerCase().includes(q)||strip(h.bahrAr).includes(qa)));
  $('hcount').textContent=HIST.length?`${HIST.length} catatan, tersimpan di perangkat ini.`:'Belum ada catatan.';
  const box=$('hlist');
  if(!list.length){box.innerHTML=`<div class="empty">${HIST.length?'Tidak ada catatan yang cocok dengan pencarian.':'Setiap syair yang Anda analisis di tab Taqti\' tersimpan di sini.'}</div>`;return;}
  box.innerHTML=list.map(h=>{
    const d=new Date(h.ts).toLocaleString('id-ID',{day:'numeric',month:'short',hour:'2-digit',minute:'2-digit'});
    return `<div class="hitem"><button type="button" class="hmain" data-load="${esc(h.id)}"><span class="ar" lang="ar">${esc(h.text.split(' * ').join(' — '))}</span>
      <span class="hmeta"><span class="ar" lang="ar">${esc(h.bahrAr)}</span><span>${esc(h.bahrId)}${h.varLab?' · ':''}<span class="ar" lang="ar">${esc(h.varLab)}</span></span><span>${esc(d)}</span>${h.ex?'<span class="pill">Contoh</span>':''}</span></button>
      <button type="button" class="iconbtn star" data-fav="${esc(h.id)}" aria-pressed="${h.fav?'true':'false'}" aria-label="Favorit"><svg viewBox="0 0 24 24"><path d="M12 3.800l2.600 5.400 5.900.8-4.300 4.100 1 5.800-5.200-2.800-5.200 2.800 1-5.800-4.300-4.100 5.900-.8z"/></svg></button>
      <button type="button" class="iconbtn" data-del="${esc(h.id)}" aria-label="Hapus"><svg viewBox="0 0 24 24"><path d="M5 7h14M10 7V4.500h4V7M7 7l.8 12.500h8.400L17 7M10 11v5M14 11v5"/></svg></button></div>`;}).join('');
}
function loadHist(id){
  const h=HIST.find(x=>x.id===id);if(!h)return;
  $('src').value=h.text;$('mode').value=h.mode||'bayt';$('isKit').checked=!!h.kit;setChip(-1);
  analyzeAll(false);go(0);
}
/* ---------- library ---------- */
function buildLib(){
  const grp=(units)=>{const g=[];units.forEach(u=>{let c=g[g.length-1];if(!c||c.ci!==u.comp){c={ci:u.comp,units:[]};g.push(c);}c.units.push(u);});return g;};
  /* 10 tafʿīlah menurut Mukhtashar asy-Syāfiʿī: 4 asal + 6 furūʿ (dua di antaranya berwatad mafrūq) */
  const MF1={ar:'فَاْعِ لَاْتُنْ',f:mkFoot('فَاْعِلَاْتُنْ',[[T_WF,3],[T_SK,2],[T_SK,2]]),note:'ذو الوتد المفروق في المضارع'};
  const MF2={ar:'مُسْتَفْعِ لُنْ',f:mkFoot('مُسْتَفْعِلُنْ',[[T_SK,2],[T_WF,3],[T_SK,2]]),note:'ذو الوتد المفروق في الخفيف والمجتث'};
  const slash=b=>[...b].map(x=>x==='1'?'/':'o').join('');
  const card=b=>{const g=grp(b.f.units);const nU=b.f.units.length;const bits=bitsOf(b.f.units);
    return `<div class="tcard"><div class="nm ar" lang="ar">${esc(b.ar)}</div>${b.note?`<div class="ar fnote" lang="ar">(${esc(b.note)})</div>`:''}
    <div class="tkind"><span class="pill">${nU===5?'Khumāsī · 5 huruf':'Subāʿī · 7 huruf'}</span></div>
    <div style="text-align:center" data-lib-ramz="${esc(bits)}"></div>
    <div class="slashn" dir="rtl" aria-label="Penanda buku (/ berharakat, o sukun)">${esc(slash(bits))}</div>
    <div class="comps">${g.map(c=>{const t=TY[b.f.comps[c.ci].type]||['s',b.f.comps[c.ci].type];return `<div class="comp ${t[0]}"><span class="ct"><span>${esc(t[1])}</span><span class="cr rzv" data-lib-ramz="${esc(bitsOf(c.units))}"></span></span><span class="ar" lang="ar">${esc(unitsStr(c.units))}</span></div>`;}).join('')}</div></div>`;};
  const asalCards=[FOOT['فعولن'],FOOT['مفاعلتن'],FOOT['مفاعيلن'],MF1].map(card).join('');
  const furuCards=[FOOT['فاعلن'],FOOT['فاعلاتن'],FOOT['مفعولات'],FOOT['مستفعلن'],FOOT['متفاعلن'],MF2].map(card).join('');
  const bahrs=BAHRS.map(B=>{const pi=PRESETS.findIndex(p=>p[0]===B.ar);
    return `<details class="bh"><summary><span class="ar" lang="ar">${esc(B.ar)}</span><small>${esc(B.id_)}</small><span class="pill">${B.variants.length} bentuk</span></summary><div class="bb">
    ${B.variants.map(V=>`<div class="var"><div><b class="ar" lang="ar">${esc(V.lab)}</b></div><div class="wz ar" lang="ar">${esc(V.feet.join(' '))}</div>
      <div class="aj">${V.arud.map(a=>`<div><span class="hint">ʿarūḍ</span> <span class="ar" lang="ar">${esc(a.n)}</span> <span class="hint">· ḍarb</span> <span class="ar" lang="ar">${esc(a.darb.map(d=>d.n).join('، '))}</span></div>`).join('')}</div></div>`).join('')}
    ${pi>=0?`<div class="row"><button type="button" class="btn small" data-try="${pi}">Uji bait</button></div>`:''}</div></details>`;}).join('');
  const ROLE={'حشو':'ḥashw','عروض':'ʿarūḍ','ضرب':'ḍarb'};
  const fmap={};
  BAHRS.forEach(B=>B.variants.forEach(V=>{const n=V.feet.length;V.feet.forEach((fk,i)=>{
    const add=(ops,role)=>{const f=buildForm(fk,ops);if(!f)return;const id=fk+'|'+ops.join('+');const m=fmap[id]||(fmap[id]={k:fk,f,u:{}});(m.u[B.ar]=m.u[B.ar]||new Set()).add(role);};
    if(i<n-1)((V.hashw&&V.hashw[i])||[[]]).forEach(o=>add(o,'حشو'));
    else V.arud.forEach(a=>{add(a.ops,'عروض');a.darb.forEach(d=>add(d.ops,'ضرب'));});
  });}));
  const nForms=Object.keys(fmap).length;
  const formSecs=Object.keys(FOOT).map(k=>{
    const rows=Object.values(fmap).filter(m=>m.k===k).sort((a,b)=>a.f.ops.length-b.f.ops.length||a.f.bits.length-b.f.bits.length);
    if(!rows.length)return '';
    return `<details class="bh"><summary><span class="ar" lang="ar">${esc(FOOT[k].ar)}</span><span class="pill">${rows.length} bentuk</span></summary><div class="bb"><div class="tblwrap"><table><thead><tr><th>Bentuk</th><th>Perubahan</th><th>Ramz</th><th>Dipakai di</th></tr></thead><tbody>${rows.map(m=>`<tr><td class="ar nw" lang="ar">${esc(m.f.name)}</td><td class="ar nw" lang="ar">${esc(m.f.ops.length?m.f.ops.join(' + '):'سالم')}${m.f.ops.length?'<br><small>'+esc(m.f.label)+'</small>':''}</td><td class="nw"><span class="rzv" data-lib-ramz="${esc(m.f.bits)}"></span></td><td class="used">${Object.keys(m.u).map(b=>'<div><span class="ar" lang="ar">'+esc(b)+'</span> <small>'+[...m.u[b]].map(r=>ROLE[r]).join(', ')+'</small></div>').join('')}</td></tr>`).join('')}</tbody></table></div></div></details>`;}).join('');
  const g=(k)=>Object.keys(OPMETA).filter(x=>OPMETA[x].kind===k);
  const SUBN={'مفرد':'tunggal','مزدوج':'ganda','نقص':'pengurangan','زيادة':'penambahan'};
  const row=x=>`<tr><td class="ar" lang="ar">${esc(x)}</td><td class="ar" lang="ar">${esc(OPMETA[x].pt)}</td><td>${esc(SUBN[OPMETA[x].sub]||'')}</td><td>${esc(OPMETA[x].id)}</td><td class="ar" lang="ar">${esc(OPMETA[x].base)}</td></tr>`;
  const tbl=(k)=>`<div class="tblwrap"><table><thead><tr><th>${k==='زحاف'?'Zihāf':'ʿIllah'}</th><th>Sifat</th><th>Jenis</th><th>Arti</th><th>Pada</th></tr></thead><tbody>${g(k).map(row).join('')}</tbody></table></div>`;
  $('lib').innerHTML=`
   <div class="sec">16 bahr</div>${bahrs}
   <div class="sec">10 tafʿīlah</div>
   <p class="hint" style="margin:0 0 4px">Menurut <i>al-Mukhtaṣar asy-Syāfiʿī</i>: secara lafaz ada 8, tetapi sebenarnya ada 10, yaitu 2 khumāsī (lima huruf) dan 8 subāʿī (tujuh huruf). Penanda buku: <b>/</b> huruf berharakat, <b>o</b> huruf sukun, dibaca dari kanan.</p>
   <div class="subsec">Asal (pokok)</div><div class="tgrid rtl">${asalCards}</div>
   <div class="subsec">Furūʿ (cabang)</div><div class="tgrid rtl">${furuCards}</div>
   <p class="hint" style="margin:4px 0 0">Pada <span class="ar" lang="ar">فَاْعِ لَاْتُنْ</span> dan <span class="ar" lang="ar">مُسْتَفْعِ لُنْ</span>, huruf ʿain terpisah dari lām sehingga muncul watad mafrūq yang semula tidak ada. Yang pertama terdapat pada bahar Muḍāriʿ, yang kedua pada Khafīf dan Mujtath.</p>
   <div class="sec">Bentuk turunan tafʿīlah (${nForms} bentuk di 16 bahr)</div><p class="hint" style="margin:0 0 8px">Semua bentuk tafʿīlah yang muncul pada tabel 16 bahr, lengkap dengan ramz dan letak pemakaiannya.</p>${formSecs}
   <div class="sec">Unsur pembentuk tafʿīlah</div>
   <section class="panel gl"><ul>
    <li><b>Sabab khafīf</b> (sabab = tampar/tali; khafīf = ringan): dua huruf, berharakat lalu sukun (/o). Contoh: <span class="ar" lang="ar">لَمْ</span>.</li>
    <li><b>Sabab thaqīl</b> (thaqīl = berat): dua huruf berharakat (//). Contoh: <span class="ar" lang="ar">أَرَ</span>.</li>
    <li><b>Watad majmūʿ</b> (watad = patok/tonggak; majmūʿ = terkumpul): tiga huruf, dua berharakat lalu satu sukun (//o). Contoh: <span class="ar" lang="ar">عَلَى</span>.</li>
    <li><b>Watad mafrūq</b> (mafrūq = terpisah): tiga huruf, berharakat, sukun, berharakat (/o/). Contoh: <span class="ar" lang="ar">ظَهْرِ</span>.</li>
    <li><b>Fāṣilah ṣughrā</b> (fāṣilah = tampar panjang; ṣughrā = kecil): tiga berharakat lalu satu sukun (///o). Contoh: <span class="ar" lang="ar">جَبَلٌ</span>, yang ditulis ʿarūḍī <span class="ar" lang="ar">جَبَلِنْ</span> (empat huruf).</li>
    <li><b>Fāṣilah kubrā</b> (kubrā = besar): empat berharakat lalu satu sukun (////o). Contoh: <span class="ar" lang="ar">سَمَكَةٌ</span>, yang ditulis ʿarūḍī <span class="ar" lang="ar">سَمَكَتَنْ</span> (lima huruf).</li></ul>
    <p class="hint" style="margin:8px 0 0">Contoh-contoh ini hanya untuk memudahkan hafalan.</p></section>
   <div class="sec">Zihāf (perubahan pada sabab, tidak wajib)</div><section class="panel gl">${tbl('زحاف')}</section>
   <div class="sec">ʿIllah (perubahan di ujung syatar, mengikat)</div><section class="panel gl">${tbl('علة')}</section>
   <div class="sec">Ramz</div>
   <section class="panel gl"><p>Ramz menandai tiap huruf yang dibaca: huruf berharakat dan huruf sukun atau mad. Pada gaya Arab, ramz memakai <span class="ar" lang="ar">ا</span> untuk huruf berharakat dan <span class="ar" lang="ar">ه</span> untuk huruf sukun, dibaca dari kanan ke kiri agar sejajar dengan hurufnya. Gaya angka memakai 1 dan 0. Ubah di tab Pengaturan.</p></section>
   <div class="sec">Kaidah kitābah ʿarūḍiyyah</div>
   <section class="panel gl"><p>Yang ditulis adalah yang dibaca. Huruf bertasydid ditulis dua kali (sukun lalu berharakat). Tanwīn ditulis nūn sukun. Harakat panjang ditulis harakat pendek diikuti huruf mad sukun. Hamzah waṣl yang tidak diucapkan dibuang, dan lām pada alif lām syamsiyyah tidak ditulis.</p></section>`;
  fillLibRamz();
}
function fillLibRamz(){document.querySelectorAll('[data-lib-ramz]').forEach(el=>{const b=el.getAttribute('data-lib-ramz');if(el.classList.contains('rzv')){el.textContent=rz(b);}else el.innerHTML=rzs(b);});}
/* ---------- settings ---------- */
function syncSettingsUI(){
  document.querySelectorAll('#segTheme button').forEach(b=>b.setAttribute('aria-pressed',String(b.dataset.v===SET.theme)));
  document.querySelectorAll('#segRamz button').forEach(b=>b.setAttribute('aria-pressed',String(b.dataset.v===SET.ramz)));
  document.querySelectorAll('#segNet button').forEach(b=>b.setAttribute('aria-pressed',String(b.dataset.v===(SET.net==='offline'?'offline':'online'))));
  $('sRel').checked=SET.relaxed;$('sSil').checked=SET.silah;
  document.querySelectorAll('.swatch').forEach(s=>s.setAttribute('aria-pressed',String(s.dataset.k===SET.accent)));
}
function buildSwatches(){
  const box=$('swatches');
  Object.keys(PAL).forEach(k=>{const b=document.createElement('button');b.type='button';b.className='swatch';b.dataset.k=k;b.title=PAL[k][0];b.setAttribute('aria-label','Aksen '+PAL[k][0]);b.setAttribute('aria-pressed','false');b.style.background=`linear-gradient(135deg,${PAL[k][1]} 50%,${PAL[k][2]} 50%)`;box.appendChild(b);});
}
function reAnalyzeIfAny(){if($('src').value.trim()){analyzeAll(false);}else render();fillLibRamz();renderHist();}
/* ---------- tabs ---------- */
const TABS=['taqti','generator','riwayat','pustaka','pengaturan'];
let cur=-1;
const tabEls=TABS.map(n=>$('t-'+n));
const pageEls=TABS.map(n=>$('p-'+n));
const hl=$('hl');
const reduce=window.matchMedia&&window.matchMedia('(prefers-reduced-motion: reduce)').matches;
function rectOf(i){const b=tabEls[i];return {l:b.offsetLeft,r:b.offsetLeft+b.offsetWidth};}
let hlT=null,g=null;
function moveHL(from,to,animate){
  if(g&&g.on&&from<0)return;
  const t=rectOf(to);
  const setR=(l,r)=>{hl.style.left=l+'px';hl.style.width=(r-l)+'px';};
  if(!animate||from<0||reduce){hl.style.transition='none';setR(t.l,t.r);void hl.offsetWidth;hl.style.transition='';return;}
  const f=rectOf(from);
  clearTimeout(hlT);
  setR(Math.min(f.l,t.l),Math.max(f.r,t.r));
  hlT=setTimeout(()=>setR(t.l,t.r),130);
}
function go(i,opt){
  opt=opt||{};
  if(i===cur||i<0||i>=TABS.length)return;
  const prev=cur;const dir=i>prev?'in-r':'in-l';
  pageEls.forEach((p,k)=>{p.hidden=k!==i;p.classList.remove('in-r','in-l');});
  if(prev>=0&&!reduce){pageEls[i].classList.add(dir);}
  tabEls.forEach((t,k)=>{t.setAttribute('aria-selected',String(k===i));t.tabIndex=k===i?0:-1;});
  if(!opt.noHl)moveHL(prev,i,prev>=0);
  cur=i;
  if(prev>=0){const sc=document.querySelector('.wrap');if(sc)sc.scrollTop=0;window.scrollTo(0,0);}
  if(opt.push!==false&&location.hash!=='#'+TABS[i]){try{if(NATV)history.replaceState(null,'','#'+TABS[i]);else location.hash=TABS[i];}catch(e){}}
  if(TABS[i]==='riwayat')renderHist();
}
function fromHash(){const h=(location.hash||'').replace('#','');const i=TABS.indexOf(h);return i<0?0:i;}
/* tahan lalu geser pada bar (gaya iOS 26): sorotan terangkat dan mengikuti jari, lepas untuk pindah */
const tabsEl=$('tabs');
let holdT=null,suppress=false;
function tabAt(x){const r=tabsEl.getBoundingClientRect();let best=0,bd=1e9;tabEls.forEach((b,i)=>{const c=r.left+b.offsetLeft+b.offsetWidth/2;const d=Math.abs(x-c);if(d<bd){bd=d;best=i;}});return best;}
function follow(x){
  const r=tabsEl.getBoundingClientRect();const a=rectOf(0),z=rectOf(TABS.length-1),w=rectOf(0).r-rectOf(0).l;
  let l=x-r.left-w/2;l=Math.max(a.l,Math.min(z.r-w,l));
  hl.style.left=l+'px';hl.style.width=w+'px';
}
function preview(i){tabEls.forEach((t,k)=>t.classList.toggle('pv',k===i));}
function buzz(){try{if(navigator.vibrate)navigator.vibrate(5);}catch(e){}}
function dragStart(){
  if(!g||g.on)return;g.on=true;clearTimeout(hlT);
  try{tabsEl.setPointerCapture(g.id);}catch(e){}
  hl.style.transition='left .14s ease,width .14s ease,transform .26s cubic-bezier(.3,1.35,.4,1),background .2s,box-shadow .2s,border-color .2s';
  tabsEl.classList.add('lift');
  follow(g.x);preview(g.idx);buzz();
  setTimeout(()=>{if(g&&g.on){hl.style.transition='';tabsEl.classList.add('drag');}},150);
}
function dragEnd(commit){
  clearTimeout(holdT);
  if(!g)return;const was=g.on,idx=g.idx;g=null;
  if(!was)return;
  suppress=true;setTimeout(()=>{suppress=false;},60);
  tabsEl.classList.remove('lift','drag');hl.style.transition='';preview(-1);
  const target=commit?idx:cur;
  if(commit&&target!==cur){go(target,{noHl:true});}
  const t=rectOf(target);hl.style.left=t.l+'px';hl.style.width=(t.r-t.l)+'px';
}
tabsEl.addEventListener('pointerdown',e=>{
  if(e.pointerType==='mouse'&&e.button!==0)return;
  clearTimeout(holdT);
  g={id:e.pointerId,x:e.clientX,sx:e.clientX,on:false,idx:tabAt(e.clientX)};
  holdT=setTimeout(dragStart,170);
});
tabsEl.addEventListener('pointermove',e=>{
  if(!g||e.pointerId!==g.id)return;
  g.x=e.clientX;
  if(!g.on){if(Math.abs(e.clientX-g.sx)>8)dragStart();else return;}
  if(g.on){follow(e.clientX);const i=tabAt(e.clientX);if(i!==g.idx){g.idx=i;preview(i);buzz();}}
});
tabsEl.addEventListener('pointerup',e=>{if(g&&e.pointerId===g.id)dragEnd(true);else{clearTimeout(holdT);g=null;}});
tabsEl.addEventListener('pointercancel',()=>dragEnd(false));
tabsEl.addEventListener('lostpointercapture',()=>{if(g&&g.on)dragEnd(true);});
tabsEl.addEventListener('click',e=>{if(suppress){e.stopPropagation();e.preventDefault();}},true);
tabsEl.addEventListener('contextmenu',e=>e.preventDefault());
/* swipe between tabs */
let sx=0,sy=0,sOk=false;
document.addEventListener('touchstart',e=>{
  const t=e.touches[0];sx=t.clientX;sy=t.clientY;
  sOk=!e.target.closest('textarea,input,select,.sheet,.tblwrap,.tabs,details[open] .bb,.feet');
},{passive:true});
document.addEventListener('touchend',e=>{
  if(!sOk)return;const t=e.changedTouches[0];const dx=t.clientX-sx,dy=t.clientY-sy;
  if(Math.abs(dx)>80&&Math.abs(dy)<Math.abs(dx)*.5){go(Math.max(0,Math.min(TABS.length-1,cur+(dx<0?1:-1))));}
},{passive:true});
/* ---------- events ---------- */
document.addEventListener('click',e=>{
  const t=e.target.closest('button');if(!t)return;
  if(t.classList.contains('tab')){go(tabEls.indexOf(t));return;}
  if(t.id==='ai'||t.id==='warnAi'){aiHarakat();return;}
  if(t.id==='aiStop'){if(aiCtl)aiCtl.abort();return;}
  if(t.id==='aiUndo'){if(aiPrev!==null){$('src').value=aiPrev;aiPrev=null;analyzeAll(false);$('aiNote').hidden=true;}return;}
  if(t.classList.contains('chip')){const p=PRESETS[+t.dataset.i];$('src').value=p[1]+' * '+p[2];$('mode').value='bayt';$('isKit').checked=false;setChip(+t.dataset.i);analyzeAll(true);return;}
  if(t.dataset.alt){const [k,i]=t.dataset.alt.split(':').map(Number);S[k].sel=i;render();const el=$('b'+k);if(el)el.scrollIntoView({block:'nearest'});return;}
  if(t.dataset.copy){copyText(copyOf(+t.dataset.copy));return;}
  if(t.id==='copyAll'){copyText(S.map((_,k)=>copyOf(k)).join('\n'));return;}
  if(t.dataset.re){const k=+t.dataset.re;const a=[0,1].map(i=>$('ke'+k+'_'+i)).filter(Boolean).map(x=>x.value.trim()).filter(Boolean);
    if(!a.length)return;S[k]={lines:S[k].lines,res:runOne(a,true),sel:0,kit:true};render();return;}
  if(t.dataset.reset){const k=+t.dataset.reset;const lines=S[k].lines;S[k]={lines,res:runOne(lines,$('isKit').checked),sel:0,kit:false};render();return;}
  if(t.dataset.load){loadHist(t.dataset.load);return;}
  if(t.dataset.fav){const h=HIST.find(x=>x.id===t.dataset.fav);if(h){h.fav=!h.fav;saveHist();renderHist();}return;}
  if(t.dataset.del){HIST=HIST.filter(x=>x.id!==t.dataset.del);saveHist();renderHist();return;}
  if(t.dataset.try){const p=PRESETS[+t.dataset.try];$('src').value=p[1]+' * '+p[2];$('mode').value='bayt';$('isKit').checked=false;setChip(+t.dataset.try);analyzeAll(true);go(0);return;}
  if(t.closest('#segTheme')){setThemeAnim(t.dataset.v,e);return;}
  if(t.closest('#segNet')){SET.net=t.dataset.v==='offline'?'offline':'online';saveSet();syncSettingsUI();applyNet();toast(SET.net==='offline'?'Mode offline':'Mode online');return;}
  if(t.closest('#segRamz')){SET.ramz=t.dataset.v;saveSet();applyLook();syncSettingsUI();reAnalyzeIfAny();return;}
  if(t.classList.contains('swatch')){SET.accent=t.dataset.k;saveSet();applyLook();syncSettingsUI();return;}
});
function twoTap(btn,label,action){
  let armed=null;
  btn.addEventListener('click',()=>{
    if(armed){clearTimeout(armed);armed=null;btn.textContent=label;action();return;}
    btn.textContent='Yakin? Ketuk lagi';armed=setTimeout(()=>{armed=null;btn.textContent=label;},3000);
  });
}
twoTap($('hclear'),'Hapus semua',()=>{HIST=[];saveHist();renderHist();toast('Riwayat dihapus');});
twoTap($('sHist'),'Hapus',()=>{HIST=[];saveHist();renderHist();toast('Riwayat dihapus');});
$('favf').addEventListener('click',()=>{favOnly=!favOnly;$('favf').setAttribute('aria-pressed',String(favOnly));renderHist();});
$('hq').addEventListener('input',renderHist);
$('go').addEventListener('click',()=>{setChip(-1);analyzeAll(true);});
$('clear').addEventListener('click',()=>{$('src').value='';setChip(-1);S=[];$('warn').hidden=true;render();$('src').focus();});
$('newb').addEventListener('click',()=>{$('src').value='';setChip(-1);S=[];$('warn').hidden=true;render();$('src').focus();});
$('src').addEventListener('keydown',e=>{if((e.ctrlKey||e.metaKey)&&e.key==='Enter'){setChip(-1);analyzeAll(true);}});
['mode','isKit'].forEach(id=>$(id).addEventListener('change',()=>{aiBusy(!!aiCtl);if($('src').value.trim())analyzeAll(false);}));
$('sRel').addEventListener('change',()=>{SET.relaxed=$('sRel').checked;saveSet();reAnalyzeIfAny();});
$('sSil').addEventListener('change',()=>{SET.silah=$('sSil').checked;saveSet();reAnalyzeIfAny();});
$('tabs').addEventListener('keydown',e=>{if(e.key==='ArrowRight'||e.key==='ArrowLeft'){const n=Math.max(0,Math.min(TABS.length-1,cur+(e.key==='ArrowRight'?1:-1)));go(n);tabEls[n].focus();}});
window.addEventListener('hashchange',()=>go(fromHash(),{push:false}));
window.addEventListener('resize',()=>moveHL(-1,cur,false));
if(window.ResizeObserver)new ResizeObserver(()=>{if(cur>=0)moveHL(-1,cur,false);}).observe($('tabs'));
if(document.fonts&&document.fonts.ready)document.fonts.ready.then(()=>{if(cur>=0)moveHL(-1,cur,false);});
/* ---------- Harakat AI: model buatan sendiri, berjalan di perangkat (tanpa API, tanpa internet) ---------- */
let SAMPLE=null,aiCtl=null,tkLoad=null;
const skel=s=>String(s).replace(/[\u064B-\u065F\u0670\u0640]/g,'').replace(/ٱ/g,'ا').replace(/\s+/g,'');
function loadModel(){
  if(TK.ready)return Promise.resolve();
  if(!tkLoad)tkLoad=(window.__MODEL_B64?Promise.resolve().then(()=>{const b=atob(window.__MODEL_B64),u=new Uint8Array(b.length);for(let i=0;i<b.length;i++)u[i]=b.charCodeAt(i);return u.buffer;}):fetch('model.bin').then(r=>{if(!r.ok)throw new Error('model');return r.arrayBuffer();})).then(buf=>{TK.load(buf);}).catch(e=>{tkLoad=null;throw e;});
  return tkLoad;
}
const tick=()=>new Promise(r=>setTimeout(r,0));
function aiBusy(on){
  $('ai').disabled=on||$('isKit').checked;
  $('ai').textContent=on?'Menambahkan harakat…':'Harakat AI';
  $('aiStop').hidden=!on;
}
function aiShow(msg,undo){
  const n=$('aiNote');n.textContent=msg+' ';
  if(undo){const b=document.createElement('button');b.type='button';b.className='btn small ghost';b.id='aiUndo';b.textContent='Urungkan';n.appendChild(b);}
  n.hidden=false;
}
let aiPrev=null;
async function aiHarakat(){
  if(!SAMPLE||aiCtl)return;
  const raw=$('src').value;const rows=raw.split('\n');const idx=[];rows.forEach((r,i)=>{if(r.trim())idx.push(i);});
  if(!idx.length){toast('Tulis syair dulu');return;}
  if(idx.length>60){toast('Maksimal 60 baris per proses');return;}
  aiCtl=new AbortController();aiBusy(true);$('aiNote').hidden=true;
  try{
    await loadModel();
    const mode=$('mode').value;
    const groups=parseInput(raw,mode);
    const test=ls=>{try{const r=analyze(ls,{relaxed:SET.relaxed,silah:SET.silah});return r.top&&r.top.length?r.top[0]:null;}catch(e){return null;}};
    let text=raw,cur=0,changed=0,bad=0,fit=0,nofit=0;const t0=Date.now();
    for(const g of groups){
      if(aiCtl.signal.aborted)return;
      await tick();
      let outParts;
      if(g.length===2&&mode==='bayt'){
        /* bait: model + pencarian kecil agar hasilnya cocok dengan sebuah wazan */
        const left=Math.max(0,40000-(Date.now()-t0));
        const r=await TK.guided(g,test,{budget:Math.min(6000,left),signal:aiCtl.signal});
        outParts=r.lines;if(r.r)fit++;else nofit++;
      }else outParts=g.map(p=>TK.run(p));
      for(let q=0;q<g.length;q++){
        const old=g[q],nw=String(outParts[q]||'').trim();
        const at=text.indexOf(old,cur);
        if(at<0||!nw||skel(nw)!==skel(old)){bad++;continue;}
        if(nw!==old)changed++;
        text=text.slice(0,at)+nw+text.slice(at+old.length);cur=at+nw.length;
      }
    }
    if(aiCtl.signal.aborted)return;
    if(!changed){aiShow(bad?'Hasil model tidak cocok dengan hurufnya pada '+bad+' bagian, jadi teks dibiarkan apa adanya.':'Harakat sudah lengkap, tidak ada yang diubah.',false);return;}
    aiPrev=raw;
    $('src').value=text;setChip(-1);
    analyzeAll(true);
    let msg='Harakat ditambahkan oleh model bawaan.';
    if(fit||nofit)msg+=' '+fit+' bait disesuaikan dengan wazan yang cocok'+(nofit?', '+nofit+' bait belum cocok dengan wazan mana pun sehingga harakatnya perlu diperiksa':'')+'.';
    msg+=' Model ini bisa keliru pada syair, jadi periksa dan perbaiki sebelum dipakai.';
    aiShow(msg+(bad?' '+bad+' bagian dibiarkan.':''),true);
  }catch(e){
    aiShow(e&&e.message==='model'?'Model harakat tidak bisa dimuat.':'Harakat AI gagal. Coba lagi.',false);
  }finally{aiCtl=null;aiBusy(false);}
}
function initAi(){
  SAMPLE={local:true};$('ai').hidden=false;aiBusy(false);
  $('aiStatus').textContent='Memuat model…';
  loadModel().then(()=>{$('aiStatus').textContent='Siap. Model buatan sendiri, berjalan di perangkat ini tanpa internet dan tanpa API.';},()=>{SAMPLE=null;$('ai').hidden=true;$('aiStatus').textContent='Model harakat tidak ditemukan di berkas ini.';});
}
/* ---------- pembaruan aplikasi (hanya di Android) ---------- */
const NAT=(window.TaqtiNative&&typeof window.TaqtiNative.updCheck==='function')?window.TaqtiNative:null;
const UPD_CB={};
window.__taqtiUpd=function(id,ev,p){const f=UPD_CB[id];if(f)f(ev,p);};
function natCall(method,arg,onProg){
  return new Promise(resolve=>{
    const id='u'+Date.now()+Math.random().toString(36).slice(2,6);
    UPD_CB[id]=(ev,p)=>{if(ev==='progress'){if(onProg)onProg(p);return;}delete UPD_CB[id];resolve(p);};
    try{if(arg===undefined)NAT[method](id);else NAT[method](id,arg);}catch(e){delete UPD_CB[id];resolve({ok:false,message:'Fitur ini tidak tersedia.'});}
  });
}
const mb=n=>(n/1048576).toFixed(1).replace('.',',')+' MB';
let UPD={st:'idle',latest:null,busy:false};
function updUI(){
  const btn=$('updBtn'),msg=$('updMsg'),bar=$('updBar'),can=$('updCancel');
  const L=UPD.latest;
  bar.hidden=UPD.st!=='downloading';can.hidden=UPD.st!=='downloading';
  btn.disabled=UPD.st==='checking'||UPD.st==='downloading';
  btn.textContent={idle:'Periksa pembaruan',checking:'Memeriksa…',uptodate:'Periksa lagi',available:'Unduh pembaruan'+(L&&L.size?' ('+mb(L.size)+')':''),downloading:'Mengunduh…',ready:'Buka Unduhan',error:'Coba lagi'}[UPD.st];
  tabEls[TABS.indexOf('pengaturan')].classList.toggle('has-upd',UPD.st==='available'||UPD.st==='ready');
}
function updSay(t){$('updMsg').textContent=t;}
async function updCheck(silent){
  if(!NAT||UPD.busy)return;
  if(!netOn()){if(!silent)updSay(SET.net==='offline'?'Mode offline aktif. Pindah ke mode online untuk memeriksa pembaruan.':'Perangkat tidak tersambung internet.');return;}
  UPD.busy=true;UPD.st='checking';updUI();if(!silent)updSay('');
  const r=await natCall('updCheck');
  UPD.busy=false;
  if(!r||!r.ok){UPD.st=silent?'idle':'error';updUI();if(!silent)updSay((r&&r.message)||'Gagal memeriksa pembaruan.');return;}
  UPD.latest=r.latest;
  if(r.newer){
    UPD.st='available';updUI();
    const note=(r.latest.notes||'').split('\n')[0].slice(0,140);
    updSay('Pembaruan tersedia: build '+r.latest.code+(note?' ('+note+')':'')+'. Terpasang: build '+r.current.code+'.');
    if(silent)toast('Pembaruan tersedia di Pengaturan');
  }else{UPD.st='uptodate';updUI();updSay('Sudah versi terbaru (build '+r.current.code+').');}
}
async function updGet(){
  if(!NAT||UPD.busy||!UPD.latest)return;
  if(!netOn()){updSay('Mode offline aktif atau tidak ada internet.');return;}
  UPD.busy=true;UPD.st='downloading';updUI();$('updFill').style.width='0%';updSay('Mengunduh 0%');
  const r=await natCall('updDownload',UPD.latest.url,p=>{const pc=p.total>0?Math.round(p.done*100/p.total):0;$('updFill').style.width=pc+'%';updSay('Mengunduh '+(p.total>0?pc+'% ('+mb(p.done)+' dari '+mb(p.total)+')':mb(p.done)));});
  UPD.busy=false;
  if(!r||!r.ok){UPD.st=(r&&r.code==='cancelled')?'available':'error';updUI();updSay((r&&r.message)||'Unduhan gagal.');return;}
  UPD.st='ready';updUI();updSay('Unduhan selesai. Membuka daftar Unduhan…');
  await updInstall();
}
async function updInstall(){
  const r=await natCall('updInstall');
  if(r&&r.ok){updSay('Daftar Unduhan dibuka. Ketuk TAQTI-update.apk lalu Pasang. Bila Android meminta izin, izinkan untuk aplikasi Berkas atau Unduhan. Setelah selesai, buka TAQTI\' lagi.');return;}
  updSay((r&&r.message)||'Pemasang tidak bisa dibuka.');
}
function initUpdate(){
  if(!NAT)return;
  let info={};try{info=JSON.parse(NAT.appInfo());}catch(e){}
  $('updVer').textContent='Terpasang: versi '+(info.name||'?')+' (build '+(info.code||'?')+')';
  $('updBtn').addEventListener('click',()=>{
    if(UPD.st==='available')updGet();
    else if(UPD.st==='ready')updInstall();
    else updCheck(false);
  });
  $('updCancel').addEventListener('click',()=>{try{NAT.updCancel();}catch(e){}});
  $('sAuto').checked=SET.autoUpd!==false;
  $('sAuto').addEventListener('change',()=>{SET.autoUpd=$('sAuto').checked;saveSet();});
  const an=$('aboutNote');if(an)an.textContent="TAQTI' untuk Android. Riwayat dan pengaturan tersimpan di perangkat ini. Semua analisis dan harakat berjalan di perangkat, hanya Periksa pembaruan yang memakai internet.";
  updUI();
  if(SET.autoUpd!==false&&SET.net!=='offline')setTimeout(()=>updCheck(true),2500);
}
/* ---------- animasi ringan ---------- */
/* ganti tema: lingkaran berwarna tema baru membesar (transform, ringan di GPU); tema diterapkan sekali saat layar sudah tertutup */
function setThemeAnim(v,ev){
  if(SET.theme===v)return;
  const dark=()=>{try{return matchMedia('(prefers-color-scheme: dark)').matches;}catch(e){return false;}};
  const target=v!=='system'?v:((NATV&&SYS.night!==null)?(SYS.night?'dark':'light'):(hostTheme||(dark()?'dark':'light')));
  const now=resolvedTheme()||(dark()?'dark':'light');
  const commit=()=>{root.classList.add('nt');SET.theme=v;saveSet();applyLook();syncSettingsUI();requestAnimationFrame(()=>requestAnimationFrame(()=>root.classList.remove('nt')));};
  if(REDUCE||target===now||!document.body.animate){commit();return;}
  const x=ev&&ev.clientX!=null?ev.clientX:innerWidth/2,y=ev&&ev.clientY!=null?ev.clientY:innerHeight/2;
  const r=Math.ceil(Math.hypot(Math.max(x,innerWidth-x),Math.max(y,innerHeight-y)));
  const c=document.createElement('div');c.className='thc';
  c.style.cssText='left:'+(x-r)+'px;top:'+(y-r)+'px;width:'+(2*r)+'px;height:'+(2*r)+'px;background:'+BGC[target];
  document.body.appendChild(c);
  const a=c.animate({transform:['scale(0)','scale(1)']},{duration:340,easing:'cubic-bezier(.4,0,.2,1)',fill:'forwards'});
  const fin=()=>{commit();const f=c.animate({opacity:[1,0]},{duration:160,fill:'forwards'});f.onfinish=()=>c.remove();f.oncancel=()=>c.remove();};
  a.onfinish=fin;a.oncancel=()=>{c.remove();commit();};
}
function toggleDetails(d,sm){
  if(d._an){d._an.cancel();d._an=null;}
  const sh=sm.offsetHeight+(d.offsetHeight-d.clientHeight);
  d.style.overflow='hidden';
  const fin=()=>{d.style.overflow='';d._an=null;};
  if(!d.open){
    d.open=true;const end=d.offsetHeight;
    const a=d._an=d.animate({height:[sh+'px',end+'px']},{duration:260,easing:'cubic-bezier(.2,.8,.2,1)'});
    a.onfinish=fin;a.oncancel=fin;
  }else{
    const st=d.offsetHeight;
    const a=d._an=d.animate({height:[st+'px',sh+'px']},{duration:220,easing:'cubic-bezier(.4,0,.2,1)'});
    a.onfinish=()=>{d.open=false;fin();};a.oncancel=fin;
  }
}
document.addEventListener('click',e=>{
  const sm=e.target.closest('details.bh>summary,details.edit>summary');
  if(!sm||REDUCE||!sm.parentElement.animate)return;
  e.preventDefault();toggleDetails(sm.parentElement,sm);
});
/* ---------- lembar pilihan (pengganti <select> bawaan) ---------- */
const HAS_AR=/[؀-ۿ]/;
function fillLb(el,text){
  el.textContent='';
  String(text).split(' · ').forEach((p,i)=>{const sp=document.createElement('span');if(HAS_AR.test(p)){sp.className='ar';sp.lang='ar';}else if(i>0)sp.className='x';sp.textContent=p;el.appendChild(sp);});
}
let SHEET=null;
function sheetOpen(){return !!(SHEET&&SHEET.el.classList.contains('open'));}
function closeSheet(){
  if(!SHEET)return;const s=SHEET;SHEET=null;
  s.el.classList.remove('open');
  try{if(s.btn)s.btn.focus({preventScroll:true});}catch(e){}
  setTimeout(()=>{if(s.el.parentNode)s.el.parentNode.removeChild(s.el);},REDUCE?0:280);
}
function openSheet(sel,title,btn){
  if(SHEET)closeSheet();
  const el=document.createElement('div');el.className='sheet';
  el.innerHTML='<div class="sheet-bg"></div><div class="sheet-p" role="dialog" aria-modal="true"><div class="sheet-grab"></div><h3 class="sheet-t"></h3><div class="sheet-l" role="listbox"></div></div>';
  el.querySelector('.sheet-t').textContent=title||'Pilih';
  const list=el.querySelector('.sheet-l');let selB=null;
  [...sel.options].forEach(o=>{
    const b=document.createElement('button');b.type='button';b.className='sheet-i';b.setAttribute('role','option');
    const on=o.value===sel.value;b.setAttribute('aria-selected',String(on));
    const lb=document.createElement('span');lb.className='lb';fillLb(lb,o.textContent);b.appendChild(lb);
    b.addEventListener('click',()=>{if(sel.value!==o.value){sel.value=o.value;sel.dispatchEvent(new Event('change',{bubbles:true}));}closeSheet();});
    if(on)selB=b;list.appendChild(b);
  });
  el.querySelector('.sheet-bg').addEventListener('click',closeSheet);
  document.body.appendChild(el);SHEET={el,btn};
  void el.offsetWidth;el.classList.add('open');
  if(selB)selB.scrollIntoView({block:'center'});
}
document.addEventListener('keydown',e=>{if(e.key==='Escape'&&sheetOpen())closeSheet();});
function enhanceSelect(sel){
  const lab=sel.closest('label');
  const title=sel.getAttribute('aria-label')||(lab?[...lab.childNodes].filter(n=>n.nodeType===3).map(n=>n.textContent.trim()).join(' '):'')||'Pilih';
  const b=document.createElement('button');b.type='button';b.className='selbtn';b.setAttribute('aria-haspopup','listbox');b.setAttribute('aria-label',title);
  const lb=document.createElement('span');lb.className='lb';b.appendChild(lb);
  sel.classList.add('sel-h');sel.tabIndex=-1;sel.after(b);
  const sync=()=>{const o=sel.options[sel.selectedIndex];fillLb(lb,o?o.textContent:'');b.disabled=sel.disabled;};
  const d=Object.getOwnPropertyDescriptor(HTMLSelectElement.prototype,'value');
  Object.defineProperty(sel,'value',{get(){return d.get.call(sel);},set(v){d.set.call(sel,v);sync();},configurable:true});
  sel.addEventListener('change',sync);
  new MutationObserver(sync).observe(sel,{childList:true,attributes:true,attributeFilter:['disabled']});
  b.addEventListener('click',()=>openSheet(sel,title,b));
  sync();
}
function initSelects(){document.querySelectorAll('#mode,#gBahr,#gVar,#gRawi,#gHar').forEach(enhanceSelect);}
/* tombol Back perangkat: tutup lembar pilihan, lalu ke tab Taqti', lalu (native) keluar dari aplikasi */
window.__taqtiBack=function(){
  if(sheetOpen()){closeSheet();return true;}
  if(cur>0){go(0);return true;}
  return false;
};
/* saklar: tap, atau tahan lalu geser seperti iOS */
function initSwitch(el){
  let st=null;
  el.addEventListener('pointerdown',e=>{
    if(e.button>0||e.pointerType==='mouse'&&e.buttons!==1)return;
    st={x:e.clientX,id:e.pointerId,moved:false,start:el.checked,t:0,tw:parseFloat(getComputedStyle(el).getPropertyValue('--tw'))||18};
    try{el.setPointerCapture(e.pointerId);}catch(x){}
    el.classList.add('press');
  });
  el.addEventListener('pointermove',e=>{
    if(!st)return;
    const dx=e.clientX-st.x;
    if(!st.moved&&Math.abs(dx)<4)return;
    st.moved=true;el.classList.add('drag');
    st.t=Math.max(0,Math.min(st.tw,(st.start?st.tw:0)+dx));
    el.style.setProperty('--tx',st.t+'px');
  });
  const end=cancel=>{
    if(!st)return;
    const g=st;st=null;
    el.classList.remove('press','drag');el.style.removeProperty('--tx');
    try{el.releasePointerCapture(g.id);}catch(x){}
    if(cancel)return;
    const want=g.moved?g.t>g.tw/2:!g.start;
    if(want!==el.checked){el.checked=want;el.dispatchEvent(new Event('change',{bubbles:true}));}
    el._h=true;setTimeout(()=>{el._h=false;},500);
  };
  el.addEventListener('pointerup',()=>end(false));
  el.addEventListener('pointercancel',()=>end(true));
  el.addEventListener('click',e=>{if(el._h){e.preventDefault();el._h=false;}});
}
function initSwitches(){document.querySelectorAll('.sw').forEach(initSwitch);}
document.addEventListener('contextmenu',e=>{if(NATV&&!e.target.closest('textarea,input'))e.preventDefault();});
document.addEventListener('change',e=>{
  const el=e.target;
  if(el&&el.classList&&el.classList.contains('netsw')){SET.net=el.checked?'online':'offline';saveSet();applyNet();toast(SET.net==='offline'?'Mode offline':'Mode online');}
});
/* ---------- mode jaringan ---------- */
const netOn=()=>SET.net!=='offline'&&navigator.onLine!==false;
function netText(){
  if(SET.net==='offline')return 'Offline: aplikasi tidak mengakses internet sama sekali. Taqṭīʿ dan Harakat AI tetap jalan di perangkat. Periksa pembaruan dan Generator syiʿr dinonaktifkan.';
  return 'Online: Periksa pembaruan dan Generator syiʿr bisa dipakai.'+(navigator.onLine===false?' Perangkat sedang tidak tersambung internet.':'');
}
function applyNet(){
  try{if(NAT&&NAT.setMode)NAT.setMode(SET.net!=='offline');}catch(e){}
  document.querySelectorAll('.netsw').forEach(el=>{el.checked=SET.net!=='offline';const pl=el.closest('.netpill');if(pl){pl.classList.toggle('on',el.checked);pl.querySelector('.np-t').textContent=el.checked?'Online':'Offline';}});
  try{updUI();}catch(e){}
  updGenUI();
}
/* ---------- model bahasa untuk Generator: Claude di versi web, Gemini di aplikasi Android ---------- */
const CLAUDE=(window.claude&&typeof window.claude.use==='function')?window.claude:null;
let claudeS;
async function claudeSample(){if(!CLAUDE)return null;if(claudeS===undefined){try{claudeS=await CLAUDE.use('sample');}catch(e){claudeS=null;}}return claudeS;}
const llmKind=()=>CLAUDE?'claude':(NAT?'gemini':null);
function gemMsg(st,m){
  if(st===400&&/api key|API_KEY/i.test(m))return 'Kunci API Gemini tidak valid.';
  if(st===401||st===403)return 'Kunci API Gemini ditolak. Periksa kuncinya dan pastikan Generative Language API aktif.';
  if(st===404)return 'Nama model tidak ditemukan. Kosongkan kolom model di Pengaturan agar memakai bawaan.';
  if(st===429)return 'Kuota Gemini habis. Tunggu sebentar lalu coba lagi.';
  return 'Gemini menjawab kesalahan '+st+(m?': '+m.slice(0,120):'')+'.';
}
const KEYRE=/^AIza[0-9A-Za-z_\-]{30,}$/;
let gemAuto='';
function natLlm(method,arg,signal){
  if(signal&&signal.aborted)return Promise.reject(Object.assign(new Error('Dibatalkan'),{name:'AbortError'}));
  const onAb=()=>{try{NAT.llmCancel();}catch(e){}};
  if(signal)signal.addEventListener('abort',onAb,{once:true});
  return natCall(method,arg).then(r=>{if(signal)signal.removeEventListener('abort',onAb);if(r&&r.status===-3)throw Object.assign(new Error('Dibatalkan'),{name:'AbortError'});return r;});
}
let KEYS={has:false,tail:''};
function keyRefresh(){try{KEYS=JSON.parse(NATV.keyState());}catch(e){KEYS={has:false,tail:''};}}
const MODELRE=/^[A-Za-z0-9._-]{2,80}$/;
async function geminiCall(prompt,signal){
  if(!KEYS.has)throw new Error('Isi kunci API Gemini di Pengaturan.');
  if(!NAT||!NAT.llmGemini)throw new Error('Generator butuh aplikasi Android terbaru.');
  const ask=m=>natLlm('llmGemini',JSON.stringify({model:m,prompt:String(prompt).slice(0,24000)}),signal);
  let model=(MODELRE.test((SET.gModel||'').trim())?SET.gModel.trim():'')||gemAuto||'gemini-flash-latest';
  let r=await ask(model);
  if(r&&!r.ok&&r.status===404){
    const ml=await natLlm('llmModels',undefined,signal);
    if(ml&&ml.ok&&ml.models&&ml.models.length){
      const pick=ml.models.find(n=>/flash/.test(n)&&!/lite|image|tts|live|audio|thinking|exp/.test(n))||ml.models.find(n=>/flash/.test(n))||ml.models[0];
      gemAuto=pick;r=await ask(pick);
    }
  }
  if(!r||!r.ok){
    const st=r?r.status:0,m=r&&r.message||'';
    if(r&&r.code==='offline')throw new Error(r.message);
    if(st===-1)throw new Error('Gemini tidak mengembalikan teks'+(m?' ('+m+')':'')+'. Coba teks sumber lain atau ulangi.');
    if(st<=0)throw new Error(m||'Tidak bisa menghubungi Google. Periksa koneksi internet.');
    throw new Error(gemMsg(st,m));
  }
  return r.text;
}
async function llmCall(prompt,o){
  o=o||{};
  if(!netOn())throw new Error('Mode offline aktif atau perangkat tidak tersambung internet.');
  if(llmKind()==='claude'){
    const s=await claudeSample();
    if(!s)throw new Error('Claude tidak tersedia di halaman ini.');
    try{const r=await s(prompt,{modelTier:'default',cache:false,signal:o.signal});return r.text;}
    catch(e){if(e&&e.code==='not_granted')throw new Error('Izin memakai Claude ditolak.');if(e&&e.code==='rate_limited')throw new Error('Terlalu banyak permintaan. Tunggu sebentar.');throw new Error((e&&e.message)||'Claude gagal menjawab.');}
  }
  if(llmKind()==='gemini')return geminiCall(prompt,o.signal);
  throw new Error('Generator tidak tersedia di sini.');
}
/* ---------- Generator syiʿr ---------- */
const RAWI='ب ت ث ج ح خ د ذ ر ز س ش ص ض ط ظ ع غ ف ق ك ل م ن ه و ي ء'.split(' ');
const HARO=[['','Bebas'],['u','Ḍammah'],['a','Fatḥah'],['i','Kasrah'],['0','Sukūn (muqayyadah)']];
let genCtl=null,GENR=null;
function buildGen(){
  const bs=$('gBahr');
  BAHRS.forEach(B=>{const o=document.createElement('option');o.value=B.id;o.textContent=B.ar+' · '+B.id_;bs.appendChild(o);});
  bs.value='tawil';fillGenVar();
  const rs=$('gRawi');rs.innerHTML='<option value="">Bebas (dipilih model)</option>'+RAWI.map(c=>'<option value="'+c+'">'+c+'</option>').join('');
  $('gHar').innerHTML=HARO.map(h=>'<option value="'+h[0]+'">'+h[1]+'</option>').join('');
  bs.addEventListener('change',fillGenVar);
}
function fillGenVar(){
  const B=BAHRS.find(b=>b.id===$('gBahr').value);
  $('gVar').innerHTML=GEN.variantsOf(B).map(v=>'<option value="'+esc(v.key)+'">'+esc(v.lab)+'</option>').join('');
}
function updGenUI(){
  if(!$('gLock'))return;
  const kind=llmKind(),on=netOn();
  let t='',m='',btn='';
  if(SET.net==='offline'){t='Mode offline aktif';m='Generator memakai model bahasa lewat internet. Pindah ke mode online untuk memakainya.';btn='net';}
  else if(navigator.onLine===false){t='Tidak ada koneksi internet';m='Sambungkan perangkat ke internet, lalu coba lagi.';}
  else if(!kind){t='Generator belum tersedia di sini';m='Generator berjalan di versi web TAQTI’ yang terhubung ke Claude, atau di aplikasi Android dengan kunci API Gemini.';}
  else if(kind==='gemini'&&!KEYS.has){t='Isi kunci API Gemini dulu';m='Ketuk Dapatkan kunci gratis, masuk dengan akun Google, buat dan salin kuncinya. Kembali ke sini lalu ketuk Tempel kunci dari papan klip.';btn='key';}
  const locked=!!t;
  $('gLock').hidden=!locked;$('gForm').hidden=locked;$('gOut').hidden=locked;
  $('gLockT').textContent=t;$('gLockM').textContent=m;
  const b=$('gLockBtn');b.hidden=!btn;b.dataset.act=btn;b.textContent=btn==='net'?'Aktifkan mode online':'Tempel kunci dari papan klip';$('gLockBtn2').hidden=btn!=='key';
  $('gHint').textContent=kind==='claude'?'Penulisan memakai Claude dan dihitung ke akun Claude Anda. Pemeriksaan wazan dan qāfiyah dilakukan oleh mesin ʿarūḍ di halaman ini.':'Penulisan memakai Gemini lewat kunci API Anda. Pemeriksaan wazan dan qāfiyah dilakukan oleh mesin ʿarūḍ di perangkat ini.';
}
function gNote(t){const n=$('gNote');n.textContent=t||'';n.hidden=!t;}
function genBusy(b){$('gGo').hidden=b;$('gStop').hidden=!b;['gSrc','gBahr','gVar','gN','gRawi','gHar'].forEach(i=>{$(i).disabled=b;});}
function genRender(r,final){
  const {slots,target,B}=r;
  const okN=slots.filter(s=>s.res&&s.res.ok).length;
  let h='<div class="gtop"><h2>'+okN+' dari '+slots.length+' bait lolos pemeriksaan'+(final?'':' (sedang diperbaiki)')+'</h2>'+(okN?'<button class="btn small ghost" type="button" id="gCopyAll">Salin semua</button>':'')+'</div>';
  slots.forEach((s,i)=>{
    const ok=s.res&&s.res.ok;
    const rd=s.res&&s.res.reads&&s.res.reads[0];
    h+='<div class="gb'+(ok||!s.a?'':' bad')+'">'+(s.a?'<div class="ar" lang="ar">'+esc(s.a)+'</div><div class="ar" lang="ar">'+esc(s.b)+'</div>':'<div class="hint">Belum ditulis.</div>')+
      '<div class="gm"><span class="pill '+(s.res&&s.res.wazan?'ok':'warn')+'">Wazan '+(s.res&&s.res.wazan?'cocok · '+esc(B.ar):'belum cocok')+'</span>'+
      (s.a?'<span class="pill '+(s.res.qaf?'ok':'warn')+'">Qāfiyah '+(rd?'rawī '+esc(rd.c):'?')+(s.res.qaf?'':' belum sesuai')+'</span>':'')+
      (s.a?'<button class="btn small ghost" type="button" data-gan="'+i+'">Analisis</button><button class="btn small ghost" type="button" data-gcp="'+i+'">Salin</button>':'')+
      (!ok&&s.res&&s.res.notes.length?'<span class="why">'+esc(s.res.notes.join(' '))+'</span>':'')+'</div></div>';
  });
  $('gOut').innerHTML=h;GENR=r;
}
async function genGo(){
  if(genCtl)return;
  const text=$('gSrc').value.trim();
  if((text.match(/[ء-ي]/g)||[]).length<6){gNote('Tempel teks Arab sumber dulu.');return;}
  const B=BAHRS.find(b=>b.id===$('gBahr').value);
  const V=B.variants.find(v=>v.key===$('gVar').value)||null;
  const n=Math.max(1,Math.min(20,parseInt($('gN').value,10)||4));$('gN').value=n;
  const pi=PRESETS.find(p=>p[0]===B.ar);
  genCtl=new AbortController();genBusy(true);gNote('Menyiapkan…');$('gOut').innerHTML='';
  try{
    const r=await GEN.run({llm:llmCall,text,n,B,V,rawi:$('gRawi').value||null,har:$('gHar').value||null,relaxed:SET.relaxed,silah:SET.silah,signal:genCtl.signal,example:pi?[pi[1],pi[2]]:null},
      {status:gNote,progress:(slots)=>genRender({slots,target:null,B},false)});
    genRender({slots:r.slots,target:r.target,B},true);
    const ok=r.slots.filter(s=>s.res.ok).length;
    gNote(ok===r.slots.length?'Semua bait lolos pemeriksaan wazan dan qāfiyah oleh mesin ʿarūḍ.'+(r.target.rawi?' Rawī: '+r.target.rawi+'.':''):
      ok+' dari '+r.slots.length+' bait lolos. Bait bertanda belum cocok perlu diedit manual atau dibuat ulang. Bait yang tertulis lolos hanya jika mesin ʿarūḍ menyatakan cocok; makna dan kebahasaannya tetap perlu Anda baca.');
  }catch(e){
    if(e&&e.name==='AbortError'){gNote('Dihentikan.');if(GENR)genRender(GENR,true);}
    else gNote((e&&e.message)||'Generator gagal. Coba lagi.');
  }finally{genCtl=null;genBusy(false);}
}
function initGen(){
  buildGen();
  $('gGo').addEventListener('click',genGo);
  $('gStop').addEventListener('click',()=>{if(genCtl)genCtl.abort();});
  $('gLockBtn').addEventListener('click',()=>{const a=$('gLockBtn').dataset.act;if(a==='net'){SET.net='online';saveSet();syncSettingsUI();applyNet();}else if(a==='key')pasteKey();});
  $('gOut').addEventListener('click',e=>{
    const t=e.target.closest('button');if(!t||!GENR)return;
    if(t.id==='gCopyAll'){copyText(GENR.slots.filter(s=>s.res.ok).map(s=>s.a+' * '+s.b).join('\n'));return;}
    if(t.dataset.gcp!==undefined){const s=GENR.slots[+t.dataset.gcp];copyText(s.a+' * '+s.b);return;}
    if(t.dataset.gan!==undefined){const s=GENR.slots[+t.dataset.gan];$('src').value=s.a+' * '+s.b;$('mode').value='bayt';$('isKit').checked=false;setChip(-1);analyzeAll(true);go(0);}
  });
  keyRefresh();
  if(LEGACY_KEY&&NATV&&NATV.keySet&&!KEYS.has){try{if(NATV.keySet(String(LEGACY_KEY).trim())){keyRefresh();}}catch(e){}}
  $('gModel').value=SET.gModel||'';
  const keyUI=()=>{keyRefresh();$('gKeyDel').hidden=!KEYS.has;$('gKey').value='';const m=$('gKeyMsg');if(KEYS.has&&!m.textContent)m.textContent='Kunci tersimpan terenkripsi (…'+KEYS.tail+').';updGenUI();};
  $('gModel').addEventListener('input',()=>{const v=$('gModel').value.trim();if(v&&!MODELRE.test(v)){$('gKeyMsg').textContent='Nama model hanya boleh huruf, angka, titik, garis bawah dan strip.';return;}SET.gModel=v;saveSet();});
  const useKey=async k=>{k=String(k).trim();if(!KEYRE.test(k)||!NATV||!NATV.keySet||!NATV.keySet(k)){$('gKeyMsg').textContent='Kunci Gemini tidak valid. Kunci diawali AIza.';return;}$('gKeyMsg').textContent='';keyUI();$('gKeyMsg').textContent='Kunci tersimpan terenkripsi (…'+KEYS.tail+').';await testKey();};
  $('gKey').addEventListener('input',()=>{const v=$('gKey').value.trim();if(KEYRE.test(v))useKey(v);});
  $('gKeyDel').addEventListener('click',()=>{try{NATV.keyClear();}catch(e){}$('gKeyMsg').textContent='Kunci dihapus.';keyUI();});
  async function testKey(){const m=$('gKeyMsg');m.textContent='Menguji…';try{if(!netOn())throw new Error('Mode offline aktif atau perangkat tidak tersambung internet.');await geminiCall('Balas hanya dengan satu kata: siap');m.textContent='Tersambung. Generator siap dipakai.';return true;}catch(e){m.textContent=(e&&e.message)||'Gagal menguji kunci.';gNote('Kunci tersimpan, tetapi belum tersambung: '+m.textContent);return false;}}
  const getKey=()=>{let ok=false;try{ok=NATV&&NATV.openUrl&&NATV.openUrl('https://aistudio.google.com/apikey');}catch(e){}if(!ok)toast('Buka aistudio.google.com/apikey di peramban');else toast('Buat kunci, salin, lalu kembali ke sini');};
  const pasteKey=async()=>{let t='';try{t=(NATV&&NATV.clip&&NATV.clip())||'';}catch(e){}t=t.trim();if(!KEYRE.test(t)){toast('Papan klip belum berisi kunci Gemini');$('gKeyMsg').textContent='Kunci Gemini diawali AIza. Salin kuncinya dari Google AI Studio lalu ketuk Tempel lagi.';return;}await useKey(t);};
  keyUI();
  $('gKeyGet').addEventListener('click',getKey);$('gKeyPaste').addEventListener('click',pasteKey);
  $('gLockBtn2').addEventListener('click',getKey);
  $('gKeyTest').addEventListener('click',testKey);
  window.addEventListener('online',applyNet);window.addEventListener('offline',applyNet);
}

/* ---------- tautan akun Google (hanya Android) ---------- */
function initGoogleLink(){
  if(!NAT||!NAT.gStatus)return;
  const msg=$('gaMsg'),btn=$('gaBtn');
  const paint=()=>{
    let st={};try{st=JSON.parse(NAT.gStatus());}catch(e){}
    const base=' Tautan ini hanya menampilkan akun yang dipakai. Generator tetap butuh kunci API Gemini, yang bisa dibuat gratis dari akun yang sama.';
    if(!st.configured){msg.textContent='Belum dikonfigurasi di build ini: ID klien OAuth Google belum diisi saat build (lihat README).';btn.disabled=true;btn.textContent='Tautkan akun Google';return;}
    btn.disabled=false;
    if(st.linked){msg.textContent='Tertaut: '+(st.name?st.name+' · ':'')+st.email+'.'+base;btn.textContent='Putuskan tautan';}
    else{msg.textContent='Tautkan akun Google yang ada di perangkat ini.'+base;btn.textContent='Tautkan akun Google';}
  };
  btn.addEventListener('click',async()=>{
    let st={};try{st=JSON.parse(NAT.gStatus());}catch(e){}
    btn.disabled=true;
    if(st.linked){await natCall('gSignOut');toast('Tautan diputus');}
    else{
      if(!netOn()){toast('Mode offline aktif atau tidak ada internet');paint();return;}
      const r=await natCall('gSignIn');
      toast(r&&r.ok?'Akun tertaut':((r&&r.message)||'Gagal menautkan akun'));
    }
    paint();
  });
  paint();
}
/* ---------- boot ---------- */
applyLook();buildChips();buildSwatches();syncSettingsUI();
try{buildLib();}catch(err){$('lib').innerHTML='<div class="notice">Pustaka gagal dimuat: '+esc(err.message)+'</div>';}
if(!Array.isArray(HIST))seedHist();
renderHist();
$('src').value=PRESETS[0][1]+' * '+PRESETS[0][2];setChip(0);
try{analyzeAll(false);}catch(err){$('out').innerHTML='<div class="notice">Terjadi kesalahan: '+esc(err.message)+'</div>';}
initAi();initUpdate();initGen();initSelects();initGoogleLink();initSwitches();applyNet();
$('src').maxLength=20000;$('gSrc').maxLength=4000;
go(fromHash(),{push:false});
requestAnimationFrame(()=>moveHL(-1,cur,false));
})();
