"""Latih model harakat kecil (BiGRU 2 lapis) dengan JAX di CPU."""
import sys, time, json, math
import numpy as np
import jax, jax.numpy as jnp
import optax

TOTAL = int(sys.argv[1]) if len(sys.argv) > 1 else 200   # total langkah
H = int(sys.argv[2]) if len(sys.argv) > 2 else 128
E = 48
NCLS = 16
B = 96
QREP = 4

vocab = json.load(open('vocab.json'))
V = len(vocab)
d = {k: np.load(f'data_{k}.npz') for k in ['tr_h', 'tr_q', 'va_h', 'va_q']}
Xtr = np.concatenate([d['tr_h']['X']] + [d['tr_q']['X']] * QREP).astype(np.int32)
Ytr = np.concatenate([d['tr_h']['Y']] + [d['tr_q']['Y']] * QREP).astype(np.int32)
print('train', Xtr.shape, 'V', V, 'H', H, flush=True)


def init(key):
    ks = iter(jax.random.split(key, 20))
    def lin(k, a, b):
        return jax.random.normal(k, (a, b)) * (1.0 / math.sqrt(a))
    p = {'emb': jax.random.normal(next(ks), (V, E)) * 0.1}
    din = E
    for l in range(2):
        for dr in ('f', 'b'):
            p[f'l{l}{dr}'] = {'wx': lin(next(ks), din, 3 * H), 'wh': lin(next(ks), H, 3 * H) * 0.7, 'b': jnp.zeros(3 * H)}
        din = 2 * H
    p['out_w'] = lin(next(ks), 2 * H, NCLS)
    p['out_b'] = jnp.zeros(NCLS)
    return p


def gru(pr, x, mask, reverse):
    # x (T,B,D), mask (T,B)
    wx, wh, b = pr['wx'], pr['wh'], pr['b']
    xs = x @ wx + b  # (T,B,3H)
    def step(h, inp):
        xt, m = inp
        hh = h @ wh
        r = jax.nn.sigmoid(xt[:, :H] + hh[:, :H])
        z = jax.nn.sigmoid(xt[:, H:2 * H] + hh[:, H:2 * H])
        n = jnp.tanh(xt[:, 2 * H:] + r * hh[:, 2 * H:])
        hn = (1 - z) * n + z * h
        hn = jnp.where(m[:, None] > 0, hn, h)
        return hn, hn
    h0 = jnp.zeros((x.shape[1], H))
    _, ys = jax.lax.scan(step, h0, (xs, mask), reverse=reverse)
    return ys


def forward(p, X):
    mask = (X != 0).astype(jnp.float32)          # (B,T)
    x = p['emb'][X]                               # (B,T,E)
    x = jnp.swapaxes(x, 0, 1)                     # (T,B,E)
    m = jnp.swapaxes(mask, 0, 1)
    for l in range(2):
        f = gru(p[f'l{l}f'], x, m, False)
        bk = gru(p[f'l{l}b'], x, m, True)
        x = jnp.concatenate([f, bk], -1)
    logits = x @ p['out_w'] + p['out_b']          # (T,B,C)
    return jnp.swapaxes(logits, 0, 1)


def loss_fn(p, X, Y):
    lg = forward(p, X)
    ok = (Y >= 0)
    ce = optax.softmax_cross_entropy_with_integer_labels(lg, jnp.maximum(Y, 0))
    return (ce * ok).sum() / jnp.maximum(ok.sum(), 1)


params = init(jax.random.PRNGKey(0))
nparams = sum(x.size for x in jax.tree_util.tree_leaves(params))
print('params', nparams, flush=True)
total_steps_est = None

sched_holder = {}
opt = optax.chain(optax.clip_by_global_norm(1.0), optax.inject_hyperparams(optax.adamw)(learning_rate=3e-3, weight_decay=1e-4))
st = opt.init(params)


@jax.jit
def step(p, st, X, Y):
    l, g = jax.value_and_grad(loss_fn)(p, X, Y)
    up, st = opt.update(g, st, p)
    return optax.apply_updates(p, up), st, l


@jax.jit
def predict(p, X):
    return forward(p, X).argmax(-1)


def evaluate(p, name, n=1200):
    X = d[name]['X'][:n].astype(np.int32); Y = d[name]['Y'][:n].astype(np.int32)
    correct = tot = 0
    c_end = t_end = 0
    for i in range(0, len(X), 200):
        xb, yb = X[i:i + 200], Y[i:i + 200]
        pr = np.array(predict(p, xb))
        ok = yb >= 0
        correct += ((pr == yb) & ok).sum(); tot += ok.sum()
        # huruf terakhir kata: posisi berikutnya spasi/akhir/tanda
        nxt = np.concatenate([xb[:, 1:], np.zeros((len(xb), 1), np.int32)], 1)
        sp = vocab.index(' ') if ' ' in vocab else -1
        last = ok & ((nxt == 0) | (nxt == sp))
        c_end += ((pr == yb) & last).sum(); t_end += last.sum()
    return correct / tot, (correct - c_end) / max(tot - t_end, 1), c_end / max(t_end, 1)


def save_params(fn):
    flat = {}
    for path, v in jax.tree_util.tree_flatten_with_path(params)[0]:
        key = '/'.join(str(getattr(q, 'key', getattr(q, 'idx', q))) for q in path)
        flat[key] = np.array(v)
    np.savez(fn, **flat)
    return flat


import os, pickle
rng = np.random.default_rng(1)
N = len(Xtr)
t0 = time.time()
it = 0
if os.path.exists('state.pkl'):
    with open('state.pkl', 'rb') as fh:
        params, st, it = pickle.load(fh)
    params = jax.tree_util.tree_map(jnp.asarray, params)
    st = jax.tree_util.tree_map(lambda x: jnp.asarray(x) if hasattr(x, 'shape') else x, st)
    rng = np.random.default_rng(1000 + it)
    print('lanjut dari langkah', it, flush=True)
lr0, lr_min = 3e-3, 2e-4
ema = None
while it < TOTAL:
    el = time.time() - t0
    frac = it / TOTAL
    lr = lr_min + 0.5 * (lr0 - lr_min) * (1 + math.cos(math.pi * frac)) if frac > 0.03 else lr0 * max(frac, 0.003) / 0.03
    st[1].hyperparams['learning_rate'] = lr
    ix = rng.integers(0, N, B)
    params, st, l = step(params, st, Xtr[ix], Ytr[ix])
    it += 1
    ema = float(l) if ema is None else 0.98 * ema + 0.02 * float(l)
    if it % 100 == 0:
        print(f'it {it}/{TOTAL} t {el:.0f}s lr {lr:.4f} loss {ema:.4f}', flush=True)
    if it % 200 == 0:
        with open('state.tmp', 'wb') as fh:
            pickle.dump((jax.device_get(params), jax.device_get(st), it), fh)
        os.replace('state.tmp', 'state.pkl')
    if it % 1000 == 0:
        a = evaluate(params, 'va_h', 400)
        print('  va_h acc_all %.4f acc_mid %.4f acc_end %.4f' % a, flush=True)

print('selesai', it, 'langkah', time.time() - t0, 's', flush=True)
for nm in ['va_h', 'va_q']:
    print(nm, 'acc_all %.4f acc_mid %.4f acc_end %.4f' % evaluate(params, nm, 3000), flush=True)

flat = save_params('model_params.npz')
print('tersimpan', list(flat.keys()))
