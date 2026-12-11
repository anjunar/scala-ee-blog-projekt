package com.anjunar.blog.server.platform

import java.nio.charset.StandardCharsets.UTF_8
import java.util.Base64

import scala.scalajs.js
import scala.scalajs.js.annotation.JSImport
import scala.scalajs.js.typedarray.{Int8Array, Uint8Array}
import scala.scalajs.js.wasm.JSPI.allowOrphanJSAwait

import com.anjunar.scalaee.http.spi.Suspension

/** Node.js's crypto module: the parts the server needs in place of `javax.crypto` and `java.security`. */
@js.native
@JSImport("node:crypto", JSImport.Namespace)
private[server] object NodeCrypto extends js.Object:
  def pbkdf2(
      password: Uint8Array,
      salt: Uint8Array,
      iterations: Int,
      keylen: Int,
      digest: String,
      callback: js.Function2[js.Any, Uint8Array, Unit]
  ): Unit                                                   = js.native
  def randomBytes(size: Int): Uint8Array                    = js.native
  def createHash(algorithm: String): js.Dynamic             = js.native
  def timingSafeEqual(a: Uint8Array, b: Uint8Array): Boolean = js.native

/** A wait for a promise in direct style: the request's turn suspends, with its CDI contexts unbound, and Node.js serves
  * other requests meanwhile.
  */
object Direct:
  def await[T](promise: js.Promise[T]): T = Suspension.run(() => js.await(promise))

object Bytes:
  def toUint8(bytes: Array[Byte]): Uint8Array =
    val i8 = new Int8Array(bytes.length)
    var i  = 0
    while i < bytes.length do
      i8(i) = bytes(i)
      i += 1
    new Uint8Array(i8.buffer, 0, bytes.length)

  def fromUint8(array: Uint8Array): Array[Byte] =
    new Int8Array(array.buffer, array.byteOffset, array.length).toArray

/** Hashes, random tokens and password derivation, on Node.js's crypto. */
object Crypto:
  private val encoder = Base64.getUrlEncoder.withoutPadding()

  def randomBytes(size: Int): Array[Byte] = Bytes.fromUint8(NodeCrypto.randomBytes(size))

  /** 32 random bytes, URL-safe Base64 without padding: 43 characters. */
  def newToken(): String = encoder.encodeToString(randomBytes(32))

  def sha256Hex(value: String): String =
    val hash = NodeCrypto.createHash("sha256")
    hash.update(value, "utf8")
    hash.digest("hex").asInstanceOf[String]

  def constantTimeEquals(a: Array[Byte], b: Array[Byte]): Boolean =
    a.length == b.length && NodeCrypto.timingSafeEqual(Bytes.toUint8(a), Bytes.toUint8(b))

  /** PBKDF2 with HMAC-SHA-256 on libuv's thread pool; the request waits in direct style. */
  def pbkdf2Sha256(password: String, salt: Array[Byte], iterations: Int, bytes: Int): Array[Byte] =
    val promise = new js.Promise[Uint8Array]((resolve, reject) =>
      NodeCrypto.pbkdf2(
        Bytes.toUint8(password.getBytes(UTF_8)),
        Bytes.toUint8(salt),
        iterations,
        bytes,
        "sha256",
        (error: js.Any, key: Uint8Array) =>
          if error != null && !js.isUndefined(error) then reject(error) else resolve(key)
      )
    )
    Bytes.fromUint8(Direct.await(promise))

/** Passwords as the original stored them (`pbkdf2-sha256$600000$salt$hash`, URL-safe Base64), so that accounts move
  * over unchanged.
  */
object PasswordHash:
  private val iterations = 600000
  private val encoder    = Base64.getUrlEncoder.withoutPadding()
  private val decoder    = Base64.getUrlDecoder

  def create(password: String): String =
    val salt = Crypto.randomBytes(16)
    s"pbkdf2-sha256$$$iterations$$${encoder.encodeToString(salt)}$$${encoder.encodeToString(derive(password, salt))}"

  def verify(password: String, stored: String): Boolean =
    if password == null || password.length > 128 || stored == null || stored.length > 200 then false
    else
      val parts = stored.split("\\$", -1)
      if parts.length != 4 || parts(0) != "pbkdf2-sha256" || parts(1) != iterations.toString then false
      else
        try
          val salt     = decoder.decode(parts(2))
          val expected = decoder.decode(parts(3))
          salt.length == 16 && expected.length == 32 && Crypto.constantTimeEquals(expected, derive(password, salt))
        catch case _: IllegalArgumentException => false

  /** A hash no password matches: an unknown address costs the same derivation as a known one. */
  private var decoyHash: String = null
  def decoy: String =
    if decoyHash == null then decoyHash = create("an-unusable-random-account-" + Crypto.newToken())
    decoyHash

  private def derive(password: String, salt: Array[Byte]): Array[Byte] =
    Crypto.pbkdf2Sha256(password, salt, iterations, 32)
