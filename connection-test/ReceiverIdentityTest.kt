package com.simoneluconi.betterauto.aap

import java.io.File
import javax.security.auth.x500.X500Principal
import org.junit.Assert.*
import org.junit.Test

class ReceiverIdentityTest {
    private val pair = AapTls.findIdentity(listOf("phone_cert.pem", "phone_key.pem").map {
        File("src/main/assets", it).readText()
    })
    private val identity = ReceiverIdentity(pair.first, pair.second.toTypedArray())

    @Test fun engineSelectsMatchingClientOnly() {
        val issuer = pair.second.first().issuerX500Principal
        val alias = identity.chooseEngineClientAlias(arrayOf(pair.first.algorithm), arrayOf(issuer), null)
        assertNotNull(alias)
        assertSame(pair.first, identity.getPrivateKey(alias))
        assertEquals(pair.second, identity.getCertificateChain(alias)?.toList())
        assertNull(identity.getPrivateKey("phone"))
        assertNull(identity.getCertificateChain("phone"))
        assertNull(identity.getServerAliases(pair.first.algorithm, null))
    }

    @Test fun refusesWrongIssuerAndKeyType() {
        assertNull(identity.chooseEngineClientAlias(arrayOf(pair.first.algorithm), arrayOf(X500Principal("CN=Other")), null))
        assertNull(identity.chooseEngineClientAlias(arrayOf("unsupported"), null, null))
        assertNotNull(identity.chooseEngineClientAlias(arrayOf(pair.first.algorithm), emptyArray(), null))
    }
}
