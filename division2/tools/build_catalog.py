#!/usr/bin/env python3
"""Gera app/src/main/assets/catalog.json a partir da The Division Wiki (thedivision.fandom.com, CC BY-SA).

Só guarda dados e endereços das imagens; as imagens em si são baixadas pelo app no aparelho.
Uso: python3 tools/build_catalog.py
"""
import html, json, pathlib, re, urllib.parse, urllib.request

API = "https://thedivision.fandom.com/api.php"
OUT = pathlib.Path(__file__).parent.parent / "app/src/main/assets/catalog.json"
TD2 = "/Tom Clancy's The Division 2"


def api(**p):
    data = urllib.parse.urlencode({"format": "json", "formatversion": 2, **p}).encode()
    req = urllib.request.Request(API, data, {"User-Agent": "catalog-builder/1.0"})
    with urllib.request.urlopen(req, timeout=60) as r:
        return json.load(r)


def pages(titles):
    """{título pedido: (wikitexto, miniatura)}, seguindo redirecionamentos."""
    out, titles = {}, list(dict.fromkeys(titles))
    for i in range(0, len(titles), 40):
        part = titles[i:i + 40]
        q = api(action="query", redirects=1, titles="|".join(part), prop="revisions|pageimages",
                rvprop="content", rvslots="main", piprop="thumbnail", pithumbsize=500, pilimit=50)["query"]
        alias = {}
        for k in ("normalized", "redirects"):
            alias.update({a["from"]: a["to"] for a in q.get(k, [])})
        by = {p["title"]: p for p in q["pages"] if "missing" not in p}
        for t in part:
            r = t
            for _ in range(4):
                r = alias.get(r, r)
            if r in by:
                p = by[r]
                out[t] = (p["revisions"][0]["slots"]["main"]["content"], p.get("thumbnail", {}).get("source", ""))
    return out


def files(names):
    """{arquivo: URL da miniatura}"""
    out, names = {}, list(dict.fromkeys(n for n in names if n))
    for i in range(0, len(names), 40):
        q = api(action="query", titles="|".join("File:" + n for n in names[i:i + 40]), prop="imageinfo", iiprop="url", iiurlwidth=500)["query"]
        back = {a["to"]: a["from"] for a in q.get("normalized", [])}
        for p in q["pages"]:
            if p.get("imageinfo"):
                out[back.get(p["title"], p["title"])[5:]] = p["imageinfo"][0]["thumburl"]
    return out


def clean(s):
    s = re.sub(r"<br\s*/?>", " ", s)
    s = re.sub(r"<[^>]+>|'{2,}", "", s)
    s = re.sub(r"\[\[(?:[^|\]]*\|)?([^\]]*)\]\]", r"\1", s)
    s = re.sub(r"\{\{[^{}|]*\|(?:[^{}|]*\|)*([^{}|]*)\}\}", r"\1", s)
    s = re.sub(r" TD2$| \(Tom Clancy.*\)$", "", html.unescape(s).replace("’", "'").strip())
    return s.strip()


def number(s):
    m = re.search(r"\d+(?:[.,]\d+)?", s or "")
    return float(m.group().replace(",", ".")) if m else 0


def field(text, name):
    m = re.search(r"\|\s*" + name + r"\s*=[ \t]*((?:\[\[[^\]]*\]\]|[^|{}\n]|\{\{[^{}]*\}\})*)", text, re.I)
    v = m.group(1).strip() if m else ""
    return re.sub(r"^(File:|Image:)", "", v.strip("[]").split("|")[0]) if name == "image" else v


CLASSES = {"Assault Rifles": "AR", "Rifles": "RIFLE", "Light Machine Guns": "LMG", "Marksman Rifles": "MMR",
           "Submachine Guns": "SMG", "Shotguns": "SHOTGUN", "Sidearms": "PISTOL"}
SIGNATURE = {"TAC-50 C Rifle": "TAC-50 C", "Crossbow": "Besta explosiva (Crossbow)", "M32A1 Multi-shot Grenade Launcher": "Lança-granadas M32A1",
             "Minigun": "Minigun M134", "P-017 Missile Launcher": "Lança-mísseis P-017", "K8-JetStream Flamethrower": "Lança-chamas K8-JetStream"}
LINK = re.compile(r"\{\{(Exotic|High-end)\|([^{}]*)\}\}|\[\[([^\]|]+)(?:\|([^\]]*))?\]\]", re.I)


def weapon_links():
    nav = pages(["Template:Nav/WeaponsDiv2"])["Template:Nav/WeaponsDiv2"][0]
    cls = None
    for line in nav.split("\n"):
        head = re.search(r"'''([^']+)'''", line)
        if head and head.group(1) in CLASSES:
            cls = CLASSES[head.group(1)]
        elif head:
            cls = None
        elif cls:
            for m in LINK.finditer(line):
                if m.group(1):
                    parts = m.group(2).split("|")
                    yield parts[0], clean(parts[-1]), cls, "EXOTIC" if m.group(1).lower() == "exotic" else "NAMED"
                elif not m.group(3).startswith("File:"):
                    yield m.group(3), clean(m.group(4) or m.group(3)), cls, "HIGH_END"


def category(name):
    out, cont = [], {}
    while True:
        q = api(action="query", list="categorymembers", cmtitle="Category:" + name, cmlimit=500, cmnamespace=0, **cont)
        out += [m["title"] for m in q["query"]["categorymembers"]]
        cont = q.get("continue")
        if not cont:
            return set(out)


def exotic_pages():
    """Páginas de exóticos do The Division 2 (inclui os recentes, que faltam nas tabelas de navegação)."""
    return pages(sorted(category("Exotic") & category("The Division 2")))


TYPE = [("assault", "AR"), ("submachine|smg", "SMG"), ("light machine|lmg", "LMG"), ("marksman|sniper", "MMR"),
        ("shotgun", "SHOTGUN"), ("sidearm|pistol", "PISTOL"), ("rifle", "RIFLE")]


def talent(text):
    m = re.search(r"\[\[([^\]|]+?) \(Weapon Talent\)|\{\{(?:Exotic|High-end)\|([^{}|]+?) \(Weapon Talent\)", text)
    if m:
        return clean(m.group(1) or m.group(2))
    body = re.split(r"^=+ *Talents? *=+ *$", text, maxsplit=1, flags=re.M)
    for line in body[1].split("\n") if len(body) > 1 else []:
        line = line.replace("{{Exotic|Talent}}", "").replace("'''Icon'''", "").replace("'''Description'''", "")
        if re.match(r"==[^=]", line):
            break
        m = re.search(r"\{\{(?:Exotic|High-end)\|([^{}|]+)|'''+\s*(.+?)\s*'''|^===+ *([^=]+?) *=", line)
        t = clean(next((g for g in m.groups() if g), "")).strip(" :*'") if m else ""
        if t and len(t) <= 45 and not re.match(r"[+\d]", t):
            return t
    return ""


def damage(text):
    raw = field(text, "damage")
    k = re.match(r"([\d.]+)k", raw)
    if k:
        return round(float(k.group(1)) * 1000)
    m = re.search(r"\d{1,3}(?:[.,]\d{3})+|\d+", raw)
    v = int(re.sub(r"\D", "", m.group())) if m else 0
    return v if v >= 5000 else 0  # menos que isso não é valor de nível 40


def weapons(exotics):
    links = {}
    for t, n, c, r in weapon_links():
        links.setdefault(n, (t, c, r))
    for t, (text, _) in exotics.items():
        if "{{WeaponBox" in text and "/" not in t:
            n = re.sub(r" \([^)]*\)$", "", t)
            c = next((c for rx, c in TYPE if re.search(rx, field(text, "type"), re.I)), None)
            if c and n not in links and "The " + n not in links and n != "The Satiated":
                links[n] = (t, c, "EXOTIC")
    for t, n in SIGNATURE.items():
        links[n] = (t, "SIGNATURE", "HIGH_END")
    got = pages([v[0] for v in links.values()])
    img = files(clean(field(got[v[0]][0], "image")) for v in links.values() if v[0] in got)
    out = []
    for n, (t, c, r) in links.items():
        text, thumb = got.get(t, ("", ""))
        out.append(dict(name=n, cls=c, rarity=r, rpm=number(field(text, "rateOfFire")), magazine=number(field(text, "magazineSize")),
                        reload=number(field(text, "reloadTime")),
                        damage=damage(text) if c != "SIGNATURE" else 0, talent=talent(text) if r != "HIGH_END" else "", image=img.get(clean(field(text, "image"))) or thumb))
    return out


STATS = [  # (regex, atributo, multiplicador)
    ("assault rifle|\\bar damage", "AR_DAMAGE"), ("marksman|mmr", "MMR_DAMAGE"), ("smg|submachine", "SMG_DAMAGE"), ("lmg|light machine", "LMG_DAMAGE"),
    ("shotgun", "SHOTGUN_DAMAGE"), ("pistol", "PISTOL_DAMAGE"), ("signature", "SIGNATURE_DAMAGE"), ("rifle damage", "RIFLE_DAMAGE"),
    ("damage to armor", "DMG_TO_ARMOR"), ("damage to health", "DMG_TO_HEALTH"), ("headshot", "HEADSHOT"), ("critical (hit )?chance", "CRIT_CHANCE"),
    ("critical (hit )?damage", "CRIT_DAMAGE"), ("protection from elites", "PROT_ELITES"), ("threat", "THREAT"), ("hazard", "HAZARD"),
    ("explosives? damage", "EXPLOSIVE_DAMAGE"), ("explosive res", "EXPLOSIVE_RES"), ("pulse res", "PULSE_RES"), ("disrupt res", "DISRUPT_RES"),
    ("burn duration", "BURN_DURATION"), ("burn damage", "BURN_DAMAGE"),
    ("repair", "REPAIR_SKILLS"), ("skill duration", "SKILL_DURATION"), ("skill haste", "SKILL_HASTE"), ("skill damage", "SKILL_DAMAGE"),
    ("skill health", "SKILL_HEALTH"), ("skill efficiency", "SKILL_EFFICIENCY"), ("skill tier", "SKILL_TIER"), ("status", "STATUS_EFFECTS"),
    ("shield health", "SHIELD_HEALTH"), ("health on kill", "HEALTH_ON_KILL"), ("armor on kill", "ARMOR_ON_KILL_PCT"), ("armor regen", "ARMOR_REGEN_PCT"),
    ("armor", "TOTAL_ARMOR"), ("health", "HEALTH_PCT"), ("mag(azine)? size", "MAGAZINE"), ("ammo capacity", "AMMO"), ("rate of fire", "RATE_OF_FIRE"),
    ("reload", "RELOAD"), ("accuracy", "ACCURACY"), ("stability", "STABILITY"), ("optimal range", "OPTIMAL_RANGE"), ("handling", "HANDLING"),
    ("weapon damage", "WEAPON_DAMAGE"),
]


def bonus(cell, pieces, where):
    for m in re.finditer(r"\+\s*([\d.]+)\s*%?\s*([A-Za-z ]+)", " ".join(re.findall(r"\{\{High-end\|([^{}]*)\}\}", cell, re.I)).replace("+", " | +")):
        stat = next((s for rx, s in STATS if re.search(rx, m.group(2), re.I)), None)
        if not stat:
            raise SystemExit(f"Atributo não reconhecido em {where}: {m.group(0)}")
        yield dict(pieces=pieces, stat=stat, value=float(m.group(1)))


def sets(page, kind, tag):
    text = pages([page])[page][0]
    table = text[text.index("Set Bonus (2)"):].split("\n|}")[0]
    rows = []
    for raw in table.split("\n|-")[1:]:
        cells = [c.strip() for c in re.split(r"\n\|", raw) if c.strip()]
        m = re.match(r"\{\{" + tag + r"\|([^{}]*)\}\}", cells[0], re.I)
        if not m:
            raise SystemExit("Linha inesperada: " + cells[0])
        name = clean(m.group(1).split("|")[-1])
        gear_set = kind == "GEAR_SET"
        b = [x for i, c in enumerate(cells[1:3 if gear_set else 4]) for x in bonus(c, i + (2 if gear_set else 1), name)]
        tal = [clean(c).replace("Talent:", "").strip() for c in cells[3:6]] if gear_set else ["", "", ""]
        rows.append(dict(name=name, gearSet=gear_set, bonuses=b, talent=tal[0], backpackTalent=tal[1], chestTalent=tal[2], _t=clean(m.group(1).split("|")[0])))
    got = pages([r["_t"] for r in rows])
    logos = {r["name"]: re.search(r"\[\[(?:File|Image):([^|\]]+)", got.get(r["_t"], ("", ""))[0], re.I) for r in rows}
    img = files(m.group(1) for m in logos.values() if m)
    for r in rows:
        r["image"] = got.get(r.pop("_t"), ("", ""))[1] or (img.get(logos[r["name"]].group(1), "") if logos[r["name"]] else "")
    return rows


def exotic_gear(exotics):
    kinds = [("mask", "MASK"), ("backpack|go-bag|messenger bag", "BACKPACK"), (r"body armor|chest|\bvest\b", "CHEST"),
             ("glove|gauntlet", "GLOVES"), ("holster", "HOLSTER"), ("knee ?pad", "KNEEPADS")]
    out = []
    for t, (text, thumb) in exotics.items():
        if "{{WeaponBox" in text or not re.search(r"\{\{Agent[_ ]Gear[_ ]Set", text):
            continue
        intro = clean(re.split(r"\n==", text)[0])
        # Primeiro o nome, depois a frase "... is an Exotic <peça>".
        is_a = re.search(r"\bis an?\b(.{0,80})", intro, re.S)
        slot = next((s for src in (t, is_a.group(1) if is_a else "", intro) for rx, s in kinds if re.search(rx, src, re.I)), None)
        if not slot:
            print("exótico sem tipo de peça:", t)
            continue
        out.append(dict(name=clean(re.sub(r" \([^)]*\)$", "", t)), slot=slot, talent=talent(text), image=thumb, _f=field(text, "image")))
    f = files(o["_f"] for o in out)
    for o in out:
        o["image"] = f.get(o.pop("_f")) or o["image"]
    if all(o["name"] != "Collector" for o in out):  # citado nas tabelas da wiki, mas sem página
        out.append(dict(name="Collector", slot="CHEST", talent="", image=""))
    return out


def skills():
    text = pages(["Skills" + TD2])["Skills" + TD2][0]
    found = re.findall(r"\[\[File:([^|\]]+)[^\]]*\]\]\s*(?:'''|\{\{[^|]*\|)*\[\[([^\]|]+)\|([^\]]+)\]\]", text)
    img = files(f for f, _, _ in found)
    out = []
    for f, page, n in found:
        platform = page.split("/")[0].split(" (")[0]
        out.append(dict(platform=platform, name=clean(n).removesuffix(platform).strip() or platform, image=img.get(f, "")))
    return out


def main():
    ex = exotic_pages()
    data = dict(weapons=weapons(ex), exoticGear=exotic_gear(ex), skills=skills(),
                sets=sets("Brand Sets" + TD2, "BRAND", "Brandset") + sets("Gear Sets" + TD2, "GEAR_SET", "Gearset"))
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(json.dumps(data, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    w = data["weapons"]
    print(len(w), "armas;", sum(bool(x["image"]) for x in w), "com imagem;", sum(x["rpm"] > 0 for x in w), "com RPM")
    print("sem imagem:", [x["name"] for x in w if not x["image"]])
    print("sem rpm:", [x["name"] for x in w if not x["rpm"]])
    print("exóticas/nomeadas sem talento:", [x["name"] for x in w if x["rarity"] != "HIGH_END" and not x["talent"]])
    for g in data["exoticGear"]:
        print(g["slot"], g["name"], "|", g["talent"], "|", bool(g["image"]))
    print(len(data["sets"]), "conjuntos; sem imagem:", [x["name"] for x in data["sets"] if not x["image"]])
    print("skills:", [(k["platform"], k["name"], bool(k["image"])) for k in data["skills"]])
    print("dano:", [(x["name"], x["damage"]) for x in w])
    print("talentos:", [(x["name"], x["talent"]) for x in w if x["rarity"] != "HIGH_END"])


if __name__ == "__main__":
    main()
