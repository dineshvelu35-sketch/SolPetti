import json, sqlite3, sys, unicodedata, os

SRC = "final_dictionary.jsonl"
DB_PATH = "solpetti_dictionary.db"

SCHEMA = """
PRAGMA journal_mode=DELETE;
CREATE TABLE word (
  id INTEGER PRIMARY KEY,
  headword TEXT NOT NULL,
  lang TEXT NOT NULL,
  transliteration TEXT,
  pos TEXT,
  meaning_en TEXT,
  meaning_ta TEXT,
  example_en TEXT,
  example_ta TEXT,
  source TEXT NOT NULL,
  search_key TEXT NOT NULL
);
CREATE INDEX idx_word_headword ON word(headword COLLATE NOCASE);
CREATE INDEX idx_word_lang ON word(lang);
CREATE INDEX idx_word_search_key ON word(search_key);
CREATE VIRTUAL TABLE word_fts USING fts4(headword, transliteration, meaning_en, meaning_ta, content="", tokenize=unicode61);

CREATE TABLE meta (
  key TEXT PRIMARY KEY,
  value TEXT
);
"""


def fold(s: str) -> str:
    if not s:
        return ''
    s = unicodedata.normalize('NFD', s)
    s = ''.join(c for c in s if not unicodedata.combining(c))
    return s.lower()


def main():
    if os.path.exists(DB_PATH):
        os.remove(DB_PATH)
    con = sqlite3.connect(DB_PATH)
    con.executescript(SCHEMA)
    cur = con.cursor()

    n = 0
    with open(SRC, encoding='utf-8') as f:
        for line in f:
            r = json.loads(line)
            translit = r.get('transliteration')
            search_key = fold(translit) if translit else fold(r['headword'])
            cur.execute(
                "INSERT INTO word (id, headword, lang, transliteration, pos, meaning_en, meaning_ta, "
                "example_en, example_ta, source, search_key) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                (r['id'], r['headword'], r['lang'], translit, r.get('pos'), r.get('meaning_en'),
                 r.get('meaning_ta'), r.get('example_en'), r.get('example_ta'), r['source'], search_key)
            )
            cur.execute(
                "INSERT INTO word_fts(docid, headword, transliteration, meaning_en, meaning_ta) VALUES (?,?,?,?,?)",
                (r['id'], r['headword'], translit or '', r.get('meaning_en') or '', r.get('meaning_ta') or '')
            )
            n += 1
            if n % 50000 == 0:
                print(f"  inserted {n}", file=sys.stderr)
    con.commit()

    stats = json.load(open('final_stats.json', encoding='utf-8'))
    for k, v in {
        'word_count': str(stats['total_rows']),
        'unique_tamil_headwords': str(stats['unique_tamil_headwords']),
        'unique_english_headwords': str(stats['unique_english_headwords']),
        'build_version': '1',
    }.items():
        cur.execute("INSERT INTO meta(key, value) VALUES (?, ?)", (k, v))
    con.commit()

    print("ANALYZE...", file=sys.stderr)
    con.execute("ANALYZE")
    con.commit()
    con.execute("VACUUM")
    con.close()
    print(f"Done. {n} rows written to {DB_PATH}", file=sys.stderr)


if __name__ == '__main__':
    main()
