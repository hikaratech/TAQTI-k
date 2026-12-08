const fs=require('fs');const d=__dirname+'/../';
const code=['app/engine_a.js','app/engine_b.js','app/engine_c.js','app2/gen.js','app2/presets_only.js'].map(f=>fs.readFileSync(d+f,'utf8')).join('\n');
const run=new Function(code+`
return (async()=>{
 const out=[];
 // 1. every preset passes with itself
 for(const p of PRESETS){
   const B=BAHRS.find(b=>b.ar===p[0]);
   const llm=async()=>[p[1]+' * '+p[2],p[1]+' * '+p[2]].join('\\n');
   const r=await GEN.run({llm,text:'x',n:2,B,V:null,relaxed:true,silah:true,example:[p[1],p[2]]});
   out.push(p[0]+': done='+r.done+' calls='+r.calls+' rawi='+r.target.rawi+(r.done?'':' '+r.slots.map(s=>s.res.notes.join('/')).join(' || ').slice(0,200)));
 }
 // 2. repair loop
 const p=PRESETS[0];const B=BAHRS[0];let k=0;
 const llm2=async(prompt)=>{k++;if(k===1)return 'قِفَا نَبْكِ مِنْ حَبِيبٍ * بِسِقْطِ اللِّوَى بَيْنَ الدَّخُولِ فَحَوْمَلِ\\n'+p[1]+' * '+p[2];
   return p[1]+' * '+p[2];};
 const r2=await GEN.run({llm:llm2,text:'x',n:2,B,V:null,relaxed:true,silah:true});
 out.push('repair: done='+r2.done+' calls='+r2.calls+' prompt2 has issue='+/Masalah/.test(GEN.repairPrompt({B,V:B.variants[0],text:'x',target:{rawi:'ل',har:null}},r2.slots,[0])));
 // 3. wrong bahr
 const K=BAHRS.find(b=>b.id==='kamil');
 const r3=await GEN.run({llm:async()=>p[1]+' * '+p[2],text:'x',n:1,B:K,V:null,relaxed:true,silah:true,rounds:1});
 out.push('wrong bahr: done='+r3.done+' calls='+r3.calls+' note='+r3.slots[0].res.notes[0]);
 // 4. qafiyah
 const c1=GEN.check(p[1],p[2],{B,V:null,relaxed:true,silah:true,rawi:'ل',har:'i'});
 const c2=GEN.check(p[1],p[2],{B,V:null,relaxed:true,silah:true,rawi:'م',har:null});
 const c3=GEN.check(p[1],p[2],{B,V:null,relaxed:true,silah:true,rawi:'ل',har:'u'});
 out.push('qaf ل/i='+c1.ok+' م='+c2.ok+' ل/u='+c3.ok+' | '+c2.notes.join(' '));
 out.push(JSON.stringify(GEN.parse('1. قِفَا نَبْكِ * بِسِقْطِ\\n**x**\\nbad line\\n- جَاءَ الرَّبِيعُ * وَالْوَرْدُ أَشْرَقَا')));
 out.push(GEN.firstPrompt({B,V:B.variants[0],text:'نص',target:{rawi:'ل',har:'i'},example:[p[1],p[2]]},3).slice(0,900));
 return out.join('\\n');
})();`);
run().then(console.log,e=>console.log('ERR',e.stack));
