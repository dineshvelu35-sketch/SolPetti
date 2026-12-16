import json, re, sys
from parse_babylon import iter_entries, split_divider, split_senses, sense_to_meaning_and_example
from common import strip_tags, nfc, clean_ws, extract_pos, has_tamil

SRC = "/home/claude/datasets/stardict-tamil/ta-head/en-entries/tamil_lexicon_decorated/tamil_lexicon/tamil_lexicon.babylon"

SUFFIX_RE = re.compile(r'_\d+.*$')

def pick_headword_translit(fields):
    tamil_fields = [f for f in fields if has_tamil(f)]
    if tamil_fields:
        headword = SUFFIX_RE.sub('', tamil_fields[0])
    else:
        headword = SUFFIX_RE.sub('', fields[0]) if fields else ''
    translit_candidates = [f for f in fields if f and not has_tamil(f) and f != headword]
    translit = translit_candidates[-1] if translit_candidates else None
    return nfc(headword), (nfc(translit) if translit else None)

LEAD_NUM_RE = re.compile(r'^\d+\.?\s*')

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
        headword, translit = pick_headword_translit(fields)
        if not headword:
            continue
        left, right = split_divider(body)
        pos = None
        if left:
            segs = [s for s in re.split(r'<br>|<BR>', left) if strip_tags(s).strip()]
            # segment 0 = pronunciation echo, segment 1 (if any) = "n. &lt;etymology." etc.
            for seg in segs[1:2] or segs[:1]:
                plain = strip_tags(seg)
                pos = extract_pos(plain)
                if pos:
                    break
        senses = split_senses(right) if right else []
        for sense in senses:
            meaning_en, meaning_ta, example_ta = sense_to_meaning_and_example(sense)
            if meaning_en:
                meaning_en = LEAD_NUM_RE.sub('', meaning_en).strip()
                meaning_en = meaning_en[:1].upper() + meaning_en[1:] if meaning_en else meaning_en
            if not meaning_en and not meaning_ta:
                continue
            key = (headword, 'ta', (meaning_en or meaning_ta or '')[:120])
            if key in seen:
                continue
            seen.add(key)
            rows.append({
                'headword': headword,
                'lang': 'ta',
                'transliteration': translit,
                'pos': pos,
                'meaning_en': meaning_en,
                'meaning_ta': meaning_ta,
                'example_en': None,
                'example_ta': example_ta,
                'source': 'tamil_lexicon',
            })
    print(f"Tamil Lexicon: parsed {n_entries} raw entries -> {len(rows)} sense rows", file=sys.stderr)
    return rows

if __name__ == '__main__':
    limit = int(sys.argv[1]) if len(sys.argv) > 1 else None
    preview = '--preview' in sys.argv
    rows = main(limit)
    out = rows[:15] if preview else rows
    for r in out:
        print(json.dumps(r, ensure_ascii=False))
    print(f"TOTAL: {len(rows)}", file=sys.stderr)
