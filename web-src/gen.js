/* ===== Generator syiʿr: model bahasa menulis, mesin ʿarūḍ memeriksa wazan dan qāfiyah, lalu memperbaiki berulang ===== */
const GEN=(function(){
const HARN={u:'ḍammah (مضمومة)',a:'fatḥah (مفتوحة)',i:'kasrah (مكسورة)','0':'sukūn (مقيّدة)'};
const hz=c=>'أإؤئ'.includes(c)?'ء':(c==='ى'?'ي':(c==='ة'?'ت':c));
function variantsOf(B){return B.variants.filter(v=>!v.shatr);}
function spec(B,V){
  const feet=V.feet.map(k=>FOOT[k].ar);
  const ends=getEnd(B,V,false).map(A=>({arud:A.n,aform:A.form.name,darb:A.darb.map(D=>D.n+' ('+D.form.name+')')}));
  return {feet,ends,lab:V.lab};
}
/* kemungkinan pembacaan (rawī, harakat) dari kata terakhir bait */
function endReads(bait){
  const w=normalizeInput(bait).split(/\s+/).filter(Boolean).pop();
  if(!w)return [];
  const u=parseWord(w);if(!u.length)return [];
  const n=u.length,L=u[n-1],m=marksOf(L),P=n>1?u[n-2]:null,pm=P?marksOf(P):null;
  const out=[];
  const pv=pm&&(pm.v||pm.tw);
  if(m.tw){
    out.push({c:hz(L.c),h:m.tw});
    if(P&&'اى'.includes(L.c))out.push({c:hz(P.c),h:'a'});
  }else if(m.v){
    out.push({c:hz(L.c),h:m.v});
    if(P&&L.c==='ه'&&pv)out.push({c:hz(P.c),h:pv});
  }else{
    if(P&&'اويى'.includes(L.c)&&pv&&!m.suk){
      out.push({c:hz(P.c),h:pv});
      out.push({c:hz(L.c),h:'0'});
    }else if(P&&'اى'.includes(L.c)&&pm.tw){
      out.push({c:hz(P.c),h:'a'});
    }else out.push({c:hz(L.c),h:'0'});
  }
  return out;
}
function endMatches(bait,rawi,har){
  const rs=endReads(bait);
  if(!rs.length)return false;
  return rs.some(r=>(!rawi||r.c===hz(rawi))&&(!har||r.h===har));
}
const symStr=its=>its.map(i=>symOf(i.v)).join('');
function check(a,b,P){
  const res={ok:false,wazan:false,qaf:false,notes:[],reads:endReads(b)};
  let r=null;
  try{r=analyze([a,b],{relaxed:P.relaxed,silah:P.silah,mode:'bayt'});}catch(e){res.notes.push('Bait tidak bisa dianalisis.');}
  if(r){
    const c=r.top.find(x=>x.B.id===P.B.id&&(!P.V||x.V.key===P.V.key));
    if(c){res.wazan=true;res.cand=c;}
    else if(r.top.length){res.notes.push('Taqṭīʿ saya cocok dengan bahr '+r.top[0].B.ar+', bukan '+P.B.ar+'.');}
    else{
      const its=r.itemsDefault;
      res.notes.push('Tidak cocok dengan wazan mana pun. Ramz syaṭr pertama '+(its?symStr(its[0]):'?')+' dan syaṭr kedua '+(its?symStr(its[1]):'?')+' (1 = berharakat, 0 = sukun atau mad). Periksa panjang kata dan harakat, termasuk harakat akhir kata.');
    }
  }
  res.qaf=endMatches(b,P.rawi,P.har);
  if(!res.qaf&&(P.rawi||P.har)){
    const got=res.reads[0];
    res.notes.push('Qāfiyah tidak sesuai: yang diminta rawī '+(P.rawi||'bebas')+(P.har?' dengan '+HARN[P.har]:'')+(got?', yang ada rawī '+got.c+' dengan '+HARN[got.h]:'')+'.');
  }
  res.ok=res.wazan&&res.qaf;
  return res;
}
function parse(text){
  const out=[];
  String(text||'').split(/\r?\n/).forEach(line=>{
    let l=line.replace(/[`*_#>]{2,}/g,' ').replace(/^\s*(?:\d+|[٠-٩]+)\s*[.)\-:،]\s*/,'').replace(/^[\s\-•]+/,'');
    const k=l.indexOf('*');
    if(k<0)return;
    const a=l.slice(0,k).replace(/[«»"]/g,'').trim(),b=l.slice(k+1).replace(/[«»"*]/g,'').trim();
    const ar=s=>(s.match(/[ء-ي]/g)||[]).length>=3;
    if(ar(a)&&ar(b))out.push([a,b]);
  });
  return out;
}
function specText(P){
  const s=spec(P.B,P.V||variantsOf(P.B)[0]);
  const ends=s.ends.map(e=>'العروض '+e.arud+' ('+e.aform+') مع الضرب: '+e.darb.join('، ')).join(' | ');
  const ex=P.example?'Contoh satu bait dari bahr ini: '+P.example[0]+' * '+P.example[1]+'\n':'';
  return 'Bahr: '+P.B.ar+' ('+P.B.id_+'), bentuk '+s.lab+'. Pola tiap syaṭr: '+s.feet.join(' ')+' (zihāf dan ʿillah yang lazim pada bahr ini diperbolehkan). Bentuk ujung yang sah: '+ends+'.\n'+ex+
    'Qāfiyah: huruf rawī '+(P.target.rawi||'pilih satu huruf lalu pakai yang sama di semua bait')+(P.target.har?', harakat rawī '+HARN[P.target.har]:'')+'. Huruf rawī adalah huruf terakhir pada akhir tiap bait (sebelum waṣl bila ada) dan harus sama di semua bait.\n';
}
const RULES='Aturan keluaran: tulis dalam bahasa Arab fuṣḥā dengan harakat lengkap pada setiap huruf (fatḥah, ḍammah, kasrah, sukūn, syaddah, tanwīn), termasuk huruf terakhir tiap syaṭr. Setiap bait satu baris dengan format: syaṭr pertama * syaṭr kedua. Tanpa nomor, tanpa penjelasan, tanpa terjemahan, tanpa tanda kutip.';
function firstPrompt(P,n){
  return 'Anda ahli ʿilmu al-ʿarūḍ dan penyair Arab klasik. Tulis '+n+' bait syiʿr yang benar-benar mengikuti wazan berikut.\n'+specText(P)+
    'Ambil makna, gagasan, dan citraan dari teks sumber di bawah ini, jangan menyalinnya kata demi kata.\n<teks_sumber>\n'+P.text+'\n</teks_sumber>\n'+RULES+'\nTulis tepat '+n+' baris.';
}
function repairPrompt(P,slots,idx){
  const good=slots.filter(s=>s&&s.res&&s.res.ok).map(s=>s.a+' * '+s.b);
  const bad=idx.map((i,k)=>{const s=slots[i];return (k+1)+'. '+(s&&s.a?s.a+' * '+s.b+'\n   Masalah: '+(s.res.notes.join(' ')||'belum ada bait'):'(bait ini belum ditulis, tulis bait baru)');}).join('\n');
  return 'Anda ahli ʿilmu al-ʿarūḍ. Perbaiki bait-bait yang gagal pemeriksaan mesin ʿarūḍ, tanpa mengubah maknanya terlalu jauh.\n'+specText(P)+
    (good.length?'Bait yang sudah benar (jangan ditulis ulang, jaga agar qāfiyah dan suasananya serasi):\n'+good.join('\n')+'\n':'')+
    'Bait yang harus diperbaiki:\n'+bad+'\n'+RULES+'\nTulis tepat '+idx.length+' baris, berurutan sesuai daftar di atas.';
}
async function run(P,hooks){
  hooks=hooks||{};
  P.target={rawi:P.rawi||null,har:P.har||null};
  const slots=Array.from({length:P.n},()=>({a:'',b:'',res:{ok:false,notes:['Belum ditulis.']}}));
  const rounds=P.rounds||4;
  let idx=slots.map((_,i)=>i),calls=0;
  const tick=()=>new Promise(r=>setTimeout(r,0));
  for(let round=0;round<=rounds&&idx.length;round++){
    if(P.signal&&P.signal.aborted)break;
    const prompt=round===0?firstPrompt(P,P.n):repairPrompt(P,slots,idx);
    if(hooks.status)hooks.status(round===0?'Menulis bait…':'Memperbaiki '+idx.length+' bait (putaran '+round+' dari '+rounds+')…');
    const out=await P.llm(prompt,{signal:P.signal});calls++;
    const got=parse(out);
    idx.forEach((si,k)=>{if(got[k]){slots[si].a=got[k][0];slots[si].b=got[k][1];slots[si].res={ok:false,notes:[]};}});
    await tick();
    const chk=(P2)=>idx.forEach(si=>{const s=slots[si];if(!s.a)return;s.res=check(s.a,s.b,P2);});
    chk({B:P.B,V:P.V,relaxed:P.relaxed,silah:P.silah,rawi:P.target.rawi,har:P.target.har});
    if(!P.target.rawi){
      const cnt={};slots.forEach(s=>{if(s.a&&s.res.wazan){const r=s.res.reads[0];if(r){const k=r.c+'|'+r.h;cnt[k]=(cnt[k]||0)+1;}}});
      const best=Object.keys(cnt).sort((x,y)=>cnt[y]-cnt[x])[0];
      if(best){const [c,h]=best.split('|');P.target.rawi=c;}
      else{const cnt2={};slots.forEach(s=>{if(s.a){const r=s.res.reads&&s.res.reads[0];if(r)cnt2[r.c]=(cnt2[r.c]||0)+1;}});const b2=Object.keys(cnt2).sort((x,y)=>cnt2[y]-cnt2[x])[0];if(b2)P.target.rawi=b2;}
      if(P.target.rawi)slots.forEach(s=>{if(s.a)s.res=check(s.a,s.b,{B:P.B,V:P.V,relaxed:P.relaxed,silah:P.silah,rawi:P.target.rawi,har:P.target.har});});
    }
    idx=slots.map((s,i)=>s.res.ok?-1:i).filter(i=>i>=0);
    if(hooks.progress)hooks.progress(slots,round);
    await tick();
  }
  return {slots,target:P.target,calls,done:idx.length===0};
}
return {variantsOf,spec,check,parse,run,endReads,endMatches,firstPrompt,repairPrompt,HARN};
})();
