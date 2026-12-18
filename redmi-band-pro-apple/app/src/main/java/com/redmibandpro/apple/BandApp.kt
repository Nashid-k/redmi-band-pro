package com.redmibandpro.apple

import android.app.Application
import com.redmibandpro.apple.band.BandBleClient
import com.redmibandpro.apple.data.BandStore
import com.redmibandpro.apple.data.HealthStore
import com.redmibandpro.apple.data.MiCloudManager

class BandApp : Application() {
    lateinit var store: BandStore
    lateinit var client: BandBleClient
    lateinit var miCloud: MiCloudManager
    override fun onCreate() {
        super.onCreate()
        store = BandStore(this)
        client = BandBleClient(this, HealthStore(this))
        miCloud = MiCloudManager(this, client)
    }
}