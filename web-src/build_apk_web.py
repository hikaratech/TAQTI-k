import re,shutil,os
S='/tmp/claude-0/-home-claude/f4a143b1-c05e-5e9f-8a14-b8b7f56afe77/scratchpad/'
R='/home/claude/taqti-repo/app/src/main/assets/taqti/'
os.makedirs(R+'fonts',exist_ok=True)
eng='\n'.join(open(S+'app/'+f,encoding='utf8').read() for f in ['engine_a.js','engine_b.js','engine_c.js'])+'\n'+open(S+'app2/tashkeel.js',encoding='utf8').read()+'\n'+open(S+'app2/gen.js',encoding='utf8').read()
ui=open(S+'app2/ui.js',encoding='utf8').read()
sh=open(S+'app2/shell.html',encoding='utf8').read().replace('/*ENGINE*/',eng).replace('/*UI*/',ui).replace('{{SPL_TOP}}',open(S+'app2/spl_top.b64').read()).replace('{{SPL_BODY}}',open(S+'app2/spl_body.b64').read())
title=re.search(r'<title>(.*?)</title>',sh).group(1)
style=re.search(r'<style>(.*?)</style>',sh,re.S).group(1)
body=sh.split('</style>',1)[1]
fonts={'amiri':('Amiri',[('arabic',[400,700]),('latin',[400,700])],'amiri'),
       'ibm-plex-sans':('IBM Plex Sans',[('latin',[400,500,600]),('latin-ext',[400,500,600])],'ibm-plex-sans'),
       'outfit':('Outfit',[('latin',[500,600,700])],'outfit'),
       'ibm-plex-mono':('IBM Plex Mono',[('latin',[400,500]),('latin-ext',[400,500])],'ibm-plex-mono')}
RANGE={'arabic':'U+0600-06FF,U+0750-077F,U+0870-088E,U+0890-0891,U+0897-08E1,U+08E3-08FF,U+200C-200E,U+2010-2011,U+204F,U+2E41,U+FB50-FDFF,U+FE70-FE74,U+FE76-FEFC',
 'latin':'U+0000-00FF,U+0131,U+0152-0153,U+02BB-02BC,U+02C6,U+02DA,U+02DC,U+0304,U+0308,U+0329,U+2000-206F,U+20AC,U+2122,U+2191,U+2193,U+2212,U+2215,U+FEFF,U+FFFD',
 'latin-ext':'U+0100-02BA,U+02BD-02C5,U+02C7-02CC,U+02CE-02D7,U+02DD-02FF,U+0304,U+0308,U+0329,U+1D00-1DBF,U+1E00-1E9F,U+1EF2-1EFF,U+2020,U+20A0-20AB,U+20AD-20C0,U+2113,U+2C60-2C7F,U+A720-A7FF'}
ff=''
FD='/tmp/claude-0/-home-claude/f4a143b1-c05e-5e9f-8a14-b8b7f56afe77/scratchpad/fonts/node_modules/@fontsource/'
for pkg,(fam,subs,_) in fonts.items():
    for sub,ws in subs:
        for w in ws:
            fn=f'{pkg}-{sub}-{w}-normal.woff2'
            shutil.copy(FD+pkg+'/files/'+fn,R+'fonts/'+fn)
            ff+=f"@font-face{{font-family:'{fam}';font-style:normal;font-weight:{w};font-display:swap;src:url(fonts/{fn}) format('woff2');unicode-range:{RANGE[sub]}}}\n"
html=f'''<!doctype html>
<html lang="id"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no,viewport-fit=cover"><meta http-equiv="Content-Security-Policy" content="default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; font-src 'self'; img-src 'self' data: blob:; connect-src 'self'; base-uri 'none'; form-action 'none'"><title>{title}</title>
<style>
body{{margin:0}}[hidden]{{display:none!important}}img{{max-width:100%}}
{ff}{style}</style></head><body>{body}</body></html>'''
open(R+'index.html','w',encoding='utf8').write(html)
print(len(html), len(os.listdir(R+'fonts')))

model=S+'ai/model.bin'
if os.path.exists(model):
    shutil.copy(model,R+'model.bin'); print('model.bin',os.path.getsize(R+'model.bin'))
else:
    print('PERINGATAN: model.bin belum ada')
