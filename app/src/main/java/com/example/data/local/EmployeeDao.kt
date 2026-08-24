package com.example.data.local

import androidx.room.*
import com.example.data.model.Employee
import kotlinx.coroutines.flow.Flow

@Dao
interface EmployeeDao {
    @Query("SELECT * FROM employees WHERE username = :username LIMIT 1")
    suspend fun getByUsername(username: String): Employee?

    @Query("SELECT * FROM employees WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): Employee?

    @Query("SELECT * FROM employees WHERE id = :id LIMIT 1")
    fun getByIdFlow(id: String): Flow<Employee?>

    @Query("SELECT * FROM employees ORDER BY fullName ASC")
    fun getAllEmployees(): Flow<List<Employee>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(employees: List<Employee>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(employee: Employee)

    @Update
    suspend fun update(employee: Employee)

    @Query("UPDATE employees SET boundDeviceId = :deviceId WHERE id = :employeeId")
    suspend fun updateBoundDevice(employeeId: String, deviceId: String?)

    @Query("UPDATE employees SET annualBalance = :annual, casualBalance = :casual WHERE id = :employeeId")
    suspend fun updateBalances(employeeId: String, annual: Int, casual: Int)
}
