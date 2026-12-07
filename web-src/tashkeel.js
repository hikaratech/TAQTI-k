/* ===== Tashkeel offline: model BiGRU kecil, jalan di perangkat (tanpa API, tanpa internet) ===== */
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
  /* prediksi kelas (0..15) untuk deretan karakter dasar */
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
    const ow=T['out_w'].a,ob=T['out_b'].a,C=16,res=new Array(n);
    for(let i=0;i<n;i++){
      let best=-1,bv=-1e30;
      for(let c=0;c<C;c++){let v=ob[c];for(let d=0;d<D;d++)v+=x[i*D+d]*ow[d*C+c];if(v>bv){bv=v;best=c;}}
      res[i]=best;
    }
    return res;
  }
  const isMark=c=>(c>='ً'&&c<='ْ')||c==='ٰ'||c==='ٓ'||c==='ٔ'||c==='ٕ';
  /* teks -> teks berharakat. Harakat yang sudah ada dipertahankan; huruf tanpa tanda diisi model. */
  function run(text){
    const src=Array.from(text.normalize('NFC'));
    const units=[];let i=0;
    while(i<src.length){
      const ch=src[i];
      const lt=ch==='ٱ'?'ا':ch;
      if(LET.has(lt)||ch==='ٱ'){
        let j=i+1,marks='';while(j<src.length&&isMark(src[j])){marks+=src[j];j++;}
        units.push({ch,base:lt,marks,letter:true});i=j;
      }else{units.push({ch,base:PUN.has(ch)?ch:(ch==='\n'?' ':' '),marks:'',letter:false});i++;}
    }
    // deret karakter untuk model: spasi beruntun dilipat (sama seperti saat latihan), Tatweel dilewati
    const chars=[];
    units.forEach(u=>{
      if(u.ch==='\u0640'){u.mi=-1;return;}
      if(!u.letter&&u.base===' '&&(chars.length===0||chars[chars.length-1]===' ')){u.mi=-1;return;}
      u.mi=chars.length;chars.push(u.base);
    });
    const cls=chars.length?predict(chars):[];
    let out='';
    units.forEach(u=>{
      if(!u.letter||u.mi<0){out+=u.ch;return;}
      if(/[\u064b-\u0652]/.test(u.marks)){out+=u.ch+u.marks;return;}
      const c=cls[u.mi],h=c%8,sh=c>=8;
      out+=u.ch+u.marks+(sh?SHD:'')+HAR[h];
    });
    return out;
  }
  return {parse,load:buf=>parse(buf),run,predict,get ready(){return !!M;}};
})();
