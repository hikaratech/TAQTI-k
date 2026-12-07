import json, math, sys
import numpy as np, jax, jax.numpy as jnp, optax
src = open('train.py').read()
a = src.index('def init(key):'); b = src.index('params = init(')
vocab = json.load(open('vocab.json')); V = len(vocab); E = 48; NCLS = 16
H = int(sys.argv[2]) if len(sys.argv) > 2 else 128
exec(src[a:b], globals())
p = np.load(sys.argv[1] if len(sys.argv) > 1 else 'partial_params.npz')
params = {'emb': p['emb'], 'out_w': p['out_w'], 'out_b': p['out_b']}
for l in range(2):
    for d in 'fb':
        params[f'l{l}{d}'] = {'wx': p[f'l{l}{d}/wx'], 'wh': p[f'l{l}{d}/wh'], 'b': p[f'l{l}{d}/b']}
# bobot dibulatkan ke float16 seperti di model.bin agar perbandingan adil
params = jax.tree_util.tree_map(lambda x: jnp.asarray(np.asarray(x, np.float16).astype(np.float32)), params)
texts = ['قفا نبك من ذكرى حبيب ومنزل', 'بسقط اللوى بين الدخول فحومل', 'إنما الأعمال بالنيات وإنما لكل امرئ ما نوى', 'الحمد لله رب العالمين الرحمن الرحيم', 'يا لبكر أنشروا لي كليبا']
idx = {c: i for i, c in enumerate(vocab)}
out = []
for t in texts:
    ids = np.array([[idx.get(c, 1) for c in t]], np.int32)
    out.append({'text': t, 'cls': [int(x) for x in np.array(forward(params, ids).argmax(-1))[0]]})
json.dump(out, open('crosscheck.json', 'w'), ensure_ascii=False)
print('ok', len(out))
