package com.example.reater.models

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import kotlinx.parcelize.Parcelize

@Parcelize
data class UserDto(
    @SerializedName("identification_number")
    val identificationNumber: String,

    @SerializedName("role")
    val role: String,

    @SerializedName("name")
    val name: String? = null,

    @SerializedName("first_name")
    val firstName: String? = null,

    @SerializedName("last_name")
    val lastName: String? = null,

    @SerializedName("email")
    val email: String? = null,

    @SerializedName("batch")
    val batch: String? = null,

    @SerializedName("current_semester")
    val currentSemester: Int? = null,

    @SerializedName("semester")
    val semester: Int? = null,

    @SerializedName("enrolled_stream")
    val enrolledStream: String? = null,

    @SerializedName("stream_name")
    val streamName: String? = null,

    @SerializedName("cgpa")
    val cgpa: Double? = null,

    @SerializedName("section")
    val section: String? = null,

    @SerializedName("branch")
    val branch: String? = null,

    @SerializedName("branch_name")
    val branchName: String? = null,

    @SerializedName("contact")
    val contact: String? = null,

    @SerializedName("dob")
    val dob: String? = null
) : Parcelable
