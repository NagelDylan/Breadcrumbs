package com.example.breadcrumbs.data

import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage

object SupabaseModule {
    val client = createSupabaseClient(
        supabaseUrl = "https://mxuclimdytdtynwyrqgf.supabase.co",
        supabaseKey = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Im14dWNsaW1keXRkdHlud3lycWdmIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NzM3NTYxNjMsImV4cCI6MjA4OTMzMjE2M30.fOZr0tuFThbXiTuWaX7AUfR7-YSkJPAwgL-nFfpfZbI"
    ) {
        install(Auth)
        install(Postgrest)
        install(Storage)
    }
}