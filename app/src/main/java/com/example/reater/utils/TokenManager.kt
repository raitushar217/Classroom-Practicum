package com.example.reater.utils

import android.content.Context
import com.example.reater.models.UserDto
import com.example.reater.utils.Constants.Companion.PREFS_TOKEN_FILE
import com.example.reater.utils.Constants.Companion.USER_TOKEN
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class TokenManager @Inject constructor(@ApplicationContext context: Context) {

    private var prefs = context.getSharedPreferences(PREFS_TOKEN_FILE, Context.MODE_PRIVATE)

    companion object {
        private const val USER_NAME = "USER_NAME"
        private const val USER_ID = "USER_ID"
        private const val USER_EMAIL = "USER_EMAIL"
        private const val USER_BATCH = "USER_BATCH"
        private const val USER_SEMESTER = "USER_SEMESTER"
        private const val USER_STREAM = "USER_STREAM"
        private const val USER_SECTION = "USER_SECTION"
        private const val USER_BRANCH = "USER_BRANCH"
        private const val USER_CONTACT = "USER_CONTACT"
        private const val USER_DOB = "USER_DOB"
        private const val USER_CGPA = "USER_CGPA"
    }

    fun saveToken(token: String) {
        val editor = prefs.edit()
        editor.putString(USER_TOKEN, token)
        editor.apply()
    }

    fun getToken(): String? {
        return prefs.getString(USER_TOKEN, null)
    }

    fun saveUserInfo(id: String, name: String) {
        val editor = prefs.edit()
        editor.putString(USER_ID, id)
        editor.putString(USER_NAME, name)
        editor.apply()
    }

    fun saveStudentProfile(user: UserDto) {
        val editor = prefs.edit()
        editor.putString(USER_ID, user.identificationNumber)
        editor.putString(USER_NAME, user.name ?: "${user.firstName.orEmpty()} ${user.lastName.orEmpty()}".trim())
        user.email?.let { editor.putString(USER_EMAIL, it) }
        user.batch?.let { editor.putString(USER_BATCH, it) }
        (user.currentSemester ?: user.semester)?.let { editor.putInt(USER_SEMESTER, it) }
        (user.streamName ?: user.enrolledStream)?.let { editor.putString(USER_STREAM, it) }
        user.section?.let { editor.putString(USER_SECTION, it) }
        (user.branchName ?: user.branch)?.let { editor.putString(USER_BRANCH, it) }
        user.contact?.let { editor.putString(USER_CONTACT, it) }
        user.dob?.let { editor.putString(USER_DOB, it) }
        user.cgpa?.let { editor.putString(USER_CGPA, it.toString()) }
        editor.apply()
    }

    fun getUserName(): String? = prefs.getString(USER_NAME, null)
    fun getUserId(): String? = prefs.getString(USER_ID, null)
    fun getUserEmail(): String? = prefs.getString(USER_EMAIL, null)
    fun getUserBatch(): String? = prefs.getString(USER_BATCH, null)
    fun getUserSemester(): Int = prefs.getInt(USER_SEMESTER, 5)
    fun getUserStream(): String? = prefs.getString(USER_STREAM, null)
    fun getUserSection(): String? = prefs.getString(USER_SECTION, null)
    fun getUserBranch(): String? = prefs.getString(USER_BRANCH, null)
    fun getUserContact(): String? = prefs.getString(USER_CONTACT, null)
    fun getUserDob(): String? = prefs.getString(USER_DOB, null)
    fun getUserCgpa(): String? = prefs.getString(USER_CGPA, null)

    fun clear() {
        prefs.edit().clear().apply()
    }
}