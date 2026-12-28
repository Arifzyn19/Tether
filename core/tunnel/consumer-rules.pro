# BouncyCastle memuat implementasi algoritma lewat nama kelas saat provider didaftarkan.
-keep class org.bouncycastle.jcajce.provider.** { *; }
-keep class org.bouncycastle.jce.provider.** { *; }

# Hanya untuk membaca file PEM terenkripsi, sedangkan key Tether tidak pernah berupa file PEM.
-dontwarn org.bouncycastle.openssl.**
-dontwarn org.bouncycastle.operator.**

# Pencarian sertifikat lewat LDAP; JNDI tidak ada di Android dan SSH tidak memakainya.
-dontwarn javax.naming.**
