package com.teleplay.app

import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder

class NodeService : Service() {
    private val binder = Binder()

    override fun onBind(intent: Intent?): IBinder {
        NodeEngine.ensureStarted(applicationContext)
        return binder
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        NodeEngine.ensureStarted(applicationContext)
        return START_NOT_STICKY
    }
}
