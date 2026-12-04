package com.happy.codes.respiro.core.domain

/** One-shot outcome of a purchase or restore, shown once and then consumed. */
enum class BillingMessage { PENDING, ERROR, UNAVAILABLE, RESTORED_NONE, THANKS }
