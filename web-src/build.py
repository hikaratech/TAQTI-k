d='/tmp/claude-0/-home-claude/f4a143b1-c05e-5e9f-8a14-b8b7f56afe77/scratchpad/'
eng='\n'.join(open(d+'app/'+f,encoding='utf8').read() for f in ['engine_a.js','engine_b.js','engine_c.js'])+'\n'+open(d+'app2/tashkeel.js',encoding='utf8').read()+'\n'+open(d+'app2/gen.js',encoding='utf8').read()
ui=open(d+'app2/ui.js',encoding='utf8').read()
sh=open(d+'app2/shell.html',encoding='utf8').read()
assert '</script>' not in eng and '</script>' not in ui
import base64
mb=base64.b64encode(open(d+'ai/model.bin','rb').read()).decode()
eng='window.__MODEL_B64="'+mb+'";\n'+eng
open(d+'app2/index.html','w',encoding='utf8').write(sh.replace('/*ENGINE*/',eng).replace('/*UI*/',ui).replace('{{SPL_TOP}}',open(d+'app2/spl_top.b64').read()).replace('{{SPL_BODY}}',open(d+'app2/spl_body.b64').read()))
print('built')
