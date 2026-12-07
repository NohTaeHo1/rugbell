package com.rugbell.data

import java.math.BigInteger
import java.security.MessageDigest

/**
 * Ed25519 signature verification (RFC 8032, section 5.1.7), so the app checks that the wallet's
 * sign-in signature really belongs to the connected address instead of trusting the wallet's reply.
 * Plain BigInteger arithmetic after the RFC's reference code: slow, but it runs once per sign-in and
 * works on every Android version the app supports without a crypto library.
 * (BigInteger.TWO is avoided on purpose: Android only has it from API 33.)
 */
object Ed25519 {
    private val ONE: BigInteger = BigInteger.ONE
    private val TWO: BigInteger = BigInteger.valueOf(2)
    private val P: BigInteger = TWO.pow(255).subtract(BigInteger.valueOf(19))
    private val L: BigInteger = TWO.pow(252).add(BigInteger("27742317777372353535851937790883648493"))
    private val D: BigInteger = BigInteger.valueOf(-121665).multiply(BigInteger.valueOf(121666).modInverse(P)).mod(P)
    private val SQRT_M1: BigInteger = TWO.modPow(P.subtract(ONE).shiftRight(2), P)

    /** A point in extended coordinates (X, Y, Z, T) with x = X/Z, y = Y/Z, x*y = T/Z. */
    private class Point(val x: BigInteger, val y: BigInteger, val z: BigInteger, val t: BigInteger)

    private val NEUTRAL = Point(BigInteger.ZERO, ONE, ONE, BigInteger.ZERO)
    private val BASE: Point = run {
        val gy = BigInteger.valueOf(4).multiply(BigInteger.valueOf(5).modInverse(P)).mod(P)
        val gx = checkNotNull(recoverX(gy, false))
        Point(gx, gy, ONE, gx.multiply(gy).mod(P))
    }

    /** True when [signature] (64 bytes) is a valid Ed25519 signature of [message] by [publicKey] (32 bytes). */
    fun verify(publicKey: ByteArray, message: ByteArray, signature: ByteArray): Boolean {
        if (publicKey.size != 32 || signature.size != 64) return false
        val a = decompress(publicKey) ?: return false
        val rBytes = signature.copyOfRange(0, 32)
        val r = decompress(rBytes) ?: return false
        val s = littleEndian(signature.copyOfRange(32, 64))
        if (s >= L) return false
        val digest = MessageDigest.getInstance("SHA-512").run {
            update(rBytes)
            update(publicKey)
            update(message)
            digest()
        }
        val h = littleEndian(digest).mod(L)
        return equal(multiply(s, BASE), add(r, multiply(h, a)))
    }

    /**
     * The 64-byte signature inside a wallet's sign-messages reply. Wallets return either the signature
     * alone or the message followed by the signature; anything else gives null.
     */
    fun detachedSignature(reply: ByteArray, message: ByteArray): ByteArray? = when {
        reply.size == 64 -> reply
        reply.size == message.size + 64 && reply.copyOfRange(0, message.size).contentEquals(message) ->
            reply.copyOfRange(message.size, reply.size)
        else -> null
    }

    private fun littleEndian(bytes: ByteArray): BigInteger = BigInteger(1, bytes.reversedArray())

    private fun recoverX(y: BigInteger, odd: Boolean): BigInteger? {
        if (y >= P) return null
        val yy = y.multiply(y)
        val x2 = yy.subtract(ONE).multiply(D.multiply(yy).add(ONE).modInverse(P)).mod(P)
        if (x2.signum() == 0) return if (odd) null else BigInteger.ZERO
        var x = x2.modPow(P.add(BigInteger.valueOf(3)).shiftRight(3), P)
        if (x.multiply(x).subtract(x2).mod(P).signum() != 0) x = x.multiply(SQRT_M1).mod(P)
        if (x.multiply(x).subtract(x2).mod(P).signum() != 0) return null
        if (x.testBit(0) != odd) x = P.subtract(x)
        return x
    }

    private fun decompress(bytes: ByteArray): Point? {
        val n = littleEndian(bytes)
        val y = n.clearBit(255)
        val x = recoverX(y, n.testBit(255)) ?: return null
        return Point(x, y, ONE, x.multiply(y).mod(P))
    }

    private fun add(p: Point, q: Point): Point {
        val a = p.y.subtract(p.x).multiply(q.y.subtract(q.x)).mod(P)
        val b = p.y.add(p.x).multiply(q.y.add(q.x)).mod(P)
        val c = TWO.multiply(p.t).multiply(q.t).multiply(D).mod(P)
        val d = TWO.multiply(p.z).multiply(q.z).mod(P)
        val e = b.subtract(a)
        val f = d.subtract(c)
        val g = d.add(c)
        val h = b.add(a)
        return Point(e.multiply(f).mod(P), g.multiply(h).mod(P), f.multiply(g).mod(P), e.multiply(h).mod(P))
    }

    private fun multiply(scalar: BigInteger, point: Point): Point {
        var q = NEUTRAL
        var p = point
        var s = scalar
        while (s.signum() > 0) {
            if (s.testBit(0)) q = add(q, p)
            p = add(p, p)
            s = s.shiftRight(1)
        }
        return q
    }

    private fun equal(p: Point, q: Point): Boolean =
        p.x.multiply(q.z).subtract(q.x.multiply(p.z)).mod(P).signum() == 0 &&
            p.y.multiply(q.z).subtract(q.y.multiply(p.z)).mod(P).signum() == 0
}
