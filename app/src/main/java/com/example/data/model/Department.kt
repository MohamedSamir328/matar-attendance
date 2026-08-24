package com.example.data.model

enum class Department(val arabicName: String) {
    UPPER_MANAGEMENT("الإدارة العليا"),
    ACCOUNTS("الحسابات"),
    INSTALLATIONS("التركيبات"),
    MAINTENANCE("الصيانة"),
    FACTORY("المصنع"),
    HR("الشئون الإدارية"),
    SALES("المبيعات"),
    PROCUREMENT("المشتريات");

    companion object {
        fun fromName(name: String): Department {
            return entries.find { it.name == name || it.arabicName == name } ?: MAINTENANCE
        }
    }
}

enum class AppPermissionLevel {
    EMPLOYEE,
    MANAGER,
    ADMIN
}

enum class EmployeeRole(val arabicTitle: String) {
    EXECUTIVE_DIRECTOR("مدير تنفيذي"),
    DEPARTMENT_MANAGER("مدير إدارة"),
    ZONE_MANAGER("مدير منطقة"),
    ZONE_ENGINEER("مهندس منطقة"),
    SUPERVISOR("مشرف موقع"),
    INSTALLATION_TECHNICIAN("فني تركيبات"),
    MAINTENANCE_TECHNICIAN("فني صيانة"),
    PRODUCTION_TECHNICIAN("فني إنتاج"),
    ADMINISTRATIVE("إداري"),
    HR_MANAGER("مسؤول موارد بشرية"),
    ACCOUNTANT("محاسب"),
    SALES_REPRESENTATIVE("ممثل مبيعات");

    val permissionLevel: AppPermissionLevel
        get() = when (this) {
            EXECUTIVE_DIRECTOR, HR_MANAGER -> AppPermissionLevel.ADMIN
            DEPARTMENT_MANAGER, ZONE_MANAGER, ZONE_ENGINEER, SUPERVISOR -> AppPermissionLevel.MANAGER
            else -> AppPermissionLevel.EMPLOYEE
        }

    val isManager: Boolean
        get() = permissionLevel == AppPermissionLevel.MANAGER || permissionLevel == AppPermissionLevel.ADMIN

    val isFieldRole: Boolean
        get() = this in listOf(
            ZONE_MANAGER,
            ZONE_ENGINEER,
            SUPERVISOR,
            INSTALLATION_TECHNICIAN,
            MAINTENANCE_TECHNICIAN,
            SALES_REPRESENTATIVE
        )
}
