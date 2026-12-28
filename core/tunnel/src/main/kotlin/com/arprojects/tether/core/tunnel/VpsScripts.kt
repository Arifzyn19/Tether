package com.arprojects.tether.core.tunnel

import com.arprojects.tether.core.model.VpsConfig

private const val KEY_COMMENT = "tether-android"
private const val SSHD_DROP_IN = "/etc/ssh/sshd_config.d/tether.conf"
private const val RELOAD_SSHD =
    "systemctl reload ssh 2>/dev/null || systemctl reload sshd 2>/dev/null || true"

/**
 * Opsi `authorized_keys` untuk key HP ini.
 *
 * `restrict` mematikan shell, PTY, dan semua forwarding. `port-forwarding` menyalakan lagi dua arah sekaligus,
 * jadi `permitlisten` mengunci arah remote ke satu port loopback, dan `permitopen` ke host yang tidak mungkin ada
 * menutup arah sebaliknya, termasuk ke Unix socket.
 */
internal fun authorizedKeyOptions(remotePort: Int): String =
    "restrict,port-forwarding,permitlisten=\"127.0.0.1:$remotePort\",permitopen=\"none.invalid:1\""

/**
 * Skrip yang dijalankan user sendiri di VPS. Aman dijalankan ulang.
 *
 * `ClientAlive*` membuat VPS melepas port paling lama 90 detik setelah HP hilang mendadak; bawaan OpenSSH
 * bisa menahannya berjam-jam. `GatewayPorts no` menjaga port tetap di loopback walau config global mengubahnya.
 */
fun vpsInstallScript(config: VpsConfig, openSshPublicKey: String): String = """
    |${'$'}(command -v sudo) sh -s <<'TETHER'
    |set -e
    |user='${config.username}'
    |id "${'$'}user" >/dev/null 2>&1 || useradd -m -s /usr/sbin/nologin -p '*' "${'$'}user"
    |home=${'$'}(getent passwd "${'$'}user" | cut -d: -f6)
    |group=${'$'}(id -gn "${'$'}user")
    |keys="${'$'}home/.ssh/authorized_keys"
    |conf=$SSHD_DROP_IN
    |mkdir -p /etc/ssh/sshd_config.d /run/sshd
    |cat > "${'$'}conf" <<CONF
    |Match User ${'$'}user
    |    GatewayPorts no
    |    ClientAliveInterval 30
    |    ClientAliveCountMax 2
    |Match all
    |CONF
    |applied=${'$'}(/usr/sbin/sshd -T -C "user=${'$'}user,host=localhost,addr=127.0.0.1" || true)
    |if ! echo "${'$'}applied" | grep -qx 'gatewayports no'; then
    |    rm -f "${'$'}conf"
    |    echo 'Tether: gagal. Setelan SSH di VPS tidak bisa dibatasi ke loopback.' >&2
    |    exit 1
    |fi
    |echo "${'$'}applied" | grep -qx 'clientaliveinterval 30' ||
    |    echo 'Tether: setelan keepalive tidak terbaca, port bisa lama tertahan setelah koneksi putus.' >&2
    |install -d -m 700 -o "${'$'}user" -g "${'$'}group" "${'$'}home/.ssh"
    |touch "${'$'}keys"
    |sed -i -e '/ $KEY_COMMENT${'$'}/d' -e '${'$'}a\' "${'$'}keys"
    |echo '${authorizedKeyOptions(config.remotePort)} $openSshPublicKey $KEY_COMMENT' >> "${'$'}keys"
    |chown "${'$'}user:${'$'}group" "${'$'}keys"
    |chmod 600 "${'$'}keys"
    |$RELOAD_SSHD
    |echo 'Tether: VPS siap.'
    |TETHER
""".trimMargin()

fun vpsRemoveScript(config: VpsConfig): String = """
    |${'$'}(command -v sudo) sh -s <<'TETHER'
    |home=${'$'}(getent passwd '${config.username}' | cut -d: -f6)
    |sed -i '/ $KEY_COMMENT${'$'}/d' "${'$'}home/.ssh/authorized_keys"
    |rm -f $SSHD_DROP_IN
    |$RELOAD_SSHD
    |echo 'Tether: akses HP dicabut.'
    |TETHER
""".trimMargin()
