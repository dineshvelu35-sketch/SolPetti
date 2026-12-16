# Dictionary build pipeline

These scripts turn the raw source dictionaries into the single SQLite file shipped at
`app/src/main/assets/solpetti_dictionary.db.gz`. They are **not** part of the Android app and
run once, offline, at build/data-prep time - never inside the app itself.

They are included here for transparency and reproducibility, not to be run as-is in CI: the raw
source dictionary files they read (`tamil_lexicon.babylon`, `winslow.babylon`,
`parallel_dictionary.json`, the TamilVU babylon file, and the rprabhu/TamilDictionary JSON
files) are large, separately licensed files that aren't vendored into this repository. See the
top-level README's "Dataset & licensing" section for exactly which upstream repository each
stage reads from and under what license.

Pipeline order:

1. `stage1_tamil_lexicon.py`, `stage2_winslow.py`, `stage4_tamilvu_en.py` - parse Babylon-format
   (`.babylon`) dictionary files using the shared `parse_babylon.py`/`common.py` helpers.
2. `stage3_open_tamil.py` - parses Open-Tamil's `parallel_dictionary.json`.
3. `stage5_tamil_mono.py` - parses rprabhu/TamilDictionary's JSON files.
4. `stage6_merge.py` - merges all five sources, normalises Unicode (NFC), deduplicates on
   `(headword, language, meaning)`, and writes `final_dictionary.jsonl` + `final_stats.json`
   (the latter is included here - it's the source of the counts quoted in the main README).
5. `stage8_build_db.py` - builds the final indexed SQLite file (`word` table + `word_fts` FTS4
   virtual table + `meta` table), which is then gzip-compressed for the app bundle.

Run with plain `python3` (needs only the standard library - `sqlite3`, `json`, `re`, `html`,
`unicodedata`). No network access or extra packages are required to *run* the pipeline, only to
*fetch* its inputs.
