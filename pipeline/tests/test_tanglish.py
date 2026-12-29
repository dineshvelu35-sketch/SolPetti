import os, sys, unittest
sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..'))
from tanglish import sound_key, tamil_to_latin, fold

# Same cases as TextFoldingTest.kt (soundKey), keep both in sync.
CASES = [
    ('madikanini', 'மடிக்கணினி'), ('nadigar', 'நடிகர்'), ('thanneer', 'தண்ணீர்'),
    ('saappadu', 'சாப்பாடு'), ('vanakkam', 'வணக்கம்'), ('pazham', 'பழம்'),
    ('chennai', 'சென்னை'), ('nandri', 'நன்றி'), ('kaatru', 'காற்று'), ('kanini', 'கணினி'),
]

class T(unittest.TestCase):
    def test_translit(self):
        self.assertEqual(tamil_to_latin('மடிக்கணினி'), 'maṭikkaṇiṉi')
        self.assertEqual(tamil_to_latin('நடிகர்'), 'naṭikar')
        self.assertEqual(tamil_to_latin('தண்ணீர்'), 'taṇṇīr')
        self.assertEqual(tamil_to_latin('சென்னை'), 'ceṉṉai')
        self.assertEqual(tamil_to_latin('ஔவை'), 'auvai')

    def test_tanglish_matches_romanisation(self):
        for typed, tamil in CASES:
            self.assertEqual(sound_key(typed), sound_key(tamil_to_latin(tamil)), (typed, tamil))

unittest.main(verbosity=1)
