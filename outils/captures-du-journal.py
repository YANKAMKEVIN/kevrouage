#!/usr/bin/env python3
"""Reconstruit les captures d'écran copiées dans un journal de la CI (travail « Captures dans le journal »).

    gh api repos/yankamkevin/kevrouage/actions/jobs/<id>/logs > journal.txt
    python3 outils/captures-du-journal.py journal.txt dossier/   # écrit dossier/<écran>.jpg

Le test ScreenCapturesTest, lancé avec CAPTURES_JOURNAL=1, imprime chaque image en JPEG base64 par
tranches (« CAPTURE|<écran>|<n°>|<tranche> »), suivies de « CAPTURE-FIN|<écran> ».
"""

import base64
import collections
import os
import re
import sys

LIGNE = re.compile(r"CAPTURE\|([^|]+)\|(\d+)\|([A-Za-z0-9+/=]+)")


def main() -> None:
    journal, sortie = sys.argv[1], sys.argv[2]
    tranches: dict[str, dict[int, str]] = collections.defaultdict(dict)
    with open(journal, encoding="utf-8", errors="replace") as f:
        for ligne in f:
            m = LIGNE.search(ligne)
            if m:
                tranches[m.group(1)][int(m.group(2))] = m.group(3)
    os.makedirs(sortie, exist_ok=True)
    for nom, parts in sorted(tranches.items()):
        if sorted(parts) != list(range(len(parts))):
            print(f"{nom} : tranches manquantes, ignorée", file=sys.stderr)
            continue
        donnees = base64.b64decode("".join(parts[i] for i in range(len(parts))))
        with open(os.path.join(sortie, f"{nom}.jpg"), "wb") as f:
            f.write(donnees)
        print(f"{nom}.jpg ({len(donnees) // 1024} Ko)")


if __name__ == "__main__":
    main()
