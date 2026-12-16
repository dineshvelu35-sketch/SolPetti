import json, sys
from collections import Counter
from common import nfc, norm_key

FILES = [
    ('out_tamil_lexicon.jsonl', 'tamil_lexicon'),
    ('out_winslow.jsonl', 'winslow'),
    ('out_open_tamil.jsonl', 'open_tamil'),
    ('out_tamilvu_en.jsonl', 'tamilvu_en'),
    ('out_tamil_mono.jsonl', 'tamilvu_mono'),
]

MAX_LEN = 2000


def load(fn):
    rows = []
    with open(fn, encoding='utf-8') as f:
        for line in f:
            line = line.strip()
            if not line:
                continue
            rows.append(json.loads(line))
    return rows


def main():
    all_rows = []
    for fn, _ in FILES:
        all_rows.extend(load(fn))

    seen = set()
    final = []
    for r in all_rows:
        headword = nfc(r['headword']).strip()
        if not headword:
            continue
        meaning = (r.get('meaning_en') or r.get('meaning_ta') or '')[:150]
        key = (norm_key(headword), r['lang'], norm_key(meaning))
        if key in seen:
            continue
        seen.add(key)
        for f in ('meaning_en', 'meaning_ta', 'example_en', 'example_ta'):
            if r.get(f) and len(r[f]) > MAX_LEN:
                r[f] = r[f][:MAX_LEN]
        r['headword'] = headword
        final.append(r)

    for i, r in enumerate(final, start=1):
        r['id'] = i

    # stats
    by_source = Counter(r['source'] for r in final)
    by_lang = Counter(r['lang'] for r in final)
    unique_headwords = set()
    unique_headwords_ta = set()
    unique_headwords_en = set()
    for r in final:
        k = (norm_key(r['headword']), r['lang'])
        unique_headwords.add(k)
        if r['lang'] == 'ta':
            unique_headwords_ta.add(norm_key(r['headword']))
        else:
            unique_headwords_en.add(norm_key(r['headword']))
    with_pos = sum(1 for r in final if r.get('pos'))
    with_example = sum(1 for r in final if r.get('example_en') or r.get('example_ta'))
    with_translit = sum(1 for r in final if r.get('transliteration'))

    stats = {
        'total_rows': len(final),
        'unique_headword_lang_pairs': len(unique_headwords),
        'unique_tamil_headwords': len(unique_headwords_ta),
        'unique_english_headwords': len(unique_headwords_en),
        'rows_by_source': dict(by_source),
        'rows_by_lang': dict(by_lang),
        'rows_with_pos': with_pos,
        'rows_with_example': with_example,
        'rows_with_transliteration': with_translit,
    }
    print(json.dumps(stats, indent=2, ensure_ascii=False), file=sys.stderr)

    with open('final_dictionary.jsonl', 'w', encoding='utf-8') as f:
        for r in final:
            f.write(json.dumps(r, ensure_ascii=False) + '\n')
    with open('final_stats.json', 'w', encoding='utf-8') as f:
        json.dump(stats, f, indent=2, ensure_ascii=False)
    return stats


if __name__ == '__main__':
    main()
