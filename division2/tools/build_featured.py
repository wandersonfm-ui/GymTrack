#!/usr/bin/env python3
"""Gera app/src/main/assets/featured_builds.json: builds prontas publicadas ou atualizadas de 24/09 a 24/12/2026.

Lê os loadouts da seção Spearfall (Y8S4, desde 26/11/2026) do guia do Grindout e junta os das outras fontes, escritos abaixo na mesma notação.
Guarda só os dados das builds (peças, atributos, talentos) e o endereço da fonte. Rode depois de build_catalog.py.
Uso: python3 -I tools/build_featured.py [página-salva.html]
"""
import collections, hashlib, html, json, pathlib, re, sys, urllib.request

ASSETS = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets"
CAT = json.loads((ASSETS / "catalog.json").read_text(encoding="utf-8"))
GRINDOUT = "https://grindout.com/division-2/guides/builds"
SLOTS = {"Mask": "MASK", "Backpack": "BACKPACK", "Chest": "CHEST", "Gloves": "GLOVES", "Holster": "HOLSTER", "Kneepads": "KNEEPADS"}
KEYS = {"Weapon Slot #1", "Weapon Slot #2", "Weapon Slot #3", "Specialization", *SLOTS, "Gear Mods", "Skills", "Pro Tip"}

STATS = {"Crit Chance": "CRIT_CHANCE", "Crit Damage": "CRIT_DAMAGE", "Headshot Damage": "HEADSHOT", "Weapon Handling": "HANDLING", "Armor Regen": "ARMOR_REGEN",
         "Hazard Protection": "HAZARD", "Explosive Resistance": "EXPLOSIVE_RES", "Status Effects": "STATUS_EFFECTS", "Skill Damage": "SKILL_DAMAGE",
         "Skill Haste": "SKILL_HASTE", "Repair Skills": "REPAIR_SKILLS", "Skill Duration": "SKILL_DURATION", "Protection from Elites": "PROT_ELITES",
         "Health": "HEALTH", "DMG to target out of cover": "DMG_OUT_OF_COVER", "Damage to Armor": "DMG_TO_ARMOR"}
PT = {"CRIT_CHANCE": "chance crítica", "CRIT_DAMAGE": "dano crítico", "ARMOR_REGEN": "regeneração de armadura", "HAZARD": "proteção contra perigos"}
CORES = {"Red Core": "WEAPON_DAMAGE", "Blue Core": "ARMOR", "Yellow Core": "SKILL_TIER", "Weapon Damage": "WEAPON_DAMAGE", "Armor": "ARMOR", "Skill Tier": "SKILL_TIER"}
ALIAS = {"Ninja Backpack": "NinjaBike Messenger Bag", "Ceska": "Česká Výroba S.R.O.", "Negotiator's": "Negotiator's Dilemma", "Negotiator": "Negotiator's Dilemma",
         "Chatterbox": "The Chatterbox", "FAMAS": "FAMAS 2010", "Model 700": "Model 700", "SR1": "SR-1", "MK46": "Military Mk46", "M870": "M870 Express",
         "1886 Rifle": "1886", "Mantis": "Mantis", "TDI Kard": 'TDI "Kard" Custom', "Dodge City": "Dodge City Gunslinger's Holster", "Birdie's": "Birdie's Quick Fix Pack"}
SPECS = {"Sharpshooter": "Atirador de Elite (Sharpshooter)", "Survivalist": "Sobrevivencialista (Survivalist)", "Demolitionist": "Demolidor (Demolitionist)",
         "Gunner": "Artilheiro (Gunner)", "Technician": "Técnico (Technician)", "Tehnician": "Técnico (Technician)", "Firewall": "Firewall"}
SIGNATURE = {"Sharpshooter": "TAC-50 C", "Survivalist": "Besta explosiva (Crossbow)", "Demolitionist": "Lança-granadas M32A1", "Gunner": "Minigun M134",
             "Technician": "Lança-mísseis P-017", "Tehnician": "Lança-mísseis P-017", "Firewall": "Lança-chamas K8-JetStream"}
PLATFORM = {"Seeker Mine": "Seeker Mine", "Shield": "Ballistic Shield", "Ballistic Shield": "Ballistic Shield", "Hive": "Hive", "Pulse": "Pulse", "Drone": "Drone",
            "Turret": "Turret", "Chem Launcher": "Chem Launcher", "Sticky Bomb": "Sticky Bomb", "Trap": "Trap", "Firefly": "Firefly"}

guns = {w["name"]: w for w in CAT["weapons"]}
exotics = {g["name"]: g for g in CAT["exoticGear"]}
talents = {re.sub(r" \((Chest|Backpack)\)$", "", t["name"]): t["name"] for t in CAT["talents"]}
owners = {s["name"]: s for s in CAT["sets"]}


def fail(msg):
    raise SystemExit("ERRO: " + msg)


def lookup(name, table):
    n = ALIAS.get(name, name)
    if n in table:
        return n
    hits = [k for k in table if k.lower().startswith(n.lower())]
    return min(hits, key=len) if hits else None


def alternatives(name):
    """"A, B or C" / "A/B" → (primeira opção, outras)"""
    parts = [x.strip() for x in re.split(r", or |, | or |/", name) if x.strip()]
    return parts[0], parts[1:]


def details(text, entry, where):
    """Atributos, núcleo e talento a partir de "Crit Chance, Crit Damage & Glass Cannon"."""
    notes = []
    for part in re.split(r", | & | and ", re.sub(r'"', "", text)):
        opts = [o.strip() for o in re.split(r" or |/", part) if o.strip()]
        first, rest = opts[0], opts[1:]
        if first == "2x blue attributes":
            notes.append("Atributos: dois azuis à sua escolha")
        elif first in CORES and "cores" in entry:
            entry["cores"] = [{"stat": CORES[first]}]
        elif first in STATS:
            entry["attributes"].append({"stat": STATS[first]})
            notes += [f"ou {PT.get(STATS[o], o)} no lugar de {PT.get(STATS[first], first)}" for o in rest]
        elif first in talents:
            entry["talent"] = first
            notes += [f"Talento alternativo: {o}" for o in rest]
        else:
            fail(f"não entendi '{first}' em {where}")
    return notes


def gear(slot, raw):
    m = re.match(r"(Prototype )?(?:((?:Red|Blue|Yellow) Core) )?(.*?)(?: with (.*))?$", raw)
    proto, core, name, rest = m.groups()
    exo = lookup(name, exotics)
    name, others = (name, []) if exo else alternatives(name)
    e = dict(name="", set="", rarity="HIGH_END", cores=[{"stat": CORES[core]}] if core else [], attributes=[], mods=[], talent="", notes="")
    named = {g["name"]: g for g in CAT["gear"] if g["slot"] == slot and g["rarity"] == "NAMED"}
    if exo:
        e.update(name=exo, rarity="EXOTIC", talent=exotics[exo]["talent"])
        if exotics[exo]["slot"] != slot:
            fail(f"{exo} não é {slot}")
    elif name.startswith("Improvised"):
        e.update(name=next(g["name"] for g in CAT["gear"] if g["slot"] == slot and g["name"].startswith("Improvised")))
    elif lookup(name, named):
        g = named[lookup(name, named)]
        e.update(name=g["name"], set=g["set"], rarity="NAMED", talent=g["talent"])
    elif lookup(name, owners):
        o = owners[lookup(name, owners)]
        piece = next((g for g in CAT["gear"] if g["slot"] == slot and g["set"] == o["name"] and g["rarity"] != "NAMED"), None)
        e.update(name=piece["name"] if piece else o["name"], set=o["name"], rarity="GEAR_SET" if o["gearSet"] else "HIGH_END",
                 talent=o["chestTalent"] if slot == "CHEST" else o["backpackTalent"] if slot == "BACKPACK" else "")
    else:
        fail(f"peça desconhecida: {raw} ({slot})")
    notes = (["ou " + " / ".join(others)] if others else []) + (details(rest, e, raw) if rest else [])
    e["notes"] = "; ".join(notes)
    if proto:
        e["prototype"] = True
    return e


def weapon(raw):
    raw = re.sub(r" \(for Augment stacking\)", "", raw)
    m = re.match(r"(Prototype )?(.*?)(?: with (.*))?$", raw)
    first, others = alternatives(m.group(2))
    n = lookup(first, guns)
    if not n:
        return None
    w = guns[n]
    e = dict(name=n, cls=w["cls"], rarity=w["rarity"], attributes=[], mods=[], talent=w["talent"], notes="")
    notes = (["ou " + " / ".join(others)] if others else []) + (details(m.group(3), e, raw) if m.group(3) else [])
    e["notes"] = "; ".join(notes)
    if m.group(1):
        e["prototype"] = True
    return e


def skill(raw):
    raw = raw.replace("Striker Shield", "Striker Ballistic Shield").strip()
    if raw == "Decoy":
        return dict(platform="Decoy", variant="Holographic Distraction")
    p = max((p for p in PLATFORM if raw.endswith(p)), key=len)
    v = raw.removesuffix(p).strip()
    if v and not any(s["platform"] == PLATFORM[p] and s["name"] == v for s in CAT["skills"]):
        fail("skill desconhecida: " + raw)
    return dict(platform=PLATFORM[p], variant=v)


TIPS = [(r"Aim for (?:at least )?(\d+)%\+? Crit Chance", lambda m: f"Mire {m.group(1)}% ou mais de chance crítica; depois disso, prefira dano crítico nos atributos e mods."),
        (r"Protection from Elites 11%\+", lambda m: "Use mods de proteção contra elites (11% ou mais) em todos os espaços."),
        (r"upgraded to Prototype with Paradox", lambda m: "Rende mais com peças Protótipo e o aprimoramento Paradox."),
        (r"Technician specialization, we can use a red core", lambda m: "Com o Técnico (+1 nível), dá para usar um núcleo vermelho em qualquer peça e manter nível 6 de habilidade."),
        (r"3x Empress \+ 2x Hana-U", lambda m: "O alvo é 3 peças Empress e 2 Hana-U."),
        (r"4x Rigger", lambda m: "O alvo é 4 peças Rigger, incluindo colete e mochila do conjunto.")]


def role(t, c):
    s = t.lower()
    spec = c.get("Specialization", "")
    if "healer" in s or "support" in s and "tech support" not in s or "field general" in s:
        return "HEALER"
    if "tank" in s and "crit tank" not in s or "aegis" in s:
        return "TANK"
    if re.search("refactor|skill|hard wired|foam|status|drone|ember|burn", s):
        return "SKILL"
    if re.search("armored|belstone|core strength|armor regen|crit tank", s):
        return "HYBRID"
    return "DPS"


def convert(c, src):
    """Uma build na notação do guia → build do app + metadados."""
    title = c["title"]
    lost, gaps = [], []
    slots = {}
    for i, k in enumerate(("Weapon Slot #1", "Weapon Slot #2", "Weapon Slot #3")):
        if k not in c:
            continue
        w = weapon(c[k])
        if not w:
            lost.append({"Any preferred weapon": "a arma secundária é livre", "Rifle or SMG with In Sync": "a outra arma é um rifle ou SMG com In Sync"}.get(c[k]) or fail("arma: " + c[k]))
            continue
        want = "SIDEARM" if w["cls"] == "PISTOL" else "PRIMARY" if "PRIMARY" not in slots else "SECONDARY"
        if want in slots:
            fail(f"dois itens em {want}: {title}")
        slots[want] = w
    parts = {}
    for k, s in SLOTS.items():
        if k not in c or c[k] == "?":
            gaps.append({"MASK": "máscara", "BACKPACK": "mochila", "CHEST": "colete", "GLOVES": "luvas", "HOLSTER": "coldre", "KNEEPADS": "joelheiras"}[s])
        else:
            parts[s] = gear(s, c[k])
    mods = [STATS[re.sub(r" Screenshot:.*", "", x).strip()] for x in c.get("Gear Mods", "").split("|") if x.strip()]
    for s in ("MASK", "CHEST", "BACKPACK"):
        if mods and s in parts:
            parts[s]["mods"] = [{"line": {"stat": mods[0]}}]
    if len(mods) > 1:
        lost.append("mods de " + " ou ".join(PT[m] for m in mods))
    names = [x.strip() for x in re.sub(r" Screenshot:.*", "", c.get("Skills", "")).split("|") if x.strip()]
    ks = [skill(x) for x in names]
    # As duas primeiras de plataformas diferentes, dando preferência às que têm variante definida.
    pick = []
    for k in sorted(ks, key=lambda k: not k["variant"]):
        if len(pick) < 2 and all(k["platform"] != p["platform"] for p in pick):
            pick.append(k)
    for k in pick:
        if not k["variant"]:
            k["variant"] = next(s["name"] for s in CAT["skills"] if s["platform"] == k["platform"])
            k["notes"] = "A fonte não diz a variante."
    if len(names) > 2:
        lost.append("a fonte cita estas skills como opções: " + ", ".join(names))
    sp = re.match(r"\w+", c["Specialization"]).group(0) if c.get("Specialization") else ""
    if sp:
        slots["SIGNATURE"] = dict(name=SIGNATURE[sp], cls="SIGNATURE")
    if "|" in c.get("Specialization", ""):
        lost.append("especialização alternativa: " + SPECS[c["Specialization"].split("|")[1].strip()])
    tip = [f(m) for rx, f in TIPS if (m := re.search(rx, c.get("Pro Tip", "")))]
    if c.get("Pro Tip") and not tip:
        fail("dica sem tradução: " + c["Pro Tip"])
    notes = tip + c.get("notes", [])
    if lost:
        s = "; ".join(lost)
        notes.append(s[0].upper() + s[1:] + ".")
    if gaps:
        notes.append("Não informado pela fonte: " + ", ".join(gaps) + ".")
    build = dict(id=hashlib.sha1((src["url"] + json.dumps(c, sort_keys=True, ensure_ascii=False)).encode()).hexdigest()[:16], name=title, role=c.get("role") or role(title, c),
                 specialization=SPECS.get(sp, ""), weapons=slots, gear=parts, skills={str(i + 1): k for i, k in enumerate(pick)}, notes="\n".join(notes))
    return dict(build=build, mode=c["mode"], activities=c["activities"], prototype=any(p.get("prototype") for p in [*parts.values(), *slots.values()]),
                partial=bool(gaps or not pick or not sp or len(slots) < 2), **src)


def grindout(page):
    s = re.sub(r"(?s)<(script|style|svg|noscript|nav|footer).*?</\1>", "", page)
    s = html.unescape(re.sub(r"<[^>]+>", "", re.sub(r"<(br|/p|/li|/h\d|/tr|/div|/t[dh])[^>]*>", "\n", s)))
    lines = [x for x in (re.sub(r"\s+", " ", x).strip() for x in s.split("\n")) if x]
    if "UPDATED 21 Dec 2026" not in lines:
        fail("a página do Grindout mudou: confira a data e o conteúdo antes de atualizar")
    out, cur, key, sec = [], None, None, ""
    for i, l in enumerate(lines):
        if re.match(r"(The )?best .*builds?\b", l, re.I) and len(l) < 120:
            sec = l
        if l == "Build Component":
            title = re.sub(r"^(\d+\.|Variant #\d+:)\s*", "", lines[i - 1])
            cur, key = {"title": title, "sec": sec}, None
            out.append(cur)
        elif cur is None:
            continue
        elif l in KEYS:
            key = l
        elif re.match(r"Build (showcase|store link)|Screenshot:", l):
            cur = None
        elif key:
            cur[key] = (cur.get(key, "") + " " + l).strip()
    # O histórico da página data as demais seções de abril a setembro de 2026; só a da temporada atual é recente.
    recent = [c for c in out if "Spearfall" in c.pop("sec")]
    if not recent:
        fail("seção Spearfall não encontrada")
    return [{**c, "activities": ["Spearfall"], "mode": "PVE"} for c in recent]


def L(title, activities, w1="", w2="", w3="", spec="", mask="", backpack="", chest="", gloves="", holster="", knees="", mods="", skills="", notes=(), mode="PVE", role=None):
    c = {"title": title, "activities": activities, "mode": mode, "notes": list(notes), "role": role}
    for k, v in zip(("Weapon Slot #1", "Weapon Slot #2", "Weapon Slot #3", "Specialization", "Mask", "Backpack", "Chest", "Gloves", "Holster", "Kneepads", "Gear Mods", "Skills"),
                    (w1, w2, w3, spec, mask, backpack, chest, gloves, holster, knees, mods, skills)):
        if v:
            c[k] = v
    return c


# Guias escritos antes da Year 8 Season 4 (26/11/2026) ou sem as mudanças dela.
PRE = "Guia feito para a atualização Y8S3.3: a Season 4 mudou alguns valores, então confira no jogo."

OTHERS = [
    (dict(source="OnlyFarms", author="Equipe OnlyFarms", url="https://onlyfarms.gg/guides/the-division-2-builds-best-builds-for-pve/", date="2026-12-16", dateKind="atualizado"), [
        L("Ember Engine Burn with Fafnir", ["PvE geral", "Spearfall"], "Fafnir", "Urban MDR", spec="Firewall", mask="Vile", backpack="Yellow Core Ember Engine with Status Effects",
          chest="Yellow Core Ember Engine with Status Effects", gloves="Yellow Core Ember Engine with Status Effects", holster="Yellow Core Ember Engine with Status Effects",
          skills="Firestarter Chem Launcher | Incinerator Turret", notes=["Joelheiras: qualquer peça de nível de habilidade com efeitos de estado.",
          "Urban MDR com o talento Distracted. Em grupo, troque o Firestarter por Riot Foam quando precisar segurar os inimigos."]),
        L("Solo Striker (Rifle Version)", ["PvE geral", "Lendário"], "First Bloom", "Gear Shift", spec="Gunner", mask="Striker", backpack="Striker", chest="Striker",
          gloves="Deathgrips", holster="Striker", knees="Turmoil", skills="Crusader Ballistic Shield | Decoy",
          notes=["Pistola/escopeta: Sheriff com mod de chance crítica.", "Use 2 ou 3 núcleos azuis. A fonte não diz a variante do escudo."]),
        L("Solo Striker (SMG & Shotgun Version)", ["PvE geral", "Lendário"], "Backfire", "Stack Broker", spec="Gunner", mask="Blue Core Striker", backpack="Memento",
          chest="Blue Core Striker", gloves="Deathgrips", holster="Blue Core Striker", knees="Blue Core Striker", skills="Crusader Ballistic Shield | Reviver Hive",
          notes=["A fonte pede quatro peças Striker de núcleo azul, uma delas Protótipo com dano crítico.", "Alvo citado: 58% de chance crítica e 144% de dano crítico."]),
        L("Iron Will Headshot Sniper", ["PvE geral", "Lendário"], "Prima Donna", spec="Sharpshooter", mask="Red Core Hotshot with Headshot Damage", backpack="Melon Baller",
          chest="Iron Will", gloves="Red Core Hotshot with Headshot Damage", holster="Red Core Hotshot with Headshot Damage", knees="Red Core Hotshot with Headshot Damage",
          mods="Headshot Damage", skills="Decoy | Reviver Hive", role="DPS",
          notes=["Aces & Eights serve no lugar de Hotshot. Opções de arma: Mantis, Shroud, Nemesis e The White Death.", "Não exige peça Protótipo. Jogue atrás de cobertura: cada dano sofrido gasta um acúmulo da Prima Donna."]),
        L("Fafnir with Hunter's Fury", ["PvE geral", "Spearfall"], "Fafnir", spec="Gunner", mask="The Catalyst", backpack="The Setup", chest="Hunter's Fury", gloves="Hunter's Fury",
          holster="Hunter's Fury", knees="Hunter's Fury", skills="Crusader Ballistic Shield | Reviver Hive", role="DPS",
          notes=["Mire 55% ou mais de chance crítica.", "Coyote's Mask no lugar de The Catalyst para foco em crítico. Loaded for Bear é uma troca opcional de luvas."]),
    ]),
    (dict(source="XBoosty", author="Kolba", url="https://xboosty.com/blog/the-division-2/best-division-2-builds-for-spearfall-legendary-open-world-escalation-and-solo-91", date="2026-12-18", dateKind="atualizado"), [
        L("Belstone Striker with The Ratel", ["Spearfall", "Lendário"], "The Ratel", spec="Technician", mask="Striker with Crit Chance or Crit Damage", backpack="Striker with Crit Chance or Crit Damage",
          chest="Blue Core Everyday Carrier with Crit Chance & Crit Damage", holster="Blue Core Striker with Crit Chance or Crit Damage", knees="Striker with Crit Chance or Crit Damage",
          skills="Reviver Hive", notes=["Luvas livres.", "Para jogar atrás de cobertura no mundo aberto Lendário: o colete repara 1% de armadura por segundo."]),
        L("Armored Striker with Memento", ["Spearfall", "Lendário"], "The Ratel", mask="Blue Core Striker", backpack="Memento", chest="Blue Core Striker", gloves="Blue Core Deathgrips",
          holster="Blue Core Striker", knees="Blue Core Striker", skills="Reviver Hive", notes=["Especialização à sua escolha.", "Espere na cobertura o primeiro troféu e depois encadeie os abates."]),
        L("Aces & Eights Sniper", ["Spearfall", "Lendário"], "Prima Donna", spec="Sharpshooter", mask="Aces & Eights", backpack="The Gift", chest="Iron Will", gloves="Aces & Eights",
          holster="Aces & Eights", knees="Aces & Eights", skills="Decoy", notes=["Mantis é a melhoria: headshots fatais renovam o Decoy."]),
        L("Concentrated Company Group DPS", ["Spearfall", "Escalation"], "Sheriff", "GR9 with Frenzy", mask="Concentrated Company", chest="Equalizer",
          gloves="Concentrated Company", holster="Concentrated Company", knees="Concentrated Company", mods="Crit Chance",
          notes=["Alvo: 60% de chance crítica e dois aprimoramentos Paradox. Glass Cannon perfeito no colete dá mais dano, com mais risco.",
                 "A fonte pede 4 peças do conjunto sem dizer em quais espaços; aqui estão máscara, luvas, coldre e joelheiras."]),
        L("Field General Squad Support", ["Spearfall", "Lendário"], "Vertigo", spec="Technician", mask="Forward Observer", backpack="Yellow Core Field General", chest="Yellow Core Field General",
          gloves="Yellow Core Field General", holster="Yellow Core Field General",
          notes=["Só compensa em grupo coordenado e com nível 6 de habilidade.", "A fonte pede 4 peças do conjunto sem dizer em quais espaços; o colete e a mochila têm os talentos do conjunto."]),
        L("Aegis Health Tank", ["Spearfall", "Escalation"], "The Apartment", "Underboss", spec="Firewall", mask="Aegis", backpack="Palisade", chest="Palisade with Obliterate",
          gloves="Aegis", holster="Aegis", knees="Aegis", skills="Striker Ballistic Shield | Defender Drone",
          notes=["Mochila: a fonte só pede o talento Perfect Clutch, sem dizer a marca (aqui, Palisade como exemplo).", "Cerca de 5,4 milhões de vida e 2,8 milhões de armadura, segundo a fonte."]),
        L("Core Strength Hybrid with Memento", ["Spearfall", "Lendário"], mask="Blue Core Core Strength", backpack="Memento", gloves="Blue Core Core Strength", holster="Salvo",
          knees="Blue Core Core Strength", chest="Blue Core Core Strength", spec="Firewall", skills="Striker Ballistic Shield | Reviver Hive",
          notes=["Cinco núcleos de armadura e dois de dano de arma, com Paradox em todas as peças.", "Arma não informada pela fonte."]),
    ]),
    (dict(source="LFCarry", author="LFCarry PRO team", url="https://lfcarry.com/guides/division-2-striker-battlegear-build-guide", date="2026-12-05", dateKind="atualizado"), [
        L("Striker Obliterate PvE", ["PvE geral", "Countdown"], "St. Elmo's Engine", "ACS-12", spec="Gunner", mask="Coyote's Mask", backpack="Striker", chest="Ceska with Obliterate",
          gloves="Striker", holster="Striker", knees="Striker", mods="Crit Damage", skills="Crusader Ballistic Shield | Reviver Hive",
          notes=["Comece com a ACS-12: cada chumbo conta como um acúmulo do Striker.", "Alvo: 50% a 52% de chance crítica na ficha; a Coyote's Mask completa até 60%.", PRE]),
        L("Striker Raid Boss 200 Stacks", ["Raid", "Incursão"], "St. Elmo's Engine", "ACS-12", spec="Gunner", mask="Coyote's Mask", backpack="Striker", chest="Striker",
          gloves="Striker", holster="Striker", knees="Fox's Prayer", mods="Crit Damage", skills="Crusader Ballistic Shield | Reviver Hive",
          notes=["Seis núcleos vermelhos em grupo com curandeiro.", "Ouroboros é a alternativa para chefes a menos de 15 m.", PRE]),
        L("Striker Solo Memento", ["Lendário", "PvE geral"], "St. Elmo's Engine", "ACS-12", spec="Gunner", mask="Striker", backpack="Memento", chest="Ceska with Obliterate",
          gloves="Striker", holster="Striker", knees="Striker", mods="Crit Damage", skills="Crusader Ballistic Shield | Reviver Hive",
          notes=["A fonte pede 4 núcleos vermelhos e 2 azuis, sem dizer em quais peças.", "Alvo: 58% a 60% de chance crítica.", PRE]),
    ]),
    (dict(source="LFCarry", author="LFCarry PRO team", url="https://lfcarry.com/guides/division-2-hunters-fury-build", date="2026-11-21", dateKind="atualizado"), [
        L("Hunter's Fury Dark Zone", ["Dark Zone", "Conflito"], "Ouroboros", spec="Firewall", mask="Hunter's Fury", backpack="Matador", chest="Sokolov with Intimidate",
          gloves="Hunter's Fury", holster="Hunter's Fury", knees="Hunter's Fury", skills="Striker Ballistic Shield", mode="PVP", role="DPS",
          notes=["2 núcleos vermelhos e 4 azuis; a fonte não diz em quais peças.", "Eagle Bearer é a troca indicada para a arma.", PRE]),
        L("Hunter's Fury Solo Heroic", ["PvE geral"], "Ouroboros", "ACS-12", spec="Firewall", mask="Hunter's Fury", backpack="Memento", chest="Sokolov with Obliterate",
          gloves="Hunter's Fury", holster="Hunter's Fury", knees="Hunter's Fury", mods="Crit Damage", skills="Striker Ballistic Shield",
          notes=["4 núcleos vermelhos, 3 azuis e 1 amarelo, contando os três da Memento.", "Alvo: 54% de chance crítica. Dark Winter substitui a Ouroboros.", PRE]),
        L("Hunter's Fury Countdown Anti-Hunter", ["Countdown"], "Scorpio", "Clockwork", spec="Gunner", mask="Hunter's Fury", backpack="Memento", chest="Zero F's",
          gloves="Hunter's Fury", holster="Hunter's Fury", knees="Hunter's Fury", mods="Protection from Elites", role="DPS",
          notes=["3 núcleos vermelhos, 4 azuis e 1 amarelo, contando os três da Memento.", PRE]),
    ]),
    (dict(source="LFCarry", author="LFCarry PRO team", url="https://lfcarry.com/guides/division-2-eagle-bearer", date="2026-11-21", dateKind="atualizado"), [
        L("Eagle Bearer DZ Bruiser", ["Dark Zone", "Conflito"], "Eagle Bearer", mask="Catharsis", backpack="Matador", chest="Ceska with Unbreakable", gloves="Contractor's Gloves",
          holster="Fenris", knees="Fox's Prayer", mode="PVP", role="TANK",
          notes=["4 núcleos azuis e 2 vermelhos; a fonte não diz em quais peças.", "Terceiro atributo da arma: dano a alvos fora de cobertura.", PRE]),
    ]),
    (dict(source="LFCarry", author="LFCarry PRO team", url="https://lfcarry.com/guides/division-2-apex-protocol", date="2026-11-21", dateKind="atualizado"), [
        L("Apex Protocol Memento Hybrid", ["PvE geral"], "Capacitor", "Harmony", spec="Technician", mask="Apex Protocol", backpack="Memento", chest="Apex Protocol", gloves="Apex Protocol",
          holster="Apex Protocol", knees="Ceska", skills="Striker Drone", role="HYBRID",
          notes=["A fonte pede colete e mais 3 peças Apex, Memento e uma Česká, sem fixar os outros espaços.", "St. Elmo's Engine é a alternativa para acumular mais rápido.", PRE]),
    ]),
    (dict(source="LFCarry", author="LFCarry PRO team", url="https://lfcarry.com/guides/division-2-builds", date="2026-11-17", dateKind="atualizado"), [
        L("Foundry Bulwark Shield Tank", ["Raid"], w3="Regulus", mask="Catharsis", backpack="Blue Core Foundry Bulwark", chest="Pointman", gloves="Blue Core Foundry Bulwark",
          holster="Blue Core Foundry Bulwark", knees="Blue Core Foundry Bulwark", role="TANK", notes=["Todos os núcleos azuis.", PRE]),
        L("Future Initiative Raid Healer", ["Raid", "Incursão", "Lendário"], "Scorpio", mask="Coyote's Mask", backpack="Yellow Core Alps with Opportunistic", chest="Yellow Core Future Initiative",
          gloves="Yellow Core Future Initiative", holster="Yellow Core Future Initiative", knees="Yellow Core Future Initiative", role="HEALER", notes=["Todos os núcleos amarelos.", PRE]),
    ]),
    (dict(source="LepreStore", author="Graham Smith", url="https://leprestore.com/guides/division2/division-2-solo-legendary-build-spearfall/", date="2026-12-21", dateKind="publicado"), [
        L("August & Field General Precision", ["Spearfall", "Lendário"], "August", "Power Spike", mask="Forward Observer", backpack="Field General", chest="Field General",
          gloves="Field General", holster="Field General", knees="Field General", role="DPS",
          notes=["Acerte o corpo para acumular Convergent, recarregue e gaste os 10 s de bônus no ponto fraco.", "Blackout (X-45) é a opção de pistola contra drones e torretas."]),
        L("Sentinel Guardian Skill", ["Spearfall", "Lendário"], "Sentinel", backpack="Yellow Core Field General", chest="Yellow Core Field General", gloves="Yellow Core Field General", role="SKILL",
          notes=["A fonte pede 3 peças Field General e núcleos de nível de habilidade, sem dizer em quais espaços."]),
        L("Apex Protocol Prototype", ["Spearfall", "Lendário", "Protótipo"], mask="Prototype Apex Protocol", backpack="Prototype Apex Protocol", chest="Prototype Apex Protocol",
          gloves="Prototype Apex Protocol", role="HYBRID", notes=["Peças só caem em atividades Lendárias. Misture núcleos de dano, armadura e habilidade.",
          "A fonte não diz quais espaços usam o conjunto nem as armas."]),
    ]),
    (dict(source="YouTube", author="King Macho", url="https://www.youtube.com/watch?v=8EAuWwoDFyc", date="2026-12-05", dateKind="publicado por volta de"), [
        L("Field General Ultimate Support", ["Spearfall"], "Pestilence", "GR9 with Perpetuation", "TDI Kard", mask="Yellow Core Field General with Status Effects",
          backpack="Ninja Backpack", chest="Yellow Core Field General with Status Effects", gloves="Blue Core Field General with Status Effects",
          holster="Blue Core Picaro's Holster with Status Effects & Skill Haste", knees="Blue Core Grease with Skill Haste", skills="Banshee Pulse | Riot Foam Chem Launcher",
          notes=["Segunda skill flexível: cobertura inteligente, Riot Foam ou armadilha de choque.", "Dados tirados do resumo do vídeo; confira os detalhes nele."]),
    ]),
    (dict(source="YouTube", author="Died Again Gaming", url="https://www.youtube.com/watch?v=CixJ_aFeluQ", date="2026-11-30", dateKind="publicado por volta de"), [
        L("100% HazPro Backfire Striker", ["Farm de XP", "PvE geral"], "Backfire", mask="Blue Core Striker", chest="Blue Core Striker", gloves="Blue Core Striker", holster="Blue Core Striker",
          knees="Nurse's Kneepads", role="TANK", notes=["Dados tirados do resumo do vídeo; as posições das peças Striker são uma sugestão."]),
    ]),
    (dict(source="YouTube", author="TuxedoBandido", url="https://www.youtube.com/watch?v=7BZ5U9Ipb08", date="2026-11-28", dateKind="publicado por volta de"), [
        L("Field General with Vertigo", ["Spearfall"], "Vertigo", mask="Forward Observer", backpack="Lavoisier", chest="Field General", gloves="Field General", holster="Field General", knees="Field General",
          notes=["Dados tirados do resumo do vídeo; confira os atributos nele."]),
    ]),
]


def main():
    if len(sys.argv) > 1:
        page = pathlib.Path(sys.argv[1]).read_text(encoding="utf-8", errors="replace")
    else:
        with urllib.request.urlopen(urllib.request.Request(GRINDOUT, headers={"User-Agent": "catalog-builder/1.0"}), timeout=60) as r:
            page = r.read().decode("utf-8")
    src = dict(source="Grindout", author="Kenny Black", url=GRINDOUT, date="2026-12-21", dateKind="seção Spearfall, página atualizada")
    out = [convert(c, src) for c in grindout(page)] + [convert(c, s) for s, cs in OTHERS for c in cs]
    if len({x["build"]["id"] for x in out}) != len(out):
        fail("identificadores repetidos")
    (ASSETS / "featured_builds.json").write_text(json.dumps(out, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    Counter = collections.Counter
    print(len(out), "builds", Counter(x["source"] for x in out), Counter(x["build"]["role"] for x in out), Counter(a for x in out for a in x["activities"]))


if __name__ == "__main__":
    main()
