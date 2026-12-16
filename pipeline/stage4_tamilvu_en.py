import json, re, sys
from parse_babylon import iter_entries
from common import strip_tags, nfc, clean_ws, extract_pos, has_tamil

SRC = "/home/claude/datasets/stardict-tamil/en-head/english-tamizh_dictionary_tamilvu/english-tamizh_dictionary_tamilvu.babylon"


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
        headword = clean_ws(fields[0])
        if not headword or has_tamil(headword):
            continue
        segs = [strip_tags(s) for s in re.split(r'<br>|<BR>', body) if strip_tags(s).strip()]
        if not segs:
            continue
        pos = None
        meaning_segs = segs
        pos_guess = extract_pos(segs[0] + '.') if segs else None
        if pos_guess:
            pos = pos_guess
            meaning_segs = segs[1:] or []
        meaning_ta = clean_ws('; '.join(s for s in meaning_segs if has_tamil(s))) or None
        if not meaning_ta:
            # whole first segment might itself be the Tamil meaning with no POS tag
            meaning_ta = clean_ws('; '.join(segs)) or None
            if meaning_ta and not has_tamil(meaning_ta):
                continue
        if not meaning_ta:
            continue
        key = (headword.lower(), 'en', meaning_ta[:120])
        if key in seen:
            continue
        seen.add(key)
        rows.append({
            'headword': headword, 'lang': 'en', 'transliteration': None, 'pos': pos,
            'meaning_en': None, 'meaning_ta': meaning_ta, 'example_en': None, 'example_ta': None,
            'source': 'tamilvu_en',
        })
    print(f"TamilVU en->ta: parsed {n_entries} raw entries -> {len(rows)} rows", file=sys.stderr)
    return rows


if __name__ == '__main__':
    limit = int(sys.argv[1]) if len(sys.argv) > 1 and sys.argv[1].isdigit() else None
    preview = '--preview' in sys.argv
    rows = main(limit)
    out = rows[:20] if preview else rows
    for r in out:
        print(json.dumps(r, ensure_ascii=False))
    print(f"TOTAL: {len(rows)}", file=sys.stderr)
