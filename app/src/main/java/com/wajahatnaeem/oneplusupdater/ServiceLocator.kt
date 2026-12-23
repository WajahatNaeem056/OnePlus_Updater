package com.wajahatnaeem.oneplusupdater

import android.content.Context
import com.wajahatnaeem.oneplusupdater.data.OplusClient
import com.wajahatnaeem.oneplusupdater.data.OplusDirectSource
import com.wajahatnaeem.oneplusupdater.data.OplusEarlySource
import com.wajahatnaeem.oneplusupdater.data.OplusV6Client
import com.wajahatnaeem.oneplusupdater.data.OppoEarlySource
import com.wajahatnaeem.oneplusupdater.data.OppoServerSource
import com.wajahatnaeem.oneplusupdater.data.OxygenUpdaterSource
import com.wajahatnaeem.oneplusupdater.data.SourceChain
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

object ServiceLocator {
    val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS) // a stalled download throws -> auto retry
            .retryOnConnectionFailure(true)
            .build()
    }

    /** OTA queries only: each request is bounded as a whole. Downloads keep using [http]. */
    private val apiHttp: OkHttpClient by lazy { http.newBuilder().callTimeout(15, TimeUnit.SECONDS).build() }

    val oplusClient by lazy { OplusClient(apiHttp) }

    val oplusV6Client by lazy { OplusV6Client(apiHttp) }

    val oplusV5Client by lazy { com.wajahatnaeem.oneplusupdater.data.OplusV5Client(apiHttp) }

    val daniel by lazy { com.wajahatnaeem.oneplusupdater.data.DanielCatalog(apiHttp) }

    val linkResolver by lazy { com.wajahatnaeem.oneplusupdater.data.LinkResolver(http) }

    val catalog: com.wajahatnaeem.oneplusupdater.data.DeviceCatalog by lazy {
        com.wajahatnaeem.oneplusupdater.data.DeviceCatalog(http)
    }

    /** OPPO device list (devices/oppo.json). Separate from the OnePlus list. */
    val oppoCatalog: com.wajahatnaeem.oneplusupdater.data.DeviceCatalog by lazy {
        com.wajahatnaeem.oneplusupdater.data.DeviceCatalog(
            http, "https://raw.githubusercontent.com/WajahatNaeem056/OnePlus_Updater/main/devices/oppo.json", "OPPO",
        )
    }

    /** realme device list (devices/realme.json). */
    val realmeCatalog: com.wajahatnaeem.oneplusupdater.data.DeviceCatalog by lazy {
        com.wajahatnaeem.oneplusupdater.data.DeviceCatalog(
            http, "https://raw.githubusercontent.com/WajahatNaeem056/OnePlus_Updater/main/devices/realme.json", "Realme",
        )
    }

    /** realme phones: their own sources plus OS Updater as backup (exact model + region suffix match). */
    val realmeChain: SourceChain by lazy {
        SourceChain(
            listOf(listOf(
                com.wajahatnaeem.oneplusupdater.data.RealmeEarlySource(oplusV6Client, oplusV5Client, oplusClient, daniel),
                com.wajahatnaeem.oneplusupdater.data.RealmeServerSource(oplusClient),
                OxygenUpdaterSource(http, realme = true),
            )),
            linkResolver,
        )
    }

    /** Early Access + the device's own region gateway + the backup source together, newest verified package wins. No other-region fallback. */
    val chain: SourceChain by lazy {
        SourceChain(
            listOf(
                listOf(OplusEarlySource(oplusV6Client, oplusV5Client, oplusClient, daniel), OplusDirectSource(oplusClient), OxygenUpdaterSource(http)),
            ),
            linkResolver,
        )
    }

    /** OPPO phones: their own sources (own gateway choice, own labels) plus the backup server in OPPO mode (exact model + region suffix match). */
    val oppoChain: SourceChain by lazy {
        SourceChain(
            listOf(listOf(OppoEarlySource(oplusV6Client, oplusV5Client, oplusClient, daniel), OppoServerSource(oplusClient), OxygenUpdaterSource(http, oppo = true))),
            linkResolver,
        )
    }

    /** One entry point so an OPPO device can never be checked by the OnePlus chain, and the other way round. */
    fun chainFor(dev: com.wajahatnaeem.oneplusupdater.device.DeviceInfo): SourceChain =
        if (dev.isOppo) oppoChain else if (dev.isRealme) realmeChain else chain
}
