/* ===== Mīzān ʿArūḍ — engine part A: orthography -> kitābah ʿarūḍiyyah ===== */
const FA='َ',DA='ُ',KA='ِ',SU='ْ',SH='ّ',DAG='ٰ',HZB='ٕ';
const TWN={'ً':'a','ٌ':'u','ٍ':'i'};
const VOWC={'َ':'a','ُ':'u','ِ':'i'};
const isL=c=>c>='ء'&&c<='ي';
const PFX='وفبكلت';
function normalizeInput(t){
  t=t.replace(/ـ/g,'');
  t=t.replace(/[ء-ي][ً-ٰٟۖ-ۭ]*۟[ً-ٰٟۖ-ۭ]*/g,'');
  t=t.replace(/آ/g,'آ');
  t=t.replace(/ٱ/g,'ا').replace(/ی/g,'ي').replace(/ک/g,'ك').replace(/ۀ/g,'ة');
  t=t.replace(/ۡ/g,SU).replace(/ۥ/g,'و').replace(/ۦ/g,'ي').replace(/ٖ/g,KA+'ي').replace(/ٗ/g,DA+'و');
  t=t.replace(/[ٓٔۖ-ۤۧ-ۭ]/g,'');
  t=t.replace(/[^ء-يً-ْٰٕ\s]/g,' ');
  return t;
}
function parseWord(w){
  const units=[];let i=0;
  while(i<w.length){
    const c=w[i];
    if(isL(c)){let m='';let j=i+1;while(j<w.length&&!isL(w[j])){m+=w[j];j++;}units.push({c,m});i=j;}
    else i++;
  }
  return units;
}
const hasVow=u=>/[َُِ]/.test(u.m);
const hasTw=u=>/[ًٌٍ]/.test(u.m);
function marksOf(u){
  let v=null,tw=null,shd=false,suk=false,dag=false;
  for(const x of u.m){
    if(VOWC[x])v=VOWC[x];else if(TWN[x])tw=TWN[x];else if(x===SH)shd=true;else if(x===SU)suk=true;else if(x===DAG)dag=true;
  }
  return {v,shd,suk,tw,dag};
}
const SPEC={'هذا':0,'هذه':0,'هذان':0,'هذين':0,'ذلك':0,'ذلكم':0,'ذلكما':0,'لكن':0,'هؤلاء':0,'هكذا':0,'الرحمن':3};
function applySpecials(units){
  const sk=units.map(u=>u.c).join('').replace(/[أإآ]/g,'ا');
  if(units.some(u=>u.m.includes(DAG)))return units;
  for(const key in SPEC){
    let off=-1;
    if(sk===key)off=0;
    else if(sk.length===key.length+1&&PFX.includes(sk[0])&&sk.slice(1)===key)off=1;
    else if(sk.length===key.length+2&&'وف'.includes(sk[0])&&'بكل'.includes(sk[1])&&sk.slice(2)===key)off=2;
    if(off>=0){
      const at=off+SPEC[key];
      const out=units.slice(0,at+1);out.push({c:'ا',m:''});return out.concat(units.slice(at+1));
    }
  }
  return units;
}
function convWord(units){
  const sk=units.map(u=>u.c).join('');
  const skp=sk.length>4?sk.replace(/^[وفبكلت]/,''):sk;
  const skpn=skp.replace(/[أإآ]/g,'ا');
  if(['مائة','مائتين','مائتان'].includes(skpn)){
    const idx=sk.length-skp.length+1;units=units.filter((u,k)=>!(u.c==='ا'&&k===idx));
  }
  if(['اولئك','اولاء','اولي','اولو','اولات'].includes(skpn)||['اولئك','أولئك','اولاء','أولاء'].includes(sk)){
    const ofs=sk.length-skp.length;
    const hadDag=units.some(u=>u.m.includes(DAG));
    units=units.filter((u,k)=>!(u.c==='و'&&k===ofs+1));
    if((skpn==='اولئك'||sk==='اولئك'||sk==='أولئك')&&!hadDag){
      const li=units.findIndex((u,k)=>k>ofs&&u.c==='ل');
      if(li>=0)units=units.slice(0,li+1).concat([{c:'ا',m:''}],units.slice(li+1));
    }
  }
  if(['اولي','أولي','اولو','أولو'].includes(sk))units=units.filter((u,k)=>!(u.c==='و'&&k===1));
  const n=units.length;
  let art=null;
  for(let k=0;k<Math.min(3,n-1);k++){
    if(k===1&&!PFX.includes(units[0].c))continue;
    if(k===2&&!('وف'.includes(units[0].c)&&'بكل'.includes(units[1].c)&&hasVow(units[1])))continue;
    if(units[k].c==='ا'&&!units[k].m&&k+1<n&&units[k+1].c==='ل'&&!hasVow(units[k+1])&&!hasTw(units[k+1])){art=k;break;}
  }
  let wasl=null;
  if(art===null&&n>1&&units[0].c==='ا'&&!units[0].m&&(units[1].m.includes(SU)||units[1].m.includes(SH)))wasl=0;
  let drop=null;
  if(art===null&&wasl===null&&n>2&&PFX.includes(units[0].c)&&hasVow(units[0])&&units[1].c==='ا'&&!units[1].m){
    const u2=units[2];
    if('وف'.includes(units[0].c)&&(u2.m.includes(SU)||u2.m.includes(SH)))drop=1;
    else if('وف'.includes(units[0].c)&&!u2.m&&!'اويىء'.includes(u2.c)&&n>3&&hasVow(units[3]))drop=1;
    else if(u2.c==='ل'&&u2.m.includes(SH))drop=1;
  }
  const seq=[];let i=0;
  while(i<n){
    const u=units[i];const c=u.c;const mk=marksOf(u);
    if(drop!==null&&i===drop){i++;continue;}
    if(art!==null&&i===art){
      if(i===0)seq.push({c:'WASL',v:null});
      i++;
      const lu=units[i];const lm=marksOf(lu);const nxt=i+1<n?units[i+1]:null;
      if(!lm.shd&&nxt&&nxt.m.includes(SH)&&!lu.m){i++;continue;}
      if(!lm.shd&&!lu.m&&nxt===null){i++;continue;}
      continue;
    }
    if(wasl!==null&&i===wasl){
      const third=n>2?units[2]:null;let wv='i';
      if(third&&third.m.includes(DA))wv='u';
      seq.push({c:'WASL',v:wv});i++;continue;
    }
    if(c==='ل'&&!u.m&&i+1<n&&units[i+1].m.includes(SH)&&i>0){i++;continue;}
    if(c==='ا'&&!u.m&&i===n-1&&i>0&&units[i-1].c==='و'&&(units[i-1].m.includes(SU)||!/[َُِ]/.test(units[i-1].m))){i++;continue;}
    if('اى'.includes(c)&&!u.m&&i>0&&units[i-1].m.includes('ً')){i++;continue;}
    if(c==='آ'){seq.push({c:'ا',v:'a'});seq.push({c:'ا',v:'0'});i++;continue;}
    if(c==='ا'&&mk.dag&&mk.v===null&&!mk.tw&&i===0){seq.push({c:'ا',v:'a'});seq.push({c:'ا',v:'0'});i++;continue;}
    if('ىي'.includes(c)&&!u.m&&i===n-1&&i>0&&units[i-1].m.includes(DAG)){i++;continue;}
    if('ىي'.includes(c)&&mk.dag&&i===n-1&&!mk.tw){seq.push({c:'ا',v:'M'});i++;continue;}
    if(c==='ى'&&!u.m&&i===n-1&&i>0&&units[i-1].m.includes(FA)&&!units[i-1].m.includes(SU)){seq.push({c:'ا',v:'M'});i++;continue;}
    let ch=c,tm=false;
    if(ch==='ة'){ch='ت';tm=true;}
    if('ىي'.includes(c)&&u.m.includes(HZB))ch='ئ';
    if(ch==='ى')ch='ي';
    let vv=mk.tw?mk.tw:mk.v;
    if(mk.dag&&vv===null&&!mk.suk&&!mk.tw)vv='a';
    if(mk.shd){
      seq.push({c:ch,v:'0'});seq.push({c:ch,v:vv?vv:'?'});
      if(mk.tw)seq.push({c:'ن',v:'0'});
    }else if(mk.tw){seq.push({c:ch,v:mk.tw,tm});seq.push({c:'ن',v:'0',tw:true});}
    else{
      if(vv)seq.push({c:ch,v:vv,tm});
      else if(mk.suk)seq.push({c:ch,v:'0'});
      else seq.push({c:ch,v:'M'});
    }
    if(mk.dag)seq.push({c:'ا',v:'M'});
    i++;
  }
  const seq2=[];
  for(let k=0;k<seq.length;k++){
    seq2.push(seq[k]);
    if(seq[k].c==='ل'&&seq[k].v==='a'&&k>=1&&seq[k-1].c==='ل'&&seq[k-1].v==='0'&&k+1<seq.length&&seq[k+1].c==='ه'&&sk.replace(/ا/g,'').slice(-3)==='لله')seq2.push({c:'ا',v:'M'});
  }
  return seq2;
}
function genRaw(text,sepStart){
  const words=normalizeInput(text).split(/\s+/).filter(Boolean);
  const seqs=[];
  for(const w of words){
    let units=parseWord(w);if(!units.length)continue;
    units=applySpecials(units);
    seqs.push(convWord(units));
  }
  const final=[];
  seqs.forEach((s0,wi)=>{
    let s=s0.slice();
    if(s.length&&s[0].c==='WASL'){
      if(wi===0||(sepStart&&sepStart.includes(wi)))s[0]={c:'ا',v:s[0].v||'a'};
      else{
        s=s.slice(1);
        const pw=final[final.length-1];
        if(pw&&pw.length>=2){const L=pw[pw.length-1];
          if(L.c==='ن'&&L.v==='0'&&s.length&&s[0].v==='0'&&'aui'.includes(pw[pw.length-2].v))L.v='i';}
      }
    }
    if(final.length&&s.length&&s[0].v==='0'&&s[0].c!=='ا'){
      const pw=final[final.length-1];
      if(pw.length){
        const L=pw[pw.length-1];
        if(L.v==='M')pw.pop();
        else if(pw.length>=2&&L.v==='0'&&'اويى'.includes(L.c)&&'aui'.includes(pw[pw.length-2].v))pw.pop();
      }
    }
    final.push(s);
  });
  return final;
}
/* resolve 'M' (unmarked letter): mad letter (0) or unknown consonant (?) */
function resolveWord(w){
  w.forEach((it,k)=>{
    if(it.v!=='M')return;
    const pv=k>0?w[k-1].v:null;
    const need={'ا':'a','و':'u','ي':'i','ى':'i'}[it.c];
    if(need&&(pv===need||(it.c==='ا'&&pv==='?')))it.v='0';
    else it.v='?';
  });
  return w;
}
function wordsFromText(text,sepStart){
  return genRaw(text,sepStart).map(w=>resolveWord(w.map(x=>Object.assign({},x))));
}
/* kitābah typed by the user (already written ʿarūḍiyyan) */
function wordsFromKitabah(text){
  const toks=normalizeInput(text).split(/\s+/).filter(Boolean);
  return toks.map(t=>{
    const w=parseWord(t).map(u=>{
      const mk=marksOf(u);
      let v='M';
      if(mk.v)v=mk.v;else if(mk.suk)v='0';
      return {c:u.c,v};
    });
    return resolveWord(w);
  }).filter(w=>w.length);
}
const VMARK={a:FA,u:DA,i:KA,'0':SU,'?':'',M:SU,O:SU};
function itemStr(it){return it.c+(VMARK[it.v]||'');}
function wordsStr(words){return words.map(w=>w.map(itemStr).join('')).join(' ');}
const symOf=v=>(v==='a'||v==='u'||v==='i')?'1':(v==='0'?'0':(v==='?'?'?':'O'));
