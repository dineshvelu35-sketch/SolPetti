import json, sys
from common import nfc, has_tamil, clean_ws

SRC = "/tmp/open-tamil-test/solthiruthi/data/parallel_dictionary.json"


def main():
    rows = []
    with open(SRC, encoding='utf-8') as f:
        d = json.load(f)
    skipped = 0
    for en, ta in d.items():
        en = clean_ws(en)
        ta = nfc(clean_ws(ta))
        if not en or not ta:
            continue
        if not has_tamil(ta):
            skipped += 1
            continue  # untranslated passthrough entry
        rows.append({
            'headword': en, 'lang': 'en', 'transliteration': None, 'pos': None,
            'meaning_en': None, 'meaning_ta': ta, 'example_en': None, 'example_ta': None,
            'source': 'open_tamil',
        })
    print(f"Open-Tamil: {len(d)} raw pairs, skipped {skipped} untranslated -> {len(rows)} rows", file=sys.stderr)
    return rows


if __name__ == '__main__':
    rows = main()
    preview = '--preview' in sys.argv
    out = rows[:15] if preview else rows
    for r in out:
        print(json.dumps(r, ensure_ascii=False))
    print(f"TOTAL: {len(rows)}", file=sys.stderr)
