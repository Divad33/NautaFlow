package com.nautaflow.app

import android.app.Application
import com.nautaflow.app.data.TimerRepository

class NautaFlowApplication : Application() {
    val timerRepository: TimerRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        TimerRepository(this)
    }
}
