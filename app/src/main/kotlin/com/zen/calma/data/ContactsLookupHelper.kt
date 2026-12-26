package com.zen.calma.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat

object ContactsLookupHelper {

  fun hasReadContactsPermission(context: Context): Boolean {
    return ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.READ_CONTACTS
    ) == PackageManager.PERMISSION_GRANTED
  }

  fun isNumberInSavedContacts(context: Context, rawNumber: String?): Boolean {
    val number = rawNumber?.trim()
    if (number.isNullOrEmpty()) return false
    if (!hasReadContactsPermission(context)) return false

    return runCatching {
      val uri = Uri.withAppendedPath(
        ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
        Uri.encode(number)
      )
      context.contentResolver.query(
        uri,
        arrayOf(ContactsContract.PhoneLookup._ID),
        null,
        null,
        null
      )?.use { cursor ->
        cursor.moveToFirst()
      } ?: false
    }.getOrDefault(false)
  }
}
