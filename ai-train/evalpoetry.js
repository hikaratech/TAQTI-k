// uji model JS pada syair buatan pengguna (PRESETS di ui.js): tidak ikut dilatih
const fs=require('fs');
const S='/tmp/claude-0/-home-claude/f4a143b1-c05e-5e9f-8a14-b8b7f56afe77/scratchpad/';
const tkSrc=fs.readFileSync(S+'app2/tashkeel.js','utf8');
const TK=new Function(tkSrc+';return TK;')();
const buf=fs.readFileSync(process.argv[2]||S+'ai/model.bin');
TK.load(buf.buffer.slice(buf.byteOffset,buf.byteOffset+buf.byteLength));
const ui=fs.readFileSync(S+'app2/ui.js','utf8');
const m=ui.match(/const PRESETS=\[([\s\S]*?)\n\];/);
const PRESETS=new Function('return ['+m[1]+']')();
const strip=s=>s.replace(/[ً-ْٰ]/g,'');
const norm=s=>s.normalize('NFC').replace(/ّ([ً-ِْ])/g,'$1ّ').replace(/[ٰ]/g,'');
// pecah ke satuan huruf: [huruf, harakat, syaddah]
function units(s){const out=[];const a=Array.from(norm(s));let i=0;while(i<a.length){const c=a[i];if(/[ء-ي]/.test(c)){let h='',sh=0,j=i+1;while(j<a.length&&/[ً-ْ]/.test(a[j])){if(a[j]==='ّ')sh=1;else h=a[j];j++;}out.push([c,h,sh,a[j]===undefined||/[\s*]/.test(a[j])]);i=j;}else i++;}return out;}
let tot=0,ok=0,mid=0,midok=0,wordsAll=0,wordsOk=0;let shown=0;
for(const p of PRESETS){
  for(const line of [p[1],p[2]]){
    const gold=units(line);const pred=units(TK.run(strip(line).replace(/ٱ/g,'ا')));
    if(gold.length!==pred.length){console.log('panjang beda',line);continue;}
    let wOk=true;
    gold.forEach((g,k)=>{const q=pred[k];
      // mad: huruf alif/waw/ya sukun tanpa tanda pada gold dianggap sama dengan tanpa tanda
      const same=(g[1]===q[1]&&g[2]===q[2]);
      tot++;if(same)ok++;if(!g[3]){mid++;if(same)midok++;}
      if(!same)wOk=false;
      if(g[3]){wordsAll++;if(wOk)wordsOk++;wOk=true;}
    });
    if(shown<4){console.log('gold',line);console.log('pred',TK.run(strip(line).replace(/ٱ/g,'ا')));shown++;}
  }
}
console.log('huruf',tot,'akurasi',(ok/tot).toFixed(4),'| tanpa huruf akhir kata',(midok/mid).toFixed(4),'| kata utuh benar',(wordsOk/wordsAll).toFixed(3));
