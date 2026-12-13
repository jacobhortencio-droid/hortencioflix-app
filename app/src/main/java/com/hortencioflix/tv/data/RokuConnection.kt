package com.hortencioflix.tv.data

import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.Proxy
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

/** Requests to an explicitly configured or discovered Roku stay on the local network. */
internal object RokuConnection {
    val client: OkHttpClient by lazy {
        Http.client.newBuilder().proxy(Proxy.NO_PROXY).followRedirects(false).followSslRedirects(false)
            .connectTimeout(3, TimeUnit.SECONDS).readTimeout(4, TimeUnit.SECONDS)
            .callTimeout(6, TimeUnit.SECONDS).build()
    }

    fun discover(): List<String> {
        val query = ("M-SEARCH * HTTP/1.1\r\nHOST: 239.255.255.250:1900\r\n" +
            "MAN: \"ssdp:discover\"\r\nMX: 2\r\nST: roku:ecp\r\n\r\n").toByteArray(Charsets.US_ASCII)
        val found = linkedSetOf<String>()
        try {
            DatagramSocket().use { socket ->
                socket.soTimeout = 2200
                socket.send(DatagramPacket(query, query.size, InetAddress.getByName("239.255.255.250"), 1900))
                val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(2300)
                val buffer = ByteArray(2048)
                repeat(32) {
                    val remaining = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime())
                    if (remaining <= 0 || found.size >= 8) return found.toList()
                    socket.soTimeout = remaining.toInt().coerceAtLeast(1)
                    val packet = DatagramPacket(buffer, buffer.size)
                    socket.receive(packet)
                    readAdvertisement(String(packet.data, packet.offset, packet.length, Charsets.US_ASCII),
                        packet.address.hostAddress.orEmpty())?.let(found::add)
                }
            }
        } catch (_: SocketTimeoutException) {
            // The discovery window expired.
        } catch (_: java.io.IOException) {
            // Manual entry is available when the network blocks SSDP.
        }
        return found.toList()
    }

    fun readAdvertisement(response: String, sender: String): String? {
        val lines = response.lineSequence().iterator()
        if (!lines.hasNext() || !lines.next().startsWith("HTTP/1.1 200 ")) return null
        val headers = lines.asSequence().mapNotNull { line ->
            val separator = line.indexOf(':')
            if (separator < 1) null else line.substring(0, separator).lowercase(java.util.Locale.ROOT) to
                line.substring(separator + 1).trim()
        }.toMap()
        if (!headers["st"].equals("roku:ecp", ignoreCase = true)) return null
        val host = RokuAddress.host(sender) ?: return null
        return host.takeIf { RokuAddress.host(headers["location"].orEmpty()) == host }
    }

    private fun status(url: String): Int? = try {
        client.newCall(Request.Builder().url(url).build()).execute().use { it.code }
    } catch (_: java.io.IOException) { null }

    fun diagnose(address: String, syncCode: String): String {
        val host = RokuAddress.host(address) ?: return "Indica um endereço IPv4 local válido da Roku."
        val installed = RokuUpdater.installed(host)
        val version = when {
            installed == null -> "Consulta de canais indisponível. Verifica a rede e a opção de controlo por aplicações móveis na Roku."
            installed.version == null -> "Nenhum canal em modo de programador encontrado."
            else -> "Versão instalada do canal em modo de programador: ${installed.version}."
        }
        val sync = if (!RokuSync.validCode(syncCode)) "Indica o código apresentado na aplicação Roku." else {
            when (status("http://$host:8889/sync.json?k=$syncCode")) {
                200 -> "A Roku aceitou o código."
                403 -> "O código não confere."
                409 -> "Seleciona o perfil Principal na Roku e tenta novamente."
                429 -> "Demasiadas tentativas. Aguarda antes de repetir."
                null -> "Sem resposta. Abre a Hortêncioflix na Roku."
                else -> "O serviço de sincronização respondeu com um erro."
            }
        }
        val installer = when (status("http://$host/plugin_install")) {
            401 -> "Disponível e protegido por palavra-passe."
            null -> "Sem resposta. Verifica se o modo de programador está ativo."
            else -> "Resposta inesperada. Confirma o endereço e o modo de programador."
        }
        return "Controlo Roku\n$version\n\nSincronização\n$sync\n\nInstalador\n$installer"
    }
}
