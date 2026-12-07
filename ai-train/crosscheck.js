const fs=require('fs');const S='/tmp/claude-0/-home-claude/f4a143b1-c05e-5e9f-8a14-b8b7f56afe77/scratchpad/';
const TK=new Function(fs.readFileSync(S+'app2/tashkeel.js','utf8')+';return TK;')();
const buf=fs.readFileSync(S+'ai/model.bin');TK.load(buf.buffer.slice(buf.byteOffset,buf.byteOffset+buf.byteLength));
const ref=JSON.parse(fs.readFileSync(S+'ai/crosscheck.json','utf8'));let diff=0,n=0;
for(const r of ref){const c=TK.predict(Array.from(r.text));r.cls.forEach((x,i)=>{n++;if(x!==c[i])diff++;});}
console.log('posisi',n,'berbeda',diff);
