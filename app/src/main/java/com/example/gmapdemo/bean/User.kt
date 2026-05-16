package com.example.gmapdemo.bean

import android.os.Parcel
import android.os.Parcelable

data class User(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val familyId: String = "",
    val phone: String = "",
    val avatarUrl: String = "",
    val age: Int = 0,
    val weight: Double = 0.0,
    val address: String = ""
) : Parcelable {
    constructor(parcel: Parcel) : this(
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readString() ?: "",
        parcel.readInt(),
        parcel.readDouble(),
        parcel.readString() ?: ""
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(uid)
        parcel.writeString(name)
        parcel.writeString(email)
        parcel.writeString(familyId)
        parcel.writeString(phone)
        parcel.writeString(avatarUrl)
        parcel.writeInt(age)
        parcel.writeDouble(weight)
        parcel.writeString(address)
    }

    override fun describeContents(): Int {
        return 0
    }

    companion object CREATOR : Parcelable.Creator<User> {
        override fun createFromParcel(parcel: Parcel): User {
            return User(parcel)
        }

        override fun newArray(size: Int): Array<User?> {
            return arrayOfNulls(size)
        }
    }
}
