package com.gayatripatel.accountdashboard.shared.platform

import android.content.Context
import com.gayatripatel.accountdashboard.shared.domain.KeyValueStore

// Q10. androidMain may use Context. commonMain only ever sees the KeyValueStore interface.
// Demo data only: a real banking app would encrypt this with a Keystore key.
class AndroidKeyValueStore(context: Context) : KeyValueStore {
    private val prefs = context.getSharedPreferences("account_dashboard", Context.MODE_PRIVATE)
    override fun read(key: String): String? = prefs.getString(key, null)
    override fun write(key: String, value: String) = prefs.edit().putString(key, value).apply()
}
