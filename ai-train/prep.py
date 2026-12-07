"""Siapkan data latih harakat: hadis berharakat + Al-Qur'an (Tanzil Uthmani) -> (huruf, kelas harakat)."""
import re, sqlite3, json, random, unicodedata
import numpy as np
import xml.etree.ElementTree as ET

random.seed(7)
HADITH_DB = 'npm/ex_hadith-collections-1.0.0/package/data/hadith.db'
QURAN = '/usr/local/lib/python3.13/dist-packages/pyquran/QuranCorpus/quran-uthmani.xml'

FATHA, DAMMA, KASRA, SUKUN, SHADDA = 'َ', 'ُ', 'ِ', 'ْ', 'ّ'
TAN_F, TAN_D, TAN_K = 'ً', 'ٌ', 'ٍ'
HARAKA_CHARS = {FATHA: 1, DAMMA: 2, KASRA: 3, SUKUN: 4, TAN_F: 5, TAN_D: 6, TAN_K: 7}
# kelas = haraka (0..7) + 8*syaddah  -> 16 kelas
LETTERS = set('ءآأؤإئابةتثجحخدذرزسشصضطظعغفقكلمنهوىي')
PUNCT = set(' ،.؟!:؛()«»"-')
KEEP_BASE = LETTERS | PUNCT
MARKS = set(HARAKA_CHARS) | {SHADDA}
DROP = set('ـٰٕٖٓٔٗ٘ۖۗۘۙۚۛۜ۝۞ۣ۟۠ۡۢۤۥۦۧۨ۩ؘؙؚ۪ۭ۫۬ؕ')


def norm_text(s):
    s = unicodedata.normalize('NFC', s)
    s = s.replace('ٱ', 'ا').replace('ٱ', 'ا')
    s = s.replace('ک', 'ك').replace('ی', 'ي').replace('ې', 'ي')
    s = s.replace('‘', '"').replace('’', '"').replace('“', '"').replace('”', '"')
    s = re.sub(r'[٠-٩]', '', s)
    out = []
    for ch in s:
        if ch in DROP:
            continue
        out.append(ch)
    return ''.join(out)


def to_pairs(s):
    """-> (base, cls) daftar; cls=-1 untuk non-huruf."""
    s = norm_text(s)
    base, cls = [], []
    i = 0
    n = len(s)
    while i < n:
        ch = s[i]
        if ch in LETTERS:
            h, sh = 0, 0
            j = i + 1
            while j < n and s[j] in MARKS:
                if s[j] == SHADDA:
                    sh = 1
                else:
                    h = HARAKA_CHARS[s[j]]
                j += 1
            base.append(ch)
            cls.append(h + 8 * sh)
            i = j
        elif ch in PUNCT or ch in '\n\t\r':
            if ch in '\n\t\r':
                ch = ' '
            if base and base[-1] == ' ' and ch == ' ':
                i += 1
                continue
            base.append(ch)
            cls.append(-1)
            i += 1
        else:
            # karakter lain (Latin, angka, tanda lain) dianggap pemisah
            if base and base[-1] != ' ':
                base.append(' ')
                cls.append(-1)
            i += 1
    while base and base[0] == ' ':
        base.pop(0); cls.pop(0)
    while base and base[-1] == ' ':
        base.pop(); cls.pop()
    return base, cls


def diac_ratio(base, cls):
    L = [c for b, c in zip(base, cls) if b in LETTERS]
    if not L:
        return 0
    return sum(1 for c in L if c > 0) / len(L)


def segments(base, cls, maxlen=128, minlen=12):
    """Potong di batas kata menjadi segmen acak panjang minlen..maxlen."""
    out = []
    i = 0
    n = len(base)
    while i < n:
        target = random.choice([maxlen, maxlen, 100, 80, 64, 48, 36, 24])
        j = min(n, i + target)
        if j < n:
            k = j
            while k > i + minlen and base[k] != ' ':
                k -= 1
            if k > i + minlen:
                j = k
        seg_b, seg_c = base[i:j], cls[i:j]
        while seg_b and seg_b[0] == ' ':
            seg_b = seg_b[1:]; seg_c = seg_c[1:]
        if len(seg_b) >= minlen or (j >= n and len(seg_b) >= 4):
            out.append((seg_b, seg_c))
        i = j + 1 if j < n else n
    return out


def main():
    texts = []
    # hadis
    c = sqlite3.connect(HADITH_DB)
    seen = set()
    for pre, body in c.execute('select c6,c7 from hadith_content'):
        t = ((pre or '') + ' ' + (body or '')).strip()
        if len(t) < 30:
            continue
        key = re.sub(r'\s+', ' ', t)[:120]
        if key in seen:
            continue
        seen.add(key)
        texts.append(('h', t))
    print('hadis unik', len(texts))
    # quran
    root = ET.parse(QURAN).getroot()
    q = []
    for aya in root.iter('aya'):
        q.append(('q', aya.get('text')))
    print('ayat', len(q))

    random.shuffle(texts)
    # simpan 2% hadis untuk validasi, pisah per hadis
    nval = max(300, int(0.02 * len(texts)))
    val_h = texts[:nval]
    tr_h = texts[nval:]
    # ayat: 1 dari 40 ayat untuk validasi
    val_q = [x for i, x in enumerate(q) if i % 40 == 7]
    tr_q = [x for i, x in enumerate(q) if i % 40 != 7]

    def build(items, cap_letters):
        segs = []
        tot = 0
        for kind, t in items:
            b, cl = to_pairs(t)
            if diac_ratio(b, cl) < 0.6:  # buang teks yang kurang berharakat
                continue
            for sb, sc in segments(b, cl):
                segs.append((sb, sc))
                tot += sum(1 for x in sb if x in LETTERS)
            if tot >= cap_letters:
                break
        return segs, tot

    tr_h_seg, n1 = build(tr_h, 6_000_000)
    tr_q_seg, n2 = build(tr_q, 10**9)
    va_h_seg, v1 = build(val_h, 10**9)
    va_q_seg, v2 = build(val_q, 10**9)
    print('train hadis huruf', n1, 'quran huruf', n2, 'val hadis', v1, 'val quran', v2)

    # kosakata
    from collections import Counter
    cnt = Counter()
    for sb, _ in tr_h_seg + tr_q_seg:
        cnt.update(sb)
    vocab = ['<pad>', '<unk>'] + [ch for ch, k in cnt.most_common() if k >= 30]
    print('vocab', len(vocab), ''.join(vocab[2:]))
    idx = {ch: i for i, ch in enumerate(vocab)}

    def arr(segs, L=128):
        X = np.zeros((len(segs), L), np.int16)
        Y = np.full((len(segs), L), -1, np.int8)
        for r, (sb, sc) in enumerate(segs):
            for k, (b, c) in enumerate(zip(sb[:L], sc[:L])):
                X[r, k] = idx.get(b, 1)
                Y[r, k] = c if b in LETTERS else -1
            # posisi non-huruf tetap bermakna sebagai input; mask panjang diambil dari X != 0
        return X, Y

    for name, segs in [('tr_h', tr_h_seg), ('tr_q', tr_q_seg), ('va_h', va_h_seg), ('va_q', va_q_seg)]:
        X, Y = arr(segs)
        np.savez_compressed(f'data_{name}.npz', X=X, Y=Y)
        print(name, X.shape)
    json.dump(vocab, open('vocab.json', 'w'), ensure_ascii=False)


if __name__ == '__main__':
    main()
