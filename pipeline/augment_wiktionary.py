"""Adds everyday words with simple meanings from Wiktionary to the bundled dictionary, and
the columns the app uses to rank simple meanings first and to match Tanglish spellings.

Inputs (downloaded by .github/workflows/dictionary.yml, never committed):
  --tamil   kaikki.org Tamil entries (JSONL, English Wiktionary, CC BY-SA 4.0)
  --trans   English entries that have Tamil translations (JSONL, filtered from the
            kaikki raw dump: each line is an English entry with a "translations" list)
  --db      the SQLite dictionary to update in place

Adds:
  rank      1 = Wiktionary (short, everyday glosses), 2 = Wiktionary translations,
            3 = Open-Tamil / TamilVU English, 5 = Winslow, 6 = Tamil Lexicon, 7 = Tamil-only
  sound_key Tanglish-tolerant key for Tamil rows (see tanglish.py)
Nothing is invented: every new row is a Wiktionary entry or translation, stored as found.
"""
import argparse
import os
import sys
import gzip
import json
import re
import sqlite3
import unicodedata
from collections import OrderedDict, defaultdict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from tanglish import fold, sound_key, tamil_to_latin

SOURCE_RANK = {
    'wiktionary': 1, 'wikt_trans': 2, 'open_tamil': 3, 'tamilvu_en': 3,
    'winslow': 5, 'tamil_lexicon': 6, 'tamilvu_mono': 7,
}
SKIP_POS = {'character', 'symbol', 'suffix', 'prefix', 'infix', 'affix', 'romanization',
            'punct', 'abbrev', 'name'}
KEEP_EN_POS = {'noun', 'verb', 'adj', 'adv', 'pron', 'num', 'intj', 'phrase', 'prep', 'conj'}
TAMIL_RE = re.compile('[\u0B80-\u0BFF]')
WORD_RE = re.compile('^[\u0B80-\u0BFF]+( [\u0B80-\u0BFF]+)?$')


def nfc(s):
    return unicodedata.normalize('NFC', s).strip() if s else s


def opener(path):
    return gzip.open(path, 'rt', encoding='utf-8') if path.endswith('.gz') else open(path, encoding='utf-8')


def clean_gloss(g):
    g = re.sub(r'\s+', ' ', g).strip().rstrip('.')
    return g


def romanization(entry):
    for f in entry.get('forms') or []:
        if 'romanization' in (f.get('tags') or []) and f.get('form'):
            return f['form']
    for h in entry.get('head_templates') or []:
        m = re.search(r'\(([^()]+)\)', h.get('expansion') or '')
        if m and not TAMIL_RE.search(m.group(1)):
            return m.group(1).split(',')[0].strip()
    return None


def wiktionary_tamil_rows(path):
    """One row per Tamil headword + part of speech, with up to 3 short glosses."""
    rows = OrderedDict()
    with opener(path) as f:
        for line in f:
            try:
                e = json.loads(line)
            except ValueError:
                continue
            if e.get('lang_code') != 'ta':
                continue
            word = nfc(e.get('word') or '')
            pos = e.get('pos') or ''
            if not WORD_RE.match(word) or pos in SKIP_POS:
                continue
            glosses, ex_ta, ex_en = [], None, None
            for s in e.get('senses') or []:
                tags = set(s.get('tags') or [])
                if s.get('form_of') or s.get('alt_of') or 'form-of' in tags or 'alt-of' in tags:
                    continue
                if tags & {'archaic', 'obsolete', 'rare'}:
                    continue
                for g in s.get('glosses') or []:
                    g = clean_gloss(g)
                    if g and len(g) <= 120 and g not in glosses:
                        glosses.append(g)
                for ex in s.get('examples') or []:
                    t = nfc(ex.get('text') or '')
                    if ex_ta is None and TAMIL_RE.search(t) and len(t) <= 160:
                        ex_ta = t
                        ex_en = (ex.get('english') or ex.get('translation') or '').strip() or None
            if not glosses:
                continue
            key = (word, pos)
            if key in rows:
                old = rows[key]
                old['meaning_en'] = '; '.join(OrderedDict.fromkeys(old['meaning_en'].split('; ') + glosses).keys())
                continue
            rows[key] = {
                'headword': word, 'lang': 'ta', 'pos': pos,
                'transliteration': romanization(e) or tamil_to_latin(word),
                'meaning_en': '; '.join(glosses[:3]), 'meaning_ta': None,
                'example_en': ex_en, 'example_ta': ex_ta, 'source': 'wiktionary',
            }
    return list(rows.values())


def translation_rows(path):
    """English words with their common Tamil translations, and the reverse direction."""
    en = OrderedDict()                      # (english, pos) -> {sense, tamil words}
    roman = {}
    with opener(path) as f:
        for line in f:
            try:
                e = json.loads(line)
            except ValueError:
                continue
            if e.get('lang_code') != 'en':
                continue
            word = (e.get('word') or '').strip()
            pos = e.get('pos') or ''
            if not re.match(r"^[A-Za-z][A-Za-z '\-]{0,30}$", word) or pos not in KEEP_EN_POS:
                continue
            first_gloss = None
            for s in e.get('senses') or []:
                if s.get('glosses') and not s.get('form_of'):
                    first_gloss = clean_gloss(s['glosses'][0])
                    break
            trans = list(e.get('translations') or [])
            for s in e.get('senses') or []:
                trans += s.get('translations') or []
            for t in trans:
                if t.get('code') != 'ta' and t.get('lang') != 'Tamil':
                    continue
                ta = nfc(t.get('word') or '')
                if not WORD_RE.match(ta):
                    continue
                key = (word.lower(), pos)
                item = en.setdefault(key, {'word': word, 'pos': pos, 'sense': t.get('sense') or first_gloss, 'ta': []})
                if ta not in item['ta']:
                    item['ta'].append(ta)
                if t.get('roman'):
                    roman.setdefault(ta, t['roman'])
    en_rows, ta_rows = [], defaultdict(list)
    for item in en.values():
        sense = clean_gloss(item['sense'] or '')
        en_rows.append({
            'headword': item['word'], 'lang': 'en', 'pos': item['pos'],
            'transliteration': None,
            'meaning_en': sense[:120] or None, 'meaning_ta': ', '.join(item['ta'][:4]),
            'example_en': None, 'example_ta': None, 'source': 'wikt_trans',
        })
        for ta in item['ta'][:4]:
            if item['word'] not in ta_rows[ta]:
                ta_rows[ta].append(item['word'])
    ta_out = [{
        'headword': ta, 'lang': 'ta', 'pos': None,
        'transliteration': roman.get(ta) or tamil_to_latin(ta),
        'meaning_en': ', '.join(words[:4]), 'meaning_ta': None,
        'example_en': None, 'example_ta': None, 'source': 'wikt_trans',
    } for ta, words in ta_rows.items()]
    return en_rows, ta_out


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--db', required=True)
    ap.add_argument('--tamil')
    ap.add_argument('--trans')
    ap.add_argument('--stats', default='augment_stats.json')
    a = ap.parse_args()

    con = sqlite3.connect(a.db)
    cur = con.cursor()
    cols = {r[1] for r in cur.execute('PRAGMA table_info(word)')}
    if 'rank' not in cols:
        cur.execute('ALTER TABLE word ADD COLUMN rank INTEGER NOT NULL DEFAULT 5')
    if 'sound_key' not in cols:
        cur.execute('ALTER TABLE word ADD COLUMN sound_key TEXT')
    # Re-runs replace earlier Wiktionary rows instead of piling up duplicates.
    old_ids = [r[0] for r in cur.execute("SELECT id FROM word WHERE source IN ('wiktionary','wikt_trans')")]
    if old_ids:
        cur.execute("DELETE FROM word WHERE source IN ('wiktionary','wikt_trans')")

    for src, rank in SOURCE_RANK.items():
        cur.execute('UPDATE word SET rank = ? WHERE source = ?', (rank, src))

    # Romanise Tamil rows that had none, so they're searchable by Tanglish too.
    filled = 0
    for rid, hw in cur.execute("SELECT id, headword FROM word WHERE lang='ta' AND (transliteration IS NULL OR transliteration='')").fetchall():
        tr = tamil_to_latin(hw)
        cur.execute('UPDATE word SET transliteration=?, search_key=? WHERE id=?', (tr, fold(tr), rid))
        filled += 1

    new_rows = []
    stats = {'filled_transliterations': filled}
    if a.tamil:
        rows = wiktionary_tamil_rows(a.tamil)
        stats['wiktionary_tamil'] = len(rows)
        new_rows += rows
    if a.trans:
        en_rows, ta_rows = translation_rows(a.trans)
        have = {r['headword'] for r in new_rows if r['lang'] == 'ta'}
        ta_rows = [r for r in ta_rows if r['headword'] not in have]
        stats['translation_english'] = len(en_rows)
        stats['translation_tamil_new'] = len(ta_rows)
        new_rows += en_rows + ta_rows

    next_id = (cur.execute('SELECT MAX(id) FROM word').fetchone()[0] or 0) + 1
    if old_ids:
        next_id = max(next_id, max(old_ids) + 1)
    for r in new_rows:
        tr = r['transliteration']
        key = fold(tr) if tr else fold(r['headword'])
        cur.execute(
            'INSERT INTO word (id, headword, lang, transliteration, pos, meaning_en, meaning_ta, example_en, '
            'example_ta, source, search_key, rank) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)',
            (next_id, r['headword'], r['lang'], tr, r['pos'], r['meaning_en'], r['meaning_ta'],
             r['example_en'], r['example_ta'], r['source'], key, SOURCE_RANK[r['source']]))
        cur.execute('INSERT INTO word_fts(docid, headword, transliteration, meaning_en, meaning_ta) VALUES (?,?,?,?,?)',
                    (next_id, r['headword'], tr or '', r['meaning_en'] or '', r['meaning_ta'] or ''))
        next_id += 1

    for rid, tr in cur.execute("SELECT id, transliteration FROM word WHERE lang='ta'").fetchall():
        cur.execute('UPDATE word SET sound_key=? WHERE id=?', (sound_key(tr or ''), rid))
    cur.execute('CREATE INDEX IF NOT EXISTS idx_word_sound_key ON word(sound_key)')

    q = lambda sql: cur.execute(sql).fetchone()[0]
    meta = {
        'word_count': q('SELECT COUNT(*) FROM word'),
        'unique_tamil_headwords': q("SELECT COUNT(DISTINCT headword) FROM word WHERE lang='ta'"),
        'unique_english_headwords': q("SELECT COUNT(DISTINCT lower(headword)) FROM word WHERE lang='en'"),
        'simple_meaning_rows': q('SELECT COUNT(*) FROM word WHERE rank <= 2'),
        'build_version': '2',
    }
    for k, v in meta.items():
        cur.execute('INSERT OR REPLACE INTO meta(key, value) VALUES (?, ?)', (k, str(v)))
    stats.update(meta)
    for w in ['நடிகர்', 'மடிக்கணினி', 'கணினி', 'அம்மா', 'சாப்பாடு']:
        stats['check_' + w] = cur.execute(
            'SELECT meaning_en FROM word WHERE headword=? ORDER BY rank LIMIT 1', (w,)).fetchone()
    con.commit()
    cur.execute('ANALYZE')
    con.commit()
    con.execute('VACUUM')
    con.close()
    with open(a.stats, 'w', encoding='utf-8') as f:
        json.dump(stats, f, ensure_ascii=False, indent=2)
    print(json.dumps(stats, ensure_ascii=False, indent=2))


if __name__ == '__main__':
    main()
