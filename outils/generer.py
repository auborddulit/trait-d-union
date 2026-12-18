#!/usr/bin/env python3
"""Fabrique les ressources du pack d'icônes Trait d'Union.

Pour chaque app de sources.json, l'outil :
  1. récupère son dessin au trait branding/arcticons/<dessin>.svg sur GitHub (branche par défaut) ;
  2. le convertit en VectorDrawable Android (res/drawable/<dessin>.xml) ;
  3. l'ajoute à appfilter.xml (quelle icône pour quelle app) et à drawable.xml (liste des icônes).

Une app dont le dessin n'existe pas encore est simplement sautée : son icône arrivera toute seule
à la fabrication suivante. Le dessin du pack lui-même est pris dans ce dépôt.

Les « autres icônes » (apps d'autres éditeurs, absentes d'Arcticons) sont dessinées dans ce dépôt,
sous branding/autres/, et forment une deuxième catégorie du pack.

Utilisation :
    python3 outils/generer.py SORTIE            # télécharge les dessins
    python3 outils/generer.py SORTIE --local D   # prend les dessins dans le dossier D (essais)

SORTIE reçoit res/ et assets/, ajoutés à l'appli par app/build.gradle.kts.
Aucune bibliothèque à installer : seulement Python 3.
"""
import argparse
import hashlib
import json
import re
import sys
import urllib.error
import urllib.request
import xml.etree.ElementTree as ET
from pathlib import Path

RACINE = Path(__file__).resolve().parent.parent
SVG = "{http://www.w3.org/2000/svg}"
# Où chercher le dessin dans le dépôt d'une app, dans l'ordre.
CHEMINS = ["branding/arcticons/{d}.svg", "icon/arcticons/{d}.svg"]
ADRESSE = "https://raw.githubusercontent.com/auborddulit/{depot}/HEAD/{chemin}"


class DessinRefuse(Exception):
    """Le dessin utilise quelque chose que le pack ne sait pas convertir."""


# ----- Lecture des tracés SVG

_JETON = re.compile(r"[MmLlHhVvCcSsQqTtAaZz]|[-+]?(?:\d+\.?\d*|\.\d+)(?:[eE][-+]?\d+)?")
_NB_ARGS = {"M": 2, "L": 2, "H": 1, "V": 1, "C": 6, "S": 4, "Q": 4, "T": 2, "A": 7, "Z": 0}


def _nombre(v):
    s = f"{v:.3f}".rstrip("0").rstrip(".")
    return "0" if s in ("-0", "") else s


def normaliser_trace(d):
    """Réécrit un tracé avec des espaces partout.

    Android lit mal certaines écritures compactes, surtout les drapeaux d'arc collés (« a1 1 0 011 1 »).
    """
    morceaux, pos, cmd, rang = [], 0, None, 0
    while pos < len(d):
        c = d[pos]
        if c in " ,\t\n\r":
            pos += 1
            continue
        if c.isalpha():
            if c.upper() not in _NB_ARGS:
                raise DessinRefuse(f"commande de tracé « {c} » inconnue")
            cmd, rang = c, 0
            morceaux.append(c)
            pos += 1
            continue
        if cmd is None:
            raise DessinRefuse("tracé qui ne commence pas par une commande")
        if cmd in "Aa" and rang % 7 in (3, 4):
            if c not in "01":
                raise DessinRefuse("drapeau d'arc qui n'est ni 0 ni 1")
            morceaux.append(c)
            pos += 1
        else:
            m = _JETON.match(d, pos)
            if not m or m.group(0).isalpha():
                raise DessinRefuse(f"tracé illisible près de « {d[pos:pos + 12]} »")
            morceaux.append(_nombre(float(m.group(0))))
            pos = m.end()
        rang += 1
    return " ".join(morceaux)


# ----- Formes simples → tracés

def _f(e, nom, defaut=0.0):
    v = e.get(nom)
    return float(v) if v is not None else defaut


def forme_en_trace(e):
    tag = e.tag.replace(SVG, "")
    if tag == "path":
        return normaliser_trace(e.get("d", ""))
    if tag == "circle":
        cx, cy, r = _f(e, "cx"), _f(e, "cy"), _f(e, "r")
        return normaliser_trace(f"M{cx + r} {cy}A{r} {r} 0 1 1 {cx - r} {cy}A{r} {r} 0 1 1 {cx + r} {cy}Z")
    if tag == "ellipse":
        cx, cy, rx, ry = _f(e, "cx"), _f(e, "cy"), _f(e, "rx"), _f(e, "ry")
        return normaliser_trace(f"M{cx + rx} {cy}A{rx} {ry} 0 1 1 {cx - rx} {cy}A{rx} {ry} 0 1 1 {cx + rx} {cy}Z")
    if tag == "rect":
        x, y, w, h = _f(e, "x"), _f(e, "y"), _f(e, "width"), _f(e, "height")
        rx = e.get("rx") or e.get("ry")
        r = min(float(rx), w / 2, h / 2) if rx else 0
        if not r:
            return normaliser_trace(f"M{x} {y}H{x + w}V{y + h}H{x}Z")
        return normaliser_trace(
            f"M{x + r} {y}H{x + w - r}A{r} {r} 0 0 1 {x + w} {y + r}V{y + h - r}A{r} {r} 0 0 1 {x + w - r} {y + h}"
            f"H{x + r}A{r} {r} 0 0 1 {x} {y + h - r}V{y + r}A{r} {r} 0 0 1 {x + r} {y}Z")
    if tag == "line":
        return normaliser_trace(f"M{_f(e, 'x1')} {_f(e, 'y1')}L{_f(e, 'x2')} {_f(e, 'y2')}")
    if tag in ("polyline", "polygon"):
        pts = re.findall(r"[-+]?(?:\d+\.?\d*|\.\d+)", e.get("points", ""))
        if len(pts) < 4:
            raise DessinRefuse(f"<{tag}> sans assez de points")
        d = "M" + " ".join(pts[:2]) + "L" + " ".join(pts[2:]) + ("Z" if tag == "polygon" else "")
        return normaliser_trace(d)
    return None


# ----- Conversion SVG → VectorDrawable

STYLE_HERITE = ("stroke", "stroke-width", "fill", "stroke-linecap", "stroke-linejoin")


def _transform_en_groupe(t):
    """translate(), scale() et rotate() deviennent un <group> Android. Le reste est refusé."""
    attrs = {}
    for nom, args in re.findall(r"(\w+)\s*\(([^)]*)\)", t or ""):
        v = [float(a) for a in re.split(r"[\s,]+", args.strip()) if a]
        if nom == "translate":
            attrs["android:translateX"] = _nombre(v[0])
            attrs["android:translateY"] = _nombre(v[1] if len(v) > 1 else 0)
        elif nom == "scale":
            attrs["android:scaleX"] = _nombre(v[0])
            attrs["android:scaleY"] = _nombre(v[1] if len(v) > 1 else v[0])
        elif nom == "rotate":
            attrs["android:rotation"] = _nombre(v[0])
            if len(v) == 3:
                attrs["android:pivotX"], attrs["android:pivotY"] = _nombre(v[1]), _nombre(v[2])
        else:
            raise DessinRefuse(f"transformation « {nom} » non prise en charge")
    if len(re.findall(r"\w+\s*\(", t or "")) > 1:
        raise DessinRefuse("plusieurs transformations sur un même groupe : à simplifier dans le dessin")
    return attrs


def _style(e, parent):
    s = dict(parent)
    for k in STYLE_HERITE:
        if e.get(k) is not None:
            s[k] = e.get(k)
    for decl in (e.get("style") or "").split(";"):
        if ":" in decl:
            k, v = (x.strip() for x in decl.split(":", 1))
            if k in STYLE_HERITE:
                s[k] = v
    return s


def _couleur(v):
    if v in (None, "none", "transparent"):
        return None
    # Le pack est tout blanc, comme Arcticons : la couleur du dessin est ignorée.
    return "#FFFFFFFF"


def _enfants(e, style, ind):
    lignes = []
    for c in e:
        tag = c.tag.replace(SVG, "")
        if tag in ("title", "desc", "metadata", "defs"):
            continue
        st = _style(c, style)
        if tag == "g":
            g = _transform_en_groupe(c.get("transform"))
            dedans = _enfants(c, st, ind + "    ")
            if g:
                attrs = "".join(f'\n{ind}    {k}="{v}"' for k, v in g.items())
                lignes.append(f"{ind}<group{attrs}>")
                lignes += dedans
                lignes.append(f"{ind}</group>")
            else:
                lignes += dedans
            continue
        if c.get("transform"):
            raise DessinRefuse(f"<{tag}> avec une transformation : la mettre sur un <g>")
        d = forme_en_trace(c)
        if d is None:
            raise DessinRefuse(f"élément <{tag}> non pris en charge")
        trait, fond = _couleur(st.get("stroke")), _couleur(st.get("fill", "black"))
        a = [f'android:pathData="{d}"']
        if trait:
            a += [f'android:strokeColor="{trait}"', f'android:strokeWidth="{_nombre(float(st.get("stroke-width", "1")))}"',
                  f'android:strokeLineCap="{st.get("stroke-linecap", "butt")}"',
                  f'android:strokeLineJoin="{st.get("stroke-linejoin", "miter")}"']
        if fond:
            a.append(f'android:fillColor="{fond}"')
        lignes.append(f"{ind}<path\n" + "".join(f"{ind}    {x}\n" for x in a[:-1]) + f"{ind}    {a[-1]} />")
    return lignes


def svg_en_vector(texte):
    racine = ET.fromstring(texte)
    if racine.tag != SVG + "svg":
        raise DessinRefuse("ce n'est pas un fichier SVG")
    vb = [float(x) for x in re.split(r"[\s,]+", (racine.get("viewBox") or "0 0 48 48").strip())]
    if vb[0] or vb[1]:
        raise DessinRefuse("viewBox qui ne commence pas à 0 0")
    style = _style(racine, {"fill": "black"})
    corps = _enfants(racine, style, "    ")
    if not corps:
        raise DessinRefuse("dessin vide")
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        "<!-- Fichier fabriqué par outils/generer.py : ne pas modifier à la main. -->\n"
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        f'    android:width="{_nombre(vb[2])}dp"\n    android:height="{_nombre(vb[3])}dp"\n'
        f'    android:viewportWidth="{_nombre(vb[2])}"\n    android:viewportHeight="{_nombre(vb[3])}">\n'
        + "\n".join(corps) + "\n</vector>\n"
    )


# ----- Récupération des dessins

def telecharger(depot, dessin):
    for modele in CHEMINS:
        chemin = modele.format(d=dessin)
        url = ADRESSE.format(depot=depot, chemin=chemin)
        try:
            with urllib.request.urlopen(url, timeout=30) as r:
                return r.read().decode("utf-8"), f"{depot}/{chemin}"
        except urllib.error.HTTPError as e:
            if e.code != 404:
                raise
    return None, None


def lire_local(dossier, dessin):
    p = Path(dossier) / f"{dessin}.svg"
    return (p.read_text("utf-8"), str(p)) if p.exists() else (None, None)


def echapper(s):
    return s.replace("&", "&amp;").replace("<", "&lt;").replace("'", "\\'").replace('"', '\\"')


def composants(entree):
    paquets = [entree["paquet"]] + [entree["paquet"] + v for v in entree.get("variantes", [])]
    # Activité de lancement inconnue : on met le paquet à sa place. Paillasson, qui compare aussi
    # le paquet seul, reconnaît l'app ; les autres lanceurs, non.
    activite = entree.get("activite") or entree["paquet"]
    return [f"ComponentInfo{{{p}/{activite}}}" for p in paquets]


def generer(sortie, local=None):
    config = json.loads((RACINE / "sources.json").read_text("utf-8"))
    res = Path(sortie) / "res"
    (res / "drawable").mkdir(parents=True, exist_ok=True)
    (res / "xml").mkdir(parents=True, exist_ok=True)
    (res / "values").mkdir(parents=True, exist_ok=True)
    (Path(sortie) / "assets").mkdir(parents=True, exist_ok=True)

    presentes, sautees, empreinte = [], [], hashlib.sha256()
    pack = dict(config["pack"], nom=config["pack"]["nom"])
    autres = [dict(e, autre=True) for e in config.get("autres", [])]
    for entree in config["apps"] + [pack] + autres:
        dessin = entree["dessin"]
        if not re.fullmatch(r"[a-z][a-z0-9_]*", dessin):
            sys.exit(f"Nom de dessin invalide pour Android : {dessin}")
        if entree is pack:
            texte, origine = lire_local(RACINE / "branding" / "arcticons", dessin)
        elif entree.get("autre"):
            texte, origine = lire_local(RACINE / "branding" / "autres", dessin)
        elif local:
            texte, origine = lire_local(local, dessin)
        else:
            texte, origine = telecharger(entree["depot"], dessin)
        if texte is None:
            sautees.append(f"{entree['nom']} (pas encore de dessin au trait)")
            continue
        try:
            vecteur = svg_en_vector(texte)
        except (DessinRefuse, ET.ParseError) as e:
            sautees.append(f"{entree['nom']} ({e})")
            continue
        (res / "drawable" / f"{dessin}.xml").write_text(vecteur, "utf-8")
        empreinte.update(vecteur.encode())
        presentes.append(entree)
        print(f"  ✓ {entree['nom']} ← {origine}")

    for s in sautees:
        print(f"  · sauté : {s}")
    apps = [e for e in presentes if e is not pack and not e.get("autre")]
    les_autres = [e for e in presentes if e.get("autre")]
    if not apps:
        sys.exit("Aucune icône récupérée : la fabrication s'arrête.")

    filtre = ['<?xml version="1.0" encoding="utf-8"?>', "<!-- Fabriqué par outils/generer.py. -->", "<resources>"]
    for e in presentes:
        filtre.append(f"    <!-- {echapper(e['nom'])} -->")
        filtre += [f'    <item component="{c}" drawable="{e["dessin"]}" />' for c in composants(e)]
    filtre.append("</resources>\n")
    filtre = "\n".join(filtre)
    (res / "xml" / "appfilter.xml").write_text(filtre, "utf-8")
    (Path(sortie) / "assets" / "appfilter.xml").write_text(filtre, "utf-8")

    liste = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>", "    <version>1</version>", '    <category title="Trait d\'Union" />']
    liste += [f'    <item drawable="{e["dessin"]}" />' for e in presentes if not e.get("autre")]
    if les_autres:
        liste.append('    <category title="Autres icônes" />')
        liste += [f'    <item drawable="{e["dessin"]}" />' for e in les_autres]
    liste.append("</resources>\n")
    liste = "\n".join(liste)
    (res / "xml" / "drawable.xml").write_text(liste, "utf-8")
    (Path(sortie) / "assets" / "drawable.xml").write_text(liste, "utf-8")

    # Listes pour l'écran d'accueil de l'appli (sans le dessin du pack lui-même).
    valeurs = ['<?xml version="1.0" encoding="utf-8"?>', "<!-- Fabriqué par outils/generer.py. -->", "<resources>",
               '    <array name="tdu_dessins">']
    valeurs += [f"        <item>@drawable/{e['dessin']}</item>" for e in apps]
    valeurs += ["    </array>", '    <string-array name="tdu_noms" translatable="false">']
    valeurs += [f"        <item>{echapper(e['nom'])}</item>" for e in apps]
    valeurs += ["    </string-array>", '    <array name="tdu_autres_dessins">']
    valeurs += [f"        <item>@drawable/{e['dessin']}</item>" for e in les_autres]
    valeurs += ["    </array>", '    <string-array name="tdu_autres_noms" translatable="false">']
    valeurs += [f"        <item>{echapper(e['nom'])}</item>" for e in les_autres]
    valeurs += ["    </string-array>", "</resources>\n"]
    (res / "values" / "tdu_icones.xml").write_text("\n".join(valeurs), "utf-8")
    (Path(sortie) / "empreinte.txt").write_text(empreinte.hexdigest()[:16] + "\n", "utf-8")
    print(f"{len(apps)} icône(s) de mes apps et {len(les_autres)} autre(s) icône(s) · empreinte {empreinte.hexdigest()[:16]}")


if __name__ == "__main__":
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("sortie")
    p.add_argument("--local", help="dossier de dessins SVG à utiliser à la place de GitHub")
    a = p.parse_args()
    generer(a.sortie, a.local)
