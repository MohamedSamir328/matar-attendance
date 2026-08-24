package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

data class DeviceLocation(
    val latitude: Double,
    val longitude: Double,
    val isMockOrFallback: Boolean = false,
    val message: String = ""
)

class LocationHelper(private val context: Context) {
    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): DeviceLocation {
        val cancellationTokenSource = CancellationTokenSource()
        return try {
            val location = withTimeoutOrNull(8000) {
                fusedLocationClient.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    cancellationTokenSource.token
                ).await()
            }

            if (location != null) {
                DeviceLocation(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    isMockOrFallback = false,
                    message = "تم التقاط موقع GPS بدقة"
                )
            } else {
                // Fallback to Matar HQ Cairo coordinates
                DeviceLocation(
                    latitude = 30.0272,
                    longitude = 31.4320,
                    isMockOrFallback = true,
                    message = "تعذر الحصول على إشارة GPS سريعة. تم استخدام موقع الفرع الرئيسي"
                )
            }
        } catch (e: Exception) {
            DeviceLocation(
                latitude = 30.0272,
                longitude = 31.4320,
                isMockOrFallback = true,
                message = "خطأ في تحديد الموقع: ${e.localizedMessage ?: "موقع افتراضي"}"
            )
        }
    }
}
