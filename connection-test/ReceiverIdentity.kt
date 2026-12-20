package com.simoneluconi.betterauto.aap

import android.content.Context
import android.security.KeyChain
import java.net.Socket
import java.security.Principal
import java.security.PrivateKey
import java.security.cert.X509Certificate
import javax.net.ssl.SSLEngine
import javax.net.ssl.X509ExtendedKeyManager

/** Only the user-selected Android KeyChain entry is available to the local TLS client. */
internal class ReceiverIdentity(
    private val key: PrivateKey,
    private val chain: Array<X509Certificate>
) : X509ExtendedKeyManager() {
    companion object {
        private const val ID = "receiver"
        fun load(context: Context, alias: String): ReceiverIdentity {
            val chain = checkNotNull(KeyChain.getCertificateChain(context, alias))
            val leaf = chain.first()
            leaf.checkValidity()
            require(leaf.basicConstraints < 0 && leaf.keyUsage?.getOrNull(0) != false)
            leaf.extendedKeyUsage?.let { require("1.3.6.1.5.5.7.3.2" in it || "2.5.29.37.0" in it) }
            val key = checkNotNull(KeyChain.getPrivateKey(context, alias))
            require(key.algorithm == leaf.publicKey.algorithm)
            return ReceiverIdentity(key, chain)
        }
    }

    override fun getClientAliases(type: String, issuers: Array<out Principal>?): Array<String>? {
        if (type != key.algorithm) return null
        if (!issuers.isNullOrEmpty() && chain.none { it.issuerX500Principal in issuers }) return null
        return arrayOf(ID)
    }
    override fun chooseClientAlias(types: Array<out String>?, issuers: Array<out Principal>?, socket: Socket?) =
        types?.firstNotNullOfOrNull { getClientAliases(it, issuers)?.first() }
    override fun chooseEngineClientAlias(types: Array<out String>?, issuers: Array<out Principal>?, engine: SSLEngine?) =
        chooseClientAlias(types, issuers, null)
    override fun getPrivateKey(alias: String?) = key.takeIf { alias == ID }
    override fun getCertificateChain(alias: String?) = if (alias == ID) chain.copyOf() else null
    override fun getServerAliases(type: String?, issuers: Array<out Principal>?): Array<String>? = null
    override fun chooseServerAlias(type: String?, issuers: Array<out Principal>?, socket: Socket?): String? = null
}
