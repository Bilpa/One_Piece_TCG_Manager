package com.billp.onepiecetcgmanager.core.common

import java.util.UUID
import javax.inject.Inject

/** Creates unique IDs for new records. */
fun interface IdGenerator {
    fun newId(): String
}

class UuidIdGenerator @Inject constructor() : IdGenerator {
    override fun newId(): String = UUID.randomUUID().toString()
}
