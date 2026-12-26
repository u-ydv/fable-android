package com.fable.messenger

import com.sun.jna.Native
import com.sun.jna.NativeLibrary
import com.sun.jna.Pointer

internal object TdJson {
    init {
        Native.register(TdJson::class.java, NativeLibrary.getInstance("tdjson"))
    }

    @JvmStatic external fun td_json_client_create(): Pointer
    @JvmStatic external fun td_json_client_send(client: Pointer, request: String)
    @JvmStatic external fun td_json_client_receive(client: Pointer, timeout: Double): String?
    @JvmStatic external fun td_json_client_destroy(client: Pointer)
}
