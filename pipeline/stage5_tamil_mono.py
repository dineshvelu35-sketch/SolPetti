import json, glob, sys
from common import nfc, clean_ws, has_tamil

GLOB = "/home/claude/datasets/tamildictionary/json/v*.json"


def main():
    rows = []
    seen = set()
    files = sorted(glob.glob(GLOB))
    for fn in files:
        with open(fn, encoding='utf-8') as f:
            d = json.load(f)
        for headword, meaning in d.items():
            headword = nfc(clean_ws(headword))
            meaning = nfc(clean_ws(meaning))
            if not headword or not meaning or not has_tamil(headword):
                continue
            key = (headword, 'ta', meaning[:120])
            if key in seen:
                continue
            seen.add(key)
            rows.append({
                'headword': headword, 'lang': 'ta', 'transliteration': None, 'pos': None,
                'meaning_en': None, 'meaning_ta': meaning, 'example_en': None, 'example_ta': None,
                'source': 'tamilvu_mono',
            })
    print(f"Tamil-Tamil monolingual: {len(files)} files -> {len(rows)} rows", file=sys.stderr)
    return rows


if __name__ == '__main__':
    rows = main()
    preview = '--preview' in sys.argv
    out = rows[:15] if preview else rows
    for r in out:
        print(json.dumps(r, ensure_ascii=False))
    print(f"TOTAL: {len(rows)}", file=sys.stderr)
