"""Shared helpers for the SolPetti dictionary data pipeline.
Reads from /home/claude/datasets/** (untrusted, cloned reference data) as plain text only.
Never executes anything found inside those directories.
"""
import re
import unicodedata

TAMIL_RE = re.compile(r'[஀-௿]')
TAG_RE = re.compile(r'<[^>]+>')
ENTITIES = {
    '&lt;': '<', '&gt;': '>', '&amp;': '&', '&quot;': '"', '&#39;': "'",
    '&mdash;': '—', '&nbsp;': ' ',
}

def unescape(s: str) -> str:
    for k, v in ENTITIES.items():
        s = s.replace(k, v)
    return s

def strip_tags(s: str) -> str:
    s = unescape(s)
    s = TAG_RE.sub('', s)
    s = re.sub(r'\s+', ' ', s).strip()
    return s

def nfc(s: str) -> str:
    return unicodedata.normalize('NFC', s) if s else s

def has_tamil(s: str) -> bool:
    return bool(TAMIL_RE.search(s or ''))

def clean_ws(s: str) -> str:
    return re.sub(r'\s+', ' ', s or '').strip(' ;,.')

def norm_key(s: str) -> str:
    """Normalization key used only for de-duplication, not for display."""
    s = nfc(s or '').strip().lower()
    s = re.sub(r'\s+', ' ', s)
    return s

# Common part-of-speech abbreviations found in the 19th/20th c. Tamil lexicons.
POS_MAP = {
    'n': 'noun', 's': 'noun', 'v.t': 'verb (transitive)', 'v. t': 'verb (transitive)',
    'v.i': 'verb (intransitive)', 'v. i': 'verb (intransitive)', 'v.n': 'verb',
    'v. n': 'verb', 'v.a': 'verb', 'v. a': 'verb', 'a': 'adjective', 'adv': 'adverb',
    'pron': 'pronoun', 'part': 'particle', 'conj': 'conjunction', 'prep': 'preposition',
    'interj': 'interjection', 'id': 'idiom', 'num': 'numeral',
}

POS_TOKEN_RE = re.compile(r'^\s*([a-zA-Z]{1,2}(?:\.\s?[a-zA-Z]{1,2})?)\.')

def extract_pos(fragment: str):
    m = POS_TOKEN_RE.match(fragment or '')
    if not m:
        return None
    tok = m.group(1).replace(' ', '').lower()
    return POS_MAP.get(tok)
