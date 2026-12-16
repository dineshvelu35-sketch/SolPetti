import json, re, sys
from parse_babylon import iter_entries
from common import strip_tags, nfc, clean_ws, has_tamil

SRC = "/home/claude/datasets/stardict-tamil/ta-head/en-entries/winslow/winslow.babylon"

POS_WORD_RE = re.compile(r',\s*(v\.\s?[a-z]\.|v\.|s\.|a\.|adv\.|conj\.|prep\.|interj\.|pron\.|part\.|num\.)\s+')
POS_WORD_MAP = {
    'v': 'verb', 'v. n': 'verb', 'v. a': 'verb', 'v. t': 'verb (transitive)',
    'v. i': 'verb (intransitive)', 's': 'noun', 'a': 'adjective', 'adv': 'adverb',
    'conj': 'conjunction', 'prep': 'preposition', 'interj': 'interjection',
    'pron': 'pronoun', 'part': 'particle', 'num': 'numeral',
}
DERIVED_RE = re.compile(r'([஀-௿][஀-௿‌‍]*),\s*(s\.|v\.\s?[a-z]?\.?|a\.|adv\.)\s+')
SENSE_SPLIT_RE = re.compile(r'(?<=[.;])\s+(\d{1,2})\.\s+')


def split_en_ta(text):
    """Split a mixed English+Tamil sentence into (english, tamil_rest)."""
    m = re.search(r'[஀-௿]', text)
    if not m:
        return clean_ws(text), None
    eng = clean_ws(text[:m.start()])
    tam = clean_ws(text[m.start():])
    return (eng or None), (tam or None)


def main(limit=None):
    rows = []
    seen = set()
    n_entries = 0
    for fields, body in iter_entries(SRC):
        n_entries += 1
        if limit and n_entries > limit:
            break
        fields = [f.strip() for f in fields if f.strip()]
        if not fields:
            continue
        headword = nfc(fields[0])
        if not has_tamil(headword):
            continue
        body = clean_ws(body)
        if not body:
            continue
        # transliteration: first latin token right after the repeated headword
        translit = None
        m = re.match(re.escape(headword) + r'\s+([A-Za-zĀ-ſḀ-ỿ̀-ͯ]+)', body)
        if m:
            translit = m.group(1)

        pos_match = POS_WORD_RE.search(body)
        pos = None
        main_text = body
        if pos_match:
            pos = POS_WORD_MAP.get(pos_match.group(1).replace(' ', '').rstrip('.').lower()) or POS_WORD_MAP.get(pos_match.group(1).strip().rstrip('.'))
            main_text = body[pos_match.end():]

        # split numbered senses "...  2. ...  3. ..."
        pieces = SENSE_SPLIT_RE.split(main_text)
        # pieces alternates [text0, num, text1, num, text2, ...]
        sense_texts = [pieces[0]] + pieces[2::2]

        for sense_text in sense_texts:
            # strip trailing source markers like (p.) (w.)
            sense_text = re.sub(r'\(p\.\)|\(w\.\)', '', sense_text)
            # peel off derived sub-entries glued onto the tail
            derived = []
            dm = DERIVED_RE.search(sense_text)
            if dm:
                tail = sense_text[dm.start():]
                sense_text = sense_text[:dm.start()]
                # split tail into derived entries by the same pattern
                for part in DERIVED_RE.split(tail):
                    pass  # handled below via finditer for correctness
                for match in DERIVED_RE.finditer(tail):
                    pass
                derived_matches = list(DERIVED_RE.finditer(tail))
                for i, dmatch in enumerate(derived_matches):
                    dword = nfc(dmatch.group(1))
                    dpos = POS_WORD_MAP.get(dmatch.group(2).rstrip('.'))
                    start = dmatch.end()
                    end = derived_matches[i + 1].start() if i + 1 < len(derived_matches) else len(tail)
                    dtext = tail[start:end]
                    deng, dta = split_en_ta(dtext)
                    if dword and (deng or dta):
                        derived.append({
                            'headword': dword, 'lang': 'ta', 'transliteration': None,
                            'pos': dpos, 'meaning_en': deng, 'meaning_ta': dta,
                            'example_en': None, 'example_ta': None, 'source': 'winslow',
                        })
            eng, tam = split_en_ta(sense_text)
            if eng or tam:
                key = (headword, 'ta', (eng or tam or '')[:120])
                if key not in seen:
                    seen.add(key)
                    rows.append({
                        'headword': headword, 'lang': 'ta', 'transliteration': translit,
                        'pos': pos, 'meaning_en': eng, 'meaning_ta': tam,
                        'example_en': None, 'example_ta': None, 'source': 'winslow',
                    })
            for d in derived:
                key = (d['headword'], 'ta', (d['meaning_en'] or d['meaning_ta'] or '')[:120])
                if key not in seen:
                    seen.add(key)
                    rows.append(d)
    print(f"Winslow: parsed {n_entries} raw entries -> {len(rows)} sense rows", file=sys.stderr)
    return rows


if __name__ == '__main__':
    limit = int(sys.argv[1]) if len(sys.argv) > 1 and sys.argv[1].isdigit() else None
    preview = '--preview' in sys.argv
    rows = main(limit)
    out = rows[:20] if preview else rows
    for r in out:
        print(json.dumps(r, ensure_ascii=False))
    print(f"TOTAL: {len(rows)}", file=sys.stderr)
