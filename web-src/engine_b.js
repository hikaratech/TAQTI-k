/* ===== engine part B: feet, zihāf/ʿilal operations, bahr tables ===== */
const T_SK='سبب خفيف',T_ST='سبب ثقيل',T_WM='وتد مجموع',T_WF='وتد مفروق',T_FS='فاصلة صغرى',T_FK='فاصلة كبرى';
function mkFoot(str,comps){
  const units=[];let i=0;
  while(i<str.length){const c=str[i];let m='';let j=i+1;while(j<str.length&&!isL(str[j])){m+=str[j];j++;}units.push({c,m,b:m===SU?0:1});i=j;}
  let o=1,ci=0,left=comps[0][1];
  units.forEach(u=>{u.o=o++;if(left===0){ci++;left=comps[ci][1];}u.comp=ci;left--;});
  return {units,comps:comps.map(c=>({type:c[0]}))};
}
const BASEDEF={
 'فعولن':['فَعُوْلُنْ',[[T_WM,3],[T_SK,2]]],
 'مفاعيلن':['مَفَاْعِيْلُنْ',[[T_WM,3],[T_SK,2],[T_SK,2]]],
 'مفاعلتن':['مُفَاْعَلَتُنْ',[[T_WM,3],[T_FS,4]]],
 'فاعلن':['فَاْعِلُنْ',[[T_SK,2],[T_WM,3]]],
 'مستفعلن':['مُسْتَفْعِلُنْ',[[T_SK,2],[T_SK,2],[T_WM,3]]],
 'فاعلاتن':['فَاْعِلَاْتُنْ',[[T_SK,2],[T_WM,3],[T_SK,2]]],
 'متفاعلن':['مُتَفَاْعِلُنْ',[[T_FS,4],[T_WM,3]]],
 'مفعولات':['مَفْعُوْلَاْتُ',[[T_SK,2],[T_SK,2],[T_WF,3]]],
};
const FOOT={};
for(const k in BASEDEF){FOOT[k]={ar:BASEDEF[k][0],f:mkFoot(BASEDEF[k][0],BASEDEF[k][1])};}
const bitsOf=u=>u.map(x=>x.b?'1':'0').join('');
const unitsStr=u=>u.map(x=>x.c+x.m).join('');
const ALIAS={'11010':'فَعُوْلُنْ','1010':'فَعْلُنْ','1110':'فَعِلُنْ','10110':'فَاْعِلُنْ','111010':'فَعِلَاْتُنْ','101100':'فَاْعِلَاْتْ','101010':'مَفْعُوْلُنْ','110':'فَعَلْ','10':'فَعْ','1100':'فَعُوْلْ','1101':'فَعُوْلُ','1010100':'مَفْعُوْلَاْنْ','101011':'فَاْعِلَاْتُ'};
/* operations. each: fn(foot)->true/false (mutates). */
const clone=f=>({units:f.units.map(u=>Object.assign({},u)),comps:f.comps.map(c=>Object.assign({},c)),ev:(f.ev||[]).slice()});
const findO=(f,o)=>f.units.findIndex(u=>u.o===o);
const lastComp=f=>f.comps.length-1-[...f.comps].reverse().findIndex(c=>!c.gone);
function delSak(f,o,txt){const k=findO(f,o);if(k<0||f.units[k].b)return false;f.ev.push({comp:f.units[k].comp,t:txt});f.units.splice(k,1);return true;}
function silMut(f,o,txt){const k=findO(f,o);if(k<0||!f.units[k].b)return false;f.units[k].m=SU;f.units[k].b=0;f.ev.push({comp:f.units[k].comp,t:txt});return true;}
function delMut(f,o,txt){const k=findO(f,o);if(k<0||!f.units[k].b)return false;f.ev.push({comp:f.units[k].comp,t:txt});f.units.splice(k,1);return true;}
function dropComp(f,type,txt){
  const lc=lastComp(f);if(lc<0||f.comps[lc].type!==type)return false;
  f.ev.push({comp:lc,t:txt});f.units=f.units.filter(u=>u.comp!==lc);f.comps[lc].gone=true;return true;
}
function lastType(f){const lc=lastComp(f);return lc<0?null:f.comps[lc].type;}
function cutLast(f,type,txt){
  const lc=lastComp(f);if(lc<0||f.comps[lc].type!==type)return false;
  const n=f.units.length;if(n<2)return false;
  const L=f.units[n-1],P=f.units[n-2];if(L.b||!P.b)return false;
  f.units.pop();P.m=SU;P.b=0;f.ev.push({comp:lc,t:txt});return true;
}
function addTail(f,type,txt){
  const lc=lastComp(f);if(lc<0||f.comps[lc].type!==type)return false;
  const n=f.units.length,L=f.units[n-1],P=f.units[n-2];if(L.b||!P.b)return false;
  P.m=FA;f.units.splice(n-1,0,{c:'ا',m:SU,b:0,o:0,comp:lc,add:true});f.ev.push({comp:lc,t:txt});return true;
}
const OPS={
 'خبن':f=>delSak(f,2,'حُذف الحرف الثاني الساكن'),
 'طي':f=>delSak(f,4,'حُذف الحرف الرابع الساكن'),
 'قبض':f=>delSak(f,5,'حُذف الحرف الخامس الساكن'),
 'كف':f=>delSak(f,7,'حُذف الحرف السابع الساكن'),
 'عصب':f=>silMut(f,5,'سُكّن الحرف الخامس المتحرك'),
 'عقل':f=>delMut(f,5,'حُذف الحرف الخامس المتحرك'),
 'إضمار':f=>silMut(f,2,'سُكّن الحرف الثاني المتحرك'),
 'وقص':f=>delMut(f,2,'حُذف الحرف الثاني المتحرك'),
 'حذف':f=>{
   const lc=lastComp(f);if(lc>=0&&f.comps[lc].type===T_FS){
     const n=f.units.length;if(n<2)return false;const a=f.units[n-1],b=f.units[n-2];if(a.comp!==lc||b.comp!==lc||a.b)return false;
     f.units.splice(n-2,2);f.ev.push({comp:lc,t:'حُذف السبب الخفيف الأخير'});return true;}
   return dropComp(f,T_SK,'حُذف السبب الخفيف الأخير');},
 'حذذ':f=>dropComp(f,T_WM,'حُذف الوتد المجموع الأخير'),
 'صلم':f=>dropComp(f,T_WF,'حُذف الوتد المفروق الأخير'),
 'قطع':f=>cutLast(f,T_WM,'حُذف ساكن الوتد المجموع الأخير وسُكّن ما قبله'),
 'قصر':f=>cutLast(f,T_SK,'حُذف ساكن السبب الخفيف الأخير وسُكّن ما قبله'),
 'وقف':f=>{if(lastType(f)!==T_WF)return false;const L=f.units[f.units.length-1];if(!L.b)return false;L.m=SU;L.b=0;f.ev.push({comp:L.comp,t:'سُكّن آخر الوتد المفروق'});return true;},
 'كسف':f=>{if(lastType(f)!==T_WF)return false;const L=f.units[f.units.length-1];if(!L.b)return false;f.units.pop();f.ev.push({comp:L.comp,t:'حُذف آخر الوتد المفروق'});return true;},
 'تذييل':f=>addTail(f,T_WM,'زيد حرف ساكن على الوتد المجموع الأخير'),
 'تسبيغ':f=>addTail(f,T_SK,'زيد حرف ساكن على السبب الخفيف الأخير'),
 'ترفيل':f=>{
   const lc=lastComp(f);if(lc<0||f.comps[lc].type!==T_WM)return false;
   const n=f.units.length,L=f.units[n-1],P=f.units[n-2];if(L.b||!P.b)return false;
   P.m=FA;f.units.splice(n-1,0,{c:'ا',m:SU,b:0,o:0,comp:lc,add:true});
   f.comps.push({type:T_SK,added:true});const nc=f.comps.length-1;
   f.units.splice(f.units.length-1,0,{c:'ت',m:DA,b:1,o:0,comp:nc,add:true});
   L.comp=nc;f.ev.push({comp:nc,t:'زيد سبب خفيف على الوتد المجموع الأخير'});return true;},
 'تشعيث':f=>{const k=findO(f,3);if(k<0||!f.units[k].b)return false;f.ev.push({comp:f.units[k].comp,t:'حُذف أول الوتد المجموع (أو ثانيه)'});f.units.splice(k,1);return true;},
};
const COMPOSITE={'شكل':['خبن','كف'],'خبل':['خبن','طي'],'نقص':['عصب','كف'],'خزل':['إضمار','طي'],'بتر':['حذف','قطع'],'قطف':['عصب','حذف']};
const ILLA=new Set(['حذف','حذذ','صلم','قطع','قصر','وقف','كسف','تذييل','تسبيغ','ترفيل','تشعيث','بتر','قطف']);
/* metadata for display: noun, participle, kind, desc, example (computed) */
const OPMETA={
 'خبن':{pt:'مخبون',kind:'زحاف',sub:'مفرد',id:'Menghilangkan huruf ke-2 yang sukun.',base:'مستفعلن'},
 'طي':{pt:'مطوي',kind:'زحاف',sub:'مفرد',id:'Menghilangkan huruf ke-4 yang sukun.',base:'مستفعلن'},
 'قبض':{pt:'مقبوض',kind:'زحاف',sub:'مفرد',id:'Menghilangkan huruf ke-5 yang sukun.',base:'مفاعيلن'},
 'كف':{pt:'مكفوف',kind:'زحاف',sub:'مفرد',id:'Menghilangkan huruf ke-7 yang sukun.',base:'فاعلاتن'},
 'شكل':{pt:'مشكول',kind:'زحاف',sub:'مزدوج',id:'Khabn + kaff.',base:'فاعلاتن'},
 'خبل':{pt:'مخبول',kind:'زحاف',sub:'مزدوج',id:'Khabn + ṭayy.',base:'مستفعلن'},
 'عصب':{pt:'معصوب',kind:'زحاف',sub:'مفرد',id:'Mensukunkan huruf ke-5 yang berharakat.',base:'مفاعلتن'},
 'عقل':{pt:'معقول',kind:'زحاف',sub:'مفرد',id:'Menghilangkan huruf ke-5 yang berharakat.',base:'مفاعلتن'},
 'نقص':{pt:'منقوص',kind:'زحاف',sub:'مزدوج',id:'ʿAṣb + kaff.',base:'مفاعلتن'},
 'إضمار':{pt:'مضمر',kind:'زحاف',sub:'مفرد',id:'Mensukunkan huruf ke-2 yang berharakat.',base:'متفاعلن'},
 'وقص':{pt:'موقوص',kind:'زحاف',sub:'مفرد',id:'Menghilangkan huruf ke-2 yang berharakat.',base:'متفاعلن'},
 'خزل':{pt:'مخزول',kind:'زحاف',sub:'مزدوج',id:'Iḍmār + ṭayy.',base:'متفاعلن'},
 'حذف':{pt:'محذوف',kind:'علة',sub:'نقص',id:'Menghilangkan sabab khafīf di akhir tafʿīlah.',base:'فاعلاتن'},
 'قطع':{pt:'مقطوع',kind:'علة',sub:'نقص',id:'Menghilangkan sukun akhir watad majmūʿ dan mensukunkan huruf sebelumnya.',base:'مستفعلن'},
 'قصر':{pt:'مقصور',kind:'علة',sub:'نقص',id:'Menghilangkan sukun akhir sabab khafīf dan mensukunkan huruf sebelumnya.',base:'فاعلاتن'},
 'بتر':{pt:'أبتر',kind:'علة',sub:'نقص',id:'Ḥadhf + qaṭʿ.',base:'فاعلاتن'},
 'قطف':{pt:'مقطوف',kind:'علة',sub:'نقص',id:'ʿAṣb + ḥadhf.',base:'مفاعلتن'},
 'حذذ':{pt:'أحذّ',kind:'علة',sub:'نقص',id:'Menghilangkan watad majmūʿ di akhir.',base:'متفاعلن'},
 'صلم':{pt:'أصلم',kind:'علة',sub:'نقص',id:'Menghilangkan watad mafrūq di akhir.',base:'مفعولات'},
 'وقف':{pt:'موقوف',kind:'علة',sub:'نقص',id:'Mensukunkan huruf terakhir watad mafrūq.',base:'مفعولات'},
 'كسف':{pt:'مكسوف',kind:'علة',sub:'نقص',id:'Menghilangkan huruf terakhir watad mafrūq.',base:'مفعولات'},
 'تذييل':{pt:'مذيّل',kind:'علة',sub:'زيادة',id:'Menambah satu huruf sukun pada watad majmūʿ di akhir.',base:'متفاعلن'},
 'تسبيغ':{pt:'مسبّغ',kind:'علة',sub:'زيادة',id:'Menambah satu huruf sukun pada sabab khafīf di akhir.',base:'فاعلاتن'},
 'ترفيل':{pt:'مرفّل',kind:'علة',sub:'زيادة',id:'Menambah sabab khafīf pada watad majmūʿ di akhir.',base:'متفاعلن'},
 'تشعيث':{pt:'مشعّث',kind:'علة',sub:'نقص',id:'Menghilangkan huruf pertama atau kedua dari watad majmūʿ.',base:'فاعلاتن'},
};
function flat(ops){const o=[];ops.forEach(x=>COMPOSITE[x]?o.push(...COMPOSITE[x]):o.push(x));return o;}
function buildForm(baseKey,ops){
  const b=FOOT[baseKey];const f=clone(b.f);f.ev=[];
  for(const op of flat(ops)){if(!OPS[op](f))return null;}
  if(!f.units.length)return null;
  const bits=bitsOf(f.units);
  const isIlla=ops.some(x=>ILLA.has(x));
  let name=unitsStr(f.units);
  const del=ops.some(x=>ILLA.has(x)&&!['تذييل','تسبيغ','ترفيل'].includes(x));
  if(del&&ALIAS[bits])name=ALIAS[bits];
  const zc=ops.reduce((s,x)=>s+(ILLA.has(x)?0:flat([x]).length),0);
  return {base:baseKey,ops:ops.slice(),bits,name,literal:unitsStr(f.units),units:f.units,comps:f.comps,ev:f.ev,cost:zc,illa:isIlla,
          label:ops.length?ops.map(x=>OPMETA[x].pt).join(' '):'سالم'};
}
/* ---------- bahr tables (per al-Mukhtaṣar aṣ-Ṣāfī / Mukhtashor Syafi) ---------- */
const Z3=[[],['خبن'],['طي'],['خبل']];
const BAHRS=[
 {id:'tawil',ar:'الطويل',id_:'Thawīl',variants:[
  {key:'tam',lab:'تام',feet:['فعولن','مفاعيلن','فعولن','مفاعيلن'],hashw:[[[],['قبض']],[[],['قبض'],['كف']],[[],['قبض']]],
   arud:[{n:'مقبوضة',ops:['قبض'],darb:[{n:'صحيح',ops:[]},{n:'مقبوض',ops:['قبض']},{n:'محذوف',ops:['حذف']}]}],rz:[]}]},
 {id:'madid',ar:'المديد',id_:'Madīd',variants:[
  {key:'tam',lab:'تام',feet:['فاعلاتن','فاعلن','فاعلاتن'],hashw:[[[],['خبن'],['كف'],['شكل']],[[],['خبن']]],
   arud:[{n:'صحيحة',ops:[],darb:[{n:'صحيح',ops:[]}]},
         {n:'محذوفة',ops:['حذف'],darb:[{n:'مقصور',ops:['قصر']},{n:'محذوف',ops:['حذف']},{n:'أبتر',ops:['بتر']}]},
         {n:'محذوفة مخبونة',ops:['حذف','خبن'],darb:[{n:'محذوف مخبون',ops:['حذف','خبن']},{n:'أبتر',ops:['بتر']}]}],rz:['خبن']}]},
 {id:'basit',ar:'البسيط',id_:'Basīṭ',variants:[
  {key:'tam',lab:'تام',feet:['مستفعلن','فاعلن','مستفعلن','فاعلن'],hashw:[Z3,[[],['خبن']],Z3],
   arud:[{n:'مخبونة',ops:['خبن'],darb:[{n:'مخبون',ops:['خبن']},{n:'مقطوع',ops:['قطع']}]}],rz:[]},
  {key:'maj',lab:'مجزوء',feet:['مستفعلن','فاعلن','مستفعلن'],hashw:[Z3,[[],['خبن']]],
   arud:[{n:'مجزوءة صحيحة',ops:[],darb:[{n:'مذيّل',ops:['تذييل']},{n:'صحيح',ops:[]},{n:'مقطوع',ops:['قطع']}]},
         {n:'مجزوءة مقطوعة',ops:['قطع'],darb:[{n:'مقطوع',ops:['قطع']}]}],rz:['خبن','طي']}]},
 {id:'wafir',ar:'الوافر',id_:'Wāfir',variants:[
  {key:'tam',lab:'تام',feet:['مفاعلتن','مفاعلتن','مفاعلتن'],hashw:[[[],['عصب'],['عقل'],['نقص']],[[],['عصب'],['عقل'],['نقص']]],
   arud:[{n:'مقطوفة',ops:['قطف'],darb:[{n:'مقطوف',ops:['قطف']}]}],rz:[]},
  {key:'maj',lab:'مجزوء',feet:['مفاعلتن','مفاعلتن'],hashw:[[[],['عصب'],['عقل'],['نقص']]],
   arud:[{n:'مجزوءة صحيحة',ops:[],darb:[{n:'صحيح',ops:[]},{n:'معصوب',ops:['عصب']}]}],rz:[]}]},
 {id:'kamil',ar:'الكامل',id_:'Kāmil',variants:[
  {key:'tam',lab:'تام',feet:['متفاعلن','متفاعلن','متفاعلن'],hashw:[[[],['إضمار'],['وقص'],['خزل']],[[],['إضمار'],['وقص'],['خزل']]],
   arud:[{n:'تامة (صحيحة)',ops:[],darb:[{n:'صحيح',ops:[]},{n:'مقطوع',ops:['قطع']},{n:'أحذّ مضمر',ops:['حذذ','إضمار']}]},
         {n:'حذّاء',ops:['حذذ'],darb:[{n:'أحذّ',ops:['حذذ']},{n:'أحذّ مضمر',ops:['حذذ','إضمار']}]}],rz:['إضمار']},
  {key:'maj',lab:'مجزوء',feet:['متفاعلن','متفاعلن'],hashw:[[[],['إضمار'],['وقص'],['خزل']]],
   arud:[{n:'مجزوءة صحيحة',ops:[],darb:[{n:'مرفّل',ops:['ترفيل']},{n:'مذيّل',ops:['تذييل']},{n:'صحيح',ops:[]},{n:'مقطوع',ops:['قطع']}]}],rz:['إضمار']}]},
 {id:'hazaj',ar:'الهزج',id_:'Hazaj',variants:[
  {key:'maj',lab:'مجزوء (واجب)',feet:['مفاعيلن','مفاعيلن'],hashw:[[[],['كف'],['قبض']]],
   arud:[{n:'صحيحة',ops:[],darb:[{n:'صحيح',ops:[]},{n:'محذوف',ops:['حذف']}]}],rz:['كف','قبض']}]},
 {id:'rajaz',ar:'الرجز',id_:'Rajaz',variants:[
  {key:'tam',lab:'تام',feet:['مستفعلن','مستفعلن','مستفعلن'],hashw:[Z3,Z3],
   arud:[{n:'تامة (صحيحة)',ops:[],darb:[{n:'صحيح',ops:[]},{n:'مقطوع',ops:['قطع']}]}],rz:['خبن','طي']},
  {key:'maj',lab:'مجزوء',feet:['مستفعلن','مستفعلن'],hashw:[Z3],
   arud:[{n:'مجزوءة صحيحة',ops:[],darb:[{n:'صحيح',ops:[]}]}],rz:['خبن','طي']},
  {key:'shatr',lab:'مشطور',shatr:true,feet:['مستفعلن','مستفعلن','مستفعلن'],hashw:[Z3,Z3],
   arud:[{n:'مشطورة',ops:[],darb:[{n:'صحيح',ops:[]}]},{n:'مشطورة مقطوعة',ops:['قطع'],darb:[{n:'مقطوع',ops:['قطع']}]}],rz:[]},
  {key:'nahk',lab:'منهوك',shatr:true,feet:['مستفعلن','مستفعلن'],hashw:[Z3],
   arud:[{n:'منهوكة',ops:[],darb:[{n:'صحيح',ops:[]}]}],rz:[]}]},
 {id:'ramal',ar:'الرمل',id_:'Ramal',variants:[
  {key:'tam',lab:'تام',feet:['فاعلاتن','فاعلاتن','فاعلاتن'],hashw:[[[],['خبن'],['كف'],['شكل']],[[],['خبن'],['كف'],['شكل']]],
   arud:[{n:'محذوفة',ops:['حذف'],darb:[{n:'تام (صحيح)',ops:[]},{n:'مقصور',ops:['قصر']},{n:'محذوف',ops:['حذف']}]}],rz:['خبن']},
  {key:'maj',lab:'مجزوء',feet:['فاعلاتن','فاعلاتن'],hashw:[[[],['خبن'],['كف'],['شكل']]],
   arud:[{n:'مجزوءة صحيحة',ops:[],darb:[{n:'مسبّغ',ops:['تسبيغ']},{n:'صحيح',ops:[]},{n:'محذوف',ops:['حذف']}]}],rz:['خبن']}]},
 {id:'sari',ar:'السريع',id_:'Sarīʿ',variants:[
  {key:'tam',lab:'تام',feet:['مستفعلن','مستفعلن','مفعولات'],hashw:[Z3,Z3],
   arud:[{n:'مطوية مكسوفة',ops:['طي','كسف'],darb:[{n:'مطوي موقوف',ops:['طي','وقف']},{n:'مطوي مكسوف',ops:['طي','كسف']},{n:'أصلم',ops:['صلم']}]},
         {n:'مخبولة مكسوفة',ops:['خبل','كسف'],darb:[{n:'مخبول مكسوف',ops:['خبل','كسف']}]}],rz:[]},
  {key:'shatr',lab:'مشطور',shatr:true,feet:['مستفعلن','مستفعلن','مفعولات'],hashw:[Z3,Z3],
   arud:[{n:'موقوفة مشطورة',ops:['وقف'],darb:[{n:'موقوف',ops:['وقف']}]},{n:'مكسوفة مشطورة',ops:['كسف'],darb:[{n:'مكسوف',ops:['كسف']}]}],rz:[]}]},
 {id:'munsarih',ar:'المنسرح',id_:'Munsariḥ',variants:[
  {key:'tam',lab:'تام',feet:['مستفعلن','مفعولات','مستفعلن'],hashw:[Z3,[[],['طي'],['خبن'],['خبل']]],
   arud:[{n:'صحيحة',ops:[],darb:[{n:'مطوي',ops:['طي']}]}],rz:['خبن']},
  {key:'nahk',lab:'منهوك',shatr:true,feet:['مستفعلن','مفعولات'],hashw:[Z3],
   arud:[{n:'موقوفة منهوكة',ops:['وقف'],darb:[{n:'موقوف',ops:['وقف']}]},{n:'مكسوفة منهوكة',ops:['كسف'],darb:[{n:'مكسوف',ops:['كسف']}]}],rz:[]}]},
 {id:'khafif',ar:'الخفيف',id_:'Khafīf',variants:[
  {key:'tam',lab:'تام',feet:['فاعلاتن','مستفعلن','فاعلاتن'],hashw:[[[],['خبن'],['كف'],['شكل']],[[],['خبن']]],
   arud:[{n:'صحيحة',ops:[],darb:[{n:'صحيح',ops:[]},{n:'محذوف',ops:['حذف']},{n:'مشعّث',ops:['تشعيث']}]},
         {n:'محذوفة',ops:['حذف'],darb:[{n:'محذوف',ops:['حذف']}]}],rz:['خبن','كف','شكل']},
  {key:'maj',lab:'مجزوء',feet:['فاعلاتن','مستفعلن'],hashw:[[[],['خبن'],['كف'],['شكل']]],
   arud:[{n:'مجزوءة صحيحة',ops:[],darb:[{n:'صحيح',ops:[]},{n:'مخبون مقصور',ops:['خبن','قصر']}]}],rz:['خبن']}]},
 {id:'mudari',ar:'المضارع',id_:'Muḍāriʿ',variants:[
  {key:'maj',lab:'مجزوء (واجب)',feet:['مفاعيلن','فاعلاتن'],hashw:[[[],['كف'],['قبض']]],
   arud:[{n:'صحيحة',ops:[],darb:[{n:'صحيح',ops:[]}]}],rz:['خبن','كف']}]},
 {id:'muqtadab',ar:'المقتضب',id_:'Muqtaḍab',variants:[
  {key:'maj',lab:'مجزوء (واجب)',feet:['مفعولات','مستفعلن'],hashw:[[[],['طي'],['خبن'],['خبل']]],
   arud:[{n:'مطوية',ops:['طي'],darb:[{n:'مطوي',ops:['طي']}]}],rz:[]}]},
 {id:'mujtath',ar:'المجتث',id_:'Mujtathth',variants:[
  {key:'maj',lab:'مجزوء (واجب)',feet:['مستفعلن','فاعلاتن'],hashw:[[[],['خبن']]],
   arud:[{n:'صحيحة',ops:[],darb:[{n:'صحيح',ops:[]},{n:'مشعّث',ops:['تشعيث']}]}],rz:['خبن','كف','شكل']}]},
 {id:'mutaqarib',ar:'المتقارب',id_:'Mutaqārib',variants:[
  {key:'tam',lab:'تام',feet:['فعولن','فعولن','فعولن','فعولن'],hashw:[[[],['قبض']],[[],['قبض']],[[],['قبض']]],
   arud:[{n:'صحيحة',ops:[],darb:[{n:'صحيح',ops:[]},{n:'مقصور',ops:['قصر']},{n:'محذوف',ops:['حذف']},{n:'أبتر',ops:['بتر']}]}],rz:['قبض']},
  {key:'maj',lab:'مجزوء',feet:['فعولن','فعولن','فعولن'],hashw:[[[],['قبض']],[[],['قبض']]],
   arud:[{n:'مجزوءة محذوفة',ops:['حذف'],darb:[{n:'محذوف',ops:['حذف']},{n:'أبتر',ops:['بتر']}]}],rz:[]}]},
 {id:'mutadarik',ar:'المتدارك',id_:'Mutadārik',variants:[
  {key:'tam',lab:'تام',feet:['فاعلن','فاعلن','فاعلن','فاعلن'],hashw:[[[],['خبن']],[[],['خبن']],[[],['خبن']]],rh:[['قطع']],
   arud:[{n:'تامة صحيحة',ops:[],darb:[{n:'صحيح',ops:[]}]}],rz:['خبن','قطع']},
  {key:'maj',lab:'مجزوء',feet:['فاعلن','فاعلن','فاعلن'],hashw:[[[],['خبن']],[[],['خبن']]],rh:[['قطع']],
   arud:[{n:'مجزوءة صحيحة',ops:[],darb:[{n:'مخبون مرفّل',ops:['خبن','ترفيل']},{n:'مذيّل',ops:['تذييل']},{n:'صحيح',ops:[]}]}],rz:['خبن','قطع']}]},
];
const BYID={};BAHRS.forEach(b=>BYID[b.id]=b);
/* compile forms */
function hashwOpts(v,relaxed){
  return v.feet.slice(0,-1).map((bn,p)=>{
    let lists=v.hashw[p].slice();
    if(relaxed&&v.rh)v.rh.forEach(r=>lists.push(r));
    const out=[];const seen=new Set();
    lists.forEach(ops=>{const f=buildForm(bn,ops);if(f&&!seen.has(f.bits+f.name)){seen.add(f.bits+f.name);out.push(f);}});
    return out;
  });
}
function endForms(v,relaxed){
  const last=v.feet[v.feet.length-1];
  const A=[];
  v.arud.forEach(a=>{
    const variants=[{n:a.n,ops:a.ops,rel:false}];
    if(relaxed)(v.rz||[]).forEach(z=>{if(!a.ops.includes(z))variants.push({n:a.n+' + '+OPMETA[z].pt,ops:a.ops.concat([z]),rel:true});});
    variants.forEach(av=>{
      const f=buildForm(last,av.ops);if(!f)return;
      const D=[];
      a.darb.forEach(d=>{
        const dv=[{n:d.n,ops:d.ops,rel:false}];
        if(relaxed)(v.rz||[]).forEach(z=>{if(!d.ops.includes(z))dv.push({n:d.n+' + '+OPMETA[z].pt,ops:d.ops.concat([z]),rel:true});});
        dv.forEach(x=>{const g=buildForm(last,x.ops);if(g)D.push({n:x.n,form:g,rel:x.rel});});
      });
      A.push({n:av.n,form:f,rel:av.rel,darb:D});
    });
  });
  return A;
}
