package com.julajula.app.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest

object SupabaseClientProvider {
    private const val SUPABASE_URL = "https://zcyxdadghkmprawmtphb.supabase.co"
    private const val SUPABASE_ANON_KEY = "sb_publishable_EsQOcLz8bBmBzYeRTtRaOw_xyJdCCBh"

    val isConfigured: Boolean
        get() = !SUPABASE_URL.startsWith("GANTI_") && !SUPABASE_ANON_KEY.startsWith("GANTI_")

    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = SUPABASE_URL,
            supabaseKey = SUPABASE_ANON_KEY
        ) {
            install(Auth)
            install(Postgrest)
        }
    }
}
