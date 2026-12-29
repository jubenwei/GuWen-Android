# SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0
# Copyright (c) 2026 jubenwei
"""Check the offline reader and the PPT question bank. Uses Python 3 only."""
from collections import Counter
import json
from pathlib import Path
from unicodedata import category

ASSETS = Path(__file__).resolve().parents[1] / 'app/src/main/assets'


def read(name):
    return json.loads((ASSETS / name).read_text(encoding='utf-8-sig'))


def clean(text):
    return ''.join(c for c in text if not c.isspace() and category(c)[0] not in 'PZ')


def check(ok, message):
    if not ok:
        raise ValueError(message)


def main():
    library = read('library.json')
    deck = read('deck.json')['works']
    check(len(deck) == len(library) == 123, 'Incomplete library')
    # Work indices are used in on-device progress keys. Preserve the five legacy slots.
    legacy = [6, 56, 85, 90, 110]
    order = legacy + [i for i in range(len(deck)) if i not in legacy]
    sizes, counts = Counter(), Counter()
    seen = set()
    line_count = practices = shared = quiz_count = 0
    number = 1
    for i, paper in enumerate(deck):
        work = library[order.index(i)]
        name, term = work['name'], work['term']
        check((term, name) not in seen, name)
        seen.add((term, name))
        check((term, name) == (paper['term'], paper['name']), 'Work ID mismatch ' + name)
        check(all(work[k].strip() for k in ('time', 'by', 'intro', 'notes', 'unit')), name)
        check(paper['items'] and work['lines'], name)
        sizes[term] += 1
        p = 0
        for line in work['lines']:
            label = name + ' ' + line['a']
            check(set(line) == {'p', 'a', 't', 'k', 'py'}, label)
            check(0 < line['p'] and line['p'] in (p, p+1), label)
            p = line['p']
            check(all(line[k].strip() for k in ('a', 't', 'k')), label)
            check(len(line['py']) == len(line['a'].encode('utf-16-le')) // 2, label)
            for char, syllable in zip(line['a'], line['py']):
                if category(char) == 'Lo':
                    check(syllable.strip() and char != syllable, label)
            line_count += 1
        if work['unit'] in ('片', '序片'):
            check(p == (2 if work['unit'] == '片' else 3), name)
        practices += p + 1 if p > 1 else 1
        raw = clean(''.join(l['a'] for l in work['lines']))
        extra = [(q, a) for group, q, a in work['quiz']]
        quiz_count += len(extra)
        for item in paper['items']:
            check(item['no'] == number and item['page'] >= 4, name)
            check(all(item[k].strip() for k in ('q', 'a', 'blank')), name)
            check(clean(item['a']) in raw, f"{number} {name} {item['a']}")
            pair = (item['q'], item['a'])
            if pair in extra:
                extra.remove(pair)
                shared += 1
            counts[term] += 1
            number += 1
    check([sizes[i] for i in range(1, 7)] == [19, 18, 27, 21, 23, 15], sizes)
    check([counts[i] for i in range(1, 7)] == [68, 64, 102, 89, 116, 61], counts)
    check((shared, quiz_count) == (39, 87), 'Legacy questions changed')
    check([m[0] for m in read('models.json')] == ['rec.onnx', 'det.onnx'], 'OCR models')
    print(f'OK: {len(seen)} works, {line_count} translations, {number-1} PPT answers, '
          f'{quiz_count} extra questions ({shared} shared), {practices} passages incl. full texts')


if __name__ == '__main__':
    main()
