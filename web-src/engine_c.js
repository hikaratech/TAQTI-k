/* ===== engine part C: matching, candidates, views ===== */
function* walk(sym,p,pat,k,used){
  if(k===pat.length){yield {p,used};return;}
  const s=sym[p];if(s===undefined)return;
  if(s==='O'){yield* walk(sym,p+1,pat,k,used);if(pat[k]==='0')yield* walk(sym,p+1,pat,k+1,used.concat(p));return;}
  if(s==='?'||s===pat[k])yield* walk(sym,p+1,pat,k+1,used);
}
function matchHemi(sym,feetOpts,cap){
  const out=[];cap=cap||300;
  (function rec(i,p,path,cost){
    if(out.length>=cap)return;
    if(i===feetOpts.length){let q=p;while(q<sym.length&&sym[q]==='O')q++;if(q===sym.length)out.push({path,cost});return;}
    for(const f of feetOpts[i]){
      for(const r of walk(sym,p,f.bits,0,[]))rec(i+1,r.p,path.concat([{f,start:p,end:r.p,used:r.used}]),cost+f.cost);
    }
  })(0,0,[],0);
  if(!out.length)return null;
  out.sort((a,b)=>a.cost-b.cost);return out[0];
}
const cl=o=>JSON.parse(JSON.stringify(o));
function endVariants(words,role){
  const out=[{w:words,lab:'asis',cost:0}];
  const last=words[words.length-1];const L=last[last.length-1];
  const madOf={a:'ا',u:'و',i:'ي'};
  if(L.tw){
    const w2=cl(words);const lw=w2[w2.length-1];lw.pop();const P=lw[lw.length-1];P.v='0';
    out.push({w:w2,lab:'waqf',cost:role==='a'?0.4:0.6});
    if(words[words.length-1].length>=2&&last[last.length-2].v==='a'){
      const w3=cl(words);const l3=w3[w3.length-1];l3[l3.length-1]={c:'ا',v:'0'};out.push({w:w3,lab:'alif',cost:role==='a'?0.3:0.7});
    }
  }else if('aui'.includes(L.v)){
    const w2=cl(words);const l2=w2[w2.length-1];l2.push({c:madOf[L.v],v:'0',ith:true});
    out.push({w:w2,lab:'itlaq',cost:role==='a'?-0.0001:0.8});
    const w3=cl(words);const l3=w3[w3.length-1];const X=l3[l3.length-1];X.v='0';if(X.tm)X.c='ه';
    out.push({w:w3,lab:'waqf',cost:role==='a'?0.4:0.6});
  }
  if(role==='a'){out.sort((x,y)=>x.cost-y.cost);}
  return out;
}
function addSilah(wordsAll,nS,total){
  /* optional mad (O) after pronoun hā' (هُ/هِ) when preceded and followed by a vowelled letter */
  wordsAll.forEach((w,wi)=>{
    if(wi===wordsAll.length-1||wi===nS-1)return;
    const L=w[w.length-1],P=w[w.length-2];const nx=wordsAll[wi+1][0];
    if(w.length>=2&&L.c==='ه'&&(L.v==='u'||L.v==='i')&&!L.tm&&P&&'aui'.includes(P.v)&&nx&&('aui?'.includes(nx.v)))
      w.push({c:L.v==='u'?'و':'ي',v:'O',silah:true});
  });
}
function flatItems(words){const it=[];words.forEach((w,wi)=>w.forEach(x=>it.push(Object.assign({wi},x))));return it;}
const symsOfItems=items=>items.map(i=>symOf(i.v)).join('');
const cacheH={};
function getHashw(B,V,relaxed){const k=B.id+V.key+relaxed;return cacheH[k]||(cacheH[k]=hashwOpts(V,relaxed));}
const cacheE={};
function getEnd(B,V,relaxed){const k=B.id+V.key+relaxed;return cacheE[k]||(cacheE[k]=endForms(V,relaxed));}
function fitBest(sym,B,V,relaxed,form){
  const h=getHashw(B,V,relaxed);
  return matchHemi(sym,h.concat([[form]]));
}
/* analyse one hemistich pair (bayt) or a single hemistich */
function analyze(lines,opts){
  opts=Object.assign({relaxed:true,silah:true,mode:'bayt'},opts);
  const bayt=opts.mode==='bayt'&&lines.length===2;
  const textAll=lines.join(' ');
  const counts=lines.map(l=>normalizeInput(l).split(/\s+/).filter(Boolean).length);
  const nS=counts[0];
  const phrases=[{lab:'joined',cost:0,w:wordsFromText(textAll)}];
  if(bayt){const sep=wordsFromText(textAll,[nS]);if(wordsStr(sep)!==wordsStr(phrases[0].w))phrases.push({lab:'sep',cost:0.3,w:sep});}
  const cands=[];
  for(const ph of phrases){
    const W=cl(ph.w);if(opts.silah)addSilah(W,bayt?nS:0);
    let parts;
    if(bayt)parts=[W.slice(0,nS),W.slice(nS)];else parts=lines.length===1?[W]:[W];
    if(!parts.every(p=>p.length))continue;
    const roles=bayt?['s','a']:['a'];
    const evs=parts.map((p,i)=>{
      let v=endVariants(p,roles[i]);
      if(!bayt){const v2=endVariants(p,'s').filter(x=>x.lab==='itlaq'||x.lab==='waqf');v2.forEach(x=>{if(!v.some(y=>y.lab===x.lab&&wordsStr(y.w)===wordsStr(x.w)))v.push(Object.assign(x,{cost:x.cost+0.3,asS:true}));});}
      return v;
    });
    const combos=bayt?evs[0].flatMap(a=>evs[1].map(b=>[a,b])):evs[0].map(a=>[a]);
    for(const cb of combos){
      const items=cb.map(x=>flatItems(x.w));
      const syms=items.map(symsOfItems);
      const vcost=cb.reduce((s,x)=>s+x.cost,0)+ph.cost;
      for(const B of BAHRS)for(const V of B.variants){
        if(bayt&&V.shatr)continue;
        const forms=getEnd(B,V,opts.relaxed);
        if(bayt){
          for(const A of forms){
            const ms=fitBest(syms[0],B,V,opts.relaxed,A.form);if(!ms)continue;
            for(const D of A.darb){
              const ma=fitBest(syms[1],B,V,opts.relaxed,D.form);if(!ma)continue;
              const cost=ms.cost+ma.cost+(A.rel?0.8:0)+(D.rel?0.8:0)+vcost;
              cands.push({B,V,A,D,paths:[ms,ma],cost,ev:cb.map(x=>x.lab),ph:ph.lab,items,syms,shatr:false});
            }
          }
        }else{
          const seen=new Set();
          const pool=[];forms.forEach(A=>{pool.push({n:A.n,form:A.form,rel:A.rel,kind:'arud'});A.darb.forEach(D=>pool.push({n:D.n,form:D.form,rel:D.rel,kind:'darb'}));});
          for(const F of pool){
            const k=F.kind+F.form.bits+F.form.name+F.n;if(seen.has(k))continue;seen.add(k);
            const ms=fitBest(syms[0],B,V,opts.relaxed,F.form);if(!ms)continue;
            cands.push({B,V,A:F.kind==='arud'?F:null,D:F.kind==='darb'?F:null,paths:[ms],cost:ms.cost+(F.rel?0.8:0)+vcost+(V.shatr?0:0.2),ev:cb.map(x=>x.lab),ph:ph.lab,items,syms,shatr:true});
          }
        }
      }
    }
  }
  cands.sort((a,b)=>a.cost-b.cost);
  /* unique per bahr+variant */
  const seenBV=new Set();const top=[];
  for(const c of cands){const k=c.B.id+c.V.key;if(seenBV.has(k))continue;seenBV.add(k);top.push(c);if(top.length>=6)break;}
  const base=phrases[0].w;
  let itemsDefault=null;
  if(!top.length){
    const W=cl(phrases[0].w);if(opts.silah)addSilah(W,bayt?nS:0);
    const parts=bayt?[W.slice(0,nS),W.slice(nS)]:[W];
    const roles=bayt?['s','a']:['a'];
    itemsDefault=parts.map((p,i)=>flatItems(endVariants(p,roles[i]).sort((x,y)=>x.cost-y.cost)[0].w));
  }
  return {bayt,top,itemsDefault,opts};
}
/* analyse text typed as kitābah (no conversion, no variants) */
function analyzeKit(lines,opts){
  opts=Object.assign({relaxed:true,mode:'bayt'},opts);
  const bayt=lines.length===2&&opts.mode==='bayt';
  const items=lines.map(l=>flatItems(wordsFromKitabah(l)));
  const syms=items.map(symsOfItems);
  const cands=[];
  for(const B of BAHRS)for(const V of B.variants){
    if(bayt&&V.shatr)continue;
    const forms=getEnd(B,V,opts.relaxed);
    if(bayt){
      for(const A of forms){
        const ms=fitBest(syms[0],B,V,opts.relaxed,A.form);if(!ms)continue;
        for(const D of A.darb){const ma=fitBest(syms[1],B,V,opts.relaxed,D.form);if(!ma)continue;
          cands.push({B,V,A,D,paths:[ms,ma],cost:ms.cost+ma.cost+(A.rel?0.8:0)+(D.rel?0.8:0),ev:['asis','asis'],ph:'joined',items,syms,shatr:false});}
      }
    }else{
      const pool=[];forms.forEach(A=>{pool.push({n:A.n,form:A.form,rel:A.rel,kind:'arud'});A.darb.forEach(D=>pool.push({n:D.n,form:D.form,rel:D.rel,kind:'darb'}));});
      for(const F of pool){const ms=fitBest(syms[0],B,V,opts.relaxed,F.form);if(!ms)continue;
        cands.push({B,V,A:F.kind==='arud'?F:null,D:F.kind==='darb'?F:null,paths:[ms],cost:ms.cost+(F.rel?0.8:0),ev:['asis'],ph:'joined',items,syms,shatr:true});}
    }
  }
  cands.sort((a,b)=>a.cost-b.cost);
  const seen=new Set();const top=[];
  for(const c of cands){const k=c.B.id+c.V.key;if(seen.has(k))continue;seen.add(k);top.push(c);if(top.length>=6)break;}
  return {bayt,top,itemsDefault:top.length?null:items,opts};
}
/* nearest bahr by edit distance when nothing fits */
function nearest(itemsList,bayt,relaxed){
  const lev=(a,b)=>{const m=a.length,n=b.length;const d=Array.from({length:m+1},(_,i)=>[i]);for(let j=1;j<=n;j++)d[0][j]=j;
    for(let i=1;i<=m;i++)for(let j=1;j<=n;j++){const c=(a[i-1]==='?'||a[i-1]===b[j-1])?0:1;d[i][j]=Math.min(d[i-1][j]+1,d[i][j-1]+1,d[i-1][j-1]+c);}return d[m][n];};
  const res=[];
  for(const B of BAHRS)for(const V of B.variants){
    if(bayt&&V.shatr)continue;
    const h=hashwOpts(V,false).map(o=>o[0].bits).join('');
    const E=endForms(V,false);const A=E[0];if(!A)continue;
    const tS=h+A.form.bits;const tA=h+A.darb[0].form.bits;
    const strip=it=>symsOfItems(it).replace(/O/g,'');
    let d;
    if(bayt)d=lev(strip(itemsList[0]),tS)+lev(strip(itemsList[1]),tA);else d=lev(strip(itemsList[0]),tS);
    res.push({B,V,d,len:bayt?tS.length+tA.length:tS.length});
  }
  res.sort((a,b)=>a.d-b.d);return res.slice(0,3);
}
/* ---------- views ---------- */
const MADL='اويى';
function qafiya(items,ev){
  const L=items.filter(i=>!(i.v==='O'));
  if(!L.length)return null;
  const last=L[L.length-1];
  let rawi,type,wasl=null;
  if(ev==='itlaq'&&last.ith){rawi=L[L.length-2];type='مطلقة';wasl=last;}
  else if(last.tw){rawi=L[L.length-2];type='مقيدة (تنوين)';}
  else if(last.v==='0'&&MADL.includes(last.c)&&L.length>=2&&'aui'.includes(L[L.length-2].v)){rawi=last;type='مقيدة (حرف مد)';}
  else{rawi=last;type='مقيدة';}
  if(!rawi)return null;
  const idx=L.indexOf(rawi);
  let rdf=null,tas=null;
  const p1=L[idx-1];
  if(p1&&p1.v==='0'&&MADL.includes(p1.c))rdf=p1;
  const p2=L[idx-2];
  if(p2&&p2.v==='0'&&p2.c==='ا'&&p1&&'aui'.includes(p1.v))tas=p1;
  return {rawi:rawi.c,type,wasl:wasl?wasl.c:null,rdf:rdf?rdf.c:null,tas:tas?'تأسيس (ألف)':null};
}
function compsOf(f){
  const out=[];
  f.units.forEach(u=>{let c=out[out.length-1];if(!c||c.ci!==u.comp){c={ci:u.comp,units:[]};out.push(c);}c.units.push(u);});
  return out.map(c=>({ci:c.ci,type:f.comps[c.ci].type,n:c.units.length,added:!!f.comps[c.ci].added,changed:f.ev.filter(e=>e.comp===c.ci).map(e=>e.t),extra:c.units.some(u=>u.add)}));
}
function footView(rec,items,ramzStyle){
  const f=rec.f;
  const letters=[];
  for(let i=rec.start;i<rec.end;i++){const it=items[i];if(it.v==='O'&&!rec.used.includes(i))continue;letters.push(it);}
  const comps=compsOf(f);let pos=0;
  const cv=comps.map(c=>{const ls=letters.slice(pos,pos+c.n);const rz=f.bits.slice(pos,pos+c.n);pos+=c.n;
    return {type:c.type,text:ls.map(itemStr).join(''),ramz:rz,changed:c.changed,added:c.added};});
  const base=FOOT[f.base];
  const aslComps=[];{const g=[];base.f.units.forEach(u=>{let c=g[g.length-1];if(!c||c.ci!==u.comp){c={ci:u.comp,units:[]};g.push(c);}c.units.push(u);});
    g.forEach(c=>aslComps.push({type:base.f.comps[c.ci].type,text:unitsStr(c.units),ramz:bitsOf(c.units)}));}
  const ops=flat(f.ops).length?f.ops.map(o=>Object.assign({op:o},OPMETA[o])):[];
  return {name:f.name,literal:f.literal,asl:base.ar,aslKey:f.base,bits:f.bits,text:letters.map(itemStr).join(''),comps:cv,aslComps,ops,label:f.label,illa:f.illa,cost:f.cost};
}
function fullView(c,ramzStyle){
  const sides=c.paths.map((p,i)=>({feet:p.path.map(r=>footView(r,c.items[i])),text:wordsTextFromItems(c.items[i],p.path)}));
  return sides;
}
function wordsTextFromItems(items,path){
  /* kitābah text with word breaks; skips unconsumed O */
  const used=new Set();path.forEach(r=>r.used.forEach(u=>used.add(u)));
  let out='';let wi=-1;
  items.forEach((it,i)=>{if(it.v==='O'&&!used.has(i))return;if(wi!==-1&&it.wi!==wi)out+=' ';wi=it.wi;out+=itemStr(it);});
  return out;
}
