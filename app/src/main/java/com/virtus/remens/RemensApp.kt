package com.virtus.remens

import android.app.Application
import com.virtus.remens.data.Repo
import com.virtus.remens.notify.Notifier
import com.virtus.remens.notify.Scheduler

class RemensApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Repo.init(this)
        Notifier.createChannels(this)
        Thread { Scheduler.rescheduleAll(this); com.virtus.remens.data.DrugList.updateIfStale(this) }.start()
    }
}
