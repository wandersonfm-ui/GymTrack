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


def users(template):
    """Páginas que usam a predefinição (acha itens que a wiki deixou fora das categorias)."""
    out, cont = [], {}
    while True:
        q = api(action="query", list="embeddedin", eititle="Template:" + template, eilimit=500, einamespace=0, **cont)
        out += [m["title"] for m in q["query"]["embeddedin"]]
        cont = q.get("continue")
        if not cont:
            return out


LOOSE = {}  # páginas de itens do The Division 2 sem as categorias esperadas


def exotic_pages():
    """Páginas de exóticos do The Division 2 (inclui os recentes, que faltam nas tabelas de navegação)."""
    out = pages(sorted(category("Exotic") & category("The Division 2")))
    known = category("The Division 2") & (category("Weapons") | category("Named Weapons") | category("Gear"))
    for t, (text, thumb) in pages(sorted(set(users("WeaponBox") + users("Agent Gear Set")) - set(out) - known)).items():
        intro = re.split(r"\n==", re.sub(r"\{\{(?:For|Quote)[^\n]*\n", "", text))[0]
        if "/" in t or t in SIGNATURE or "The Division 2" not in intro:
            continue
        if re.search(r"is an? (?:new )?(?:\{\{)?exotic", intro, re.I):
            out[t] = (text, thumb)
        else:
            LOOSE[t] = (text, thumb)
    return out


def bare(title):
    return re.sub(r" \([^)]*\)$", "", title)


def by_name(found, template):
    """{nome do item: wikitexto}; descarta homônimos (personagens, itens do primeiro jogo) sem a predefinição."""
    return {bare(t): text for t, (text, _) in sorted(found.items()) if template in text.replace("_", " ") and "/" not in t}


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
            intro = re.split(r"\n==", text)[0]
            n = re.sub(r" \([^)]*\)$", "", t)
            c = next((c for rx, c in TYPE if re.search(rx, field(text, "type") or "".join(re.findall(r"\[\[((?:[A-Z][a-z]+ )*(?:Rifles|Guns|Shotguns|Sidearms))", intro)[:1]), re.I)), None)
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


# ---- Variantes, peças e talentos -------------------------------------------------------------

SLOTS = [("mask", "MASK"), ("backpack|go-bag|messenger bag", "BACKPACK"), (r"body armor|chest|\bvest\b", "CHEST"),
         ("glove|gauntlet", "GLOVES"), ("holster", "HOLSTER"), ("knee ?pad", "KNEEPADS")]
MARK = re.compile(r"\{\{\s*(high-end|exotic|specialized|gearset)\s*\|([^{}]*)\}\}", re.I)


def section(text, title):
    """Corpo da seção de nível 2 cujo título casa com `title`."""
    m = re.search(r"^== *(?:" + title + r") *==[ \t]*\n(.*?)(?=^==[^=]|\Z)", text, re.S | re.M | re.I)
    return m.group(1) if m else ""


def slot_of(s):
    return next((v for rx, v in SLOTS if re.search(rx, s, re.I)), None)


def plain(s):
    """Texto corrido a partir de wikitexto, com listas viradas em linhas."""
    s = re.sub(r"\[\[File:[^\]]*\]\]", "", s)
    s = re.sub(r"\{\{color\|((?:[^{}|]|\{\{[^{}]*\}\})*)\|[^{}|]*\}\}", r"\1", s, flags=re.I)
    lines = [re.sub(r"\s+", " ", clean(re.sub(r"^[*:#\s]+", "", x))) for x in s.split("\n")]
    return "\n".join(x for x in lines if x)


def talent_section(text, name):
    """Descrição do talento de uma arma ou peça (seção "Talent(s)"), sem repetir o nome."""
    key = lambda x: re.sub(r"\W", "", x.lower())
    lines = plain(re.sub(r"\n==[^=].*", "", section(text, "Talents?"), flags=re.S)).split("\n")
    lines = [x.strip("= ") for x in lines if not re.match(r"[{|!]|(Talent|Icon|Description|Category:.*)$", x)]
    while lines and (key(lines[0]) == key(name) or len(lines[0]) < 4):
        lines.pop(0)
    return "\n".join(lines)[:900]


def variants(base, exotics):
    """Todas as armas: as das tabelas de navegação, trocando o nome genérico (M4) pelas variantes reais (Police M4...)."""
    links = {t: (n, c) for t, n, c, r in weapon_links() if r == "HIGH_END"}
    td2 = category("The Division 2")
    titles = sorted(((category("Weapons") | category("Named Weapons")) & td2) - set(exotics))
    got = LOOSE | pages(sorted(set(titles) | set(links)))
    by = {x["name"]: x for x in base}
    lower = {re.sub(r"^the ", "", n.lower()): n for n in by}
    aliases, found, images = {}, [], []

    def known(n):
        return lower.get(re.sub(r"^the ", "", n.lower()))

    for t, (text, thumb) in got.items():
        if "{{WeaponBox" not in text or t in SIGNATURE:
            continue
        kind = CLASS_FIX.get(t) or next((c for rx, c in TYPE if re.search(rx, field(text, "type"), re.I)), None) or (links[t][1] if t in links else None)
        info = dict(rpm=number(field(text, "rateOfFire")), magazine=number(field(text, "magazineSize")),
                    reload=number(field(text, "reloadTime")), damage=damage(text))
        body = re.search(r"^==+ *Variants? *==+\s*\n(.*?)(?=^==[^=]|\Z)", text, re.S | re.M)
        names, pic = [], ""
        for m in re.finditer(r"\[\[File:([^|\]]+)\|thumb|^===+(.*?)===+\s*$", body.group(1) if body else "", re.M):
            if m.group(1):
                pic = m.group(1)
                continue
            head = re.sub(r"\[\[File:[^\]]*\]\]", "", m.group(2))
            mark = MARK.search(head)
            n = clean(mark.group(2).split("|")[-1] if mark else head)
            n = re.sub(r" \([^)]*\)$", "", n)
            rarity = "EXOTIC" if "ec7e66" in head or (mark and mark.group(1).lower() == "exotic") else "NAMED" if mark and mark.group(1).lower() == "high-end" else "HIGH_END"
            if rarity == "HIGH_END":
                names.append(n)
            if not known(n):
                found.append(dict(name=n, cls=kind, rarity=rarity, **info, talent="", _f=pic))
                lower[re.sub(r"^the ", "", n.lower())] = n
            pic = ""
        if t in links and names and links[t][0] not in names and links[t][0] in by:
            aliases[links[t][0]] = names[0]
        if not body and t not in links and not known(re.sub(r"/.*| \([^)]*\)$", "", t)) and "Tom Clancy" not in t:
            n = re.sub(r" \([^)]*\)$", "", t)
            found.append(dict(name=n, cls=kind, rarity="NAMED", **info, talent="", _f=clean(field(text, "image")), _t=thumb))
            lower[re.sub(r"^the ", "", n.lower())] = n
    for n, c, m in EXTRA_EXOTICS:
        if not known(n):
            found.append(dict(name=n, cls=c, rarity="EXOTIC", rpm=0, magazine=0, reload=0, damage=0, talent=m, _f=n + ".png"))
    img = files(x["_f"] for x in found)
    for x in found:
        x["image"] = img.get(x.pop("_f")) or x.pop("_t", "")
        x.pop("_t", None)
    out = [x for x in base if x["name"] not in aliases] + [x for x in found if x["cls"]]
    print("armas sem classe:", [x["name"] for x in found if not x["cls"]])
    named = pages([x["name"] for x in out if x["rarity"] != "HIGH_END"])
    own = by_name(got | pages([t for t, *_ in weapon_links()]) | exotics, "{{WeaponBox")
    for x in out:
        text = own.get(x["name"]) or own.get(re.sub("^The ", "", x["name"])) or (named.get(x["name"]) or ("",))[0]
        text = text if "{{WeaponBox" in text else ""
        if x["name"] in {n for n, *_ in EXTRA_EXOTICS}:
            continue  # a página é a do primeiro jogo; o texto vem de TEXTS
        x["talent"] = x["talent"] or (talent(text) if x["rarity"] != "HIGH_END" else "")
        x["talentText"] = talent_section(text, x["talent"] or x["name"])
    return out, aliases


def talents():
    """{nome: (tipo, descrição)} da página de talentos; a versão "Perfect" vira entrada própria."""
    text = pages(["Talents" + TD2])["Talents" + TD2][0]
    out = []
    for title, kind in (("Weapon Talents", "WEAPON"), ("Chestpiece Talents", "CHEST"), ("Backpack Talents", "BACKPACK")):
        for row in section(text, title).split("\n|-")[1:]:
            cells = [plain(re.sub(r"^\s*(?:valign|style|class)[^|\n]*\|", "", c).split("Found on")[0]) for c in re.split(r"\n\|", row)[1:]]
            if len(cells) < 2 or not cells[0] or len(cells[0]) > 40 or cells[0].startswith(("{", "}")):
                continue
            name = cells[0].replace("\n", " ")
            for n, d in ((name, cells[1]), ("Perfect " + name, cells[2] if len(cells) > 2 else "")):
                if len(d) > 4:
                    out.append(dict(name=n, kind=kind, text=d))
    return out


# Mudanças da temporada Y8S4 (Spearfall) que as páginas da wiki ainda não trazem.
# Fontes: xboosty.com (18/12/2026), onlyfarms.gg (16/12/2026) e leprestore.com (21/12/2026).
Y8S4 = {
    "Aegis": ([(2, "HEALTH_PCT", 100)], "Y8S4: 2 peças dão +100% de vida e +150% de ameaça por bala."),
    "Hunter's Fury": ([(3, "ARMOR_ON_KILL_PCT", 35), (3, "HEALTH_ON_KILL", 100)], "Y8S4: 3 peças dão 35% de armadura e 100% de vida por abate; Apex Predator dá +35% de dano de arma até 15 m."),
    "Concentrated Company": ([], "Y8S4: 4% por acúmulo (antes 3%)."),
    "Core Strength": ([], "Y8S4: 50% dos bônus dos outros dois núcleos (antes 40%)."),
    "Foundry Bulwark": ([], "Y8S4: repara 35% do dano em 5 s (antes 25% em 10 s)."),
    "Heartbreaker": ([], "Y8S4: 1,25% de armadura bônus por acúmulo (antes 1%)."),
    "Tipping Scales": ([], "Y8S4: perde 4 acúmulos por segundo sem atirar (antes 6)."),
}
FIELD_GENERAL = dict(  # página da wiki ainda vazia; fontes: leprestore.com (21/12/2026) e xboosty.com (18/12/2026)
    name="Field General", bonuses=[(2, "HANDLING", 15), (3, "TOTAL_ARMOR", 10), (3, "SKILL_TIER", 1)],
    talent="Helping Hand", backpackTalent="Water Boy", chestTalent="Blitz",
    talentText="Marca o último inimigo ferido por cada aliado. Quando um aliado ajuda a abater um marcado, todos os aliados ganham armadura bônus "
               "(200% da armadura total por 10 s), +10% de eficiência de skill por nível de skill e +30% de dano a alvos fora de cobertura. "
               "Você causa 40% de dano amplificado aos marcados e gera um kit de armadura a cada 60 s.",
    backpackText="O kit de armadura passa a ser gerado a cada 30 s.", chestText="O dano a alvos fora de cobertura sobe de 30% para 45%.")
APEX = dict(  # sem página na wiki; fontes: shd.gg, itemlevel.net e skycoach.gg (resumos de busca) e xboosty.com
    name="Apex Protocol", bonuses=[(2, "WEAPON_DAMAGE", 10), (2, "SKILL_DAMAGE", 10), (3, "HANDLING", 15), (3, "HAZARD", 15)],
    talent="Apex Engine", backpackTalent="Veer Failsafe", chestTalent="Veer Override",
    talentText="Acertos de arma geram acúmulos; ao completar 50 (Y8S4), ganha +1 nível de skill e +65% de dano de arma por 60 s. Máximo de 3 acúmulos de bônus.",
    backpackText="+5% de armadura por abate e +10% de dano de skill por acúmulo de bônus do Apex Engine.",
    chestText="Com o Apex Engine no máximo, inimigos atingidos pelas suas skills são marcados por 10 s e recebem +20% de dano amplificado.")


def complete_sets(rows):
    """Acrescenta os conjuntos que faltam na tabela da wiki e os textos dos talentos de todos."""
    titles = sorted(category("Gear Sets") & category("The Division 2")) + ["Aces & Eights", "Cavalier", "Future Initiative", "Hard Wired", "Heartbreaker", "True Patriot"]
    got, by = pages([t for t in titles if "/" not in t]), {r["name"].lower(): r for r in rows}
    fresh, items = [], {}
    for t, (text, thumb) in got.items():
        name = clean(re.sub(r" \([^)]*\)$", "", t))
        body = section(text, "Set Bonus(?:es)?")
        r = by.get(name.lower())
        parts = {}
        for block in re.split(r"\n(?=\* )", "\n" + body):
            m = re.match(r"\s*\* *(Set bonus \((\d)\)|Backpack Talent|Chest Talent)\s*:?(.*)", block, re.S | re.I)
            if m:
                parts[m.group(2) or m.group(1).split()[0].lower()] = plain(m.group(3))
        if not body.strip():
            continue
        if not r:
            b = [x for n in "23" for x in bonus("{{High-end|" + parts.get(n, "").replace(" & 30%", " + 30%") + "}}", int(n), name)]
            r = dict(name=name, gearSet=True, bonuses=b, talent="", backpackTalent="", chestTalent="", image=thumb)
            fresh.append(r)
            by[name.lower()] = r
        for key, tal, txt in (("4", "talent", "talentText"), ("backpack", "backpackTalent", "backpackText"), ("chest", "chestTalent", "chestText")):
            head, _, rest = parts.get(key, "").partition("\n")
            r[tal] = r[tal] or re.sub(r"^Talent:? *", "", head).strip()
            r[txt] = rest
        items[r["name"]] = section(text, "Set items")
    logos = files(r["name"].replace(":", "-") + ".png" for r in rows + fresh) | files(r["name"].replace(": ", "_") + ".png" for r in fresh)
    for r in fresh:
        r["image"] = logos.get(r["name"].replace(":", "-") + ".png") or logos.get(r["name"].replace(": ", "_") + ".png") or r["image"]
    for extra in (FIELD_GENERAL, APEX):
        if extra["name"].lower() not in by:
            fresh.append({**extra, "gearSet": True, "image": "", "bonuses": [dict(pieces=p, stat=s, value=float(v)) for p, s, v in extra["bonuses"]]})
    rows = rows + fresh
    for r in rows:
        change, note = Y8S4.get(r["name"], ([], ""))
        for p, s, v in change:
            hit = [b for b in r["bonuses"] if b["pieces"] == p and b["stat"] == s]
            if not hit:
                raise SystemExit(f"Bônus {p}/{s} não encontrado em {r['name']}")
            hit[0]["value"] = float(v)
        if note:
            r["talentText"] = (r.get("talentText", "") + "\n" + note).strip()
        r.setdefault("talentText", ""), r.setdefault("backpackText", ""), r.setdefault("chestText", "")
    return rows, items


# Itens citados em fontes recentes, ainda sem página na wiki: (nome, espaço, marca, talento, atributo).
EXTRA_GEAR = [
    ("Specter's Gloves", "GLOVES", "Walker, Harris & Co.", "", "+8% de dano a armadura"),
    ("Turmoil", "KNEEPADS", "", "Bewildered", ""),
    ("Matador", "BACKPACK", "Walker, Harris & Co.", "Perfect Adrenaline Rush", ""),  # talento: lfcarry.com
    # Nomeadas da Year 8 Season 4 (notícias da Ubisoft e guias da Spearfall, 26/11/2026).
    ("Magnet", "KNEEPADS", "5.11 Tactical", "", "+30% de reparos recebidos"),
    ("Siphon", "HOLSTER", "Belstone Armory", "", "+30% de reparos recebidos"),
    ("Thrive", "GLOVES", "Gila Guard", "", "+50% de vida"),
    ("Hearty", "HOLSTER", "Palisade Steelworks", "", "+50% de vida"),
    # Equipamento improvisado: fabricado, sem marca, com espaço de mod extra (grindout.com).
    *[("Improvised " + n, s, "", "", "Espaço de mod extra") for n, s in (("Mask", "MASK"), ("Backpack", "BACKPACK"), ("Chest", "CHEST"),
                                                         ("Gloves", "GLOVES"), ("Holster", "HOLSTER"), ("Kneepads", "KNEEPADS"))],
]
EXTRA_EXOTICS = [("Caduceus", "AR", "Caduceus"), ("Pakhan", "LMG", "Pakhan")]  # voltaram do primeiro jogo (grindout.com, 21/12/2026)
# Talentos que a wiki não descreve ou descreve com valores antigos.
TEXTS = {
    "August": ("Convergent", "Acertos no corpo geram acúmulos; ao recarregar, ganha +100% de precisão e +150% de dano de headshot por 10 s."),
    "Sentinel": ("Subjugate", "Ganha dano amplificado cumulativo ao usar uma Guardian Skill."),
    "The Ratel": ("Voracious", "Causa mais dano amplificado quanto mais armadura e vida o alvo já perdeu. A cada 100 acertos ganha 1 acúmulo (máx. 4): "
                               "+20% no dano amplificado máximo e +15% de velocidade de recarga por acúmulo."),
    "Caduceus": ("Caduceus", "Acertos críticos reparam você e seus aliados em 3% do dano causado."),
    "Pakhan": ("Pakhan", ""),
    "The Catalyst": ("Chemical Agent", "Causar ou sofrer efeitos de estado gera Catalysis (máx. 12). Com o máximo, abater um inimigo com efeito de estado "
                                       "dá +25% de armadura bônus e +20% de velocidade de recarga por 5 s. Queimar não interrompe a mira."),
    "Coyote's Mask": ("Pack Instincts", "O grupo ganha um bônus conforme a distância do último inimigo que você acertou: 0–15 m, +25% de dano crítico; "
                                        "15–25 m, +10% de chance e +10% de dano crítico; acima de 25 m, +25% de chance crítica."),
    "Loaded for Bear": ("Afterburn", "Gera até 20 acúmulos; ao recarregar ou trocar de arma, cada acúmulo vale 85% do dano da arma (Y8S4)."),
    "Prima Donna": ("You can look... / ...but you can't touch", "Fora de combate, acumula até 5 pontos; cada um dá +22% de dano amplificado. "
                                       "1 acúmulo é gasto para reparar por inteiro um dano sofrido e volta 1 a cada 5 s (Y8S4)."),
}
CLASS_FIX = {"First Bloom": "AR"}  # a página não informa o tipo; onlyfarms.gg a descreve como fuzil de assalto
EXTRA_WEAPONS = [("Blackout", "X-45", "Perfect Technophobia"), ("Power Spike", "1886", "Perfect Technophobia")]
TECHNOPHOBIA = "50% de dano amplificado contra skills e inimigos mecânicos."
GENERIC = {"MASK": "Mask", "CHEST": "Chest", "HOLSTER": "Holster", "BACKPACK": "Backpack", "GLOVES": "Gloves", "KNEEPADS": "Kneepads"}


def gear(rows, items, exotic_names):
    """Todas as peças: comuns e nomeadas de cada marca e as dos conjuntos."""
    out, seen = [], set()

    def add(name, slot, owner, rarity, pics=(), text=""):
        name = clean(name)
        if not name or not slot or (name.lower(), slot) in seen or name in exotic_names:
            return
        seen.add((name.lower(), slot))
        out.append(dict(name=name, slot=slot, set=owner, rarity=rarity, talent="", talentText="", attribute="", _p=[*pics, name + ".png", name + ".jpg"]))

    brands = [r["name"] for r in rows if not r["gearSet"]]
    got = pages(brands)
    for brand in brands:
        text, slot = got.get(brand, ("",))[0], None
        gallery = {c.strip().lower(): f.strip().removeprefix("File:") for f, c in re.findall(r"^([^|\n<>*]+\.(?:png|jpg))\|([^\n|]+)$", text, re.M | re.I)}
        for line in section(text, "Set items").split("\n"):
            m = re.match(r"(\*+)\s*(.*)", line)
            if m and len(m.group(1)) == 1:
                slot = slot_of(m.group(2))
            elif m and slot:
                n = clean(MARK.sub(lambda k: k.group(2).split("|")[-1], m.group(2)))
                n = n.replace("Emperors Guard", "Emperor's Guard")
                n = re.sub(r" \((?:Named|High-End)[^)]*\)$", "", n)
                named = bool(re.search(r"\{\{ *(exotic|high-end)|\[\[|'''", m.group(2), re.I))
                add(n, slot, brand, "NAMED" if named else "HIGH_END", [gallery[n.lower()]] if n.lower() in gallery else [])
    order = ["GLOVES", "HOLSTER", "KNEEPADS", "MASK", "BACKPACK", "CHEST"]
    for r in rows:
        if not r["gearSet"]:
            continue
        got_slots = set()
        lines = [plain(x) for x in items.get(r["name"], "").split("\n") if x.startswith("*")]
        for i, n in enumerate(lines):
            n = re.sub(r" \((?:Armor|Weapon Damage|Skill Tier)\)$", "", n)
            # A wiki lista as peças quase sempre na mesma ordem; o nome manda quando identifica o espaço.
            words = {"MASK": "mask|muzzle", "GLOVES": "glove|gauntlet|claws|fist", "HOLSTER": "holster|quiver|thigh rig|sidearm holder|utility pouch",
                     "KNEEPADS": "knee|stride|prone pads|collision guards", "BACKPACK": r"backpack|\bpack\b|carrier|\bkit\b|gear bag|container|loadout frame",
                     "CHEST": "plate|vest|armor|chest|harness|cage|guard$|specialized rig"}
            slot = next((s for s, rx in words.items() if re.search(rx, n, re.I)), None) or (order[i] if len(lines) == 6 else None)
            if n in ("TBD", "") or not slot or slot in got_slots:
                continue
            got_slots.add(slot)
            add(n if n.lower() not in ("mask",) else f"{r['name']} Mask", slot, r["name"], "GEAR_SET")
        for s in order:
            if s not in got_slots:
                add(f"{r['name']} {GENERIC[s]}", s, r["name"], "GEAR_SET")

    td2, cats = category("The Division 2"), {"MASK": "Masks", "BACKPACK": "Backpacks", "CHEST": "Body Armor", "GLOVES": "Gloves", "HOLSTER": "Holsters", "KNEEPADS": "Kneepads"}
    titles = {t: s for s, c in cats.items() for t in (category(c) | category("Named " + c)) & td2}
    for t in category("Gear") & td2:
        titles.setdefault(t, None)
    got = pages(sorted(set(titles) | {x["name"] for x in out if x["rarity"] == "NAMED"}))
    names = {b.lower(): b for b in brands}
    for t, (text, thumb) in got.items():
        n = clean(re.sub(r" \([^)]*\)$", "", t))
        if "{{Agent Gear Set" not in text.replace("_", " ") or n in exotic_names or re.search(r"is an? (?:\w+ )?\{\{Exotic", text, re.I):
            continue
        intro = re.split(r"\n==", text)[0]
        slot = titles.get(t) or slot_of(clean(intro.split("''[[Tom")[0]))
        hay = plain(intro).lower()
        owner = next((b for k, b in names.items() if k in hay or k.split(",")[0].replace(" s.p.a.", "").replace(" sp. z o.o.", "") in hay), "")
        if not any(x["name"].lower() == n.lower() for x in out):
            add(n, slot, owner, "NAMED")
        for x in out:
            if x["name"].lower() == n.lower():
                x["rarity"], x["slot"] = "NAMED", titles.get(t) or x["slot"]
                x["_p"].insert(0, clean(field(text, "image")))
                x["_t"] = thumb
                body = plain(section(text, "Talents?")).split("\n")
                x["talent"], x["talentText"] = (body[0][:45], "\n".join(body[1:])) if body[0] and x["slot"] in ("CHEST", "BACKPACK") else ("", "")
                attrs = [a for a in plain(section(text, "Attributes?")).split("\n") if re.match(r"\+", a)]
                x["attribute"] = "; ".join(attrs)
    for n, s, b, tal, attr in EXTRA_GEAR:
        add(n, s, b, "HIGH_END" if n.startswith("Improvised") else "NAMED")
        for x in out:
            if x["name"] == n:
                x["talent"], x["attribute"] = tal or x["talent"], attr or x["attribute"]
    for x in out:  # a wiki lista as luvas da Edelweiss como máscara
        if x["name"] == "Sterile Gloves":
            x["slot"] = "GLOVES"
    img = files(p for x in out for p in x["_p"])
    for x in out:
        x["image"] = next((img[p] for p in x.pop("_p") if p in img), "") or x.pop("_t", "")
        x.pop("_t", None)
    return out


def main():
    ex = exotic_pages()
    base = weapons(ex)
    guns, aliases = variants(base, ex)
    for n, model, tal in EXTRA_WEAPONS:
        if all(w["name"] != n for w in guns):
            m = next(w for w in guns if w["name"] == model)
            guns.append({**m, "name": n, "rarity": "NAMED", "talent": tal, "talentText": TECHNOPHOBIA})
    pics = {w["name"]: w["image"] for w in guns}
    for w in guns:  # nomeadas sem foto própria usam a do modelo de que derivam
        w["image"] = w["image"] or pics.get({"Clockwork": "MP5A2"}.get(w["name"]), "")
    eg = exotic_gear(ex)
    if all(g["name"] != "The Catalyst" for g in eg):  # exótica da Y7S1, sem página na wiki
        eg.append(dict(name="The Catalyst", slot="MASK", talent="", image=""))
    for n, s in (("Exodus Gloves", "GLOVES"), ("Acosta's Kneepads", "KNEEPADS")):  # grindout.com, sem página própria
        if all(g["name"] != n for g in eg):
            eg.append(dict(name=n, slot=s, talent="", image=""))
    eg = list({(g["name"], g["slot"]): g for g in reversed(eg)}.values())[::-1]  # a wiki tem duas páginas do coldre Dodge City
    own = by_name(ex, "{{Agent Gear Set")
    for g in eg:
        g["talentText"] = talent_section(own.get(g["name"], ""), g["talent"] or g["name"])
    for x in guns + eg:
        if x["name"] in TEXTS:
            x["talent"], x["talentText"] = TEXTS[x["name"]]
        if x["name"] == "Memento":
            x["talent"], x["talentText"] = "Kill Confirmed", x["talentText"].removeprefix("Kill Confirmed\n")
        x["talentText"] = re.sub("^" + re.escape(x["talent"]) + r"(?=[A-Z+\n])", "", x["talentText"]).strip() if x["talent"] else x["talentText"]
    rows, items = complete_sets(sets("Brand Sets" + TD2, "BRAND", "Brandset") + sets("Gear Sets" + TD2, "GEAR_SET", "Gearset"))
    parts = gear(rows, items, {g["name"] for g in eg})
    data = dict(weapons=guns, aliases=aliases, exoticGear=eg, gear=parts, skills=skills(), sets=rows, talents=talents())
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(json.dumps(data, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    from collections import Counter
    print(len(guns), "armas", Counter(w["rarity"] for w in guns), "sem imagem:", [w["name"] for w in guns if not w["image"]])
    print("apelidos:", aliases)
    print("nomeadas/exóticas sem talento:", [w["name"] for w in guns if w["rarity"] != "HIGH_END" and not w["talent"]])
    print(len(parts), "peças", Counter(p["rarity"] for p in parts), Counter(p["slot"] for p in parts), "com imagem:", sum(bool(p["image"]) for p in parts))
    print("nomeadas:", [(p["name"], p["slot"], p["set"], p["talent"], p["attribute"]) for p in parts if p["rarity"] == "NAMED"])
    print(len(eg), "exóticas;", len(rows), "conjuntos; sem imagem:", [r["name"] for r in rows if not r["image"]], "| marcas sem as 6 peças:",
          [(r["name"], n) for r in rows if (n := len({p["slot"] for p in parts if p["set"] == r["name"]})) != 6])
    print("conjuntos sem texto:", [r["name"] for r in rows if r["gearSet"] and not r["talentText"]])
    print(len(data["skills"]), "skills;", len(data["talents"]), "talentos")


if __name__ == "__main__":
    main()
