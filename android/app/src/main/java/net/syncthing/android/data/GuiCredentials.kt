package net.syncthing.android.data

import android.content.Context
import net.syncthing.android.service.SyncthingRunner
import java.security.SecureRandom
import java.util.Random

/**
 * Credenciales de la Web GUI del core. Sin ellas el core no exige autenticacion en loopback
 * y cualquier app local podria controlarlo. Se guardan junto a la API key (almacenamiento
 * privado de la app); el core solo conserva el hash bcrypt.
 */
object GuiCredentials {

    const val DEFAULT_USER = "neosyncthing"
    private const val PASSWORD_LENGTH = 32
    private const val KEY_USER = "gui_user"
    private const val KEY_PASSWORD = "gui_password"

    // Sin caracteres ambiguos (0/O, 1/l/I) por si hay que teclearla a mano
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"

    data class Credentials(val user: String, val password: String)

    fun generatePassword(random: Random = SecureRandom(), length: Int = PASSWORD_LENGTH): String =
        buildString(length) {
            repeat(length) { append(ALPHABET[random.nextInt(ALPHABET.length)]) }
        }

    fun load(context: Context): Credentials? {
        val prefs = context.getSharedPreferences(SyncthingRunner.PREFS_NAME, Context.MODE_PRIVATE)
        val user = prefs.getString(KEY_USER, null)
        val password = prefs.getString(KEY_PASSWORD, null)
        return if (user.isNullOrBlank() || password.isNullOrBlank()) null else Credentials(user, password)
    }

    /** Escritura sincrona: debe persistir antes de enviar la contrasena al core. */
    fun save(context: Context, credentials: Credentials): Boolean =
        context.getSharedPreferences(SyncthingRunner.PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_USER, credentials.user)
            .putString(KEY_PASSWORD, credentials.password)
            .commit()

    fun clear(context: Context) {
        context.getSharedPreferences(SyncthingRunner.PREFS_NAME, Context.MODE_PRIVATE).edit()
            .remove(KEY_USER)
            .remove(KEY_PASSWORD)
            .apply()
    }
}
