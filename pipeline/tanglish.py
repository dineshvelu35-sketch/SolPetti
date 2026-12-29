"""Tamil -> Latin transliteration and the Tanglish "sound key" used for search.

sound_key() MUST stay identical to TanglishMapper.soundKey() in the app
(app/src/main/kotlin/com/solpetti/app/domain/search/TextFolding.kt). Both are tested on
the same examples (tests/test_tanglish.py and TextFoldingTest.kt).
"""
import re
import unicodedata

CONSONANTS = {
    'க': 'k', 'ங': 'ṅ', 'ச': 'c', 'ஞ': 'ñ', 'ட': 'ṭ', 'ண': 'ṇ', 'த': 't', 'ந': 'n',
    'ப': 'p', 'ம': 'm', 'ய': 'y', 'ர': 'r', 'ல': 'l', 'வ': 'v', 'ழ': 'ḻ', 'ள': 'ḷ',
    'ற': 'ṟ', 'ன': 'ṉ', 'ஜ': 'j', 'ஷ': 'ṣ', 'ஸ': 's', 'ஹ': 'h', 'ஶ': 'ś',
}
VOWELS = {
    'அ': 'a', 'ஆ': 'ā', 'இ': 'i', 'ஈ': 'ī', 'உ': 'u', 'ஊ': 'ū', 'எ': 'e', 'ஏ': 'ē',
    'ஐ': 'ai', 'ஒ': 'o', 'ஓ': 'ō', 'ஔ': 'au', 'ஃ': 'ḵ',
}
SIGNS = {
    'ா': 'ā', 'ி': 'i', 'ீ': 'ī', 'ு': 'u', 'ூ': 'ū', 'ெ': 'e', 'ே': 'ē', 'ை': 'ai',
    'ொ': 'o', 'ோ': 'ō', 'ௌ': 'au',
}
VIRAMA = '்'


def tamil_to_latin(text: str) -> str:
    """ISO 15919-style romanisation, matching the style already in the dictionary."""
    out = []
    chars = list(unicodedata.normalize('NFC', text))
    i = 0
    while i < len(chars):
        ch = chars[i]
        if ch in CONSONANTS:
            out.append(CONSONANTS[ch])
            nxt = chars[i + 1] if i + 1 < len(chars) else ''
            if nxt == VIRAMA:
                i += 1
            elif nxt in SIGNS:
                out.append(SIGNS[nxt])
                i += 1
            else:
                out.append('a')
        elif ch in VOWELS:
            out.append(VOWELS[ch])
        elif ch in SIGNS or ch == VIRAMA:
            pass  # stray sign
        else:
            out.append(ch)
        i += 1
    return ''.join(out)


def fold(s: str) -> str:
    if not s:
        return ''
    s = unicodedata.normalize('NFD', s)
    return ''.join(c for c in s if not unicodedata.combining(c)).lower()


_DIGRAPHS = [('zh', 'l'), ('th', 't'), ('dh', 't'), ('kh', 'k'), ('gh', 'k'), ('ch', 'c'),
             ('sh', 's'), ('ph', 'p'), ('bh', 'p'), ('jh', 'j')]
_SINGLES = str.maketrans({'z': 'l', 'd': 't', 'b': 'p', 'g': 'k', 'c': 's', 'w': 'v', 'f': 'p', 'q': 'k'})


def sound_key(latin: str) -> str:
    """Spelling-tolerant key: 'madikanini', 'nadigar', 'thanneer' match the dictionary's
    romanisation (maṭikkaṇiṉi, naṭikar, taṇṇīr)."""
    s = re.sub('[^a-z]', '', fold(latin))
    s = s.replace('ee', 'i').replace('oo', 'u')
    for a, b in _DIGRAPHS:
        s = s.replace(a, b)
    s = s.translate(_SINGLES).replace('x', 'ks')
    s = s.replace('tr', 'r')
    return re.sub(r'(.)\1+', r'\1', s)
