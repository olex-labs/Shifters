package com.turni.app

import android.app.Application
import com.turni.app.data.AppDatabase
import com.turni.app.data.TurniRepository

class TurniApp : Application() {
    val repository: TurniRepository by lazy { TurniRepository(AppDatabase.create(this)) }
}
