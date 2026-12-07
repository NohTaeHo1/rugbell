package com.rugbell

import com.rugbell.data.Ed25519
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.KeyPairGenerator
import java.security.Signature
import kotlin.random.Random

/** The sign-in check: our Ed25519 verifier against RFC 8032 vectors and the JDK's own Ed25519 signer. */
class Ed25519Test {

    private fun hex(s: String) = ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }

    // RFC 8032 section 7.1, TEST 1 and TEST 2
    private val pub1 = hex("d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a")
    private val sig1 = hex("e5564300c360ac729086e2cc806e828a84877f1eb8e5d974d873e065224901555fb8821590a33bacc61e39701cf9b46bd25bf5f0595bbe24655141438e7a100b")
    private val pub2 = hex("3d4017c3e843895a92b70aa74d1b7ebc9c982ccf2ec4968cc0cd55f12af4660c")
    private val sig2 = hex("92a009a9f0d4cab8720e820b5f642540a2b27b5416503f8fb3762223ebdb69da085ac1e43e15996e458f3613d0f11d8c387b2eaeb4302aeeb00d291612bb0c00")

    @Test
    fun acceptsRfc8032Vectors() {
        assertTrue(Ed25519.verify(pub1, ByteArray(0), sig1))
        assertTrue(Ed25519.verify(pub2, byteArrayOf(0x72), sig2))
    }

    @Test
    fun rejectsWrongMessageKeyOrSignature() {
        assertFalse(Ed25519.verify(pub2, byteArrayOf(0x73), sig2))
        assertFalse(Ed25519.verify(pub1, byteArrayOf(0x72), sig2))
        assertFalse(Ed25519.verify(pub2, byteArrayOf(0x72), sig2.copyOf().also { it[10] = (it[10] + 1).toByte() }))
        assertFalse(Ed25519.verify(pub2, byteArrayOf(0x72), sig2.copyOf(63)))
    }

    @Test
    fun matchesTheJdkSigner() {
        val gen = KeyPairGenerator.getInstance("Ed25519")
        val rnd = Random(7)
        repeat(5) {
            val keys = gen.generateKeyPair()
            val pub = keys.public.encoded.takeLast(32).toByteArray() // X.509 SubjectPublicKeyInfo ends with the raw key
            val msg = ("Rugbell wants you to sign in with your Solana account: #$it ").encodeToByteArray() + rnd.nextBytes(it * 40)
            val sig = Signature.getInstance("Ed25519").run { initSign(keys.private); update(msg); sign() }
            assertTrue(Ed25519.verify(pub, msg, sig))
            assertFalse(Ed25519.verify(pub, msg + 0.toByte(), sig))
        }
    }

    @Test
    fun takesTheSignatureFromEitherReplyShape() {
        val msg = "hello".encodeToByteArray()
        assertArrayEquals(sig2, Ed25519.detachedSignature(sig2, msg))
        assertArrayEquals(sig2, Ed25519.detachedSignature(msg + sig2, msg))
        assertNull(Ed25519.detachedSignature("other".encodeToByteArray() + sig2, msg))
        assertNull(Ed25519.detachedSignature(ByteArray(10), msg))
    }
}
