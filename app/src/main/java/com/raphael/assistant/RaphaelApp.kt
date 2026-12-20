package com.raphael.assistant

import android.app.Application
import com.raphael.assistant.data.repository.RaphaelRepository

class RaphaelApp : Application() {
    lateinit var repository: RaphaelRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = RaphaelRepository(this)
    }
}
