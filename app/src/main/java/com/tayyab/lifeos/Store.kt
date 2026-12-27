package com.tayyab.lifeos

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Files encrypted with a key that never leaves this phone's secure keystore. */
class Store(context: Context) {
    private val dir: File = context.filesDir

    @Synchronized
    fun write(name: String, text: String) {
        val cipher = Cipher.getInstance(MODE).apply { init(Cipher.ENCRYPT_MODE, key()) }
        val bytes = cipher.iv + cipher.doFinal(text.toByteArray())
        val next = File(dir, "$name.new")
        next.outputStream().use { it.write(bytes); it.fd.sync() }
        val live = File(dir, name)
        // Keep the last good copy, so an interrupted save cannot lose everything.
        if (live.exists()) live.copyTo(File(dir, "$name.bak"), overwrite = true)
        if (!next.renameTo(live)) throw java.io.IOException("Could not replace $name")
    }

    @Synchronized
    fun read(name: String): String? {
        for (file in listOf(File(dir, name), File(dir, "$name.bak"))) {
            if (!file.exists()) continue
            try {
                return decrypt(file)
            } catch (e: Exception) {
                Log.e("LifeOS", "Could not read ${file.name}", e)
                // Set a damaged file aside instead of letting the next save overwrite it.
                file.copyTo(File(dir, "${file.name}.damaged"), overwrite = true)
            }
        }
        return null
    }

    private fun decrypt(file: File): String {
        val bytes = file.readBytes()
        val cipher = Cipher.getInstance(MODE)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes, 0, IV))
        return String(cipher.doFinal(bytes, IV, bytes.size - IV))
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance(PROVIDER).apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val spec = KeyGenParameterSpec.Builder(
            ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER)
            .apply { init(spec) }.generateKey()
    }

    companion object {
        const val DATA = "life.bin"
        const val PLAN = "plan.bin"
        const val WIDGET = "widget.bin"
        private const val PROVIDER = "AndroidKeyStore"
        private const val ALIAS = "lifeos"
        private const val MODE = "AES/GCM/NoPadding"
        private const val IV = 12
    }
}
