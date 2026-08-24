package com.example.data.model

enum class LeaveType(val arabicName: String) {
    ANNUAL("اعتيادية"),
    CASUAL("عارضة"),
    SICK("مرضية"),
    UNPAID("بالخصم"),
    PERMISSION("استئذان بالساعة");

    companion object {
        fun fromString(value: String): LeaveType {
            return entries.find { it.name == value || it.arabicName == value } ?: ANNUAL
        }
    }
}

enum class LeaveStatus(val arabicName: String) {
    PENDING("قيد المراجعة"),
    APPROVED("مقبول"),
    REJECTED("مرفوض"),
    CANCELLED("ملغى")
}

enum class AttendanceType(val arabicName: String) {
    CHECK_IN("تسجيل حضور"),
    CHECK_OUT("تسجيل انصراف")
}

enum class SyncStatus {
    PENDING_SYNC,
    SYNCED,
    FAILED
}
