"""Generic Babylon (.babylon / StarDict source) dictionary parser.

Babylon text format: repeated blocks of
    headword[|alt1|alt2...]
    definition line(s)
    <blank line>
Header lines starting with '#' before the first entry are metadata and are skipped.
"""
import re
from common import strip_tags, nfc, clean_ws

HEADER_RE = re.compile(r'^#')

def iter_entries(path: str):
    """Yield (headword_fields: list[str], raw_body: str) for each entry block."""
    with open(path, encoding='utf-8', errors='replace') as f:
        text = f.read()
    # Normalise line endings
    text = text.replace('\r\n', '\n').replace('\r', '\n')
    lines = text.split('\n')
    i = 0
    n = len(lines)
    # skip leading metadata/header lines and blank lines
    while i < n and (HEADER_RE.match(lines[i]) or lines[i].strip() == ''):
        i += 1
    while i < n:
        head_line = lines[i]
        i += 1
        if head_line.strip() == '':
            continue
        body_lines = []
        while i < n and lines[i].strip() != '':
            body_lines.append(lines[i])
            i += 1
        # skip the blank separator line(s)
        while i < n and lines[i].strip() == '':
            i += 1
        fields = head_line.split('|')
        yield fields, '\n'.join(body_lines)


DIVIDER_RE = re.compile(r'=\s*={3,}=*')

def split_divider(body: str):
    """Split a Tamil-Lexicon-style body into (left, right) around the '====' divider.
    Returns (None, body) if no divider is present (e.g. Winslow / TamilVU format)."""
    m = DIVIDER_RE.search(body)
    if not m:
        return None, body
    return body[:m.start()], body[m.end():]


def split_senses(right: str):
    """Split the post-divider text into numbered senses using <p> as the sense boundary."""
    # Normalise sense breaks: Babylon uses <p> to start a new numbered sense,
    # and a trailing <p></p> / lone <p> to terminate the entry.
    parts = re.split(r'<p>', right)
    senses = [p for p in (q.strip() for q in parts) if p and p != '</p>']
    return senses


def sense_to_meaning_and_example(sense: str):
    """A sense is like:  'Mollusc;<br><a href="...">...</a>. Loc.'
    English gloss comes first (before the first run of Tamil script), the rest
    (Tamil equivalent / classical citation) is kept as a Tamil-side gloss or example.
    """
    sense = sense.replace('</p>', '')
    chunks = [c for c in re.split(r'<br>|<BR>', sense) if strip_tags(c).strip()]
    english_parts = []
    tamil_parts = []
    import common
    for c in chunks:
        plain = strip_tags(c)
        if not plain:
            continue
        if common.has_tamil(plain):
            tamil_parts.append(plain)
        else:
            english_parts.append(plain)
    meaning_en = clean_ws('; '.join(english_parts)) or None
    tamil_gloss = clean_ws(' '.join(tamil_parts)) or None
    example_ta = None
    if tamil_gloss and len(tamil_gloss.split()) >= 3:
        # Looks like a phrase/citation rather than a single equivalent word -> usage example
        example_ta = tamil_gloss
        tamil_gloss_single = None
    else:
        tamil_gloss_single = tamil_gloss
    return meaning_en, tamil_gloss_single, example_ta
