package com.zapret.android.model

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StrategyRepository @Inject constructor() {

    private val strategies = listOf(
        Strategy(
            id = "combo",
            name = "Комбо",
            description = "Оптимальный набор методов для большинства провайдеров",
            args = listOf("--split-tls=sni", "--disorder", "--fake-tls", "--filter-tcp=443")
        ),
        Strategy(
            id = "uni1",
            name = "Универсальная #1",
            description = "Разбивка TLS на SNI",
            args = listOf("--split-tls=sni", "--filter-tcp=443")
        ),
        Strategy(
            id = "uni2",
            name = "Универсальная #2",
            description = "TLS split + disorder",
            args = listOf("--split-tls=sni", "--disorder", "--filter-tcp=443")
        ),
        Strategy(
            id = "uni3",
            name = "Универсальная #3",
            description = "TLS record split на SNI",
            args = listOf("--tlsrec=sni", "--filter-tcp=443")
        ),
        Strategy(
            id = "uni4",
            name = "Универсальная #4",
            description = "TLS split + OOB данные",
            args = listOf("--split-tls=sni", "--oob", "--filter-tcp=443")
        ),
        Strategy(
            id = "uni5",
            name = "Универсальная #5",
            description = "Fake TLS пакет",
            args = listOf("--fake-tls", "--filter-tcp=443")
        ),
        Strategy(
            id = "uni6",
            name = "Универсальная #6",
            description = "TLS split + fake TLS",
            args = listOf("--split-tls=sni", "--fake-tls", "--filter-tcp=443")
        ),
        Strategy(
            id = "uni7",
            name = "Универсальная #7",
            description = "Разбивка на первом байте",
            args = listOf("--split-tls=pos:1", "--filter-tcp=443")
        ),
        Strategy(
            id = "uni8",
            name = "Универсальная #8",
            description = "TLS split + disorder + OOB",
            args = listOf("--split-tls=sni", "--disorder", "--oob", "--filter-tcp=443")
        ),
        Strategy(
            id = "uni9",
            name = "Универсальная #9",
            description = "HTTP split + TLS split",
            args = listOf("--split-http-req=method", "--split-tls=sni", "--filter-tcp=80,443")
        ),
        Strategy(
            id = "uni10",
            name = "Универсальная #10",
            description = "TLS record + disorder",
            args = listOf("--tlsrec=sni", "--disorder", "--filter-tcp=443")
        )
    )

    fun getAll(): List<Strategy> = strategies
    fun getById(id: String): Strategy? = strategies.firstOrNull { it.id == id }
}
