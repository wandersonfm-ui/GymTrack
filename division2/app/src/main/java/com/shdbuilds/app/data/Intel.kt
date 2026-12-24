package com.shdbuilds.app.data

import java.time.LocalDate

/** Novidade da temporada, com a fonte. [start]/[end] só existem em eventos com data. */
data class Intel(val tag: String, val title: String, val lines: List<String>, val source: String, val url: String, val start: LocalDate? = null, val end: LocalDate? = null) {
    fun status(today: LocalDate) = when {
        start == null -> ""
        today < start -> "Começa em ${start.br()}"
        end == null -> "Desde ${start.br()}"
        today > end -> "Encerrado em ${end.br()}"
        else -> "Ativo até ${end.br()}"
    }
    fun over(today: LocalDate) = end != null && today > end
}

private fun LocalDate.br() = "%02d/%02d/%d".format(dayOfMonth, monthValue, year)

data class Video(val title: String, val channel: String, val url: String)

/** Conteúdo fixo desta versão do app, reunido em 24/12/2026. */
object IntelFeed {
    private const val LEPRE = "https://leprestore.com/guides/division2/division-2-solo-legendary-build-spearfall/"
    private const val XB = "https://xboosty.com/blog/the-division-2/best-division-2-builds-for-spearfall-legendary-open-world-escalation-and-solo-91"
    private const val ONLY = "https://onlyfarms.gg/guides/the-division-2-builds-best-builds-for-pve/"

    val news = listOf(
        Intel("Evento", "Polar Light", listOf("Chefes do evento soltam os esquemas de atributo principal", "Prima Donna é um dos exóticos em destaque"), "LepreStore", LEPRE, LocalDate.of(2026, 12, 17), LocalDate.of(2027, 1, 7)),
        Intel("Evento", "Tech Overdrive", listOf("+3 níveis de habilidade durante a semana", "Parte do evento Polar Light"), "LepreStore", LEPRE, LocalDate.of(2026, 12, 29), LocalDate.of(2027, 1, 5)),
        Intel("Temporada", "Year 8 Season 4: Spearfall", listOf("Novo conjunto: Field General", "Novos exóticos: August, Sentinel, The Ratel e Forward Observer", "Lendário passa a ser a maior dificuldade"), "XBoosty", XB, LocalDate.of(2026, 11, 26)),
        Intel("Atualização", "Y8S4.1", listOf("Peças Protótipo valem por inteiro em todas as dificuldades", "Apex Protocol só cai em atividades Lendárias", "Dá para trocar o atributo principal de peças Protótipo"), "LepreStore", LEPRE, LocalDate.of(2026, 12, 16)),
        Intel("Balanceamento", "Conjuntos que mudaram", listOf("Hunter's Fury: 35% de armadura e 100% de vida por abate", "Concentrated Company: 4% por acúmulo", "Aegis: +100% de vida com 2 peças", "Core Strength: 50% dos outros dois núcleos"), "XBoosty", XB),
        Intel("Balanceamento", "Ameaça por bala", listOf("Escopetas, SMGs e pistolas geram o dobro", "Fuzis e rifles geram metade"), "OnlyFarms", ONLY),
        Intel("Balanceamento", "Prima Donna", listOf("5 acúmulos de +22% (antes, 10 de +11%)", "Cada dano sofrido gasta 1 acúmulo"), "OnlyFarms", ONLY),
        Intel("Lendário", "Contra-Augments", listOf("Atire no ponto fraco destacado antes de o aprimoramento ativar", "Acertos em outras partes enchem a barra mais rápido"), "LepreStore", LEPRE),
    )

    private fun yt(id: String, title: String, channel: String) = Video(title, channel, "https://www.youtube.com/watch?v=$id")
    val videos = listOf(
        yt("q_-gvuNUOwM", "I Was Wrong About Apex Protocol... This Build Solos Legendary | The Division 2", "DJTICKLE"),
        yt("2OEFjBjWhpo", "The ONLY PvP Build You Need for Spearfall in The Division 2", "Unknown1Z1"),
        yt("rx7j8ZTMmsI", "The Division 2 - FIELD GENERAL Tank Build! Insane Legendary Group Support", "GCROCK"),
        yt("fQ6MWFxLkLk", "TIER 4 ESCALATION Solo with ACES! Build Breakdown The Division 2 Spearfall Y8S4", "GasMarijo"),
        yt("IJHuRZBNsQQ", "THIS BUILD ANNIHILATES LEGENDARY OPEN WORLD - BEST SOLO BUILD FOR TOKEN & CORE FARM | The Division 2", "Running Butcher"),
        yt("BiJKZj_mG6s", "Apex Protocol Build for Solo Legendary & Unlimited Skills", "TuxedoBandido"),
        yt("gNR2mGNEMgI", "Apex Protocol Got BUFFED... Now It's My Favorite Build | Division 2 Y8S4", "RogueGold"),
        yt("hVWcoBBAyRc", "This Striker Prototype Build DOMINATES Legendary & Escalation...8M Crits & 400% Damage! (Division 2)", "FragSavage"),
        yt("0ACYwj7PIcc", "Best Solo Apex Protocol DPS Build Guide [The Division 2]", "mirae-ro"),
        yt("auX4hdB2gME", "New \"FIELD GENERAL\" Just Dethroned Every Support Build | Division 2 Y8S4", "RogueGold"),
        yt("8EAuWwoDFyc", "Field General Is the ULTIMATE Support Build! | The Division 2 2026 NEW KING IS HERE", "King Macho"),
        yt("7BZ5U9Ipb08", "This Is the Best Field General Build I've Found (So Far)", "TuxedoBandido"),
        yt("CixJ_aFeluQ", "Ignore Every Guardian Mechanic! 100% HazPro Backfire Heroic Farm | Division 2", "Died Again Gaming"),
    )
}
