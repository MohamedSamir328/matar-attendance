package com.example.data.util

import java.security.MessageDigest

/**
 * Utility for one-way SHA-256 password hashing.
 * 
 * - كلمات المرور تُخزَّن كـ SHA-256 hash في Supabase
 * - عند تسجيل الدخول: نحول ما أدخله المستخدم إلى SHA-256 ثم نقارنه بالمخزون
 * - لا يمكن استعادة كلمة المرور الأصلية من الـ hash (هذا هو المقصود بالأمان)
 * - لإعادة تعيين كلمة مرور موظف: المدير يدخل كلمة جديدة → تُحوَّل تلقائياً → تُحفَظ في Supabase
 */
fun hashPasswordSha256(plainPassword: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(plainPassword.toByteArray())
    return bytes.joinToString("") { "%02x".format(it) }
}
