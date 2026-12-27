package com.arprojects.tether.core.adb

import java.math.BigInteger
import java.security.KeyFactory
import java.security.PrivateKey
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.interfaces.RSAPrivateCrtKey
import java.security.spec.RSAPublicKeySpec
import java.time.Instant
import java.util.Date
import org.bouncycastle.asn1.ASN1Integer
import org.bouncycastle.asn1.DERBitString
import org.bouncycastle.asn1.DERNull
import org.bouncycastle.asn1.DERSequence
import org.bouncycastle.asn1.pkcs.PKCSObjectIdentifiers
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.asn1.x509.AlgorithmIdentifier
import org.bouncycastle.asn1.x509.SubjectPublicKeyInfo
import org.bouncycastle.asn1.x509.Time
import org.bouncycastle.asn1.x509.V3TBSCertificateGenerator

internal class AdbIdentity(val privateKey: PrivateKey, val certificate: X509Certificate)

/** adbd hanya mencocokkan key publik di dalam sertifikat, jadi isinya boleh tetap dan dibuat ulang kapan saja. */
internal fun RSAPrivateCrtKey.toAdbIdentity(): AdbIdentity {
    val publicKey = KeyFactory.getInstance("RSA").generatePublic(RSAPublicKeySpec(modulus, publicExponent))
    val algorithm = AlgorithmIdentifier(PKCSObjectIdentifiers.sha256WithRSAEncryption, DERNull.INSTANCE)
    val name = X500Name("CN=Tether")
    val body = V3TBSCertificateGenerator().run {
        setSerialNumber(ASN1Integer(BigInteger.ONE))
        setSignature(algorithm)
        setIssuer(name)
        setSubject(name)
        setStartDate(Time(Date.from(Instant.parse("2020-01-01T00:00:00Z"))))
        setEndDate(Time(Date.from(Instant.parse("2049-01-01T00:00:00Z"))))
        setSubjectPublicKeyInfo(SubjectPublicKeyInfo.getInstance(publicKey.encoded))
        generateTBSCertificate()
    }
    val signature = Signature.getInstance("SHA256withRSA").run {
        initSign(this@toAdbIdentity)
        update(body.encoded)
        sign()
    }
    val encoded = DERSequence(arrayOf(body, algorithm, DERBitString(signature))).encoded
    val certificate = CertificateFactory.getInstance("X.509").generateCertificate(encoded.inputStream())
    return AdbIdentity(this, certificate as X509Certificate)
}
