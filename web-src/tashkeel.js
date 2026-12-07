/* ===== Tashkeel offline: model BiGRU kecil, jalan di perangkat (tanpa API, tanpa internet) =====
   run(teks)            harakat dari model apa adanya
   guided(bagian,uji)   untuk bait: model + pencarian kecil agar hasilnya cocok dengan sebuah wazan */
const TK=(function(){
  const LET=new Set('ءآأؤإئابةتثجحخدذرزسشصضطظعغفقكلمنهوىي');
  const PUN=new Set(' ،.؟!:؛()«»"-');
  const HAR=['','َ','ُ','ِ','ْ','ً','ٌ','ٍ'];
  const SHD='ّ';
  let M=null;
  function f16(h){const s=(h&0x8000)?-1:1,e=(h>>10)&31,m=h&1023;if(e===0)return s*Math.pow(2,-14)*(m/1024);if(e===31)return m?NaN:s*Infinity;return s*Math.pow(2,e-15)*(1+m/1024);}
  function parse(buf){
    const dv=new DataView(buf);const hl=dv.getUint32(0,true);
    const hdr=JSON.parse(new TextDecoder('utf-8').decode(new Uint8Array(buf,4,hl)));
    const base=4+hl;const T={};
    for(const k in hdr.t){const [shape,off,n]=hdr.t[k];const a=new Float32Array(n);for(let i=0;i<n;i++)a[i]=f16(dv.getUint16(base+off+i*2,true));T[k]={shape,a};}
    const idx={};hdr.vocab.forEach((c,i)=>{idx[c]=i;});
    M={T,idx,H:hdr.H,E:hdr.E,V:hdr.vocab.length};
    return M;
  }
  const sig=x=>1/(1+Math.exp(-x));
  function gru(x,Tn,D,w,rev,H){
    const wx=w.wx.a,wh=w.wh.a,b=w.b.a,G=3*H;
    const out=new Float32Array(Tn*H),h=new Float32Array(H),xt=new Float32Array(G),hh=new Float32Array(G);
    for(let s=0;s<Tn;s++){
      const t=rev?Tn-1-s:s;
      for(let j=0;j<G;j++)xt[j]=b[j];
      for(let d=0;d<D;d++){const v=x[t*D+d];if(v===0)continue;const o=d*G;for(let j=0;j<G;j++)xt[j]+=v*wx[o+j];}
      hh.fill(0);
      for(let d=0;d<H;d++){const v=h[d];if(v===0)continue;const o=d*G;for(let j=0;j<G;j++)hh[j]+=v*wh[o+j];}
      for(let j=0;j<H;j++){
        const r=sig(xt[j]+hh[j]),z=sig(xt[H+j]+hh[H+j]),n=Math.tanh(xt[2*H+j]+r*hh[2*H+j]);
        h[j]=(1-z)*n+z*h[j];
      }
      out.set(h,t*H);
    }
    return out;
  }
  /* prediksi kelas (0..15) per karakter dasar, plus keyakinan dan alternatif terbaik */
  function predict(chars){
    const {T,idx,H,E}=M;const n=chars.length;
    let x=new Float32Array(n*E);const emb=T.emb.a;
    for(let i=0;i<n;i++){const id=idx[chars[i]]!==undefined?idx[chars[i]]:1;for(let e=0;e<E;e++)x[i*E+e]=emb[id*E+e];}
    let D=E;
    for(let l=0;l<2;l++){
      const f=gru(x,n,D,{wx:T[`l${l}f/wx`],wh:T[`l${l}f/wh`],b:T[`l${l}f/b`]},false,H);
      const b=gru(x,n,D,{wx:T[`l${l}b/wx`],wh:T[`l${l}b/wh`],b:T[`l${l}b/b`]},true,H);
      const y=new Float32Array(n*2*H);
      for(let i=0;i<n;i++){y.set(f.subarray(i*H,(i+1)*H),i*2*H);y.set(b.subarray(i*H,(i+1)*H),i*2*H+H);}
      x=y;D=2*H;
    }
    const ow=T['out_w'].a,ob=T['out_b'].a,C=16,res=new Array(n),conf=new Array(n),alts=new Array(n),lg=new Float32Array(C);
    for(let i=0;i<n;i++){
      let best=-1,bv=-1e30;
      for(let c=0;c<C;c++){let v=ob[c];for(let d=0;d<D;d++)v+=x[i*D+d]*ow[d*C+c];lg[c]=v;if(v>bv){bv=v;best=c;}}
      let z=0;for(let c=0;c<C;c++)z+=Math.exp(lg[c]-bv);
      res[i]=best;conf[i]=1/z;
      const al=[];for(let c=0;c<C;c++){if(c!==best){const p=Math.exp(lg[c]-bv)/z;if(p>0.03)al.push([c,p]);}}
      al.sort((a,b)=>b[1]-a[1]);alts[i]=al.slice(0,3);
    }
    res.conf=conf;res.alts=alts;
    return res;
  }
  const isMark=c=>(c>='ً'&&c<='ْ')||c==='ٰ'||c==='ٓ'||c==='ٔ'||c==='ٕ';
  /* uraikan teks menjadi satuan huruf dan jalankan model. Harakat yang sudah ada dipertahankan. */
  function prep(text){
    const src=Array.from(String(text).normalize('NFC'));
    const units=[];let i=0;
    while(i<src.length){
      const ch=src[i];
      const lt=ch==='ٱ'?'ا':ch;
      if(LET.has(lt)||ch==='ٱ'){
        let j=i+1,marks='';while(j<src.length&&isMark(src[j])){marks+=src[j];j++;}
        units.push({ch,base:lt,marks,letter:true,fixed:/[ً-ْ]/.test(marks)});i=j;
      }else{units.push({ch,base:PUN.has(ch)?ch:' ',marks:'',letter:false});i++;}
    }
    // spasi beruntun dilipat dan Tatweel dilewati, sama seperti saat latihan
    const chars=[];
    units.forEach(u=>{
      if(u.ch==='ـ'){u.mi=-1;return;}
      if(!u.letter&&u.base===' '&&(chars.length===0||chars[chars.length-1]===' ')){u.mi=-1;return;}
      u.mi=chars.length;chars.push(u.base);
    });
    const cls=chars.length?predict(chars):[];if(!cls.conf){cls.conf=[];cls.alts=[];}
    return {units,chars,cls};
  }
  function render(P,sel){
    let out='';
    P.units.forEach(u=>{
      if(!u.letter||u.mi<0||u.fixed){out+=u.ch+u.marks;return;}
      const c=sel[u.mi],h=c%8,sh=c>=8;
      out+=u.ch+u.marks+(sh?SHD:'')+HAR[h];
    });
    return out;
  }
  const run=text=>{const P=prep(text);return render(P,P.cls);};
  const tick=()=>new Promise(r=>setTimeout(r,0));
  /* parts: [syatar1, syatar2]; test(lines) mengembalikan kandidat wazan atau null.
     Mulai dari tebakan model, lalu coba menukar huruf yang paling diragukan ke alternatifnya
     (1, 2, lalu 3 huruf) sampai ada wazan yang cocok. */
  async function guided(parts,test,o){
    o=Object.assign({M:16,K:3,budget:6000,signal:null},o||{});
    const Ps=parts.map(prep);const sel=Ps.map(P=>P.cls.slice());
    const lines=()=>Ps.map((P,i)=>render(P,sel[i]));
    const t0=Date.now();let last=t0,calls=0,stop=false;
    const probe=async()=>{
      calls++;const r=test(lines());
      const now=Date.now();
      if(now-last>60){last=now;await tick();}
      if(now-t0>o.budget||(o.signal&&o.signal.aborted))stop=true;
      return r;
    };
    const base0=lines();
    let r=await probe();
    if(r)return {lines:base0,r,k:0,calls,timedOut:false};
    const cand=[];
    Ps.forEach((P,li)=>P.units.forEach(u=>{if(u.letter&&u.mi>=0&&!u.fixed&&P.cls.alts[u.mi]&&P.cls.alts[u.mi].length)cand.push({li,mi:u.mi,conf:P.cls.conf[u.mi],alts:P.cls.alts[u.mi]});}));
    cand.sort((a,b)=>a.conf-b.conf);
    const C=cand.slice(0,o.M);
    for(let k=1;k<=o.K&&!stop;k++){
      let best=null;
      const chosen=[],idx=[];
      const tryAlts=async(d)=>{
        if(stop)return;
        if(d===k){
          chosen.forEach((c,q)=>{sel[c.li][c.mi]=c.alts[idx[q]][0];});
          const res=await probe();
          if(res){const pen=chosen.reduce((s,c,q)=>s+Math.log(c.conf/c.alts[idx[q]][1]),0);if(!best||pen<best.pen)best={pen,r:res,lines:lines()};}
          chosen.forEach(c=>{sel[c.li][c.mi]=Ps[c.li].cls[c.mi];});
          return;
        }
        for(let a=0;a<chosen[d].alts.length&&!stop;a++){idx[d]=a;await tryAlts(d+1);}
      };
      const pick=async(start)=>{
        if(stop)return;
        if(chosen.length===k){await tryAlts(0);return;}
        for(let j=start;j<C.length&&!stop;j++){chosen.push(C[j]);await pick(j+1);chosen.pop();}
      };
      await pick(0);
      if(best)return {lines:best.lines,r:best.r,k,calls,timedOut:false};
    }
    return {lines:base0,r:null,k:-1,calls,timedOut:stop};
  }
  return {parse,load:buf=>parse(buf),run,guided,predict,get ready(){return !!M;}};
})();
