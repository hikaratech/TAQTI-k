import numpy as np, json, struct, sys
src = sys.argv[1] if len(sys.argv) > 1 else 'model_params.npz'
dst = sys.argv[2] if len(sys.argv) > 2 else 'model.bin'
p = np.load(src)
vocab = json.load(open('vocab.json'))
H = p['l0f/wh'].shape[0]
E = p['emb'].shape[1]
t = {}; chunks = []; off = 0
for k in p.files:
    a = p[k].astype(np.float16)
    b = a.tobytes()
    t[k] = [list(a.shape), off, int(a.size)]
    chunks.append(b); off += len(b)
hdr = json.dumps({'t': t, 'vocab': vocab, 'H': int(H), 'E': int(E)}, ensure_ascii=False).encode('utf8')
open(dst, 'wb').write(struct.pack('<I', len(hdr)) + hdr + b''.join(chunks))
print(dst, len(hdr) + off + 4, 'bytes; H', H, 'E', E)
