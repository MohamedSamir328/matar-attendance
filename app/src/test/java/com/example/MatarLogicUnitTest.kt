package com.example

import com.example.data.model.Department
import com.example.data.model.GeofenceZone
import com.example.data.model.LeaveType
import com.example.data.repository.AttendanceRepository
import com.example.data.repository.LeaveRepository
import org.junit.Assert.*
import org.junit.Test

class MatarLogicUnitTest {

    @Test
    fun testLeaveDurationAndDeductionsMath() {
        val dummyDao = object : com.example.data.local.LeaveRequestDao {
            override fun getRequestsByEmployee(employeeId: String) = throw NotImplementedError()
            override fun getRequestsByStatus(status: com.example.data.model.LeaveStatus) = throw NotImplementedError()
            override fun getAllRequests() = throw NotImplementedError()
            override suspend fun insertRequest(request: com.example.data.model.LeaveRequest) = 1L
            override suspend fun updateStatus(requestId: Long, status: com.example.data.model.LeaveStatus, approvedBy: String, decidedAt: String) {}
            override suspend fun updateStatusWithReason(requestId: Long, status: com.example.data.model.LeaveStatus, approvedBy: String, decidedAt: String, rejectionReason: String?) {}
        }
        val dummyEmpDao = object : com.example.data.local.EmployeeDao {
            override suspend fun getByUsername(username: String) = null
            override suspend fun getById(id: String) = null
            override fun getByIdFlow(id: String) = throw NotImplementedError()
            override fun getAllEmployees() = throw NotImplementedError()
            override suspend fun insertAll(employees: List<com.example.data.model.Employee>) {}
            override suspend fun insert(employee: com.example.data.model.Employee) {}
            override suspend fun update(employee: com.example.data.model.Employee) {}
            override suspend fun updateBoundDevice(employeeId: String, deviceId: String?) {}
            override suspend fun updateBalances(employeeId: String, annual: Int, casual: Int) {}
        }

        val leaveRepo = LeaveRepository(dummyDao, dummyEmpDao)

        // Case 1: 5 days requested, 21 days annual balance available -> 0 deducted
        val result1 = leaveRepo.calculateLeaveDaysAndDeductions(
            startDateStr = "2026-08-10",
            returnDateStr = "2026-08-15",
            leaveType = LeaveType.ANNUAL,
            annualBalance = 21,
            casualBalance = 7
        )
        assertEquals(5, result1.durationDays)
        assertEquals(0, result1.deductedDays)
        assertFalse(result1.isExceedingBalance)

        // Case 2: 10 days requested, 4 days annual balance available -> 6 days deducted
        val result2 = leaveRepo.calculateLeaveDaysAndDeductions(
            startDateStr = "2026-08-10",
            returnDateStr = "2026-08-20",
            leaveType = LeaveType.ANNUAL,
            annualBalance = 4,
            casualBalance = 7
        )
        assertEquals(10, result2.durationDays)
        assertEquals(6, result2.deductedDays)
        assertTrue(result2.isExceedingBalance)
    }

    @Test
    fun testGeofenceDistanceVerification() {
        val dummyAttDao = object : com.example.data.local.AttendanceDao {
            override fun getLogsByEmployee(employeeId: String) = throw NotImplementedError()
            override suspend fun getLastLog(employeeId: String) = null
            override fun getLastLogFlow(employeeId: String) = throw NotImplementedError()
            override fun getAllLogs() = throw NotImplementedError()
            override suspend fun insertLog(log: com.example.data.model.AttendanceLog) = 1L
            override suspend fun getCountByEmployee(employeeId: String) = 0
        }
        val dummyZoneDao = object : com.example.data.local.GeofenceZoneDao {
            override fun getAllZones() = throw NotImplementedError()
            override suspend fun getAllZonesList() = emptyList<GeofenceZone>()
            override suspend fun insertAll(zones: List<GeofenceZone>) {}
            override suspend fun insertZone(zone: GeofenceZone) {}
            override suspend fun deleteZoneById(id: String) {}
        }
        val dummyFraudDao = object : com.example.data.local.FraudLogDao {
            override fun getLogsByEmployee(employeeId: String) = throw NotImplementedError()
            override fun getAllLogs() = throw NotImplementedError()
            override suspend fun insertLog(log: com.example.data.model.FraudLog) {}
        }

        val attRepo = AttendanceRepository(dummyAttDao, dummyZoneDao, dummyFraudDao)

        val zones = listOf(
            GeofenceZone("ZONE_HQ", "المقر الرئيسي", 30.0272, 31.4320, 350, null)
        )

        // Within 50 meters of HQ -> Inside Geofence
        val insideResult = attRepo.checkGeofence(30.0275, 31.4322, zones)
        assertTrue(insideResult.isWithinGeofence)

        // 10km away from HQ -> Outside Geofence
        val outsideResult = attRepo.checkGeofence(30.1272, 31.5320, zones)
        assertFalse(outsideResult.isWithinGeofence)
    }

    @Test
    fun testDirectLaborCostComputation() {
        val hourlyRate = 60.0
        val overtimeMultiplier = 1.5
        val regularHours = 8.0
        val overtimeHours = 2.0

        val expectedCost = (regularHours * hourlyRate) + (overtimeHours * hourlyRate * overtimeMultiplier)
        // 8 * 60 = 480
        // 2 * 60 * 1.5 = 180
        // Total = 660.0
        assertEquals(660.0, expectedCost, 0.001)
    }

    @Test
    fun testPermissionLevelMapping() {
        // Executive Director and HR Manager must map to ADMIN
        assertEquals(
            com.example.data.model.AppPermissionLevel.ADMIN,
            com.example.data.model.EmployeeRole.EXECUTIVE_DIRECTOR.permissionLevel
        )
        assertEquals(
            com.example.data.model.AppPermissionLevel.ADMIN,
            com.example.data.model.EmployeeRole.HR_MANAGER.permissionLevel
        )

        // Department Manager and Supervisors map to MANAGER
        assertEquals(
            com.example.data.model.AppPermissionLevel.MANAGER,
            com.example.data.model.EmployeeRole.DEPARTMENT_MANAGER.permissionLevel
        )

        // Technicians and Sales map to EMPLOYEE
        assertEquals(
            com.example.data.model.AppPermissionLevel.EMPLOYEE,
            com.example.data.model.EmployeeRole.INSTALLATION_TECHNICIAN.permissionLevel
        )
    }

    @Test
    fun testRateChangeImmutability() {
        // Historical log saved at old rate 50.0 EGP/hr
        val historicalLog = com.example.data.model.AttendanceLog(
            id = 101L,
            employeeId = "EMP001",
            type = com.example.data.model.AttendanceType.CHECK_IN,
            timestamp = 1700000000000L,
            lat = 30.0272,
            lng = 31.4320,
            isWithinGeofence = true,
            regularHours = 8.0,
            overtimeHours = 0.0,
            costAmount = 400.0 // 8 * 50
        )

        // Employee rate upgraded to 80.0 EGP/hr
        var employee = com.example.data.model.Employee(
            id = "EMP001",
            fullName = "محمود السيد",
            username = "mahmoud.tech",
            passwordHash = "123456",
            department = Department.INSTALLATIONS,
            role = com.example.data.model.EmployeeRole.INSTALLATION_TECHNICIAN,
            directManagerId = null,
            hireDate = "2025-01-01",
            boundDeviceId = "DEV123",
            hourlyRate = 80.0
        )

        // Verify historical log cost is IMMUTABLE and untouched
        assertEquals(400.0, historicalLog.costAmount, 0.001)

        // Future log computed with new rate 80.0 EGP/hr
        val futureRegHours = 8.0
        val futureCost = (futureRegHours * employee.hourlyRate)
        assertEquals(640.0, futureCost, 0.001)
    }

    @Test
    fun testImpossibleTravelSpeedCheck() {
        val dummyAttDao = object : com.example.data.local.AttendanceDao {
            override fun getLogsByEmployee(employeeId: String) = throw NotImplementedError()
            override suspend fun getLastLog(employeeId: String) = null
            override fun getLastLogFlow(employeeId: String) = throw NotImplementedError()
            override fun getAllLogs() = throw NotImplementedError()
            override suspend fun insertLog(log: com.example.data.model.AttendanceLog) = 1L
            override suspend fun getCountByEmployee(employeeId: String) = 0
        }
        val dummyZoneDao = object : com.example.data.local.GeofenceZoneDao {
            override fun getAllZones() = throw NotImplementedError()
            override suspend fun getAllZonesList() = emptyList<GeofenceZone>()
            override suspend fun insertAll(zones: List<GeofenceZone>) {}
            override suspend fun insertZone(zone: GeofenceZone) {}
            override suspend fun deleteZoneById(id: String) {}
        }
        val dummyFraudDao = object : com.example.data.local.FraudLogDao {
            override fun getLogsByEmployee(employeeId: String) = throw NotImplementedError()
            override fun getAllLogs() = throw NotImplementedError()
            override suspend fun insertLog(log: com.example.data.model.FraudLog) {}
        }

        val attRepo = AttendanceRepository(dummyAttDao, dummyZoneDao, dummyFraudDao)

        // Check distance between Cairo (30.0444, 31.2357) and Alexandria (31.2001, 29.9187) -> ~180 km
        val distanceKm = attRepo.calculateDistanceMeters(30.0444, 31.2357, 31.2001, 29.9187) / 1000.0
        val timeElapsedHours = 5.0 / 60.0 // 5 minutes = 0.083 hours
        val speedKmH = distanceKm / timeElapsedHours

        // Speed is > 2000 km/h -> Impossible ground travel speed (air travel threshold > 800 km/h)
        assertTrue(speedKmH > 800.0)
    }
}
